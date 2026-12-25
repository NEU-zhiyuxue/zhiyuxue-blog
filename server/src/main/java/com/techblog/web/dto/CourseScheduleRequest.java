package com.techblog.web.dto;

import jakarta.validation.constraints.NotBlank;

public record CourseScheduleRequest(
        @NotBlank String payloadJson
) {}
