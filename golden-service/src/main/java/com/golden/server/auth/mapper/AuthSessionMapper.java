package com.golden.server.auth.mapper;

import com.golden.server.auth.entity.AuthSession;
import org.apache.ibatis.annotations.*;
import java.time.LocalDateTime;

// @Mapper 注册 MyBatis 数据库访问代理。
@Mapper
public interface AuthSessionMapper {
    // @Insert / @Select / @Delete 分别指定写入、查询、删除 SQL。
    // 所有 @Param 指定 SQL 中 #{...} 引用的参数名称。
    @Insert("INSERT INTO auth_session(account_id, token_hash, created_at, expires_at) VALUES(#{accountId}, #{tokenHash}, #{now}, #{expiresAt})")
    int insert(@Param("accountId") Long accountId, @Param("tokenHash") String tokenHash,
               @Param("now") LocalDateTime now, @Param("expiresAt") LocalDateTime expiresAt);

    @Select("SELECT id, account_id AS accountId, token_hash AS tokenHash, expires_at AS expiresAt FROM auth_session WHERE token_hash=#{tokenHash}")
    AuthSession findByTokenHash(@Param("tokenHash") String tokenHash);

    @Delete("DELETE FROM auth_session WHERE id=#{id} AND account_id=#{accountId}")
    int delete(@Param("id") Long id, @Param("accountId") Long accountId);

    // 供后续运维清理任务调用；过期检查不依赖清理是否执行。
    @Delete("DELETE FROM auth_session WHERE expires_at <= #{now}")
    int deleteExpired(@Param("now") LocalDateTime now);
}
