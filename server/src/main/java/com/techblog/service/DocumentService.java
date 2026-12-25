package com.techblog.service;

import com.techblog.domain.Document;
import com.techblog.domain.KnowledgeBase;
import com.techblog.domain.SiteUser;
import com.techblog.domain.Tag;
import com.techblog.repo.DocumentRepository;
import com.techblog.repo.KnowledgeBaseRepository;
import com.techblog.repo.SiteUserRepository;
import com.techblog.repo.TagRepository;
import com.techblog.util.HtmlTextUtil;
import com.techblog.util.SlugUtil;
import com.techblog.web.ApiException;
import com.techblog.web.dto.DocRequest;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class DocumentService {
    private final DocumentRepository docRepo;
    private final KnowledgeBaseRepository kbRepo;
    private final SiteUserRepository userRepo;
    private final TagRepository tagRepo;
    private final DatabaseClient db;
    private final CacheService cacheService;

    public DocumentService(
            DocumentRepository docRepo,
            KnowledgeBaseRepository kbRepo,
            SiteUserRepository userRepo,
            TagRepository tagRepo,
            DatabaseClient db,
            CacheService cacheService
    ) {
        this.docRepo = docRepo;
        this.kbRepo = kbRepo;
        this.userRepo = userRepo;
        this.tagRepo = tagRepo;
        this.db = db;
        this.cacheService = cacheService;
    }

    public Flux<Document> listByKb(Long kbId) {
        return docRepo.findByKbIdAndDeletedAtIsNullOrderBySortOrderAscUpdatedAtDesc(kbId);
    }

    public Mono<Document> getAdmin(Long id) {
        return docRepo.findById(id)
                .filter(d -> d.getDeletedAt() == null)
                .switchIfEmpty(Mono.error(ApiException.notFound("文档不存在")));
    }

    public Mono<Map<String, Object>> create(Long kbId, DocRequest req) {
        return kbRepo.findById(kbId)
                .switchIfEmpty(Mono.error(ApiException.notFound("知识库不存在")))
                .flatMap(kb -> nextDocSlug().flatMap(slug -> {
                    Instant now = Instant.now();
                    Document d = new Document();
                    d.setKbId(kbId);
                    d.setDocSlug(slug);
                    String fallback = "group".equals(req.kind()) ? "未命名分组" : "未命名文档";
                    d.setTitle(req.title() == null || req.title().isBlank() ? fallback : req.title().trim());
                    d.setContentHtml(req.contentHtml() == null ? "" : req.contentHtml());
                    d.setContentText(HtmlTextUtil.toPlainText(d.getContentHtml()));
                    String kind = "group".equals(req.kind()) ? "group" : "doc";
                    d.setKind(kind);
                    String status = "group".equals(kind) ? "published" : normalizeStatus(req.status());
                    d.setStatus(status);
                    Long parent = req.parentId();
                    d.setParentId(parent == null || parent == 0 ? null : parent);
                    d.setSortOrder(req.sortOrder() == null ? 0 : req.sortOrder());
                    d.setCreatedAt(now);
                    d.setUpdatedAt(now);
                    if ("published".equals(status)) {
                        d.setPublishedAt(now);
                    }
                    return docRepo.save(d)
                            .flatMap(saved -> syncTags(saved.getId(), req.tags()).thenReturn(saved))
                            .flatMap(this::toAdminMap);
                }))
                .doOnNext(m -> invalidateCaches());
    }

    public Mono<Map<String, Object>> update(Long id, DocRequest req) {
        return getAdmin(id).flatMap(d -> {
            if (req.title() != null && !req.title().isBlank()) {
                d.setTitle(req.title().trim());
            }
            if (req.contentHtml() != null) {
                d.setContentHtml(req.contentHtml());
                d.setContentText(HtmlTextUtil.toPlainText(req.contentHtml()));
            }
            if (req.status() != null && !req.status().isBlank()) {
                String status = normalizeStatus(req.status());
                if ("published".equals(status) && d.getPublishedAt() == null) {
                    d.setPublishedAt(Instant.now());
                }
                d.setStatus(status);
            }
            if (req.parentId() != null || (req.sortOrder() != null)) {
                if (req.parentId() != null) {
                    d.setParentId(req.parentId() == 0 ? null : req.parentId());
                }
                if (req.sortOrder() != null) {
                    d.setSortOrder(req.sortOrder());
                }
            }
            d.setUpdatedAt(Instant.now());
            return docRepo.save(d)
                    .flatMap(saved -> {
                        if (req.tags() != null) {
                            return syncTags(saved.getId(), req.tags()).thenReturn(saved);
                        }
                        return Mono.just(saved);
                    })
                    .flatMap(this::toAdminMap);
        }).doOnNext(m -> invalidateCaches());
    }

    public Mono<Void> softDelete(Long id) {
        return getAdmin(id).flatMap(d -> {
            d.setDeletedAt(Instant.now());
            d.setUpdatedAt(Instant.now());
            return docRepo.save(d).then();
        }).doOnSuccess(v -> invalidateCaches());
    }

    public Flux<Map<String, Object>> listRecycled() {
        return docRepo.findRecycled().flatMap(this::toAdminMap);
    }

    public Mono<Map<String, Object>> restore(Long id) {
        return docRepo.findById(id)
                .switchIfEmpty(Mono.error(ApiException.notFound("文档不存在")))
                .flatMap(d -> {
                    d.setDeletedAt(null);
                    d.setUpdatedAt(Instant.now());
                    return docRepo.save(d).flatMap(this::toAdminMap);
                })
                .doOnNext(m -> invalidateCaches());
    }

    public Mono<Void> hardDelete(Long id) {
        return docRepo.findById(id)
                .switchIfEmpty(Mono.error(ApiException.notFound("文档不存在")))
                .flatMap(d -> clearTags(d.getId()).then(docRepo.delete(d)))
                .doOnSuccess(v -> invalidateCaches());
    }

    public Mono<Map<String, Object>> publicDoc(String kbSlug, String docSlug) {
        String cacheKey = "doc:" + kbSlug + ":" + docSlug;
        Object cached = cacheService.getIfPresent(cacheKey);
        if (cached != null) {
            @SuppressWarnings("unchecked")
            Map<String, Object> map = (Map<String, Object>) cached;
            return Mono.just(map);
        }
        return kbRepo.findByKbSlug(kbSlug)
                .filter(kb -> "public".equals(kb.getVisibility()))
                .switchIfEmpty(Mono.error(ApiException.notFound("知识库不存在")))
                .flatMap(kb -> userRepo.findById(kb.getOwnerId())
                        .switchIfEmpty(Mono.error(ApiException.notFound("账号不存在")))
                        .flatMap(user -> loadPublicDoc(user, kb, docSlug, cacheKey)));
    }

    public Mono<Map<String, Object>> loadSharedDoc(SiteUser user, KnowledgeBase kb, String docSlug) {
        return loadPublicDoc(user, kb, docSlug, null);
    }

    private Mono<Map<String, Object>> loadPublicDoc(
            SiteUser user,
            KnowledgeBase kb,
            String docSlug,
            String cacheKey
    ) {
        return docRepo.findByDocSlug(docSlug)
                .filter(d -> d.getKbId().equals(kb.getId())
                        && d.getDeletedAt() == null
                        && "published".equals(d.getStatus())
                        && !"group".equals(d.getKind()))
                .switchIfEmpty(Mono.error(ApiException.notFound("文档不存在")))
                .flatMap(doc -> Mono.zip(
                        docRepo.findPublishedByKbId(kb.getId()).map(this::toTreeNode).collectList(),
                        tagNames(doc.getId()).collectList()
                ).map(tuple -> {
                    Map<String, Object> result = new HashMap<>();
                    result.put("accountSlug", user.getAccountSlug());
                    result.put("displayName", user.getDisplayName());
                    result.put("knowledgeBase", kbBrief(kb));
                    result.put("document", toPublicDoc(doc, tuple.getT2()));
                    result.put("tree", tuple.getT1());
                    if (cacheKey != null) {
                        cacheService.put(cacheKey, result);
                    }
                    return result;
                }));
    }

    public Mono<Map<String, Object>> home() {
        String cacheKey = "home:public";
        Object cached = cacheService.getIfPresent(cacheKey);
        if (cached != null) {
            @SuppressWarnings("unchecked")
            Map<String, Object> map = (Map<String, Object>) cached;
            return Mono.just(map);
        }
        return userRepo.findAll().next()
                .switchIfEmpty(Mono.error(ApiException.notFound("站点未初始化")))
                .flatMap(user -> kbRepo.findByVisibilityOrderBySortOrderAscUpdatedAtDesc("public")
                        .concatMap(kb -> docRepo.findRecentPublishedByKbId(kb.getId(), 3)
                                .map(doc -> {
                                    Map<String, Object> row = new HashMap<>();
                                    row.put("docSlug", doc.getDocSlug());
                                    row.put("title", doc.getTitle());
                                    row.put("updatedAt", doc.getUpdatedAt());
                                    row.put("kbSlug", kb.getKbSlug());
                                    row.put("kbTitle", kb.getTitle());
                                    row.put("accountSlug", user.getAccountSlug());
                                    row.put("path", "/" + kb.getKbSlug() + "/" + doc.getDocSlug());
                                    return row;
                                })
                                .collectList()
                                .map(docs -> {
                                    Map<String, Object> brief = kbBrief(kb);
                                    brief.put("recentDocuments", docs);
                                    return brief;
                                }))
                        .collectList()
                        .map(kbs -> {
                            List<Map<String, Object>> recent = kbs.stream()
                                    .flatMap(kb -> {
                                        @SuppressWarnings("unchecked")
                                        List<Map<String, Object>> docs = (List<Map<String, Object>>) kb.get("recentDocuments");
                                        return docs == null ? java.util.stream.Stream.<Map<String, Object>>empty() : docs.stream();
                                    })
                                    .limit(30)
                                    .toList();
                            Map<String, Object> result = new HashMap<>();
                            result.put("accountSlug", user.getAccountSlug());
                            result.put("displayName", user.getDisplayName());
                            result.put("knowledgeBases", kbs);
                            result.put("recentDocuments", recent);
                            cacheService.put(cacheKey, result);
                            return result;
                        }));
    }

    public Mono<Map<String, Object>> search(String q, int page, int size) {
        return search(q, page, size, false);
    }

    /**
     * @param includePrivate when true (authenticated admin search), include private KB docs;
     *                       when false, only public knowledge bases.
     */
    public Mono<Map<String, Object>> search(String q, int page, int size, boolean includePrivate) {
        if (q == null || q.isBlank()) {
            return Mono.just(Map.of("items", List.of(), "total", 0, "page", page, "size", size));
        }
        String query = q.trim();
        int offset = Math.max(0, page) * Math.max(1, size);
        int limit = Math.min(50, Math.max(1, size));
        Mono<Long> countMono = includePrivate
                ? docRepo.countSearchPublishedAll(query)
                : docRepo.countSearchPublishedPublic(query);
        Flux<Document> docsFlux = includePrivate
                ? docRepo.searchPublishedAll(query, limit, offset)
                : docRepo.searchPublishedPublic(query, limit, offset);
        return userRepo.findAll().next()
                .flatMap(user -> countMono
                        .flatMap(total -> docsFlux
                                .flatMap(doc -> kbRepo.findById(doc.getKbId()).map(kb -> {
                                    Map<String, Object> m = new HashMap<>();
                                    m.put("title", doc.getTitle());
                                    m.put("docSlug", doc.getDocSlug());
                                    m.put("kbSlug", kb.getKbSlug());
                                    m.put("kbTitle", kb.getTitle());
                                    m.put("accountSlug", user.getAccountSlug());
                                    m.put("updatedAt", doc.getUpdatedAt());
                                    m.put("path", "/" + kb.getKbSlug() + "/" + doc.getDocSlug());
                                    String excerpt = doc.getContentText() == null ? "" : doc.getContentText();
                                    if (excerpt.length() > 160) {
                                        excerpt = excerpt.substring(0, 160) + "…";
                                    }
                                    m.put("excerpt", excerpt);
                                    return m;
                                }))
                                .collectList()
                                .map(items -> Map.<String, Object>of(
                                        "items", items,
                                        "total", total,
                                        "page", page,
                                        "size", limit
                                ))));
    }

    public Mono<Map<String, Object>> toAdminMap(Document d) {
        return tagNames(d.getId()).collectList().map(tags -> {
            Map<String, Object> m = new HashMap<>();
            m.put("id", d.getId());
            m.put("kbId", d.getKbId());
            m.put("docSlug", d.getDocSlug());
            m.put("title", d.getTitle());
            m.put("contentHtml", d.getContentHtml());
            m.put("status", d.getStatus());
            m.put("parentId", d.getParentId());
            m.put("sortOrder", d.getSortOrder());
            m.put("publishedAt", d.getPublishedAt());
            m.put("updatedAt", d.getUpdatedAt());
            m.put("createdAt", d.getCreatedAt());
            m.put("deletedAt", d.getDeletedAt());
            m.put("kind", d.getKind() == null ? "doc" : d.getKind());
            m.put("tags", tags);
            return m;
        });
    }

    private Flux<String> tagNames(Long documentId) {
        return db.sql("""
                        SELECT t.name FROM tag t
                        INNER JOIN document_tag dt ON dt.tag_id = t.id
                        WHERE dt.document_id = :docId
                        ORDER BY t.name
                        """)
                .bind("docId", documentId)
                .map((row, meta) -> row.get("name", String.class))
                .all();
    }

    private Mono<Void> syncTags(Long documentId, List<String> tags) {
        List<String> names = tags == null ? List.of() : tags.stream()
                .filter(t -> t != null && !t.isBlank())
                .map(String::trim)
                .distinct()
                .toList();
        return clearTags(documentId)
                .thenMany(Flux.fromIterable(names))
                .flatMap(name -> tagRepo.findByName(name)
                        .switchIfEmpty(Mono.defer(() -> {
                            Tag t = new Tag();
                            t.setName(name);
                            t.setCreatedAt(Instant.now());
                            return tagRepo.save(t);
                        }))
                        .flatMap(tag -> db.sql("INSERT INTO document_tag (document_id, tag_id) VALUES (:d, :t)")
                                .bind("d", documentId)
                                .bind("t", tag.getId())
                                .fetch()
                                .rowsUpdated()))
                .then();
    }

    private Mono<Void> clearTags(Long documentId) {
        return db.sql("DELETE FROM document_tag WHERE document_id = :d")
                .bind("d", documentId)
                .fetch()
                .rowsUpdated()
                .then();
    }

    private Mono<String> nextDocSlug() {
        return Mono.defer(() -> {
            String slug = SlugUtil.docSlug();
            return docRepo.findByDocSlug(slug)
                    .flatMap(existing -> nextDocSlug())
                    .switchIfEmpty(Mono.just(slug));
        });
    }

    private String normalizeStatus(String status) {
        if ("published".equalsIgnoreCase(status)) {
            return "published";
        }
        return "draft";
    }

    private Map<String, Object> kbBrief(KnowledgeBase kb) {
        Map<String, Object> m = new HashMap<>();
        m.put("id", kb.getId());
        m.put("kbSlug", kb.getKbSlug());
        m.put("title", kb.getTitle());
        m.put("description", kb.getDescription());
        m.put("updatedAt", kb.getUpdatedAt());
        return m;
    }

    private Map<String, Object> toTreeNode(Document d) {
        Map<String, Object> m = new HashMap<>();
        m.put("id", d.getId());
        m.put("docSlug", d.getDocSlug());
        m.put("title", d.getTitle());
        m.put("parentId", d.getParentId());
        m.put("sortOrder", d.getSortOrder());
        m.put("kind", d.getKind() == null ? "doc" : d.getKind());
        return m;
    }

    private Map<String, Object> toPublicDoc(Document d, List<String> tags) {
        Map<String, Object> m = new HashMap<>();
        m.put("id", d.getId());
        m.put("docSlug", d.getDocSlug());
        m.put("title", d.getTitle());
        m.put("contentHtml", d.getContentHtml());
        m.put("updatedAt", d.getUpdatedAt());
        m.put("publishedAt", d.getPublishedAt());
        m.put("tags", tags == null ? List.of() : tags);
        return m;
    }

    private void invalidateCaches() {
        cacheService.invalidatePrefix("home:");
        cacheService.invalidatePrefix("kb:");
        cacheService.invalidatePrefix("doc:");
    }

    public Flux<Tag> listTags() {
        return tagRepo.findAll();
    }
}
