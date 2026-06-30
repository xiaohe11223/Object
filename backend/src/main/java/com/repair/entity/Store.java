package com.repair.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;

@Data
@TableName("stores")
public class Store {
    @TableId(type = IdType.AUTO)
    private Integer id;
    private String storeName;
    private String address;
    private String phone;
}
