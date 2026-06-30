package com.repair.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.repair.entity.Customer;
import com.repair.exception.BusinessException;
import com.repair.mapper.CustomerMapper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class CustomerService extends ServiceImpl<CustomerMapper, Customer> {

    //分页查询
    public Page<Customer> getPage(int current, int size, Integer storeId, String keyword) {
        //创建一个分页对象
        Page<Customer> page = new Page<>(current, size);
        //条件构造器（装查询条件的盒子）
        LambdaQueryWrapper<Customer> wrapper = new LambdaQueryWrapper<>();

        if (storeId != null) {
            wrapper.eq(Customer::getStoreId, storeId);
        }

        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(Customer::getName, keyword)
                    .or()
                    .like(Customer::getPhone, keyword));
        }

        return page(page, wrapper);
    }

    //新增客户
    @Override
    public boolean save(Customer entity) {
        validateCustomer(entity);
        return super.save(entity);
    }

    //重写 save 方法，修改客户
    @Override
    public boolean updateById(Customer entity) {
        if (entity.getName() != null && entity.getName().isEmpty()) {
            throw new BusinessException("客户姓名不能为空");
        }
        return super.updateById(entity);
    }

    private void validateCustomer(Customer entity) {
        //确保无论从哪条路径调用 Service，都不会存入不完整的客户数据
        if (entity.getStoreId() == null) {
            throw new BusinessException("门店ID不能为空");
        }

        if (!StringUtils.hasText(entity.getName())) {
            throw new BusinessException("客户姓名不能为空");
        }
    }

    //统计门店客户数量
    public Long countCustomers(Integer storeId) {
        LambdaQueryWrapper<Customer> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Customer::getStoreId, storeId);
        return count(wrapper);
    }
}
