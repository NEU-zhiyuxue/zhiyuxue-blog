package com.techblog.web.dto;

public record MailAccountRequest(
        String user,
        String password
) {}
