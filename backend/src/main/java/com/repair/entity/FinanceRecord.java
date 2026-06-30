package com.repair.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

;

@Data
@TableName("finance_records")
public class FinanceRecord {
    @TableId(type = IdType.AUTO)
    private Integer id;
    private Integer storeId;
    private String type;
    private String businessType;  // 业务类型（如 MAINTENANCE_FEE / PART_SALE / PART_PURCHASE）
    private BigDecimal amount;
    private Integer orderId;
    private String description;
    private LocalDateTime createdAt;
}
