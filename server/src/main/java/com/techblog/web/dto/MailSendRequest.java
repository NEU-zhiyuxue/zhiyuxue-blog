package com.techblog.web.dto;

import jakarta.validation.constraints.NotBlank;

public record MailSendRequest(
        @NotBlank String to,
        String cc,
        @NotBlank String subject,
        String body,
        String inReplyTo
) {}
