package com.repair.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

/**
 * WebSocket配置类
 */
@Configuration
//开启 STOMP 协议的消息代理
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    @Override
    public void configureMessageBroker(MessageBrokerRegistry config) {
        // 启用简单的内存消息代理（广播频道/私人频道），告诉总机：凡是发往 /topic/xxx 的消息，就广播给所有订阅了该频道的人。
        config.enableSimpleBroker("/topic", "/queue");
        // b/s架构，（b）客户端发送消息的前缀
        config.setApplicationDestinationPrefixes("/app");
        // 客户端订阅消息的前缀
        config.setUserDestinationPrefix("/user");
    }

    //总机
    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        // 注册STOMP端点，注意：context-path是/api，所以完整路径是/api/ws
        registry.addEndpoint("/ws")//浏览器通过 STOMP 连接这个端点
                .setAllowedOriginPatterns("*");
    }
}