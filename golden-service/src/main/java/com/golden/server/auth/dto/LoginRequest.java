package com.golden.server.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** 登录输入；密码保持原样，不去除首尾空格。 */
public record LoginRequest(
        // @NotBlank 拒绝空白输入，@Size 限制请求字段长度。
        @NotBlank(message = "用户名不能为空") @Size(max = 32, message = "用户名过长") String username,
        @NotBlank(message = "密码不能为空") @Size(max = 72, message = "密码过长") String password
) {
    // @Override 重写默认输出，防止打印凭据。
    @Override
    public String toString() { return "LoginRequest[credentials redacted]"; }
}
