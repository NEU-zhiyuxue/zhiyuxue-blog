package com.techblog.repo;

import com.techblog.domain.FocusSession;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;

public interface FocusSessionRepository extends ReactiveCrudRepository<FocusSession, Long> {
    Flux<FocusSession> findByUserIdOrderByEndedAtDesc(Long userId);
}
