package com.golden.server.auth.controller;

import com.golden.server.auth.dto.*;
import com.golden.server.auth.security.LoginPrincipal;
import com.golden.server.auth.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

// @RestController 注册HTTP组件，返回对象由Spring转成JSON。
@RestController
// @RequestMapping 设置本类接口公共路径。
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService auth;
    // Spring调用此构造方法注入业务对象，构造时不执行登录。
    public AuthController(AuthService auth) { this.auth = auth; }

    // @PostMapping 登记POST路径；@RequestBody 转换JSON；@Valid 触发DTO校验。
    @PostMapping("/register")
    public ResponseEntity<RegisterResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).cacheControl(CacheControl.noStore())
                .body(auth.register(request));
    }
    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(auth.login(request));
    }
    @PostMapping("/logout")
    // @AuthenticationPrincipal 读取已认证身份，不使用客户端自行提交的玩家ID。
    public ResponseEntity<Void> logout(@AuthenticationPrincipal LoginPrincipal principal) {
        auth.logout(principal);
        return ResponseEntity.noContent().build();
    }
}
