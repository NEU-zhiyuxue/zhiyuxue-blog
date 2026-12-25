package com.techblog.repo;

import com.techblog.domain.ScheduleItem;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface ScheduleItemRepository extends ReactiveCrudRepository<ScheduleItem, Long> {
    Flux<ScheduleItem> findByUserIdOrderByDueAtAscCreatedAtDesc(Long userId);

    Mono<ScheduleItem> findByIdAndUserId(Long id, Long userId);
}
