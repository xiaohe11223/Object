package com.repair.controller;

import com.repair.common.Result;
import com.repair.entity.Part;
import com.repair.service.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;



/**
*提供仪表盘核心统计卡片数据（根据角色返回不同内容）
*提供营收趋势图数据（折线图）
*提供配件消耗排行数据（饼图或柱状图）
*/
@RestController
@RequestMapping("/dashboard")
public class DashboardController {

    @Autowired
    private OrderService orderService;

    @Autowired
    private FinanceService financeService;

    @Autowired
    private CustomerService customerService;

    @Autowired
    private PartService partService;

    @Autowired
    private DashboardCacheService dashboardCacheService;

    //获取概览数据
    @GetMapping("/stats")
    public Result<DashboardStats> getStats(@RequestAttribute(required = false) Integer storeId,
                                           @RequestAttribute String role) {
        String cacheKey = "stats:" + storeId + ":" + role;
        DashboardStats cached = (DashboardStats) dashboardCacheService.get(cacheKey);
        if (cached != null) {
            return Result.success(cached);
        }

        DashboardStats stats = new DashboardStats();
        stats.setRole(role);

        //根据用户角色返回不同的仪表盘卡片数据
        if ("OWNER".equals(role)) {
            stats.setTodayRevenue(financeService.getTodayIncome(storeId));//今日收入
            stats.setPendingOrders(orderService.countPendingOrders(storeId));//待处理的订单数量
            stats.setInProgressOrders(orderService.countInProgressOrders(storeId));//进行中的订单数量
            stats.setLowStockParts(partService.getLowStockParts(storeId));//库存不足的配件列表（含建议采购量）
        } else if ("RECEPTION".equals(role)) {
            // 前台角色和店长角色获取同样的数据
            stats.setTodayRevenue(financeService.getTodayIncome(storeId));
            stats.setPendingOrders(orderService.countPendingOrders(storeId));
            stats.setInProgressOrders(orderService.countInProgressOrders(storeId));
            stats.setLowStockParts(partService.getLowStockParts(storeId));
        } else if ("TECH".equals(role)) {
            stats.setInProgressOrders(orderService.countInProgressOrders(storeId));
            stats.setTodayCompletedOrders(orderService.countTodayCompletedOrders(storeId));//今日完成订单
            stats.setLowStockParts(partService.getLowStockParts(storeId));
        } else if ("FINANCE".equals(role)) {
            stats.setTodayRevenue(financeService.getTodayIncome(storeId));
            stats.setMonthlyProfit(calculateMonthlyProfit(storeId));//本月利润
        }

        dashboardCacheService.set(cacheKey, stats);
        return Result.success(stats);
    }

    //营收趋势接口，返回最近 N 天的每日收入，用于前端画折线图
    @GetMapping("/revenue")
    public Result<Map<String, Object>> getRevenueTrend(
            @RequestParam(defaultValue = "7") int days,
            @RequestAttribute(required = false) Integer storeId) {
        String cacheKey = "revenue:" + storeId + ":" + days;
        Map<String, Object> cached = (Map<String, Object>) dashboardCacheService.get(cacheKey);
        if (cached != null) {
            return Result.success(cached);
        }

        List<String> dates = new ArrayList<>();
        List<BigDecimal> values = new ArrayList<>();

        LocalDate today = LocalDate.now();

        //生成日期列表（格式 MM-dd，如 05-27）
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MM-dd");

        for (int i = days - 1; i >= 0; i--) {
            LocalDate date = today.minusDays(i);
            dates.add(date.format(formatter));

            // 获取当日营收
            BigDecimal revenue = financeService.getIncomeByDate(storeId, date);
            values.add(revenue != null ? revenue : BigDecimal.ZERO);
        }

        Map<String, Object> result = new HashMap<>();
        result.put("dates", dates);
        result.put("values", values);

        dashboardCacheService.set(cacheKey, result);
        return Result.success(result);
    }

    //配件消耗排行接口，获取配件消耗排行Top5
    @GetMapping("/parts-consumption")
    public Result<List<Map<String, Object>>> getPartsConsumption(
            @RequestParam(defaultValue = "5") int top,
            @RequestAttribute(required = false) Integer storeId) {
        String cacheKey = "parts-consumption:" + storeId + ":" + top;
        List<Map<String, Object>> cached = (List<Map<String, Object>>) dashboardCacheService.get(cacheKey);
        if (cached != null) {
            return Result.success(cached);
        }

        List<Map<String, Object>> consumptionList = partService.getPartsConsumption(storeId, top);
        dashboardCacheService.set(cacheKey, consumptionList);
        return Result.success(consumptionList);
    }

    // POJO（普通 Java 对象），定义了仪表盘需要返回的所有字段（配件库存预警）
    public static class DashboardStats {
        private String role;
        private BigDecimal todayRevenue;
        private BigDecimal monthlyProfit;
        private Long pendingOrders;
        private Long inProgressOrders;
        private Long todayCompletedOrders;
        private Long todayNewCustomers;
        private List<Map<String, Object>> recentActivities;
        private List<PartInfo> lowStockParts;

        public String getRole() {
            return role;
        }

        public void setRole(String role) {
            this.role = role;
        }

        public BigDecimal getTodayRevenue() {
            return todayRevenue;
        }

        public void setTodayRevenue(BigDecimal todayRevenue) {
            this.todayRevenue = todayRevenue;
        }

        public Long getPendingOrders() {
            return pendingOrders;
        }

        public void setPendingOrders(Long pendingOrders) {
            this.pendingOrders = pendingOrders;
        }

        public Long getInProgressOrders() {
            return inProgressOrders;
        }

        public void setInProgressOrders(Long inProgressOrders) {
            this.inProgressOrders = inProgressOrders;
        }

        public Long getTodayCompletedOrders() {
            return todayCompletedOrders;
        }

        public void setTodayCompletedOrders(Long todayCompletedOrders) {
            this.todayCompletedOrders = todayCompletedOrders;
        }

        public List<PartInfo> getLowStockParts() {
            return lowStockParts;
        }

        public Long getTodayNewCustomers() {
            return todayNewCustomers;
        }

        public void setTodayNewCustomers(Long todayNewCustomers) {
            this.todayNewCustomers = todayNewCustomers;
        }

        public List<Map<String, Object>> getRecentActivities() {
            return recentActivities;
        }

        public void setRecentActivities(List<Map<String, Object>> recentActivities) {
            this.recentActivities = recentActivities;
        }

        public BigDecimal getMonthlyProfit() {
            return monthlyProfit;
        }

        public void setMonthlyProfit(BigDecimal monthlyProfit) {
            this.monthlyProfit = monthlyProfit;
        }

        public void setLowStockParts(List<Part> parts) {
            this.lowStockParts = parts.stream()
                    .map(p -> {
                        PartInfo info = new PartInfo();
                        info.setId(p.getId());
                        info.setName(p.getName());
                        info.setSpecification(p.getSpecification());
                        info.setPrice(p.getPrice());
                        info.setCostPrice(p.getCostPrice());
                        info.setStock(p.getStock());
                        info.setMinStock(p.getMinStock() != null ? p.getMinStock() : 0);

                        //建议采购量 = 最低库存 * 2 - 当前库存
                        info.setSuggestedPurchaseAmount(info.getMinStock() * 2 - info.getStock());
                        return info;
                    })
                    .toList();
        }
    }

    //数据传输对象，包含了配件的详细信息以及建议采购量 suggestedPurchaseAmount
    public static class PartInfo {
        private Integer id;
        private String name;
        private String specification;
        private BigDecimal price;
        private BigDecimal costPrice;
        private Integer stock;
        private Integer minStock;
        private Integer suggestedPurchaseAmount;

        public Integer getId() {
            return id;
        }

        public void setId(Integer id) {
            this.id = id;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getSpecification() {
            return specification;
        }

        public void setSpecification(String specification) {
            this.specification = specification;
        }

        public BigDecimal getPrice() {
            return price;
        }

        public void setPrice(BigDecimal price) {
            this.price = price;
        }

        public BigDecimal getCostPrice() {
            return costPrice;
        }

        public void setCostPrice(BigDecimal costPrice) {
            this.costPrice = costPrice;
        }

        public Integer getStock() {
            return stock;
        }

        public void setStock(Integer stock) {
            this.stock = stock;
        }

        public Integer getMinStock() {
            return minStock;
        }

        public void setMinStock(Integer minStock) {
            this.minStock = minStock;
        }

        public Integer getSuggestedPurchaseAmount() {
            return suggestedPurchaseAmount;
        }

        public void setSuggestedPurchaseAmount(Integer suggestedPurchaseAmount) {
            this.suggestedPurchaseAmount = suggestedPurchaseAmount;
        }
    }

    //计算月度利润（收入 - 支出）
    private BigDecimal calculateMonthlyProfit(Integer storeId) {
        BigDecimal totalIncome = financeService.getTotalIncome(storeId);
        BigDecimal totalExpense = financeService.getTotalExpense(storeId);
        return totalIncome.subtract(totalExpense);
    }
}
