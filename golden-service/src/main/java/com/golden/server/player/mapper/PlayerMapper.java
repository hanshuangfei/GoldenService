package com.golden.server.player.mapper;

import com.golden.server.player.entity.Player;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

// @Mapper 让MyBatis创建执行SQL的代理对象，不需要手写接口实现。
@Mapper
public interface PlayerMapper {
    // @Insert 声明插入SQL，#{nickname} 使用绑定参数。
    @Insert("INSERT INTO player (nickname) VALUES (#{nickname})")
    // @Options 将数据库自增ID写回player.id。
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Player player);

    // @Select 声明查询SQL；@Param 给方法参数指定SQL绑定名称。
    @Select("SELECT id, nickname, created_at AS createdAt FROM player WHERE id = #{id}")
    Player findById(@Param("id") Long id);
}
