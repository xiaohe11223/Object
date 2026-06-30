package com.repair.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class OrderDetail {
    private Integer id;
    private Integer storeId;
    private Integer customerId;
    private String customerName;
    private Integer vehicleId;
    private String plateNumber;
    private Integer technicianId;
    private String technicianName;
    private BigDecimal totalAmount;
    private String status;
    private String remark;
    private LocalDateTime createdAt;
    private LocalDateTime completedAt;
    private List<OrderServiceInfo> services;
    private List<OrderPartInfo> parts;

    @Data
    public static class OrderServiceInfo {
        private Integer id;
        private String serviceName;
        private BigDecimal price;
        private Integer technicianId;
        private String technicianName;
    }

    @Data
    public static class OrderPartInfo {
        private Integer id;
        private Integer partId;
        private String partName;
        private String specification;
        private Integer quantity;
        private BigDecimal price;
        private BigDecimal totalPrice;
    }
}
