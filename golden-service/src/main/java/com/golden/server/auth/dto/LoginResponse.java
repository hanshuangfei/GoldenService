package com.golden.server.auth.dto;

/** 仅登录成功返回原始令牌；数据库、日志均不保存它。 */
public record LoginResponse(String accessToken, String tokenType, long expiresIn, Long playerId) {
    // @Override 隐藏默认的 record 输出中的令牌。
    @Override
    public String toString() { return "LoginResponse[token redacted]"; }
}
