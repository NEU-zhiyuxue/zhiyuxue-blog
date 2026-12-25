package com.techblog.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "blog")
public record BlogProperties(
        String jwtSecret,
        long jwtTtlHours,
        String adminUsername,
        String adminPassword,
        String uploadDir,
        String corsOrigins,
        String mailUser,
        String mailPassword,
        String mailImapHost,
        int mailImapPort,
        String mailSmtpHost,
        int mailSmtpPort,
        String logApiKey,
        String logDir
) {}
