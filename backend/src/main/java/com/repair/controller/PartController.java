package com.repair.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.repair.common.PageResult;
import com.repair.common.Result;
import com.repair.entity.Part;
import com.repair.service.PartService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.util.StringUtils;

import com.repair.vo.excel.PartExportVO;
import com.repair.utils.excel.ExcelExportUtil;

@RestController
@RequestMapping("/parts")
public class PartController {

    @Autowired
    private PartService partService;
    //分页查询
    @GetMapping("/page")
    public Result<PageResult<Part>> getPage(
            @RequestAttribute(required = false) Integer storeId,
            @RequestParam(defaultValue = "1") int current,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword
    ) {
        Page<Part> page = partService.getPage(current, size, storeId, keyword);
        return Result.success(PageResult.of(page.getTotal(), page.getRecords()));
    }

    //查询配件
    @GetMapping("/{id}")
    public Result<Part> getById(@RequestAttribute(required = false) Integer storeId, @PathVariable Integer id) {
        Part part = partService.getById(id);
        if (part == null) {
            return Result.error("配件不存在");
        }
        // 校验是否属于当前门店（超级管理员storeId为null时跳过校验）
        if (storeId != null && !part.getStoreId().equals(storeId)) {
            return Result.error("无权访问该配件");
        }
        return Result.success(part);
    }

    //新增配件
    @PostMapping
    public Result<Void> save(@RequestAttribute(required = false) Integer storeId, @Valid @RequestBody Part part) {
        if (storeId == null) {
            return Result.error("超级管理员不能直接新增配件");
        }
        part.setStoreId(storeId);
        partService.save(part);
        return Result.success();
    }

    //修改配件
    @PutMapping
    public Result<Void> update(@RequestAttribute(required = false) Integer storeId, @Valid @RequestBody Part part) {
        if (part.getId() == null) {
            return Result.error("ID不能为空");
        }

        Part existingPart = partService.getById(part.getId());
        if (existingPart == null) {
            return Result.error("配件不存在");
        }
        if (storeId != null && !existingPart.getStoreId().equals(storeId)) {
            return Result.error("无权修改该配件");
        }

        partService.updateById(part);
        return Result.success();
    }

    //删除配件
    @DeleteMapping("/{id}")
    public Result<Void> delete(@RequestAttribute(required = false) Integer storeId, @PathVariable Integer id) {
        Part part = partService.getById(id);
        if (part == null) {
            return Result.error("配件不存在");
        }
        if (storeId != null && !part.getStoreId().equals(storeId)) {
            return Result.error("无权删除该配件");
        }
        partService.removeById(id);
        return Result.success();
    }

    //配件入库操作
    @PostMapping("/inbound")
    public Result<Void> inbound(@RequestAttribute(required = false) Integer storeId, @Valid @RequestBody StockOperationRequest request) {
        Part part = partService.getById(request.getPartId());
        if (part == null) {
            return Result.error("配件不存在");
        }
        if (storeId != null && !part.getStoreId().equals(storeId)) {
            return Result.error("无权操作该配件");
        }
        partService.inbound(request.getPartId(), request.getQuantity(), request.getRemark());
        return Result.success();
    }

    //配件出库操作
    @PostMapping("/outbound")
    public Result<Void> outbound(@RequestAttribute(required = false) Integer storeId, @Valid @RequestBody StockOperationRequest request) {
        Part part = partService.getById(request.getPartId());
        if (part == null) {
            return Result.error("配件不存在");
        }
        if (storeId != null && !part.getStoreId().equals(storeId)) {
            return Result.error("无权操作该配件");
        }
        partService.outbound(request.getPartId(), request.getQuantity(), request.getRemark());
        return Result.success();
    }

    //配件导出
    @GetMapping("/export")
    public void export(HttpServletResponse response,
                      @RequestAttribute(required = false) Integer storeId,
                      @RequestParam(required = false) String keyword) throws IOException {
        com.baomidou.mybatisplus.extension.plugins.pagination.Page<Part> page =
                partService.getPage(1, Integer.MAX_VALUE, storeId, keyword);

        List<Part> parts = page.getRecords();

        List<PartExportVO> exportData = parts.stream().map(part -> {
            PartExportVO vo = new PartExportVO();
            vo.setId(part.getId());
            vo.setName(part.getName());
            vo.setSpecification(part.getSpecification());
            vo.setPrice(part.getPrice() != null ? part.getPrice().doubleValue() : null);
            vo.setCostPrice(part.getCostPrice() != null ? part.getCostPrice().doubleValue() : null);
            vo.setStock(part.getStock());
            vo.setMinStock(part.getMinStock() != null ? part.getMinStock() : 0);
            vo.setRemark(part.getRemark());
            return vo;
        }).collect(Collectors.toList());

        String fileName = "配件记录";
        if (StringUtils.hasText(keyword)) {
            fileName += "_" + keyword;
        }
        fileName += "_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));

        ExcelExportUtil.export(fileName, "配件记录", exportData, PartExportVO.class);
    }

    @Data
    public static class StockOperationRequest {
        @NotNull(message = "配件ID不能为空")
        private Integer partId;

        @NotNull(message = "数量不能为空")
        private Integer quantity;

        private String remark;
    }
}
