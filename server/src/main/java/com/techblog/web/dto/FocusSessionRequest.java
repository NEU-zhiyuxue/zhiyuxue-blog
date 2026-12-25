package com.techblog.web.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record FocusSessionRequest(
        @NotBlank String label,
        @NotNull @Min(1) Integer durationSec,
        String endedAt,
        String startedAt
) {}
