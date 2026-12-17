package com.golden.server.auth.dto;

/** 注册成功不返回账号实体，避免泄露密码哈希等内部字段。 */
public record RegisterResponse(Long playerId, String username) { }
