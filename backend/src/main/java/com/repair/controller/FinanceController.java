package com.repair.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.repair.common.PageResult;
import com.repair.common.Result;
import com.repair.entity.FinanceRecord;
import com.repair.service.FinanceService;
import com.repair.utils.excel.ExcelExportUtil;
import com.repair.vo.excel.FinanceExportVO;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/finance")
public class FinanceController {

    @Autowired
    private FinanceService financeService;

    /**
     * 分页查询财务记录（支持收支类型、业务类型、日期范围筛选）
     */
    @GetMapping("/records/page")
    public Result<PageResult<FinanceRecord>> getPage(
            @RequestParam(defaultValue = "1") int current,
            @RequestParam(defaultValue = "10") int size,
            @RequestAttribute(required = false) Integer storeId,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String businessType,
            @RequestParam(required = false) String startTime,
            @RequestParam(required = false) String endTime
    ) {
        Page<FinanceRecord> page = financeService.getPage(current, size, storeId, type, businessType, startTime, endTime);
        return Result.success(PageResult.of(page.getTotal(), page.getRecords()));
    }

    /**
     * 新增收入
     */
    @PostMapping("/income")
    public Result<Void> addIncome(
            @RequestAttribute(required = false) Integer storeId,
            @RequestParam BigDecimal amount,
            @RequestParam(required = false) Integer orderId,
            @RequestParam(required = false) String description,
            @RequestParam(required = false) String businessType   // 业务类型，例如 MAINTENANCE_FEE, PART_SALE
    ) {
        if (storeId == null) {
            return Result.error("超级管理员不能直接新增收入");
        }
        financeService.addIncome(storeId, amount, orderId, description, businessType);
        return Result.success();
    }

    /**
     * 新增支出
     */
    @PostMapping("/expense")
    public Result<Void> addExpense(
            @RequestAttribute(required = false) Integer storeId,
            @RequestParam BigDecimal amount,
            @RequestParam(required = false) String description,
            @RequestParam(required = false) String businessType   // 例如 PART_PURCHASE
    ) {
        if (storeId == null) {
            return Result.error("超级管理员不能直接新增支出");
        }
        financeService.addExpense(storeId, amount, description, businessType);
        return Result.success();
    }

    /**
     * 通用统计接口（支持时间范围）
     * @param startTime 开始时间（可选）
     * @param endTime   结束时间（可选）
     */
    @GetMapping("/statistics")
    public Result<Map<String, BigDecimal>> getStatistics(
            @RequestAttribute(required = false) Integer storeId,
            @RequestParam(required = false) String startTime,
            @RequestParam(required = false) String endTime
    ) {
        return Result.success(financeService.getStatistics(storeId, startTime, endTime));
    }

    /**
     * 今日营业额（仅收入）
     */
    @GetMapping("/today-revenue")
    public Result<BigDecimal> getTodayRevenue(@RequestAttribute(required = false) Integer storeId) {
        return Result.success(financeService.getTodayIncome(storeId));
    }

    /**
     * 本月营业额（仅收入）
     */
    @GetMapping("/month-revenue")
    public Result<BigDecimal> getMonthRevenue(@RequestAttribute(required = false) Integer storeId) {
        return Result.success(financeService.getMonthIncome(storeId));
    }

    /**
     * 财务汇总数据（总收入、总支出、利润）
     * 对应前端 /finance/summary 调用
     */
    @GetMapping("/summary")
    public Result<Map<String, BigDecimal>> getSummary(
            @RequestAttribute Integer userId,
            @RequestAttribute(required = false) Integer storeId,
            @RequestParam(required = false) String startTime,
            @RequestParam(required = false) String endTime
    ) {
        Integer queryStoreId = userId.equals(999999) ? null : storeId;
        // 复用已有的统计方法，支持时间范围筛选
        return Result.success(financeService.getStatistics(queryStoreId, startTime, endTime));
    }

    /**
     * 收入构成数据（按业务类型分组）
     */
    @GetMapping("/income-chart")
    public Result<List<Map<String, Object>>> getIncomeChartData(
            @RequestAttribute Integer userId,
            @RequestAttribute(required = false) Integer storeId,
            @RequestParam(required = false) String startTime,
            @RequestParam(required = false) String endTime
    ) {
        Integer queryStoreId = userId.equals(999999) ? null : storeId;
        return Result.success(financeService.getIncomeChartData(queryStoreId, startTime, endTime));
    }

    /**
     * 支出构成数据（按业务类型分组）
     */
    @GetMapping("/expense-chart")
    public Result<List<Map<String, Object>>> getExpenseChartData(
            @RequestAttribute Integer userId,
            @RequestAttribute(required = false) Integer storeId,
            @RequestParam(required = false) String startTime,
            @RequestParam(required = false) String endTime
    ) {
        Integer queryStoreId = userId.equals(999999) ? null : storeId;
        return Result.success(financeService.getExpenseChartData(queryStoreId, startTime, endTime));
    }

    /**
     * 导出财务记录（支持当前筛选条件），导出 HTTP 文件响应
     */
    @GetMapping("/export")
    public void exportFinanceRecords(
            @RequestAttribute(required = false) Integer storeId,
            HttpServletResponse response,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String businessType,
            @RequestParam(required = false) String startTime,
            @RequestParam(required = false) String endTime
    ) throws IOException {
        // 先获取统计数据
        Map<String, BigDecimal> statistics = financeService.getStatistics(storeId, startTime, endTime);
        
        // 获取财务记录数据
        Page<FinanceRecord> page = financeService.getPage(1, Integer.MAX_VALUE, storeId, type, businessType, startTime, endTime);
        List<FinanceExportVO> exportData = page.getRecords().stream().map(record -> {
            FinanceExportVO vo = new FinanceExportVO();
            vo.setRecordNumber(String.valueOf(record.getId()));
            vo.setType("INCOME".equals(record.getType()) ? "收入" : "支出");
            vo.setBusinessType(getBusinessTypeName(record.getBusinessType()));
            vo.setAmount(record.getAmount() != null ? record.getAmount().toString() : "0");
            vo.setOrderId(record.getOrderId() != null ? record.getOrderId().toString() : "");
            if (record.getCreatedAt() != null) {
                vo.setCreatedAt(record.getCreatedAt().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
            }
            vo.setDescription(record.getDescription());
            return vo;
        }).toList();

        // 先创建统计概览数据
        List<FinanceExportVO> summaryData = new java.util.ArrayList<>();
        FinanceExportVO summaryTitle = new FinanceExportVO();
        summaryTitle.setRecordNumber("===== 财务概览 =====");
        summaryTitle.setType("");
        summaryTitle.setBusinessType("");
        summaryTitle.setAmount("");
        summaryTitle.setOrderId("");
        summaryTitle.setCreatedAt("");
        summaryTitle.setDescription("");
        summaryData.add(summaryTitle);

        FinanceExportVO incomeSummary = new FinanceExportVO();
        incomeSummary.setRecordNumber("总收入");
        incomeSummary.setType("");
        incomeSummary.setBusinessType("");
        incomeSummary.setAmount(statistics.get("totalIncome") != null ? statistics.get("totalIncome").toString() : "0");
        incomeSummary.setOrderId("");
        incomeSummary.setCreatedAt("");
        incomeSummary.setDescription("");
        summaryData.add(incomeSummary);

        FinanceExportVO expenseSummary = new FinanceExportVO();
        expenseSummary.setRecordNumber("总支出");
        expenseSummary.setType("");
        expenseSummary.setBusinessType("");
        expenseSummary.setAmount(statistics.get("totalExpense") != null ? statistics.get("totalExpense").toString() : "0");
        expenseSummary.setOrderId("");
        expenseSummary.setCreatedAt("");
        expenseSummary.setDescription("");
        summaryData.add(expenseSummary);

        FinanceExportVO profitSummary = new FinanceExportVO();
        profitSummary.setRecordNumber("净利润");
        profitSummary.setType("");
        profitSummary.setBusinessType("");
        profitSummary.setAmount(statistics.get("profit") != null ? statistics.get("profit").toString() : "0");
        profitSummary.setOrderId("");
        profitSummary.setCreatedAt("");
        profitSummary.setDescription("");
        summaryData.add(profitSummary);

        FinanceExportVO separator = new FinanceExportVO();
        separator.setRecordNumber("===== 明细记录 =====");
        separator.setType("");
        separator.setBusinessType("");
        separator.setAmount("");
        separator.setOrderId("");
        separator.setCreatedAt("");
        separator.setDescription("");
        summaryData.add(separator);

        // 合并数据
        summaryData.addAll(exportData);

        String fileName = "财务记录_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        ExcelExportUtil.export(fileName, "财务记录", summaryData, FinanceExportVO.class);
    }

    private String getBusinessTypeName(String businessType) {
        java.util.Map<String, String> map = new java.util.HashMap<>();
        map.put("MAINTENANCE_FEE", "维修工时费");
        map.put("PART_SALE", "配件销售收入");
        map.put("PART_PURCHASE", "配件采购");
        return map.getOrDefault(businessType, businessType != null ? businessType : "");
    }
}