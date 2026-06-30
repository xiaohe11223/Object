package com.repair.service;

import com.repair.vo.message.NotificationMessage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * WebSocket消息发送服务
 */
@Service
public class WebSocketService {

    //广播员
    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    /**
     * 发送通知给指定角色的用户
     */
    public void sendToRole(String role, NotificationMessage message) {
        if (message.getTargetRole() == null || message.getTargetRole().isEmpty()) {
            message.setTargetRole(role);
        }

        System.out.println("发送角色通知 - 角色: " + role + ", 消息: " + message);
        // 使用广播员工具往这个地方发送广播，发送到角色主题
        messagingTemplate.convertAndSend("/topic/notifications/" + role, message);

        // 也发送到全局通知主题（用于所有用户）
        messagingTemplate.convertAndSend("/topic/notifications/global", message);
    }

    /**
     * 发送通知给指定用户（通过用户ID）
     */
    public void sendToUserId(Integer userId, NotificationMessage message) {
        System.out.println("发送用户通知 - 用户ID: " + userId + ", 主题: /topic/notifications/user/" + userId + ", 消息: " + message);
        messagingTemplate.convertAndSend("/topic/notifications/user/" + userId, message);
    }

    /**
     * 发送通知给单个用户（通过会话ID）
     */
    public void sendToUser(String sessionId, NotificationMessage message) {
        messagingTemplate.convertAndSendToUser(sessionId, "/queue/notifications", message);
    }

    /**
     * 发送订单通知给所有相关角色（技师、老板、前台）
     */
    public void sendOrderNotification(String orderNumber, String customerName) {
        // 只发送简洁的订单通知（只显示订单号）
        NotificationMessage techMessage = new NotificationMessage(
            "ORDER_CREATED",
            "新订单",
            "订单 #" + orderNumber,
            "TECH"
        );

        NotificationMessage ownerMessage = new NotificationMessage(
            "ORDER_CREATED",
            "新订单",
            "订单 #" + orderNumber,
            "OWNER"
        );

        NotificationMessage receptionMessage = new NotificationMessage(
            "ORDER_CREATED",
            "新订单",
            "订单 #" + orderNumber,
            "RECEPTION"
        );

        sendToRole("TECH", techMessage);
        sendToRole("OWNER", ownerMessage);
        sendToRole("RECEPTION", receptionMessage);
    }

    /**
     * 发送库存预警通知
     */
    public void sendStockAlertNotification(List<String> partNames) {
        String messageContent = "以下配件库存不足: " + String.join(", ", partNames);
        NotificationMessage message = new NotificationMessage(
                "STOCK_ALERT",
                "库存预警",
                messageContent,
                "OWNER" // 老板需要收到库存预警
        );
        sendToRole("OWNER", message);
    }

    /**
     * 发送通用通知
     */
    public void sendNotification(String title, String message) {
        NotificationMessage notification = new NotificationMessage(
                "GENERAL",
                title,
                message
        );
        messagingTemplate.convertAndSend("/topic/notifications/general", notification);
    }
}