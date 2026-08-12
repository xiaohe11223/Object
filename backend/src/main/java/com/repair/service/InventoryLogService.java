package com.repair.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.repair.entity.InventoryLog;
import com.repair.entity.Part;
import com.repair.mapper.InventoryLogMapper;
import com.repair.vo.InventoryLogVO;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class InventoryLogService extends ServiceImpl<InventoryLogMapper, InventoryLog> {

    @Autowired
    private PartService partService;

    //分页查询并转换为VO
    public Page<InventoryLogVO> getPage(int current, int size, Integer partId, String changeType, String startTime, String endTime, Integer storeId) {
        Page<InventoryLog> page = new Page<>(current, size);
        LambdaQueryWrapper<InventoryLog> wrapper = new LambdaQueryWrapper<>();

        if (partId != null) {
            wrapper.eq(InventoryLog::getPartId, partId);
        }

        // 变动类型筛选
        if (StringUtils.isNotBlank(changeType)) {
            wrapper.eq(InventoryLog::getChangeType, changeType);
        }

        // 日期范围筛选
        if (StringUtils.isNotBlank(startTime) && StringUtils.isNotBlank(endTime)) {
            wrapper.between(InventoryLog::getCreatedAt, startTime.trim(), endTime.trim());
        }

        wrapper.orderByDesc(InventoryLog::getId);

        page = this.page(page, wrapper);//筛选功能异常问题已解决

        // 通过partId筛选属于当前门店的配件
        if (storeId != null && !page.getRecords().isEmpty()) {
            List<Integer> partIds = page.getRecords().stream()
                    .map(InventoryLog::getPartId)
                    .distinct()
                    .collect(Collectors.toList());

            // 查询这些配件所属的门店
            List<Part> parts = partService.listByIds(partIds);
            List<Integer> validPartIds = parts.stream()
                    .filter(p -> p.getStoreId().equals(storeId))
                    .map(Part::getId)
                    .collect(Collectors.toList());

            // 过滤库存记录
            List<InventoryLog> filteredRecords = page.getRecords().stream()
                    .filter(log -> validPartIds.contains(log.getPartId()))
                    .collect(Collectors.toList());

            page.setRecords(filteredRecords);
            page.setTotal((long) filteredRecords.size());
        }

        Page<InventoryLogVO> resultPage = new Page<>(page.getCurrent(), page.getSize());
        resultPage.setTotal(page.getTotal());

        resultPage.setRecords(page.getRecords().stream()
                .map(this::convertToVO)
                .toList());

        return resultPage;
    }

    //实体转VO
    private InventoryLogVO convertToVO(InventoryLog log) {
        InventoryLogVO vo = new InventoryLogVO();
        vo.setId(log.getId());
        vo.setPartId(log.getPartId());
        vo.setChangeType(log.getChangeType());
        vo.setQuantity(log.getQuantity());
        vo.setBeforeStock(log.getBeforeStock());
        vo.setAfterStock(log.getAfterStock());
        vo.setRelatedNo(log.getRelatedNo());
        vo.setCreatedAt(log.getCreatedAt());
        vo.setRemark(log.getRemark());

        if (log.getPartId() != null) {
            Part part = partService.getById(log.getPartId());
            if (part != null) {
                vo.setPartName(part.getName());
            }
        }

        return vo;
    }
}
