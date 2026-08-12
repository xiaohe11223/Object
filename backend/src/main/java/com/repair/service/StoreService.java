package com.repair.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.repair.entity.Store;
import com.repair.exception.BusinessException;
import com.repair.mapper.StoreMapper;
import org.springframework.stereotype.Service;

@Service
public class StoreService extends ServiceImpl<StoreMapper, Store> {

    //分页查询
    public Page<Store> getPage(int current, int size, String keyword) {
        Page<Store> page = new Page<>(current, size);
        LambdaQueryWrapper<Store> wrapper = new LambdaQueryWrapper<>();

        if (keyword != null && !keyword.isEmpty()) {
            wrapper.like(Store::getStoreName, keyword)
                    .or()
                    .like(Store::getPhone, keyword);
        }

        return page(page, wrapper);
    }

    //新增门店
    @Override
    public boolean save(Store entity) {
        if (entity.getStoreName() == null || entity.getStoreName().isEmpty()) {
            throw new BusinessException("门店名称不能为空");
        }
        return super.save(entity);
    }

    //修改门店
    @Override
    public boolean updateById(Store entity) {
        if (entity.getStoreName() == null || entity.getStoreName().isEmpty()) {
            throw new BusinessException("门店名称不能为空");
        }
        return super.updateById(entity);
    }
}
