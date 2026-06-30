package com.repair.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;

@Data
@TableName("order_services")
public class OrderService {
    @TableId(type = IdType.AUTO)
    private Integer id;
    private Integer orderId;
    private String serviceName;
    private BigDecimal price;
    private Integer technicianId;
}
