package com.repair.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;

@Data
@TableName("parts")
public class Part {
    @TableId(type = IdType.AUTO)
    private Integer id;
    private Integer storeId;
    private String name;
    private String specification;
    private BigDecimal price;
    private BigDecimal costPrice;
    private Integer stock;
    private String remark;
    private Integer minStock;
}
