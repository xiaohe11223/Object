package com.repair.vo.excel;

import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Data;

/**
 * 库存记录导出VO
 */
@Data
public class InventoryExportVO {

    @ExcelProperty("记录编号")
    private String logNumber;

    @ExcelProperty("配件名称")
    private String partName;

    @ExcelProperty("变动类型")
    private String changeType;

    @ExcelProperty("数量")
    private String quantity;

    @ExcelProperty("操作前库存")
    private String beforeStock;

    @ExcelProperty("操作后库存")
    private String afterStock;

    @ExcelProperty("关联订单号")
    private String relatedNo;

    @ExcelProperty("变动时间")
    private String createdAt;

    @ExcelProperty("备注")
    private String remark;
}