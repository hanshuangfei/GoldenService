package com.golden.server.player.controller;

import com.golden.server.auth.security.LoginPrincipal;
import com.golden.server.player.entity.Player;
import com.golden.server.player.service.PlayerService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

// @RestController 注册接口对象，返回值直接作为HTTP响应正文。
@RestController
// @RequestMapping 设置公共URL前缀。
@RequestMapping("/api/players")
public class PlayerController {
    private final PlayerService playerService;

    public PlayerController(PlayerService playerService) { this.playerService = playerService; }

    // @GetMapping 登记GET接口；produces 指定中文响应的编码。
    @GetMapping(value = "/ping", produces = "text/plain;charset=UTF-8")
    public String ping() { return "服务端已启动"; }

    @GetMapping("/me")
    // @AuthenticationPrincipal 读取过滤器建立的身份，不相信客户端自报的playerId。
    public Player me(@AuthenticationPrincipal LoginPrincipal principal) {
        return playerService.findPlayer(principal.playerId());
    }
    // 原公开创建与按ID查询入口已移除，创建玩家改由注册事务内部调用。
}
