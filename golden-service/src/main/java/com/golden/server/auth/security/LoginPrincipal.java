package com.golden.server.auth.security;

/** 当前请求已认证的身份；来自服务端会话，不能由客户端自行填写。 */
public record LoginPrincipal(Long accountId, Long playerId, Long sessionId) { }
