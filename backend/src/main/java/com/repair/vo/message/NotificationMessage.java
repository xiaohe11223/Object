package com.repair.vo.message;

import lombok.Data;
import java.time.LocalDateTime;

/**
 * WebSocket通知消息
 */
@Data
public class NotificationMessage {
    private String id;
    private String type;
    private String title;
    private String message;
    private String targetRole;
    private LocalDateTime timestamp;
    private Object data;

    public NotificationMessage() {
        this.id = java.util.UUID.randomUUID().toString();
        this.timestamp = LocalDateTime.now();
    }

    public NotificationMessage(String type, String title, String message) {
        this();
        this.type = type;
        this.title = title;
        this.message = message;
    }

    public NotificationMessage(String type, String title, String message, String targetRole) {
        this(type, title, message);
        this.targetRole = targetRole;
    }

    public NotificationMessage(String type, String title, String message, Object data) {
        this(type, title, message);
        this.data = data;
    }
}