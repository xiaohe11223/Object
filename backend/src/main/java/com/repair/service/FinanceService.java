package com.repair.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.repair.entity.FinanceRecord;
import com.repair.exception.BusinessException;
import com.repair.mapper.FinanceRecordMapper;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;

@Service
public class FinanceService extends ServiceImpl<FinanceRecordMapper, FinanceRecord> {

    @Autowired
    private DashboardCacheService dashboardCacheService;

    // ---------- 分页查询（完整筛选） ----------
    public Page<FinanceRecord> getPage(int current, int size, Integer storeId, String type, String businessType, String startTime, String endTime) {
        Page<FinanceRecord> page = new Page<>(current, size);
        LambdaQueryWrapper<FinanceRecord> wrapper = new LambdaQueryWrapper<>();

        if (storeId != null) {
            wrapper.eq(FinanceRecord::getStoreId, storeId);
        }
        if (StringUtils.isNotBlank(type)) {
            wrapper.eq(FinanceRecord::getType, type);
        }
        if (StringUtils.isNotBlank(businessType)) {
            wrapper.eq(FinanceRecord::getBusinessType, businessType);
        }
        if (StringUtils.isNotBlank(startTime) && StringUtils.isNotBlank(endTime)) {
            wrapper.between(FinanceRecord::getCreatedAt, startTime, endTime);
        }
        wrapper.orderByDesc(FinanceRecord::getCreatedAt);
        return page(page, wrapper);
    }

    // ---------- 新增收入 ----------
    public void addIncome(Integer storeId, BigDecimal amount, Integer orderId, String description, String businessType) {
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("金额必须大于0");
        }
        FinanceRecord record = new FinanceRecord();
        record.setStoreId(storeId);
        record.setType("INCOME");
        record.setAmount(amount);
        record.setOrderId(orderId);
        record.setDescription(description);
        record.setBusinessType(businessType);   // 注意：前端需传值
        save(record);
        dashboardCacheService.evictAllCache();
    }

    // ---------- 新增支出 ----------
    public void addExpense(Integer storeId, BigDecimal amount, String description, String businessType) {
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("金额必须大于0");
        }
        FinanceRecord record = new FinanceRecord();
        record.setStoreId(storeId);
        record.setType("EXPENSE");
        record.setAmount(amount);
        record.setDescription(description);
        record.setBusinessType(businessType);
        save(record);
        dashboardCacheService.evictAllCache();
    }

    // ---------- 在一段时间内的 总收入、总支出、净利润，通用统计（支持时间范围） ----------
    public Map<String, BigDecimal> getStatistics(Integer storeId, String startTime, String endTime) {
        //条件构造器（空白的筛选条件框）
        LambdaQueryWrapper<FinanceRecord> wrapper = new LambdaQueryWrapper<>();

        //只统计这个门店的数据
        if (storeId != null) {
            wrapper.eq(FinanceRecord::getStoreId, storeId);
        }
        //如果传了开始时间和结束时间（都不为空），就加上条件
        if (StringUtils.isNotBlank(startTime) && StringUtils.isNotBlank(endTime)) {
            wrapper.between(FinanceRecord::getCreatedAt, startTime, endTime);
        }

        //根据加好的条件，去数据库查询所有符合条件的财务记录，返回一个列表
        List<FinanceRecord> list = list(wrapper);

        //核心统计逻辑
        BigDecimal totalIncome = list.stream()
                .filter(r -> "INCOME".equals(r.getType()))//过滤，只留下类型是 "INCOME"（收入）的记录
                .map(FinanceRecord::getAmount)//提取，从每条记录中取出金额（amount 字段）
                .reduce(BigDecimal.ZERO, BigDecimal::add);//累加，从 0 开始，把所有金额加起来。结果就是总收入
        BigDecimal totalExpense = list.stream()
                .filter(r -> "EXPENSE".equals(r.getType()))
                .map(FinanceRecord::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        /**最后返回的result
         * {
         *   "totalIncome": 15000.00,
         *   "totalExpense": 8000.00,
         *   "profit": 7000.00
         * }
         */
        Map<String, BigDecimal> result = new HashMap<>();
        result.put("totalIncome", totalIncome);
        result.put("totalExpense", totalExpense);
        result.put("profit", totalIncome.subtract(totalExpense));
        return result;
    }

    // ---------- 今日收入 ----------
    public BigDecimal getTodayIncome(Integer storeId) {
        LocalDate today = LocalDate.now();
        String start = today.atStartOfDay().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        String end = today.atTime(23, 59, 59).format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        Map<String, BigDecimal> stats = getStatistics(storeId, start, end);
        return stats.get("totalIncome");
    }

    // ---------- 本月收入 ----------
    public BigDecimal getMonthIncome(Integer storeId) {
        LocalDate now = LocalDate.now();
        LocalDate firstDay = now.withDayOfMonth(1);
        LocalDate lastDay = now.withDayOfMonth(now.lengthOfMonth());
        String start = firstDay.atStartOfDay().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        String end = lastDay.atTime(23, 59, 59).format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        Map<String, BigDecimal> stats = getStatistics(storeId, start, end);
        return stats.get("totalIncome");
    }

    // ---------- 收入构成（按业务类型分组，支持时间范围） ----------
    public List<Map<String, Object>> getIncomeChartData(Integer storeId, String startTime, String endTime) {
        LambdaQueryWrapper<FinanceRecord> wrapper = new LambdaQueryWrapper<>();
        if (storeId != null) {
            wrapper.eq(FinanceRecord::getStoreId, storeId);
        }
        wrapper.eq(FinanceRecord::getType, "INCOME")
                .isNotNull(FinanceRecord::getBusinessType);
        if (StringUtils.isNotBlank(startTime) && StringUtils.isNotBlank(endTime)) {
            wrapper.between(FinanceRecord::getCreatedAt, startTime, endTime);
        }
        List<FinanceRecord> list = list(wrapper);
        // 按 businessType 分组求和
        Map<String, BigDecimal> groupMap = list.stream()
                .collect(Collectors.groupingBy(
                        FinanceRecord::getBusinessType,
                        Collectors.mapping(FinanceRecord::getAmount, Collectors.reducing(BigDecimal.ZERO, BigDecimal::add))
                ));
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map.Entry<String, BigDecimal> entry : groupMap.entrySet()) {
            Map<String, Object> item = new HashMap<>();
            item.put("name", getBusinessTypeName(entry.getKey()));
            item.put("amount", entry.getValue());
            result.add(item);
        }
        return result;
    }

    // ---------- 支出构成 ----------
    public List<Map<String, Object>> getExpenseChartData(Integer storeId, String startTime, String endTime) {
        LambdaQueryWrapper<FinanceRecord> wrapper = new LambdaQueryWrapper<>();
        if (storeId != null) {
            wrapper.eq(FinanceRecord::getStoreId, storeId);
        }
        wrapper.eq(FinanceRecord::getType, "EXPENSE")
                .isNotNull(FinanceRecord::getBusinessType);
        if (StringUtils.isNotBlank(startTime) && StringUtils.isNotBlank(endTime)) {
            wrapper.between(FinanceRecord::getCreatedAt, startTime, endTime);
        }
        List<FinanceRecord> list = list(wrapper);
        Map<String, BigDecimal> groupMap = list.stream()
                .collect(Collectors.groupingBy(
                        FinanceRecord::getBusinessType,
                        Collectors.mapping(FinanceRecord::getAmount, Collectors.reducing(BigDecimal.ZERO, BigDecimal::add))
                ));
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map.Entry<String, BigDecimal> entry : groupMap.entrySet()) {
            Map<String, Object> item = new HashMap<>();
            item.put("name", getBusinessTypeName(entry.getKey()));
            item.put("amount", entry.getValue());
            result.add(item);
        }
        return result;
    }

    // 辅助：业务类型中英文映射
    private String getBusinessTypeName(String code) {
        switch (code) {
            case "MAINTENANCE_FEE": return "维修工时费";
            case "PART_SALE": return "配件销售收入";
            case "PART_PURCHASE": return "配件采购";
            case "OTHER": return "其他";
            default: return code;
        }
    }

    // 兼容旧方法（DashboardController使用）
    public BigDecimal getTotalIncome(Integer storeId) {
        return getStatistics(storeId, null, null).getOrDefault("totalIncome", BigDecimal.ZERO);
    }

    public BigDecimal getTotalExpense(Integer storeId) {
        return getStatistics(storeId, null, null).getOrDefault("totalExpense", BigDecimal.ZERO);
    }

    //获取当日营收
    public BigDecimal getIncomeByDate(Integer storeId, LocalDate date) {
        LambdaQueryWrapper<FinanceRecord> wrapper = new LambdaQueryWrapper<>();
        if (storeId != null) {
            wrapper.eq(FinanceRecord::getStoreId, storeId);
        }
        wrapper.eq(FinanceRecord::getType, "INCOME")
                .apply("DATE(created_at) = '" + date.toString() + "'");

        List<FinanceRecord> records = list(wrapper);
        BigDecimal total = BigDecimal.ZERO;
        for (FinanceRecord record : records) {
            total = total.add(record.getAmount());
        }
        return total;
    }
}