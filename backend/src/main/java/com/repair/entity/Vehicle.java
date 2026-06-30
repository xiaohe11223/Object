package com.repair.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("vehicles")
public class Vehicle {
    @TableId(type = IdType.AUTO)
    private Integer id;
    private Integer customerId;
    private String plateNumber;
    private String brand;
    private String model;
    private String color;
    private String remark;
}
