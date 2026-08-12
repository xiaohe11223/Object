package com.repair.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.repair.dto.CreateOrderRequest;
import com.repair.vo.OrderDetail;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class OrderServiceTest {

    @Autowired
    private OrderService orderService;

    @Test
    void testCreateOrder() {
        CreateOrderRequest request = new CreateOrderRequest();
        request.setCustomerId(1);
        request.setVehicleId(1);
        request.setTechnicianId(2);
        request.setRemark("测试订单-单元测试");

        CreateOrderRequest.ServiceItem service = new CreateOrderRequest.ServiceItem();
        service.setServiceName("测试服务-更换机油");
        service.setPrice(new BigDecimal("200"));
        request.setServices(Arrays.asList(service));

        CreateOrderRequest.PartItem part = new CreateOrderRequest.PartItem();
        part.setPartId(4);
        part.setQuantity(1);
        request.setParts(Arrays.asList(part));

        Integer orderId = orderService.createOrder(request, 1);
        assertNotNull(orderId);
        assertTrue(orderId > 0);
        System.out.println("创建订单成功，订单ID: " + orderId);
    }

    @Test
    void testGetOrderDetail() {
        OrderDetail detail = orderService.getDetail(1, 1);
        assertNotNull(detail);
        assertEquals(1, detail.getId());
        assertNotNull(detail.getCustomerName());
        assertNotNull(detail.getPlateNumber());
        System.out.println("订单详情 - 客户: " + detail.getCustomerName()
                + ", 车牌: " + detail.getPlateNumber()
                + ", 金额: " + detail.getTotalAmount());
    }

    @Test
    void testGetPage() {
        Page<OrderDetail> page = orderService.getPage(
                1, 10, 1, null, null, null, null, null, null, null);
        assertNotNull(page);
        assertTrue(page.getTotal() > 0);
        System.out.println("订单总数: " + page.getTotal() + ", 当前页记录数: " + page.getRecords().size());
    }

    @Test
    void testGetPageByStatus() {
        Page<OrderDetail> page = orderService.getPage(
                1, 10, 1, "COMPLETED", null, null, null, null, null, null);
        assertNotNull(page);
        page.getRecords().forEach(order ->
            assertEquals("COMPLETED", order.getStatus())
        );
        System.out.println("已完成订单数: " + page.getTotal());
    }

    @Test
    void testUpdateStatus() {
        CreateOrderRequest request = new CreateOrderRequest();
        request.setCustomerId(1);
        request.setVehicleId(1);
        request.setRemark("状态更新测试");
        Integer orderId = orderService.createOrder(request, 1);

        orderService.updateStatus(orderId, "IN_PROGRESS", 2, 1);
        OrderDetail detail = orderService.getDetail(orderId, 1);
        assertEquals("IN_PROGRESS", detail.getStatus());
        System.out.println("订单状态已更新为: " + detail.getStatus());

        orderService.updateStatus(orderId, "COMPLETED", 2, 1);
        detail = orderService.getDetail(orderId, 1);
        assertEquals("COMPLETED", detail.getStatus());
        System.out.println("订单状态已更新为: " + detail.getStatus());
    }

    @Test
    void testCountPendingOrders() {
        long count = orderService.countPendingOrders(1);
        assertTrue(count >= 0);
        System.out.println("待处理订单数: " + count);
    }
}
