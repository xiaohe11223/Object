package com.repair.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class InventoryLogVO {
    private Integer id;
    private Integer partId;
    private String partName;
    private String changeType;//changeType 显示中文“入库”/“出库”
    private Integer quantity;
    private Integer beforeStock;
    private Integer afterStock;
    private String relatedNo;
    private LocalDateTime createdAt;  // 或者建议用 String 方便前端
    private String remark;
}
