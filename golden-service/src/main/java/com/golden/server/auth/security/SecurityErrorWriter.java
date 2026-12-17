package com.golden.server.auth.security;

import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/** 过滤器先于Controller执行，认证错误不能只依赖ControllerAdvice。 */
public final class SecurityErrorWriter {
    private SecurityErrorWriter() { }
    public static void write(HttpServletResponse response, int status) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Cache-Control", "no-store");
        if (status == 401) response.setHeader("WWW-Authenticate", "Bearer");
        // 固定文本，不拼接请求参数或令牌。
        String message = switch (status) {
            case 401 -> "请先登录，或登录凭证已失效";
            case 403 -> "没有访问权限";
            default -> "认证服务暂时不可用";
        };
        response.getWriter().write("{\"status\":" + status + ",\"message\":\"" + message + "\"}");
    }
}
