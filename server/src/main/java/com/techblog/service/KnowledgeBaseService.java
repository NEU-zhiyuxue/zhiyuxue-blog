package com.techblog.service;

import com.techblog.domain.KnowledgeBase;
import com.techblog.domain.SiteUser;
import com.techblog.repo.DocumentRepository;
import com.techblog.repo.KnowledgeBaseRepository;
import com.techblog.repo.SiteUserRepository;
import com.techblog.util.SlugUtil;
import com.techblog.web.ApiException;
import com.techblog.web.dto.KbRequest;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class KnowledgeBaseService {
    private final KnowledgeBaseRepository kbRepo;
    private final DocumentRepository docRepo;
    private final SiteUserRepository userRepo;
    private final CacheService cacheService;

    public KnowledgeBaseService(
            KnowledgeBaseRepository kbRepo,
            DocumentRepository docRepo,
            SiteUserRepository userRepo,
            CacheService cacheService
    ) {
        this.kbRepo = kbRepo;
        this.docRepo = docRepo;
        this.userRepo = userRepo;
        this.cacheService = cacheService;
    }

    public Flux<KnowledgeBase> listAllAdmin() {
        return kbRepo.findAllByOrderBySortOrderAscUpdatedAtDesc();
    }

    public Mono<KnowledgeBase> create(SiteUser owner, KbRequest req) {
        if (req.title() == null || req.title().isBlank()) {
            return Mono.error(ApiException.badRequest("标题不能为空"));
        }
        Instant now = Instant.now();
        String visibility = req.visibility() == null || req.visibility().isBlank() ? "public" : req.visibility();
        return kbRepo.findByVisibilityOrderBySortOrderAscUpdatedAtDesc(visibility)
                .map(kb -> kb.getSortOrder() == null ? 0 : kb.getSortOrder())
                .defaultIfEmpty(-1)
                .reduce(Math::max)
                .flatMap(max -> nextKbSlug().flatMap(slug -> {
                    KnowledgeBase kb = new KnowledgeBase();
                    kb.setOwnerId(owner.getId());
                    kb.setKbSlug(slug);
                    kb.setTitle(req.title().trim());
                    kb.setDescription(req.description() == null ? "" : req.description());
                    kb.setVisibility(visibility);
                    kb.setSortOrder(max + 1);
                    kb.setCreatedAt(now);
                    kb.setUpdatedAt(now);
                    return kbRepo.save(kb);
                }))
                .doOnNext(k -> cacheService.invalidatePrefix("home:"));
    }

    public Mono<KnowledgeBase> update(Long id, KbRequest req) {
        return kbRepo.findById(id)
                .switchIfEmpty(Mono.error(ApiException.notFound("知识库不存在")))
                .flatMap(kb -> {
                    if (req.title() != null && !req.title().isBlank()) {
                        kb.setTitle(req.title().trim());
                    }
                    if (req.description() != null) {
                        kb.setDescription(req.description());
                    }
                    if (req.visibility() != null && !req.visibility().isBlank()) {
                        kb.setVisibility(req.visibility());
                    }
                    if (req.sortOrder() != null) {
                        kb.setSortOrder(req.sortOrder());
                    }
                    kb.setUpdatedAt(Instant.now());
                    return kbRepo.save(kb);
                })
                .doOnNext(k -> {
                    cacheService.invalidatePrefix("home:");
                    cacheService.invalidatePrefix("kb:");
                });
    }

    public Mono<Void> delete(Long id) {
        return docRepo.findByKbIdAndDeletedAtIsNullOrderBySortOrderAscUpdatedAtDesc(id)
                .count()
                .flatMap(count -> {
                    if (count > 0) {
                        return Mono.error(ApiException.badRequest("请先清空或删除知识库内文档"));
                    }
                    return kbRepo.deleteById(id);
                })
                .doOnSuccess(v -> {
                    cacheService.invalidatePrefix("home:");
                    cacheService.invalidatePrefix("kb:");
                });
    }

    public Mono<Map<String, Object>> publicKbPage(String kbSlug) {
        String cacheKey = "kb:" + kbSlug;
        Object cached = cacheService.getIfPresent(cacheKey);
        if (cached != null) {
            @SuppressWarnings("unchecked")
            Map<String, Object> map = (Map<String, Object>) cached;
            return Mono.just(map);
        }
        return kbRepo.findByKbSlug(kbSlug)
                .filter(kb -> "public".equals(kb.getVisibility()))
                .switchIfEmpty(Mono.error(ApiException.notFound("知识库不存在")))
                .flatMap(kb -> docRepo.findPublishedByKbId(kb.getId())
                                .map(d -> {
                                    Map<String, Object> m = new HashMap<>();
                                    m.put("id", d.getId());
                                    m.put("docSlug", d.getDocSlug());
                                    m.put("title", d.getTitle());
                                    m.put("parentId", d.getParentId());
                                    m.put("sortOrder", d.getSortOrder());
                                    m.put("kind", d.getKind() == null ? "doc" : d.getKind());
                                    m.put("updatedAt", d.getUpdatedAt());
                                    m.put("publishedAt", d.getPublishedAt());
                                    return m;
                                })
                                .collectList()
                                .map(docs -> {
                                    Map<String, Object> result = new HashMap<>();
                                    result.put("knowledgeBase", toKbMap(kb));
                                    result.put("documents", docs);
                                    result.put("tree", docs);
                                    cacheService.put(cacheKey, result);
                                    return result;
                                }));
    }

    private Mono<String> nextKbSlug() {
        return Mono.defer(() -> {
            String slug = SoftSlug.kb();
            return kbRepo.findByKbSlug(slug)
                    .flatMap(existing -> nextKbSlug())
                    .switchIfEmpty(Mono.just(slug));
        });
    }

    private static final class SoftSlug {
        static String kb() { return SlugUtil.kbSlug(); }
    }

    public Map<String, Object> toKbMap(KnowledgeBase kb) {
        Map<String, Object> m = new HashMap<>();
        m.put("id", kb.getId());
        m.put("kbSlug", kb.getKbSlug());
        m.put("title", kb.getTitle());
        m.put("description", kb.getDescription());
        m.put("visibility", kb.getVisibility());
        m.put("sortOrder", kb.getSortOrder());
        m.put("createdAt", kb.getCreatedAt());
        m.put("updatedAt", kb.getUpdatedAt());
        return m;
    }

    public Mono<List<Map<String, Object>>> adminListMaps() {
        return listAllAdmin().flatMap(kb -> docRepo
                .findRecentPublishedByKbId(kb.getId(), 3)
                .map(d -> {
                    Map<String, Object> row = new HashMap<>();
                    row.put("id", d.getId());
                    row.put("title", d.getTitle());
                    row.put("updatedAt", d.getUpdatedAt());
                    return row;
                })
                .collectList()
                .map(docs -> {
                    Map<String, Object> m = toKbMap(kb);
                    m.put("recentDocuments", docs);
                    return m;
                })).collectList();
    }

    /** Aggregate KB counts for the admin “我” page (docs + plain-text chars). */
    public Mono<Map<String, Object>> adminStats() {
        return listAllAdmin()
                .concatMap(kb -> Mono.zip(
                                docRepo.countActiveDocsByKb(kb.getId()).defaultIfEmpty(0L),
                                docRepo.sumActiveCharsByKb(kb.getId()).defaultIfEmpty(0L)
                        )
                        .map(tuple -> {
                            Map<String, Object> row = new HashMap<>();
                            row.put("id", kb.getId());
                            row.put("kbSlug", kb.getKbSlug());
                            row.put("title", kb.getTitle());
                            row.put("visibility", kb.getVisibility());
                            row.put("docCount", tuple.getT1().intValue());
                            row.put("charCount", tuple.getT2());
                            return row;
                        }))
                .collectList()
                .map(items -> {
                    int kbCount = items.size();
                    int docCount = items.stream().mapToInt(m -> ((Number) m.get("docCount")).intValue()).sum();
                    long charCount = items.stream().mapToLong(m -> ((Number) m.get("charCount")).longValue()).sum();
                    Map<String, Object> result = new HashMap<>();
                    result.put("knowledgeBaseCount", kbCount);
                    result.put("documentCount", docCount);
                    result.put("charCount", charCount);
                    result.put("items", items);
                    return result;
                });
    }
}
