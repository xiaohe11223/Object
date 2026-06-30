package com.repair.config;

import com.repair.interceptor.AuthInterceptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

//配置拦截器，实现权限控制（控制哪些请求需要登录验证）
@Configuration
public class WebConfig implements WebMvcConfigurer {

    //拦截器
    @Autowired
    private AuthInterceptor authInterceptor;

    //注册拦截器的“登记本”
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(authInterceptor)
                .addPathPatterns("/**")
                .excludePathPatterns("/login");
    }
}
