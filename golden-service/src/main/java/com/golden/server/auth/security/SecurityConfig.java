package com.golden.server.auth.security;

import com.golden.server.auth.mapper.*;
import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import java.time.Clock;

// @Configuration 告诉Spring这是配置类，提供Bean定义。
@Configuration
public class SecurityConfig {
    // @Bean 将方法返回对象注册给容器，供构造方法注入。
    @Bean
    public PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }
    @Bean
    public Clock clock() { return Clock.systemUTC(); }
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, AuthSessionMapper sessions,
            AccountMapper accounts, TokenService tokens, Clock clock) throws Exception {
        return http
                // 仅显式Authorization头认证，不使用Cookie；改Cookie时须重新配置CSRF。
                .csrf(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .requestCache(AbstractHttpConfigurer::disable)
                // 不创建HTTP Session；业务登录会话仍保存在MySQL。
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/register", "/api/auth/login").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/players/ping").permitAll()
                        .anyRequest().authenticated())
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint((req, res, ex) -> SecurityErrorWriter.write(res, 401))
                        .accessDeniedHandler((req, res, ex) -> SecurityErrorWriter.write(res, 403)))
                .addFilterBefore(new TokenAuthenticationFilter(sessions, accounts, tokens, clock),
                        UsernamePasswordAuthenticationFilter.class)
                .build();
    }
}
