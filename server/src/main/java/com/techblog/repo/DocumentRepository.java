package com.techblog.repo;

import com.techblog.domain.Document;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface DocumentRepository extends ReactiveCrudRepository<Document, Long> {
    Mono<Document> findByDocSlug(String docSlug);

    Flux<Document> findByKbIdAndDeletedAtIsNullOrderBySortOrderAscUpdatedAtDesc(Long kbId);

    @Query("SELECT * FROM document WHERE kb_id = :kbId AND deleted_at IS NULL AND status = 'published' ORDER BY sort_order ASC, updated_at DESC")
    Flux<Document> findPublishedByKbId(Long kbId);

    @Query("SELECT * FROM document WHERE kb_id = :kbId AND deleted_at IS NULL AND status = 'published' AND kind <> 'group' ORDER BY updated_at DESC LIMIT :limit")
    Flux<Document> findRecentPublishedByKbId(Long kbId, int limit);

    @Query("SELECT * FROM document WHERE deleted_at IS NULL AND status = 'published' AND kind <> 'group' ORDER BY updated_at DESC LIMIT :limit")
    Flux<Document> findRecentPublished(int limit);

    @Query("SELECT * FROM document WHERE deleted_at IS NOT NULL ORDER BY deleted_at DESC")
    Flux<Document> findRecycled();

    /** Guest / public search: only documents in public knowledge bases. */
    @Query("""
            SELECT d.* FROM document d
            INNER JOIN knowledge_base kb ON kb.id = d.kb_id
            WHERE d.deleted_at IS NULL AND d.status = 'published' AND d.kind <> 'group'
              AND LOWER(COALESCE(kb.visibility, 'private')) = 'public'
              AND (LOWER(d.title) LIKE LOWER(CONCAT('%', :q, '%'))
                OR LOWER(d.content_text) LIKE LOWER(CONCAT('%', :q, '%')))
            ORDER BY d.updated_at DESC
            LIMIT :limit OFFSET :offset
            """)
    Flux<Document> searchPublishedPublic(String q, int limit, int offset);

    @Query("""
            SELECT COUNT(*) FROM document d
            INNER JOIN knowledge_base kb ON kb.id = d.kb_id
            WHERE d.deleted_at IS NULL AND d.status = 'published' AND d.kind <> 'group'
              AND LOWER(COALESCE(kb.visibility, 'private')) = 'public'
              AND (LOWER(d.title) LIKE LOWER(CONCAT('%', :q, '%'))
                OR LOWER(d.content_text) LIKE LOWER(CONCAT('%', :q, '%')))
            """)
    Mono<Long> countSearchPublishedPublic(String q);

    /** Logged-in search: all published documents (public + private KBs). */
    @Query("""
            SELECT * FROM document
            WHERE deleted_at IS NULL AND status = 'published' AND kind <> 'group'
              AND (LOWER(title) LIKE LOWER(CONCAT('%', :q, '%'))
                OR LOWER(content_text) LIKE LOWER(CONCAT('%', :q, '%')))
            ORDER BY updated_at DESC
            LIMIT :limit OFFSET :offset
            """)
    Flux<Document> searchPublishedAll(String q, int limit, int offset);

    @Query("""
            SELECT COUNT(*) FROM document
            WHERE deleted_at IS NULL AND status = 'published' AND kind <> 'group'
              AND (LOWER(title) LIKE LOWER(CONCAT('%', :q, '%'))
                OR LOWER(content_text) LIKE LOWER(CONCAT('%', :q, '%')))
            """)
    Mono<Long> countSearchPublishedAll(String q);

    @Query("""
            SELECT COUNT(*) FROM document
            WHERE deleted_at IS NULL AND (kind IS NULL OR kind <> 'group')
            """)
    Mono<Long> countActiveDocs();

    @Query("""
            SELECT COALESCE(SUM(LENGTH(COALESCE(content_text, ''))), 0) FROM document
            WHERE deleted_at IS NULL AND (kind IS NULL OR kind <> 'group')
            """)
    Mono<Long> sumActiveChars();

    @Query("""
            SELECT COUNT(*) FROM document
            WHERE kb_id = :kbId AND deleted_at IS NULL AND (kind IS NULL OR kind <> 'group')
            """)
    Mono<Long> countActiveDocsByKb(Long kbId);

    @Query("""
            SELECT COALESCE(SUM(LENGTH(COALESCE(content_text, ''))), 0) FROM document
            WHERE kb_id = :kbId AND deleted_at IS NULL AND (kind IS NULL OR kind <> 'group')
            """)
    Mono<Long> sumActiveCharsByKb(Long kbId);
}
