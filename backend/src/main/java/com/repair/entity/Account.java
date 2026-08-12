package com.repair.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("accounts")
public class Account {
    @TableId(type = IdType.AUTO)
    private Integer id;
    private Integer storeId;
    private String username;
    private String password;
    private String role;
    private String name;
    private String phone;
    private Integer status;
}
