package com.repair.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("inventory_logs")
public class InventoryLog {
    @TableId(type = IdType.AUTO)
    private Integer id;
    private Integer partId;
    private String changeType;
    private Integer quantity;
    private Integer beforeStock;
    private Integer afterStock;
    private String remark;
    private String relatedNo;
    private LocalDateTime createdAt;
}
