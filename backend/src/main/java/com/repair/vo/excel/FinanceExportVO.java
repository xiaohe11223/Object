package com.repair.vo.excel;

import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Data;

/**
 * 财务记录导出VO
 */
@Data
public class FinanceExportVO {

    @ExcelProperty("记录编号")
    private String recordNumber;

    @ExcelProperty("类型")
    private String type;

    @ExcelProperty("业务类型")
    private String businessType;

    @ExcelProperty("金额")
    private String amount;

    @ExcelProperty("订单编号")
    private String orderId;

    @ExcelProperty("变动时间")
    private String createdAt;

    @ExcelProperty("描述")
    private String description;

    }