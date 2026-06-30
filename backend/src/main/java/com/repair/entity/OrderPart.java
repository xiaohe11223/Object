package com.repair.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;

@Data
@TableName("order_parts")
public class OrderPart {
    @TableId(type = IdType.AUTO)
    private Integer id;
    private Integer orderId;
    private Integer partId;
    private Integer quantity;
    private BigDecimal price;
    private BigDecimal totalPrice;
}
