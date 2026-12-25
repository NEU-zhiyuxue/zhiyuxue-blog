package com.techblog.repo;

import com.techblog.domain.CourseSchedule;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;

public interface CourseScheduleRepository extends ReactiveCrudRepository<CourseSchedule, Long> {
}
