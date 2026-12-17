package com.golden.server.auth.entity;

/** MyBatis 查询结果。status=1 表示可用，0 表示禁用；不直接返回客户端。 */
public record Account(Long id, String username, String passwordHash, Long playerId, int status) {
    // @Override 防止数据库实体的日志输出包含密码哈希。
    @Override
    public String toString() { return "Account[id=" + id + ", credentials redacted]"; }
}
