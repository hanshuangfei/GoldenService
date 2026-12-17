package com.golden.server.auth.mapper;

import com.golden.server.auth.entity.Account;
import org.apache.ibatis.annotations.*;

// @Mapper 让 MyBatis 为接口创建执行 SQL 的代理，并注册给 Spring 注入。
@Mapper
public interface AccountMapper {
    // @Select 指定查询 SQL；列顺序与 Account record 构造参数一致。
    @Select("SELECT id, username, password_hash AS passwordHash, player_id AS playerId, status FROM account WHERE username=#{username}")
    Account findByUsername(@Param("username") String username);

    @Select("SELECT id, username, password_hash AS passwordHash, player_id AS playerId, status FROM account WHERE id=#{id}")
    Account findById(@Param("id") Long id);

    // @Insert 指定插入 SQL；@Param 给参数命名，#{...} 使用参数绑定，避免拼接 SQL。
    @Insert("INSERT INTO account(username, password_hash, player_id, status) VALUES(#{username}, #{passwordHash}, #{playerId}, 1)")
    int insert(@Param("username") String username, @Param("passwordHash") String passwordHash,
               @Param("playerId") Long playerId);
}
