package com.techblog.service;

import com.techblog.domain.FocusSession;
import com.techblog.domain.SiteUser;
import com.techblog.repo.FocusSessionRepository;
import com.techblog.web.ApiException;
import com.techblog.web.dto.FocusSessionRequest;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class FocusSessionService {
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private final FocusSessionRepository repo;

    public FocusSessionService(FocusSessionRepository repo) {
        this.repo = repo;
    }

    public Mono<FocusSession> create(SiteUser user, FocusSessionRequest req) {
        if (req.label() == null || req.label().isBlank()) {
            return Mono.error(ApiException.badRequest("标签不能为空"));
        }
        if (req.durationSec() == null || req.durationSec() <= 0) {
            return Mono.error(ApiException.badRequest("时长无效"));
        }
        Instant ended = parseInstant(req.endedAt());
        Instant started = parseOptionalInstant(req.startedAt());
        String label = req.label().trim();
        return repo.findByUserIdOrderByEndedAtDesc(user.getId())
                .filter(existing -> sameSession(existing, label, req.durationSec(), started, ended))
                .next()
                .switchIfEmpty(Mono.defer(() -> {
                    FocusSession s = new FocusSession();
                    s.setUserId(user.getId());
                    s.setLabel(label);
                    s.setDurationSec(req.durationSec());
                    s.setEndedAt(ended);
                    s.setStartedAt(started);
                    s.setCreatedAt(Instant.now());
                    return repo.save(s);
                }));
    }

    public Mono<Map<String, Object>> listForUser(Long userId) {
        return repo.findByUserIdOrderByEndedAtDesc(userId)
                .collectList()
                .map(list -> {
                    LocalDate today = LocalDate.now(ZONE);
                    int todayCount = 0;
                    long todaySec = 0;
                    long totalSec = 0;
                    List<Map<String, Object>> items = new ArrayList<>();
                    List<FocusSession> unique = new ArrayList<>();
                    for (FocusSession s : list) {
                        boolean dup = false;
                        for (FocusSession seen : unique) {
                            if (sameSession(
                                    seen,
                                    s.getLabel(),
                                    s.getDurationSec(),
                                    s.getStartedAt(),
                                    s.getEndedAt()
                            )) {
                                dup = true;
                                break;
                            }
                        }
                        if (dup) continue;
                        unique.add(s);
                        totalSec += s.getDurationSec() == null ? 0 : s.getDurationSec();
                        LocalDate d = s.getEndedAt() == null ? null : s.getEndedAt().atZone(ZONE).toLocalDate();
                        if (today.equals(d)) {
                            todayCount++;
                            todaySec += s.getDurationSec() == null ? 0 : s.getDurationSec();
                        }
                        items.add(toMap(s));
                    }
                    Map<String, Object> out = new HashMap<>();
                    out.put("items", items);
                    out.put("totalCount", unique.size());
                    out.put("totalSec", totalSec);
                    out.put("todayCount", todayCount);
                    out.put("todaySec", todaySec);
                    return out;
                });
    }

    public Map<String, Object> toMap(FocusSession s) {
        Map<String, Object> m = new HashMap<>();
        m.put("id", s.getId());
        m.put("label", s.getLabel());
        m.put("durationSec", s.getDurationSec());
        m.put("endedAt", s.getEndedAt());
        m.put("startedAt", s.getStartedAt());
        m.put("uploadedAt", s.getCreatedAt());
        return m;
    }

    private static boolean sameSession(
            FocusSession existing,
            String label,
            Integer durationSec,
            Instant startedAt,
            Instant endedAt
    ) {
        if (existing == null || label == null || durationSec == null || endedAt == null) return false;
        if (existing.getLabel() == null || !label.trim().equals(existing.getLabel().trim())) return false;
        if (!durationSec.equals(existing.getDurationSec())) return false;
        if (existing.getEndedAt() == null || existing.getEndedAt().toEpochMilli() != endedAt.toEpochMilli()) return false;
        Instant existingStarted = existing.getStartedAt();
        if (startedAt == null && existingStarted == null) return true;
        if (startedAt == null || existingStarted == null) return false;
        return existingStarted.toEpochMilli() == startedAt.toEpochMilli();
    }

    private static Instant parseInstant(String raw) {
        if (raw == null || raw.isBlank()) return Instant.now();
        try {
            return Instant.parse(raw);
        } catch (Exception e) {
            return Instant.now();
        }
    }

    private static Instant parseOptionalInstant(String raw) {
        if (raw == null || raw.isBlank()) return null;
        try {
            return Instant.parse(raw);
        } catch (Exception e) {
            return null;
        }
    }
}
