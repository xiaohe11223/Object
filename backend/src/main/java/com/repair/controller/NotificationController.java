package com.repair.controller;

import com.repair.common.Result;
import com.repair.entity.Notification;
import com.repair.service.NotificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/notifications")
public class NotificationController {

    @Autowired
    private NotificationService notificationService;

    @GetMapping("/list")
    public Result<List<Notification>> list(@RequestAttribute Integer userId) {
        return Result.success(notificationService.getUserNotifications(userId));
    }

    @GetMapping("/unread-count")
    public Result<Map<String, Long>> unreadCount(@RequestAttribute Integer userId) {
        long count = notificationService.countUnread(userId);
        Map<String, Long> data = new HashMap<>();
        data.put("count", count);
        return Result.success(data);
    }

    @PutMapping("/{id}/read")
    public Result<Void> markAsRead(@PathVariable Long id, @RequestAttribute Integer userId) {
        notificationService.markAsRead(id, userId);
        return Result.success();
    }

    @PutMapping("/read-all")
    public Result<Void> markAllAsRead(@RequestAttribute Integer userId) {
        notificationService.markAllAsRead(userId);
        return Result.success();
    }
}
