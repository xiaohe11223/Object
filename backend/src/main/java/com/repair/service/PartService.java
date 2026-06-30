package com.repair.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.repair.entity.InventoryLog;
import com.repair.entity.Order;
import com.repair.entity.OrderPart;
import com.repair.entity.Part;
import com.repair.exception.BusinessException;
import com.repair.mapper.InventoryLogMapper;
import com.repair.mapper.OrderMapper;
import com.repair.mapper.OrderPartMapper;
import com.repair.mapper.PartMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class PartService extends ServiceImpl<PartMapper, Part> {

    @Autowired
    private InventoryLogMapper inventoryLogMapper;

    @Autowired
    private OrderMapper orderMapper;

    @Autowired
    private OrderPartMapper orderPartMapper;

    @Autowired
    private FinanceService financeService;

    @Autowired
    private WebSocketService webSocketService;

    //分页查询
    public Page<Part> getPage(int current, int size, Integer storeId, String keyword) {
        Page<Part> page = new Page<>(current, size);
        LambdaQueryWrapper<Part> wrapper = new LambdaQueryWrapper<>();

        if (storeId != null) {
            wrapper.eq(Part::getStoreId, storeId);
        }

        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(Part::getName, keyword)
                    .or()
                    .like(Part::getSpecification, keyword));
        }

        return page(page, wrapper);
    }

    //新增配件
    @Override
    @Transactional
    public boolean save(Part entity) {
        validatePart(entity);

        // 保存配件
        boolean result = super.save(entity);

        // 如果有初始库存，计算成本并记录财务支出
        if (entity.getStock() != null && entity.getStock() > 0 && entity.getCostPrice() != null) {
            java.math.BigDecimal totalCost = entity.getCostPrice()
                    .multiply(new java.math.BigDecimal(entity.getStock()));
            financeService.addExpense(entity.getStoreId(), totalCost,
                    "新增配件：" + entity.getName() + "，数量：" + entity.getStock(),
                    "PART_PURCHASE");
        }

        return result;
    }

    //修改配件
    @Override
    @Transactional
    public boolean updateById(Part entity) {
        Part oldPart = getById(entity.getId());
        if (oldPart == null) {
            throw new BusinessException("配件不存在");
        }

        if (entity.getName() != null && entity.getName().isEmpty()) {
            throw new BusinessException("配件名称不能为空");
        }

        boolean result = super.updateById(entity);

        if (entity.getStock() != null && !entity.getStock().equals(oldPart.getStock())) {
            recordInventoryLog(entity.getId(), "UPDATE", entity.getStock() - oldPart.getStock(),
                    oldPart.getStock(), entity.getStock(), null, null);
        }

        return result;
    }

    @Transactional
    public void updateStock(Integer partId, int quantity, String changeType, String remark, String relatedNo) {
        Part part = getById(partId);
        if (part == null) {
            throw new BusinessException("配件不存在");
        }

        int beforeStock = part.getStock();
        int afterStock = beforeStock + quantity;

        if (afterStock < 0) {
            throw new BusinessException("库存不足");
        }

        part.setStock(afterStock);
        updateById(part);

        recordInventoryLog(partId, changeType, quantity, beforeStock, afterStock, remark, relatedNo);
    }

    @Transactional
    public void updateStock(Integer partId, int quantity, String changeType, String remark) {
        updateStock(partId, quantity, changeType, remark, null);
    }

    //配件入库操作
    @Transactional
    public void inbound(Integer partId, int quantity, String remark) {
        if (quantity <= 0) {
            throw new BusinessException("入库数量必须大于0");
        }

        Part part = getById(partId);
        if (part == null) {
            throw new BusinessException("配件不存在");
        }

        int beforeStock = part.getStock();
        int afterStock = beforeStock + quantity;

        part.setStock(afterStock);
        updateById(part);

        // 记录库存变动记录
        recordInventoryLog(partId, "IN", quantity, beforeStock, afterStock, remark, null);

        // 计算成本并记录财务支出
        java.math.BigDecimal totalCost = part.getCostPrice()
                .multiply(new java.math.BigDecimal(quantity));
        financeService.addExpense(part.getStoreId(), totalCost,
                "配件入库：" + part.getName() + "，数量：" + quantity + (remark != null ? "，备注：" + remark : ""),
                "PART_PURCHASE");
    }

    //配件出库操作
    @Transactional
    public void outbound(Integer partId, int quantity, String remark) {
        if (quantity <= 0) {
            throw new BusinessException("出库数量必须大于0");
        }

        Part part = getById(partId);
        if (part == null) {
            throw new BusinessException("配件不存在");
        }

        int beforeStock = part.getStock();
        int afterStock = beforeStock - quantity;

        if (afterStock < 0) {
            throw new BusinessException("库存不足，当前库存：" + beforeStock);
        }

        part.setStock(afterStock);
        updateById(part);

        // 记录库存变动记录
        recordInventoryLog(partId, "OUT", -quantity, beforeStock, afterStock, remark, null);

        // 计算收入并记录财务收入
        java.math.BigDecimal totalRevenue = part.getPrice()
                .multiply(new java.math.BigDecimal(quantity));
        financeService.addIncome(part.getStoreId(), totalRevenue, null,
                "配件出库：" + part.getName() + "，数量：" + quantity + (remark != null ? "，备注：" + remark : ""),
                "PART_SALE");
    }

    //防御性校验方法，确保存入数据库的配件数据符合业务规则
    private void validatePart(Part entity) {
        if (entity.getStoreId() == null) {
            throw new BusinessException("门店ID不能为空");
        }
        if (!StringUtils.hasText(entity.getName())) {
            throw new BusinessException("配件名称不能为空");
        }
        if (entity.getPrice() == null || entity.getPrice().compareTo(java.math.BigDecimal.ZERO) <= 0) {
            throw new BusinessException("销售价格必须大于0");
        }
        if (entity.getCostPrice() == null || entity.getCostPrice().compareTo(java.math.BigDecimal.ZERO) < 0) {
            throw new BusinessException("成本价格不能为负数");
        }
        if (entity.getStock() == null || entity.getStock() < 0) {
            throw new BusinessException("库存不能为负数");
        }
        if (entity.getMinStock() == null || entity.getMinStock() < 0) {
            throw new BusinessException("最低库存不能为负数");
        }
    }

    //记录库存变更日志
    private void recordInventoryLog(Integer partId, String changeType, int quantity,
                                   int beforeStock, int afterStock, String remark, String relatedNo) {
        InventoryLog log = new InventoryLog();
        log.setPartId(partId);
        log.setChangeType(changeType);
        log.setQuantity(quantity);
        log.setBeforeStock(beforeStock);
        log.setAfterStock(afterStock);
        log.setRemark(remark);
        log.setRelatedNo(relatedNo);
        inventoryLogMapper.insert(log);
    }

    //获取最低库存
    public List<Part> getLowStockParts(Integer storeId) {
        LambdaQueryWrapper<Part> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Part::getStoreId, storeId)
                .apply("stock <= min_stock");
        List<Part> lowStockParts = list(wrapper);

        // 发送WebSocket通知给老板（如果有库存预警配件）
        if (lowStockParts != null && !lowStockParts.isEmpty()) {
            List<String> partNames = lowStockParts.stream()
                    .map(Part::getName)
                    .collect(Collectors.toList());
            webSocketService.sendStockAlertNotification(partNames);
        }

        return lowStockParts;
    }

    //配件消耗排行
    public List<Map<String, Object>> getPartsConsumption(Integer storeId, int top) {
        // 获取该门店的所有配件
        List<Part> parts = list(new LambdaQueryWrapper<Part>().eq(Part::getStoreId, storeId));
        Map<Integer, String> partNameMap = parts.stream()
                .collect(Collectors.toMap(Part::getId, Part::getName));
        Set<Integer> storePartIds = parts.stream()
                .map(Part::getId)
                .collect(Collectors.toSet());

        // 统计每个配件的消耗总量（只统计本店已完成订单）
        Map<Integer, Long> consumptionMap = new HashMap<>();

        // 获取所有订单配件记录
        List<OrderPart> allOrderParts = orderPartMapper.selectList(null);

        // 筛选属于该门店且对应订单状态为已完成的配件
        for (OrderPart op : allOrderParts) {
            // 先检查配件是否属于该门店
            if (!storePartIds.contains(op.getPartId())) {
                continue;
            }

            // 检查订单状态是否为已完成
            Order order = orderMapper.selectById(op.getOrderId());
            if (order != null && "COMPLETED".equals(order.getStatus())) {
                consumptionMap.put(op.getPartId(),
                        consumptionMap.getOrDefault(op.getPartId(), 0L) + op.getQuantity());
            }
        }

        // 转换为结果列表并排序
        return consumptionMap.entrySet().stream()
                .map(entry -> {
                    Map<String, Object> item = new HashMap<>();
                    item.put("name", partNameMap.getOrDefault(entry.getKey(), "未知配件"));
                    item.put("count", entry.getValue());
                    return item;
                })
                .sorted((a, b) -> Long.compare((Long) b.get("count"), (Long) a.get("count")))
                .limit(top)
                .collect(Collectors.toList());
    }

    /**
     * 根据门店ID获取所有配件
     */
    public List<Part> listByStoreId(Integer storeId) {
        LambdaQueryWrapper<Part> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Part::getStoreId, storeId);
        return list(wrapper);
    }

    /**
     * 根据关键词搜索配件
     */
    public List<Part> listByKeyword(String keyword) {
        LambdaQueryWrapper<Part> wrapper = new LambdaQueryWrapper<>();
        wrapper.like(Part::getName, keyword)
               .or()
               .like(Part::getSpecification, keyword);
        return list(wrapper);
    }

}