package com.golden.server.auth.security;

import com.golden.server.auth.entity.Account;
import com.golden.server.auth.entity.AuthSession;
import com.golden.server.auth.mapper.*;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.*;
import org.springframework.dao.DataAccessException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
import java.time.*;
import java.util.List;

/** 每次请求验证Bearer Token。
 * 不使用@Component，只加入Security过滤器链，防止容器额外注册一次。
 */
public class TokenAuthenticationFilter extends OncePerRequestFilter {
    private final AuthSessionMapper sessions;
    private final AccountMapper accounts;
    private final TokenService tokens;
    private final Clock clock;
    public TokenAuthenticationFilter(AuthSessionMapper sessions, AccountMapper accounts,
                                     TokenService tokens, Clock clock) {
        this.sessions = sessions;
        this.accounts = accounts;
        this.tokens = tokens;
        this.clock = clock;
    }

    // @Override 重写父类方法；公开入口允许不带令牌，也允许过期后重新登录。
    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getServletPath();
        return ("POST".equals(request.getMethod()) &&
                (path.equals("/api/auth/login") || path.equals("/api/auth/register"))) ||
                ("GET".equals(request.getMethod()) && path.equals("/api/players/ping"));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header == null) {
            // 授权过滤器会对受保护接口的匿名请求返回401。
            chain.doFilter(request, response);
            return;
        }
        if (!header.regionMatches(true, 0, "Bearer ", 0, 7)) {
            SecurityErrorWriter.write(response, 401);
            return;
        }
        String token = header.substring(7);
        if (!token.matches("[A-Za-z0-9_-]{43}")) {
            SecurityErrorWriter.write(response, 401);
            return;
        }
        LoginPrincipal principal;
        try {
            AuthSession session = sessions.findByTokenHash(tokens.hash(token));
            LocalDateTime now = LocalDateTime.ofInstant(clock.instant(), ZoneOffset.UTC);
            if (session == null || !session.expiresAt().isAfter(now)) {
                SecurityErrorWriter.write(response, 401);
                return;
            }
            Account account = accounts.findById(session.accountId());
            // 每次检查状态；禁用账号后，已有令牌也不能继续使用。
            if (account == null || account.status() != 1) {
                SecurityErrorWriter.write(response, 401);
                return;
            }
            principal = new LoginPrincipal(account.id(), account.playerId(), session.id());
        } catch (DataAccessException ex) {
            SecurityErrorWriter.write(response, 503);
            return;
        }
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(new UsernamePasswordAuthenticationToken(principal, null, List.of()));
        SecurityContextHolder.setContext(context);
        try {
            chain.doFilter(request, response);
        } finally {
            // 线程可能处理其他玩家请求，不能留下本次身份。
            SecurityContextHolder.clearContext();
        }
    }
}
