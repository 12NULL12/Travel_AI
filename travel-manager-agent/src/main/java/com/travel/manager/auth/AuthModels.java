package com.travel.manager.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class AuthModels {
    private AuthModels() {
    }

    public record RegisterRequest(
            @NotBlank(message = "请输入用户名")
            @Pattern(regexp = "^[A-Za-z0-9_]{3,32}$", message = "用户名须为3到32位字母、数字或下划线") String username,
            @NotBlank(message = "请输入密码")
            @Size(min = 8, max = 72, message = "密码须为8到72个字符") String password,
            @Size(max = 50, message = "显示名称不能超过50个字符") String displayName) {
    }

    public record LoginRequest(
            @NotBlank(message = "请输入用户名") String username,
            @NotBlank(message = "请输入密码") String password) {
    }

    public record UserResponse(Long id, String username, String displayName) {
    }
}
