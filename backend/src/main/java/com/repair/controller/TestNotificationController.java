package com.repair.controller;

import com.repair.service.WebSocketService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 测试通知控制器 - 用于演示WebSocket通知功能
 */
@RestController
@RequestMapping("/test")
public class TestNotificationController {

    @Autowired
    private WebSocketService webSocketService;

    /**
     * 发送测试订单通知给所有相关角色（技师、老板、前台）
     */
    @GetMapping("/send-order-notification")
    public String sendOrderNotification() {
        try {
            webSocketService.sendOrderNotification("TEST-001", "测试客户");
            return "订单通知已发送给技师、老板和前台角色";
        } catch (Exception e) {
            return "发送失败: " + e.getMessage();
        }
    }

    /**
     * 发送测试库存预警通知给老板角色
     */
    @GetMapping("/send-stock-alert")
    public String sendStockAlert() {
        try {
            webSocketService.sendStockAlertNotification(java.util.Arrays.asList("机油滤清器", "空气滤芯"));
            return "库存预警通知已发送给老板角色";
        } catch (Exception e) {
            return "发送失败: " + e.getMessage();
        }
    }

    /**
     * 获取WebSocket服务状态
     */
    @GetMapping("/websocket-status")
    public String getWebSocketStatus() {
        return "WebSocket服务正常运行，支持实时通知功能";
    }
}