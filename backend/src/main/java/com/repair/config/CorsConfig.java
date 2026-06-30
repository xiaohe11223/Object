package com.repair.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

//跨域配置，解决跨域问题
@Configuration
//自定义一些 MVC 的配置（跨域
public class CorsConfig implements WebMvcConfigurer {

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")//匹配所有请求路径。
                .allowedOriginPatterns("*")//允许所有来源
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")//允许所有 HTTP 方法（请求类型）
                .allowedHeaders("*")//允许所有请求头
                .allowCredentials(true)
                .maxAge(3600);//预检请求的缓存时间
    }
}
