package com.repair.vo.excel;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.write.style.ColumnWidth;
import lombok.Data;

/**
 * 订单导出VO
 * 定义Excel里每一列叫什么、顺序怎么样、每列对应什么数据
 */
@Data
public class OrderExportVO {

    @ExcelProperty("订单编号")
    @ColumnWidth(20)
    private String orderNumber;

    @ExcelProperty("客户姓名")
    private String customerName;

    @ExcelProperty("车牌号")
    private String plateNumber;

    @ExcelProperty("技师姓名")
    private String technicianName;

    @ExcelProperty("总金额")
    private String totalAmount;

    @ExcelProperty("状态")
    private String status;

    @ExcelProperty("创建时间")
    private String createdAt;

    @ExcelProperty("完成时间")
    private String completedAt;

    @ExcelProperty("备注")
    private String remark;
}