package com.techblog;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

@SpringBootApplication
public class TechBlogApplication {
    public static void main(String[] args) {
        loadDotEnv(Path.of(".env"));
        SpringApplication.run(TechBlogApplication.class, args);
    }

    static void loadDotEnv(Path file) {
        if (!Files.isRegularFile(file)) {
            return;
        }
        try {
            for (String raw : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                String line = raw.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                int eq = line.indexOf('=');
                if (eq <= 0) {
                    continue;
                }
                String key = line.substring(0, eq).trim();
                String value = line.substring(eq + 1).trim();
                if (value.length() >= 2 && ((value.startsWith("\"") && value.endsWith("\"")) || (value.startsWith("'") && value.endsWith("'")))) {
                    value = value.substring(1, value.length() - 1);
                }
                String springKey = switch (key) {
                    case "SERVER_PORT" -> "server.port";
                    case "SERVER_ADDRESS" -> "server.address";
                    case "SPRING_PROFILES_ACTIVE" -> "spring.profiles.active";
                    case "BLOG_ADMIN_USER" -> "blog.admin-username";
                    case "BLOG_ADMIN_PASSWORD" -> "blog.admin-password";
                    case "BLOG_JWT_SECRET" -> "blog.jwt-secret";
                    case "BLOG_JWT_TTL_HOURS" -> "blog.jwt-ttl-hours";
                    case "BLOG_UPLOAD_DIR" -> "blog.upload-dir";
                    case "BLOG_CORS_ORIGINS" -> "blog.cors-origins";
                    case "BLOG_R2DBC_URL" -> "spring.r2dbc.url";
                    case "BLOG_JDBC_URL" -> "spring.datasource.url";
                    case "BLOG_DB_USER" -> "spring.r2dbc.username";
                    case "BLOG_DB_PASSWORD" -> "spring.r2dbc.password";
                    case "BLOG_MAIL_USER" -> "blog.mail-user";
                    case "BLOG_MAIL_PASSWORD" -> "blog.mail-password";
                    case "BLOG_MAIL_IMAP_HOST" -> "blog.mail-imap-host";
                    case "BLOG_MAIL_IMAP_PORT" -> "blog.mail-imap-port";
                    case "BLOG_MAIL_SMTP_HOST" -> "blog.mail-smtp-host";
                    case "BLOG_MAIL_SMTP_PORT" -> "blog.mail-smtp-port";
                    case "BLOG_LOG_KEY" -> "blog.log-api-key";
                    case "BLOG_LOG_DIR" -> "blog.log-dir";
                    default -> null;
                };
                if (springKey != null) {
                    System.setProperty(springKey, value);
                }
                if ("BLOG_LOG_DIR".equals(key) && !value.isBlank()) {
                    String dir = value.endsWith("/") || value.endsWith("\\") ? value.substring(0, value.length() - 1) : value;
                    System.setProperty("logging.file.name", dir + "/app.log");
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("无法读取 .env", e);
        }
    }
}
