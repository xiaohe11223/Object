package com.repair.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

//在登录时封装前端传来的用户名和密码
@Data
public class LoginRequest {
    @NotBlank(message = "用户名不能为空")
    private String username;

    @NotBlank(message = "密码不能为空")
    private String password;
}
