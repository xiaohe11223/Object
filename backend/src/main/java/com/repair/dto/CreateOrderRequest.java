package com.repair.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class CreateOrderRequest {
    @NotNull(message = "客户ID不能为空")
    private Integer customerId;

    @NotNull(message = "车辆ID不能为空")
    private Integer vehicleId;

    private Integer technicianId;

    private String remark;

    private List<ServiceItem> services;

    private List<PartItem> parts;

    @Data
    public static class ServiceItem {
        private String serviceName;
        private BigDecimal price;
        private Integer technicianId;
    }

    @Data
    public static class PartItem {
        private Integer partId;
        private Integer quantity;
    }
}
