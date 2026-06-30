package com.repair.task;

import com.repair.service.OrderService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class OrderTask {

    @Autowired
    private OrderService orderService;

    // 每天凌晨2点执行一次
    @Scheduled(cron = "0 0 2 * * ?")
    public void cancelExpiredOrders() {
        orderService.cancelExpiredOrders();
    }
}
