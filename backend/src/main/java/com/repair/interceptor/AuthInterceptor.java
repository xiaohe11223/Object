package com.repair.interceptor;

import com.repair.common.Result;
import com.repair.service.TokenBlacklistService;
import com.repair.util.JwtUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;

//拦截器，验证 token
@Component
public class AuthInterceptor implements HandlerInterceptor {

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private TokenBlacklistService tokenBlacklistService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String uri = request.getRequestURI();

        if (uri.contains("/login")) {
            return true;
        }

        String token = request.getHeader("Authorization");
        if (token == null || !token.startsWith("Bearer ")) {
            sendError(response, 401, "未登录或token无效");
            return false;
        }

        token = token.substring(7);
        if (!jwtUtil.validateToken(token)) {
            sendError(response, 401, "token已过期");
            return false;
        }

        // 检查token是否在黑名单中（已登出）
        if (tokenBlacklistService.isBlacklisted(token)) {
            sendError(response, 401, "登录已失效，请重新登录");
            return false;
        }

        Integer userId = jwtUtil.getUserId(token);
        String username = jwtUtil.getUsername(token);
        String role = jwtUtil.getRole(token);

        // 从请求参数或请求头中读取 storeId（优先级最高）
        Integer storeId = null;
        String storeIdParam = request.getParameter("storeId");
        String storeIdHeader = request.getHeader("X-Store-Id");

        if (storeIdHeader != null && !storeIdHeader.isEmpty()) {
            try {
                storeId = Integer.parseInt(storeIdHeader);
            } catch (NumberFormatException e) {
                // ignore
            }
        } else if (storeIdParam != null && !storeIdParam.isEmpty()) {
            try {
                storeId = Integer.parseInt(storeIdParam);
            } catch (NumberFormatException e) {
                // ignore
            }
        }

        // 超级用户特殊处理
        if (storeId == null) {
            if (userId != 999999) {
                storeId = jwtUtil.getStoreId(token);
            }
            // 超级管理员不设置 storeId，保持为 null
        }

        request.setAttribute("userId", userId);
        request.setAttribute("username", username);
        request.setAttribute("role", role);
        request.setAttribute("storeId", storeId);
        request.setAttribute("operatorId", userId); // 添加operatorId，与userId相同

        return true;
    }

    private void sendError(HttpServletResponse response, int code, String message) throws IOException {
        response.setStatus(code);
        response.setContentType("application/json;charset=UTF-8");
        Result<?> result = Result.error(code, message);
        response.getWriter().write(objectMapper.writeValueAsString(result));
    }
}
