package com.golden.server.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** 注册输入；record 自动提供构造方法和读取方法，不手工拼接 JSON。 */
public record RegisterRequest(
        // @NotBlank 拒绝 null、空串和纯空白。
        @NotBlank(message = "用户名不能为空")
        // @Pattern 要求用户名为4至32位英文字母、数字或下划线。
        @Pattern(regexp = "[A-Za-z0-9_]{4,32}", message = "用户名须为4至32位字母、数字或下划线")
        String username,
        @NotBlank(message = "密码不能为空")
        // @Size 校验字符数；BCrypt 的 UTF-8 字节上限由业务层再检查。
        @Size(min = 8, max = 72, message = "密码须为8至72个字符，且UTF-8编码不超过72字节")
        String password,
        @NotBlank(message = "昵称不能为空")
        @Size(max = 32, message = "昵称不能超过32个字符")
        String nickname
) {
    // @Override 表示重写生成的 toString，避免调试输出意外包含密码。
    @Override
    public String toString() { return "RegisterRequest[credentials redacted]"; }
}
