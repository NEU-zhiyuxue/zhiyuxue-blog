package com.techblog.service;

import com.techblog.domain.ScheduleItem;
import com.techblog.domain.SiteUser;
import com.techblog.repo.ScheduleItemRepository;
import com.techblog.web.ApiException;
import com.techblog.web.dto.ScheduleItemRequest;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.HashMap;
import java.util.Map;

@Service
public class ScheduleItemService {
    private final ScheduleItemRepository repo;

    public ScheduleItemService(ScheduleItemRepository repo) {
        this.repo = repo;
    }

    public Mono<Map<String, Object>> listForUser(Long userId) {
        return repo.findByUserIdOrderByDueAtAscCreatedAtDesc(userId)
                .map(this::toMap)
                .collectList()
                .map(items -> Map.of("items", items));
    }

    public Mono<ScheduleItem> create(SiteUser user, ScheduleItemRequest req) {
        long now = System.currentTimeMillis();
        ScheduleItem item = new ScheduleItem();
        item.setUserId(user.getId());
        apply(item, req, now, true);
        return repo.save(item);
    }

    public Mono<ScheduleItem> update(SiteUser user, Long id, ScheduleItemRequest req) {
        return repo.findByIdAndUserId(id, user.getId())
                .switchIfEmpty(Mono.error(ApiException.notFound("待办不存在")))
                .flatMap(item -> {
                    apply(item, req, System.currentTimeMillis(), false);
                    return repo.save(item);
                });
    }

    public Mono<Void> delete(SiteUser user, Long id) {
        return repo.findByIdAndUserId(id, user.getId())
                .switchIfEmpty(Mono.error(ApiException.notFound("待办不存在")))
                .flatMap(repo::delete);
    }

    public Map<String, Object> toMap(ScheduleItem s) {
        Map<String, Object> m = new HashMap<>();
        m.put("id", s.getId());
        m.put("title", s.getTitle());
        m.put("note", s.getNote());
        m.put("dueAt", s.getDueAt());
        m.put("done", Boolean.TRUE.equals(s.getDone()));
        m.put("archived", Boolean.TRUE.equals(s.getArchived()));
        m.put("createdAt", s.getCreatedAt());
        m.put("updatedAt", s.getUpdatedAt());
        return m;
    }

    private void apply(ScheduleItem item, ScheduleItemRequest req, long now, boolean creating) {
        item.setTitle(req.title().trim());
        item.setNote(req.note() == null ? "" : req.note().trim());
        item.setDueAt(req.dueAt());
        item.setDone(Boolean.TRUE.equals(req.done()));
        item.setArchived(Boolean.TRUE.equals(req.archived()));
        if (creating) {
            item.setCreatedAt(req.createdAt() != null ? req.createdAt() : now);
        }
        item.setUpdatedAt(now);
    }
}
