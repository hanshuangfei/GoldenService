package com.golden.server.auth.entity;

import java.time.LocalDateTime;

/** 会话查询结果；时间字段统一使用 UTC，避免服务器本地时区影响过期判断。 */
public record AuthSession(Long id, Long accountId, String tokenHash, LocalDateTime expiresAt) { }
