package com.repair.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.repair.common.PageResult;
import com.repair.common.Result;
import com.repair.service.InventoryLogService;
import com.repair.utils.excel.ExcelExportUtil;
import com.repair.vo.InventoryLogVO;
import com.repair.vo.excel.InventoryExportVO;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/inventory-logs")
public class InventoryLogController {

    @Autowired
    private InventoryLogService inventoryLogService;

    /**
     * 更新库存记录备注
     */
    @PutMapping("/{id}/remark")
    public com.repair.common.Result<Void> updateRemark(
            @PathVariable Integer id,
            @RequestParam String remark) {
        com.repair.entity.InventoryLog log = inventoryLogService.getById(id);
        if (log != null) {
            log.setRemark(remark);
            inventoryLogService.updateById(log);
        }
        return com.repair.common.Result.success();
    }

    //分页查询
    @GetMapping("/page")
    public Result<PageResult<InventoryLogVO>> getPage(
            @RequestParam(defaultValue = "1") int current,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) Integer partId,
            @RequestParam(required = false) String changeType,
            @RequestParam(required = false) String startTime,
            @RequestParam(required = false) String endTime,
            @RequestAttribute(required = false) Integer storeId
    ) {
        Page<InventoryLogVO> page = inventoryLogService.getPage(current, size, partId, changeType, startTime, endTime, storeId);
        return Result.success(PageResult.of(page.getTotal(), page.getRecords()));
    }

    /**
     * 导出库存记录到Excel
     */
    @GetMapping("/export")
    public void exportInventoryLogs(
            @RequestAttribute(required = false) Integer storeId,
            HttpServletResponse response,
            @RequestParam(required = false) Integer partId,
            @RequestParam(required = false) String changeType,
            @RequestParam(required = false) String startTime,
            @RequestParam(required = false) String endTime
    ) throws IOException {
        // 获取库存记录数据
        com.baomidou.mybatisplus.extension.plugins.pagination.Page<InventoryLogVO> page =
                inventoryLogService.getPage(1, Integer.MAX_VALUE, partId, changeType, startTime, endTime, storeId);

        List<InventoryLogVO> logs = page.getRecords();

        // 转换为导出VO
        List<InventoryExportVO> exportData = logs.stream().map(log -> {
            InventoryExportVO vo = new InventoryExportVO();
            vo.setLogNumber(String.valueOf(log.getId()));
            vo.setPartName(log.getPartName());
            vo.setChangeType(getChangeTypeName(log.getChangeType()));
            vo.setQuantity(String.valueOf(log.getQuantity()));
            vo.setBeforeStock(String.valueOf(log.getBeforeStock()));
            vo.setAfterStock(String.valueOf(log.getAfterStock()));
            vo.setRelatedNo(log.getRelatedNo() != null ? log.getRelatedNo() : "");
            
            // 设置变动时间
            if (log.getCreatedAt() != null) {
                vo.setCreatedAt(log.getCreatedAt().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
            }
            
            vo.setRemark(log.getRemark() != null ? log.getRemark() : "");
            return vo;
        }).collect(Collectors.toList());

        // 设置文件名
        String fileName = "库存记录";
        if (partId != null) {
            fileName += "_配件ID_" + partId;
        }
        fileName += "_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));

        // 导出Excel
        ExcelExportUtil.export(fileName, "库存记录", exportData, InventoryExportVO.class);
    }

    //辅助方法，将英文变动类型代码转换为中文显示名称，用于导出Excel
    private String getChangeTypeName(String changeType) {
        java.util.Map<String, String> map = new java.util.HashMap<>();
        map.put("INIT", "初始化");
        map.put("IN", "入库");
        map.put("OUT", "出库");
        map.put("ORDER_OUT", "订单出库");
        map.put("ORDER_ROLLBACK", "订单退库");
        map.put("UPDATE", "手动调整");
        return map.getOrDefault(changeType, changeType != null ? changeType : "");
    }
}
