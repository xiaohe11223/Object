package com.repair.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.repair.dto.CreateOrderRequest;
import com.repair.entity.*;
import com.repair.exception.BusinessException;

import java.time.LocalDateTime;
import com.repair.mapper.*;
import com.repair.vo.OrderDetail;
import com.repair.vo.OrderDetail.OrderPartInfo;
import com.repair.vo.OrderDetail.OrderServiceInfo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.repair.vo.message.NotificationMessage;

@Service
public class OrderService {

    @Autowired
    private OrderMapper orderMapper;

    @Autowired
    private CustomerMapper customerMapper;

    @Autowired
    private VehicleMapper vehicleMapper;

    @Autowired
    private AccountMapper accountMapper;

    @Autowired
    private PartMapper partMapper;

    @Autowired
    private OrderPartMapper orderPartMapper;

    @Autowired
    private OrderServiceMapper orderServiceMapper;

    @Autowired
    private PartService partService;

    @Autowired
    private FinanceService financeService;

    @Autowired
    private FinanceRecordMapper financeRecordMapper;

    @Autowired
    private WebSocketService webSocketService;

    //创建订单（重点）
    @Transactional
    public Integer createOrder(CreateOrderRequest request, Integer storeId) {
        Customer customer = customerMapper.selectById(request.getCustomerId());
        if (customer == null) {
            throw new BusinessException("客户不存在");
        }
        if (!customer.getStoreId().equals(storeId)) {
            throw new BusinessException("客户不属于当前门店");
        }

        Vehicle vehicle = vehicleMapper.selectById(request.getVehicleId());
        if (vehicle == null) {
            throw new BusinessException("车辆不存在");
        }

        Order order = new Order();
        order.setStoreId(storeId);
        order.setCustomerId(request.getCustomerId());
        order.setVehicleId(request.getVehicleId());

        // 如果创建时指定了技师，则设置技师ID
        if (request.getTechnicianId() != null) {
            order.setTechnicianId(request.getTechnicianId());
        } else {
            order.setTechnicianId(null); // 未指定技师
        }

        order.setRemark(request.getRemark());
        order.setStatus("PENDING");
        order.setTotalAmount(BigDecimal.ZERO);
        orderMapper.insert(order);

        Integer orderId = order.getId();

        // 获取分配的技师信息
        Integer assignedTechnicianId = request.getTechnicianId();
        Account assignedTechnician = null;
        if (assignedTechnicianId != null) {
            assignedTechnician = accountMapper.selectById(assignedTechnicianId);
        }

        // 触发广播，发送通知给店长（OWNER）- 始终收到通知
        NotificationMessage ownerMessage = new NotificationMessage(
            "ORDER_CREATED",
            "新订单",
            "订单 #" + orderId,
            "OWNER"
        );
        webSocketService.sendToRole("OWNER", ownerMessage);
        System.out.println("已发送通知给店长");

        //触发广播，发送通知前台（RECEPTION）- 始终收到通知
        NotificationMessage receptionMessage = new NotificationMessage(
            "ORDER_CREATED",
            "新订单",
            "订单 #" + orderId,
            "RECEPTION"
        );
        webSocketService.sendToRole("RECEPTION", receptionMessage);
        System.out.println("已发送通知给前台");

        // 触发广播，如果分配了技师且该技师不是店长，则单独发送通知给该技师
        if (assignedTechnicianId != null && assignedTechnician != null) {
            boolean isOwner = "OWNER".equals(assignedTechnician.getRole());
            System.out.println("技师信息 - ID: " + assignedTechnicianId + ", 角色: " + assignedTechnician.getRole() + ", 是否为店长: " + isOwner);
            if (!isOwner) {
                NotificationMessage techMessage = new NotificationMessage(
                    "ORDER_CREATED",
                    "新订单",
                    "订单 #" + orderId + " 已分配给您",
                    "TECH"
                );
                webSocketService.sendToUserId(assignedTechnicianId, techMessage);
                System.out.println("已发送通知给技师ID: " + assignedTechnicianId);
            } else {
                System.out.println("该技师是店长，不重复发送通知");
            }
        }

        if (request.getServices() != null && !request.getServices().isEmpty()) {
            addOrderServices(orderId, request.getServices());
        }

        if (request.getParts() != null && !request.getParts().isEmpty()) {
            addOrderParts(orderId, request.getParts());
        }

        recalculateOrderAmount(orderId);

        return orderId;
    }

    //添加订单服务项目
    private void addOrderServices(Integer orderId, List<CreateOrderRequest.ServiceItem> services) {
        for (CreateOrderRequest.ServiceItem serviceItem : services) {
            if (serviceItem.getServiceName() == null || serviceItem.getServiceName().isEmpty()) {
                throw new BusinessException("服务名称不能为空");
            }
            if (serviceItem.getPrice() == null || serviceItem.getPrice().compareTo(BigDecimal.ZERO) <= 0) {
                throw new BusinessException("服务价格必须大于0");
            }

            com.repair.entity.OrderService orderServiceEntity = new com.repair.entity.OrderService();
            orderServiceEntity.setOrderId(orderId);
            orderServiceEntity.setServiceName(serviceItem.getServiceName());
            orderServiceEntity.setPrice(serviceItem.getPrice());
            orderServiceEntity.setTechnicianId(serviceItem.getTechnicianId());
            orderServiceMapper.insert(orderServiceEntity);
        }
    }

    //添加订单配件
    private void addOrderParts(Integer orderId, List<CreateOrderRequest.PartItem> parts) {
        for (CreateOrderRequest.PartItem partItem : parts) {
            Part part = partMapper.selectById(partItem.getPartId());
            if (part == null) {
                throw new BusinessException("配件不存在");
            }

            if (part.getStock() < partItem.getQuantity()) {
                throw new BusinessException("配件库存不足: " + part.getName());
            }

            partService.updateStock(partItem.getPartId(), -partItem.getQuantity(),
                    "ORDER_OUT", null, String.valueOf(orderId));

            OrderPart orderPart = new OrderPart();
            orderPart.setOrderId(orderId);
            orderPart.setPartId(partItem.getPartId());
            orderPart.setQuantity(partItem.getQuantity());
            orderPart.setPrice(part.getPrice());
            orderPart.setTotalPrice(part.getPrice().multiply(new BigDecimal(partItem.getQuantity())));
            orderPartMapper.insert(orderPart);
        }
    }

    //重新计算订单的总金额，并更新到订单主表 orders 的 total_amount 字段
    private void recalculateOrderAmount(Integer orderId) {
        List<com.repair.entity.OrderService> services = orderServiceMapper.selectList(
                new LambdaQueryWrapper<com.repair.entity.OrderService>()
                        .eq(com.repair.entity.OrderService::getOrderId, orderId)
        );

        List<OrderPart> parts = orderPartMapper.selectList(
                new LambdaQueryWrapper<OrderPart>()
                        .eq(OrderPart::getOrderId, orderId)
        );

        BigDecimal total = BigDecimal.ZERO;

        for (com.repair.entity.OrderService service : services) {
            total = total.add(service.getPrice());
        }

        for (OrderPart part : parts) {
            total = total.add(part.getTotalPrice());
        }

        Order order = new Order();
        order.setId(orderId);
        order.setTotalAmount(total);
        orderMapper.updateById(order);
    }

    //分页查询订单
    public Page<OrderDetail> getPage(int current, int size, Integer storeId, String status, Integer technicianId, String customerKeyword, String plateKeyword, String timeFilterType, String startDate, String endDate) {
        Page<Order> page = new Page<>(current, size);
        LambdaQueryWrapper<Order> wrapper = new LambdaQueryWrapper<>();

        if (storeId != null) {
            wrapper.eq(Order::getStoreId, storeId);
        }

        if (status != null && !status.isEmpty()) {
            wrapper.eq(Order::getStatus, status);
        }

        // 技师筛选（TECH和OWNER角色）
        if (technicianId != null) {
            wrapper.eq(Order::getTechnicianId, technicianId);
        }

        // 搜索客户姓名
        if (customerKeyword != null && !customerKeyword.isEmpty()) {
            List<Integer> customerIds = customerMapper.selectList(
                    new LambdaQueryWrapper<Customer>()
                            .like(Customer::getName, customerKeyword)
                            .or()
                            .like(Customer::getPhone, customerKeyword)
            ).stream().map(Customer::getId).collect(Collectors.toList());

            if (!customerIds.isEmpty()) {
                wrapper.in(Order::getCustomerId, customerIds);
            }
        }

        // 搜索车牌号
        if (plateKeyword != null && !plateKeyword.isEmpty()) {
            List<Integer> vehicleIds = vehicleMapper.selectList(
                    new LambdaQueryWrapper<Vehicle>()
                            .like(Vehicle::getPlateNumber, plateKeyword)
            ).stream().map(Vehicle::getId).collect(Collectors.toList());

            if (!vehicleIds.isEmpty()) {
                wrapper.in(Order::getVehicleId, vehicleIds);
            }
        }

        // 如果同时提供了客户和车牌搜索条件，使用OR逻辑
        if ((customerKeyword != null && !customerKeyword.isEmpty()) ||
            (plateKeyword != null && !plateKeyword.isEmpty())) {
            if ((customerKeyword != null && !customerKeyword.isEmpty()) &&
                (plateKeyword != null && !plateKeyword.isEmpty())) {
                // 两个条件都提供：创建复合查询
                List<Integer> customerIds = customerMapper.selectList(
                        new LambdaQueryWrapper<Customer>()
                                .like(Customer::getName, customerKeyword)
                                .or()
                                .like(Customer::getPhone, customerKeyword)
                ).stream().map(Customer::getId).collect(Collectors.toList());

                List<Integer> vehicleIds = vehicleMapper.selectList(
                        new LambdaQueryWrapper<Vehicle>()
                                .like(Vehicle::getPlateNumber, plateKeyword)
                ).stream().map(Vehicle::getId).collect(Collectors.toList());

                if (!customerIds.isEmpty() || !vehicleIds.isEmpty()) {
                    wrapper.and(w -> {
                        if (!customerIds.isEmpty()) {
                            w.or().in(Order::getCustomerId, customerIds);
                        }
                        if (!vehicleIds.isEmpty()) {
                            w.or().in(Order::getVehicleId, vehicleIds);
                        }
                    });
                }
            }
        }

        // 添加时间筛选
        if (timeFilterType != null && !timeFilterType.isEmpty() &&
            startDate != null && !startDate.isEmpty() &&
            endDate != null && !endDate.isEmpty()) {

            if ("created_at".equals(timeFilterType)) {
                wrapper.between(Order::getCreatedAt, startDate, endDate);
            } else if ("completed_at".equals(timeFilterType)) {
                wrapper.between(Order::getCompletedAt, startDate, endDate);
            }
        }

        wrapper.orderByDesc(Order::getId);
        page = orderMapper.selectPage(page, wrapper);

        Page<OrderDetail> resultPage = new Page<>(page.getCurrent(), page.getSize());
        resultPage.setTotal(page.getTotal());

        List<OrderDetail> details = page.getRecords().stream()
                .map(this::buildOrderDetail)
                .collect(Collectors.toList());
        resultPage.setRecords(details);

        return resultPage;
    }

    private String getCustomerName(Integer customerId) {
        if (customerId == null) {
            return "未知客户";
        }
        Customer customer = customerMapper.selectById(customerId);
        return customer != null ? customer.getName() : "未知客户";
    }

    //查看订单详情
    public OrderDetail getDetail(Integer orderId, Integer storeId) {
        Order order = orderMapper.selectById(orderId);
        if (order == null) {
            throw new BusinessException("订单不存在");
        }
        // 校验订单是否属于当前门店
        if (!order.getStoreId().equals(storeId)) {
            throw new BusinessException("无权访问该订单");
        }
        return buildOrderDetail(order);
    }

    //构建订单详情
    //去数据库里把关联的客户、车辆、技师、服务项目、配件等信息查出来，拼装成一个完整的订单详情对象（OrderDetail）返回
    private OrderDetail buildOrderDetail(Order order) {
        OrderDetail detail = new OrderDetail();
        detail.setId(order.getId());
        detail.setStoreId(order.getStoreId());
        detail.setCustomerId(order.getCustomerId());
        detail.setVehicleId(order.getVehicleId());
        detail.setTechnicianId(order.getTechnicianId());
        detail.setTotalAmount(order.getTotalAmount());
        detail.setStatus(order.getStatus());
        detail.setRemark(order.getRemark());
        detail.setCreatedAt(order.getCreatedAt());
        detail.setCompletedAt(order.getCompletedAt());

        //查客户姓名
        Customer customer = customerMapper.selectById(order.getCustomerId());
        if (customer != null) {
            detail.setCustomerName(customer.getName());
        }

        //查车牌号
        Vehicle vehicle = vehicleMapper.selectById(order.getVehicleId());
        if (vehicle != null) {
            detail.setPlateNumber(vehicle.getPlateNumber());
        }

        //查技师姓名
        Account technician = accountMapper.selectById(order.getTechnicianId());
        if (technician != null) {
            detail.setTechnicianName(technician.getName());
        }

        //查询这个订单下的所有服务项目（维修项目）
        List<com.repair.entity.OrderService> services = orderServiceMapper.selectList(
                new LambdaQueryWrapper<com.repair.entity.OrderService>()
                        .eq(com.repair.entity.OrderService::getOrderId, order.getId())
        );

        //遍历服务列表，检索所有技师，放到map（键值对）里面，使用时统一调用（为以后订单项目细分技师留有扩展）
        List<OrderServiceInfo> serviceInfos = new ArrayList<>();
        Map<Integer, Account> techMap = services.stream()
                .map(com.repair.entity.OrderService::getTechnicianId)
                .filter(id -> id != null)
                .distinct()//经过去重，只有一个技师
                .collect(Collectors.toMap(id -> id, id -> accountMapper.selectById(id)));

        //把每个服务项目转换成“服务详情”对象，并装配到详情里
        for (com.repair.entity.OrderService service : services) {
            OrderServiceInfo info = new OrderServiceInfo();
            info.setId(service.getId());
            info.setServiceName(service.getServiceName());
            info.setPrice(service.getPrice());
            info.setTechnicianId(service.getTechnicianId());
            if (service.getTechnicianId() != null && techMap.containsKey(service.getTechnicianId())) {
                info.setTechnicianName(techMap.get(service.getTechnicianId()).getName());
            }
            serviceInfos.add(info);
        }
        detail.setServices(serviceInfos);

        //查询配件列表，并优化配件信息查询
        List<OrderPart> parts = orderPartMapper.selectList(
                new LambdaQueryWrapper<OrderPart>()
                        .eq(OrderPart::getOrderId, order.getId())
        );
        List<OrderPartInfo> partInfos = new ArrayList<>();
        Map<Integer, Part> partMap = parts.stream()
                .map(OrderPart::getPartId)
                .distinct()
                .collect(Collectors.toMap(id -> id, id -> partMapper.selectById(id)));

        //组装配件详情列表
        for (OrderPart part : parts) {
            OrderPartInfo info = new OrderPartInfo();
            info.setId(part.getId());
            info.setPartId(part.getPartId());
            info.setQuantity(part.getQuantity());
            info.setPrice(part.getPrice());
            info.setTotalPrice(part.getTotalPrice());
            if (partMap.containsKey(part.getPartId())) {
                Part p = partMap.get(part.getPartId());
                info.setPartName(p.getName());
                info.setSpecification(p.getSpecification());
            }
            partInfos.add(info);
        }
        detail.setParts(partInfos);

        //返回完整的订单详情
        return detail;
    }

    //更新订单状态
    @Transactional
    public void updateStatus(Integer orderId, String status, Integer technicianId, Integer storeId) {
        Order order = orderMapper.selectById(orderId);
        if (order == null) {
            throw new BusinessException("订单不存在");
        }
        // 校验订单是否属于当前门店
        if (!order.getStoreId().equals(storeId)) {
            throw new BusinessException("无权修改该订单");
        }

        Order updateOrder = new Order();
        updateOrder.setId(orderId);
        updateOrder.setStatus(status);

        // 记录技师信息用于通知
        String previousTechnicianName = null;
        if (order.getTechnicianId() != null) {
            Account tech = accountMapper.selectById(order.getTechnicianId());
            previousTechnicianName = tech != null ? tech.getName() : "未知技师";
        }

        if (technicianId != null) {
            updateOrder.setTechnicianId(technicianId);
        }

        // 设置完成时间（如果是完成状态的变更）
        if ("COMPLETED".equals(status)) {
            updateOrder.setCompletedAt(LocalDateTime.now());
        }

        orderMapper.updateById(updateOrder);

        // 发送WebSocket通知 - 当订单分配技师时，只通知该技师
        if ("IN_PROGRESS".equals(status) && technicianId != null) {
            Account tech = accountMapper.selectById(technicianId);
            if (tech != null) {
                boolean isOwner = "OWNER".equals(tech.getRole());
                if (!isOwner) {
                    NotificationMessage techMessage = new NotificationMessage(
                        "ORDER_CREATED",
                        "新订单",
                        "订单 #" + orderId + " 已分配给您",
                        "TECH"
                    );
                    webSocketService.sendToUserId(technicianId, techMessage);
                }
            }
        }

        if ("COMPLETED".equals(status)) {
            recordFinanceByBusinessType(order, storeId);
        } else if ("CANCELLED".equals(status)) {
            rollbackStock(orderId);
        }
    }

    //删除订单
    @Transactional
    public void deleteOrder(Integer orderId, Integer storeId) {
        Order order = orderMapper.selectById(orderId);
        if (order == null) {
            throw new BusinessException("订单不存在");
        }
        // 校验订单是否属于当前门店
        if (!order.getStoreId().equals(storeId)) {
            throw new BusinessException("无权删除该订单");
        }

        if (!"CANCELLED".equals(order.getStatus())) {
            rollbackStock(orderId);
        }

        orderPartMapper.delete(new LambdaQueryWrapper<OrderPart>().eq(OrderPart::getOrderId, orderId));
        orderServiceMapper.delete(new LambdaQueryWrapper<com.repair.entity.OrderService>()
                .eq(com.repair.entity.OrderService::getOrderId, orderId));
        orderMapper.deleteById(orderId);
    }

    //订单取消退库操作
    private void rollbackStock(Integer orderId) {
        List<OrderPart> parts = orderPartMapper.selectList(
                new LambdaQueryWrapper<OrderPart>().eq(OrderPart::getOrderId, orderId)
        );

        for (OrderPart part : parts) {
            partService.updateStock(part.getPartId(), part.getQuantity(),
                    "ORDER_ROLLBACK", null, String.valueOf(orderId));
        }
    }

    //财务记账的核心，区分维修工时费和配件销售收入
    private void recordFinanceByBusinessType(Order order, Integer storeId) {
        // 查询订单下的所有服务项目
        List<com.repair.entity.OrderService> services = orderServiceMapper.selectList(
                new LambdaQueryWrapper<com.repair.entity.OrderService>()
                        .eq(com.repair.entity.OrderService::getOrderId, order.getId())
        );

        // 查询订单的所有配件信息
        List<OrderPart> parts = orderPartMapper.selectList(
                new LambdaQueryWrapper<OrderPart>()
                        .eq(OrderPart::getOrderId, order.getId())
        );

        // 计算维修工时费总额（所有服务项目的费用总和）
        java.math.BigDecimal maintenanceFee = services.stream()
                .map(service -> service.getPrice())
                .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);

        // 计算配件销售收入总额（所有配件的销售价格总和）
        java.math.BigDecimal partSaleRevenue = parts.stream()
                .map(part -> part.getPrice().multiply(new java.math.BigDecimal(part.getQuantity())))
                .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);

        // 记录维修工时费收入到财务表
        if (maintenanceFee.compareTo(java.math.BigDecimal.ZERO) > 0) {
            financeService.addIncome(storeId, maintenanceFee, order.getId(), "维修工时费", "MAINTENANCE_FEE");
        }

        // 记录配件销售收入
        if (partSaleRevenue.compareTo(java.math.BigDecimal.ZERO) > 0) {
            financeService.addIncome(storeId, partSaleRevenue, order.getId(), "配件销售收入", "PART_SALE");
        }
    }

    //通用记账方法，一次记一笔总账，不拆开
    private void recordFinance(Order order, String type, String description) {
        FinanceRecord record = new FinanceRecord();
        record.setStoreId(order.getStoreId());
        record.setType(type);
        record.setAmount(order.getTotalAmount());
        record.setOrderId(order.getId());
        record.setDescription(description);
        financeRecordMapper.insert(record);
    }

    //统计待处理订单数量
    public Long countPendingOrders(Integer storeId) {
        return orderMapper.selectCount(
                new LambdaQueryWrapper<Order>()
                        .eq(Order::getStoreId, storeId)
                        .eq(Order::getStatus, "PENDING")
        );
    }

    //统计进行中的订单数量
    public Long countInProgressOrders(Integer storeId) {
        return orderMapper.selectCount(
                new LambdaQueryWrapper<Order>()
                        .eq(Order::getStoreId, storeId)
                        .eq(Order::getStatus, "IN_PROGRESS")
        );
    }

    //统计今天完成的订单数量
    public Long countTodayCompletedOrders(Integer storeId) {
        return orderMapper.selectCount(
                new LambdaQueryWrapper<Order>()
                        .eq(Order::getStoreId, storeId)
                        .eq(Order::getStatus, "COMPLETED")
        );
    }

    //修改订单备注
    @Transactional
    public void updateRemark(Integer orderId, String remark, Integer storeId) {
        Order order = orderMapper.selectById(orderId);
        if (order == null) {
            throw new BusinessException("订单不存在");
        }
        // 校验订单是否属于当前门店
        if (!order.getStoreId().equals(storeId)) {
            throw new BusinessException("无权修改该订单");
        }

        Order updateOrder = new Order();
        updateOrder.setId(orderId);
        updateOrder.setRemark(remark);

        orderMapper.updateById(updateOrder);
    }

    //订单超时七天自动取消
    @Transactional
    public void cancelExpiredOrders() {
        // 计算7天前的时间
        LocalDateTime sevenDaysAgo = LocalDateTime.now().minusDays(7);
        
        // 查询所有超过7天且未完成的订单（状态为PENDING或IN_PROGRESS）
        List<Order> expiredOrders = orderMapper.selectList(
            new LambdaQueryWrapper<Order>()
                .in(Order::getStatus, "PENDING", "IN_PROGRESS")
                .lt(Order::getCreatedAt, sevenDaysAgo)
        );

        for (Order order : expiredOrders) {
            // 更新订单状态为取消
            Order updateOrder = new Order();
            updateOrder.setId(order.getId());
            updateOrder.setStatus("CANCELLED");
            orderMapper.updateById(updateOrder);

            // 退库
            rollbackStock(order.getId());
        }
    }
}
