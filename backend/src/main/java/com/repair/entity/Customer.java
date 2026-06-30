package com.repair.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("customers")
public class Customer {
    @TableId(type = IdType.AUTO)
    private Integer id;
    private Integer storeId;
    private String name;
    private String phone;
    private String remark;
}
