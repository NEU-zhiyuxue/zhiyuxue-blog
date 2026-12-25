package com.techblog.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record ScheduleItemRequest(
        @NotBlank String title,
        String note,
        @NotNull Long dueAt,
        Boolean done,
        Boolean archived,
        Long createdAt
) {}
