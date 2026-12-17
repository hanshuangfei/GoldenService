package com.golden.server.auth.service;

import com.golden.server.auth.dto.*;
import com.golden.server.auth.entity.Account;
import com.golden.server.auth.mapper.*;
import com.golden.server.auth.security.*;
import com.golden.server.player.entity.Player;
import com.golden.server.player.service.PlayerService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.Locale;

// @Service 注册业务对象。单个构造方法由 Spring 自动注入依赖，无须 @Autowired。
@Service
public class AuthService {
    private final AccountMapper accounts;
    private final AuthSessionMapper sessions;
    private final PlayerService players;
    private final PasswordEncoder passwords;
    private final TokenService tokens;
    private final Clock clock;
    private final long sessionSeconds;
    private final String dummyHash;

    public AuthService(AccountMapper accounts, AuthSessionMapper sessions, PlayerService players,
                       PasswordEncoder passwords, TokenService tokens, Clock clock,
                       // @Value 从配置文件读取有效秒数；未配置则使用86400秒。
                       @Value("${auth.session-seconds:86400}") long sessionSeconds) {
        if (sessionSeconds <= 0) throw new IllegalArgumentException("Session lifetime must be positive");
        this.accounts = accounts;
        this.sessions = sessions;
        this.players = players;
        this.passwords = passwords;
        this.tokens = tokens;
        this.clock = clock;
        this.sessionSeconds = sessionSeconds;
        // 未知用户名也执行 BCrypt，减少账号是否存在造成的明显时间差。
        this.dummyHash = passwords.encode(tokens.generate());
    }

    // @Transactional 把新玩家和新账号放在同一事务；重复账号等异常导致整体回滚。
    @Transactional
    public RegisterResponse register(RegisterRequest request) {
        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "密码UTF-8编码不能超过72字节");
        }
        String username = request.username().toLowerCase(Locale.ROOT);
        if (accounts.findByUsername(username) != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "用户名已被使用");
        }
        String hash = passwords.encode(request.password());
        Player player = players.createPlayer(request.nickname());
        try {
            // 唯一索引处理并发注册；不能只依赖上面的提前查询。
            accounts.insert(username, hash, player.getId());
        } catch (DuplicateKeyException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "用户名已被使用");
        }
        return new RegisterResponse(player.getId(), username);
    }

    @Transactional
    public LoginResponse login(LoginRequest request) {
        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw invalidCredentials();
        }
        Account account = accounts.findByUsername(request.username().toLowerCase(Locale.ROOT));
        boolean matches = passwords.matches(request.password(), account == null ? dummyHash : account.passwordHash());
        if (account == null || !matches || account.status() != 1) throw invalidCredentials();
        String token = tokens.generate();
        LocalDateTime now = LocalDateTime.ofInstant(clock.instant(), ZoneOffset.UTC);
        sessions.insert(account.id(), tokens.hash(token), now, now.plusSeconds(sessionSeconds));
        return new LoginResponse(token, "Bearer", sessionSeconds, account.playerId());
    }

    @Transactional
    public void logout(LoginPrincipal principal) {
        sessions.delete(principal.sessionId(), principal.accountId());
    }

    private ResponseStatusException invalidCredentials() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "账号或密码错误，或账号不可用");
    }
}
