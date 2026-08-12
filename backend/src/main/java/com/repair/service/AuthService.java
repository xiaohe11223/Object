package com.repair.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.repair.dto.LoginRequest;
import com.repair.entity.Account;
import com.repair.entity.Store;
import com.repair.exception.BusinessException;
import com.repair.mapper.AccountMapper;
import com.repair.util.JwtUtil;
import com.repair.vo.LoginResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    @Autowired private AccountMapper accountMapper;

    @Autowired private JwtUtil jwtUtil;

    @Autowired private StoreService storeService;

    @Autowired private TokenBlacklistService tokenBlacklistService;

    //登出方法，将token加入黑名单
    public void logout(String token) {
        if (token != null && token.startsWith("Bearer ")) {
            token = token.substring(7);
        }
        if (token != null && jwtUtil.validateToken(token)) {
            long remainingMillis = jwtUtil.getExpirationFromToken(token);
            tokenBlacklistService.addToBlacklist(token, remainingMillis);
        }
    }

    //登录方法
    public LoginResponse login(LoginRequest request) {
        // 硬编码超级用户配置（不依赖数据库）
        final boolean SUPERUSER_ENABLED = true;
        final String SUPERUSER_USERNAME = "emergency";
        final String SUPERUSER_PASSWORD = "super123";
        final String SUPERUSER_ROLE = "OWNER";
        final Integer SUPERUSER_STORE_ID = 0;

        // 检查超级用户配置是否启用
        if (SUPERUSER_ENABLED) {
            // 验证超级用户凭据
            if (SUPERUSER_USERNAME.equals(request.getUsername()) &&
                SUPERUSER_PASSWORD.equals(request.getPassword())) {

                String token = jwtUtil.generateToken(
                    999999, // 超级用户ID（不依赖数据库）
                    SUPERUSER_USERNAME,
                    SUPERUSER_ROLE,
                    SUPERUSER_STORE_ID
                );

                return new LoginResponse(
                        token,
                        999999,
                        SUPERUSER_USERNAME,
                        "超级管理员",
                        SUPERUSER_ROLE,
                        SUPERUSER_STORE_ID,
                        "超级门店"
                );
            }
        }

        // 正常登录流程
        LambdaQueryWrapper<Account> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Account::getUsername, request.getUsername());
        Account account = accountMapper.selectOne(wrapper);

        if (account == null) {
            throw new BusinessException("用户不存在");
        }

        if (!account.getPassword().equals(request.getPassword())) {
            throw new BusinessException("密码错误");
        }

        if (account.getStatus() == 0) {
            throw new BusinessException("账号已被禁用");
        }

        String token = jwtUtil.generateToken(account.getId(), account.getUsername(), account.getRole(), account.getStoreId());

        // 获取门店名称
        String storeName = null;
        if (account.getStoreId() != null) {
            Store store = storeService.getById(account.getStoreId());
            if (store != null) {
                storeName = store.getStoreName();
            }
        }

        return new LoginResponse(
                token,
                account.getId(),
                account.getUsername(),
                account.getName(),
                account.getRole(),
                account.getStoreId(),
                storeName
        );
    }
}
