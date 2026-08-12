package com.repair.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.repair.entity.Account;
import com.repair.entity.Notification;
import com.repair.mapper.AccountMapper;
import com.repair.mapper.NotificationMapper;
import com.repair.vo.message.NotificationMessage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class NotificationService {

    @Autowired
    private NotificationMapper notificationMapper;

    @Autowired
    private AccountMapper accountMapper;

    @Autowired
    private WebSocketService webSocketService;

    /**
     * 创建新订单通知：持久化 + 实时推送
     * 只通知同门店的店长(OWNER)和前台(RECEPTION)
     */
    public void notifyNewOrder(Integer storeId, Integer orderId) {
        String content = "新订单 #" + orderId;

        // 查询同门店的店长和前台
        LambdaQueryWrapper<Account> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Account::getStoreId, storeId)
               .in(Account::getRole, "OWNER", "RECEPTION")
               .eq(Account::getStatus, 1);
        List<Account> recipients = accountMapper.selectList(wrapper);

        for (Account recipient : recipients) {
            // 1. 持久化到数据库（离线用户登录后可查看）
            Notification notification = new Notification();
            notification.setUserId(recipient.getId());
            notification.setStoreId(storeId);
            notification.setType("ORDER_CREATED");
            notification.setTitle("新订单");
            notification.setMessage(content);
            notification.setIsRead(0);
            notification.setCreatedAt(LocalDateTime.now());
            notificationMapper.insert(notification);

            // 2. 实时推送（在线用户立刻收到弹窗）
            NotificationMessage msg = new NotificationMessage(
                "ORDER_CREATED", "新订单", content, recipient.getRole()
            );
            msg.setId(String.valueOf(notification.getId()));
            webSocketService.sendToUserId(recipient.getId(), msg);
        }
    }

    /**
     * 获取用户的通知列表
     */
    public List<Notification> getUserNotifications(Integer userId) {
        LambdaQueryWrapper<Notification> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Notification::getUserId, userId)
               .orderByDesc(Notification::getCreatedAt)
               .last("LIMIT 50");
        return notificationMapper.selectList(wrapper);
    }

    /**
     * 获取用户未读通知数量
     */
    public long countUnread(Integer userId) {
        LambdaQueryWrapper<Notification> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Notification::getUserId, userId)
               .eq(Notification::getIsRead, 0);
        return notificationMapper.selectCount(wrapper);
    }

    /**
     * 标记单条通知为已读
     */
    public void markAsRead(Long notificationId, Integer userId) {
        LambdaUpdateWrapper<Notification> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(Notification::getId, notificationId)
               .eq(Notification::getUserId, userId)
               .set(Notification::getIsRead, 1);
        notificationMapper.update(null, wrapper);
    }

    /**
     * 标记用户所有通知为已读
     */
    public void markAllAsRead(Integer userId) {
        LambdaUpdateWrapper<Notification> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(Notification::getUserId, userId)
               .eq(Notification::getIsRead, 0)
               .set(Notification::getIsRead, 1);
        notificationMapper.update(null, wrapper);
    }
}
