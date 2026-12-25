package com.techblog.service;

import com.techblog.domain.CourseSchedule;
import com.techblog.domain.SiteUser;
import com.techblog.repo.CourseScheduleRepository;
import com.techblog.web.ApiException;
import com.techblog.web.dto.CourseScheduleRequest;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@Service
public class CourseScheduleService {
    private final CourseScheduleRepository repo;

    public CourseScheduleService(CourseScheduleRepository repo) {
        this.repo = repo;
    }

    public Mono<Map<String, Object>> getForUser(Long userId) {
        return repo.findById(userId)
                .map(this::toMap)
                .defaultIfEmpty(emptyMap());
    }

    private static Map<String, Object> emptyMap() {
        Map<String, Object> m = new HashMap<>();
        m.put("payloadJson", "");
        m.put("updatedAt", null);
        return m;
    }

    public Mono<CourseSchedule> upsert(SiteUser user, CourseScheduleRequest req) {
        if (req.payloadJson() == null || req.payloadJson().isBlank()) {
            return Mono.error(ApiException.badRequest("课表内容不能为空"));
        }
        CourseSchedule row = new CourseSchedule();
        row.setUserId(user.getId());
        row.setPayloadJson(req.payloadJson());
        row.setUpdatedAt(Instant.now());
        row.markNew(true);
        // user_id is PK; replace existing row if any
        return repo.deleteById(user.getId()).then(repo.save(row));
    }

    public Map<String, Object> toMap(CourseSchedule c) {
        Map<String, Object> m = new HashMap<>();
        m.put("payloadJson", c.getPayloadJson());
        m.put("updatedAt", c.getUpdatedAt());
        return m;
    }
}
