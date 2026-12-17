package com.golden.server.player.service;

import com.golden.server.player.entity.Player;
import com.golden.server.player.mapper.PlayerMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

// @Service 将业务类注册到Spring容器，供认证服务和Controller注入。
@Service
public class PlayerService {
    private final PlayerMapper playerMapper;

    public PlayerService(PlayerMapper playerMapper) {
        this.playerMapper = playerMapper;
    }

    // @Transactional 开启事务；被注册服务调用时默认加入外层事务，一起提交或回滚。
    @Transactional
    public Player createPlayer(String nickname) {
        String normalized = nickname == null ? "" : nickname.strip();
        if (normalized.isBlank() || normalized.length() > 32) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "昵称须为1至32个字符");
        }
        Player player = new Player();
        player.setNickname(normalized);
        playerMapper.insert(player);
        return findPlayer(player.getId());
    }

    public Player findPlayer(Long id) {
        if (id == null || id <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "玩家ID必须大于0");
        }
        Player player = playerMapper.findById(id);
        if (player == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "玩家不存在");
        }
        return player;
    }
}
