package com.repair.vo.excel;

import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Data;

/**
 * 配件导出VO
 */
@Data
public class PartExportVO {

    @ExcelProperty("配件ID")
    private Integer id;

    @ExcelProperty("配件名称")
    private String name;

    @ExcelProperty("规格")
    private String specification;

    @ExcelProperty("销售价格")
    private Double price;

    @ExcelProperty("成本价格")
    private Double costPrice;

    @ExcelProperty("当前库存")
    private Integer stock;

    @ExcelProperty("最低库存")
    private Integer minStock;

    @ExcelProperty("备注")
    private String remark;
}