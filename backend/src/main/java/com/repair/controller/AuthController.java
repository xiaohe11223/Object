package com.repair.controller;

import com.repair.common.Result;
import com.repair.dto.LoginRequest;
import com.repair.service.AuthService;
import com.repair.vo.LoginResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

//登录和用户信息接口
//登录认证模块，直接返回 JSON 数据，不跳转页面
@RestController
public class AuthController {

    @Autowired
    private AuthService authService;

    //用户登录接口，验证用户名密码，返回 Token 和用户信息
    @PostMapping("/login")
    public Result<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        LoginResponse response = authService.login(request);
        return Result.success("登录成功", response);
    }

    //用户登出接口，将token加入黑名单
    @PostMapping("/logout")
    public Result<Void> logout(@RequestHeader(value = "Authorization", required = false) String token) {
        authService.logout(token);
        return Result.success("登出成功", null);
    }

    //不需要传参，从请求属性里获取当前登录用户的信息（用于前端展示用户名等）
    @GetMapping("/user/info")
    public Result<LoginResponse> getUserInfo(
            @RequestAttribute Integer userId,
            @RequestAttribute String username,
            @RequestAttribute String name,
            @RequestAttribute String role,
            @RequestAttribute(required = false) Integer storeId
    ) {
        LoginResponse response = new LoginResponse(null, userId, username, name, role, storeId, null);
        return Result.success(response);
    }
}
