package com.repair.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.repair.entity.Customer;
import com.repair.entity.Vehicle;
import com.repair.exception.BusinessException;
import com.repair.mapper.CustomerMapper;
import com.repair.mapper.VehicleMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class VehicleService extends ServiceImpl<VehicleMapper, Vehicle> {

    @Autowired
    private CustomerMapper customerMapper;

    //分页查询
    public Page<Vehicle> getPage(int current, int size, Integer customerId, String keyword, Integer storeId) {
        Page<Vehicle> page = new Page<>(current, size);
        LambdaQueryWrapper<Vehicle> wrapper = new LambdaQueryWrapper<>();

        if (customerId != null) {
            wrapper.eq(Vehicle::getCustomerId, customerId);
        }

        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(Vehicle::getPlateNumber, keyword)
                    .or()
                    .like(Vehicle::getBrand, keyword)
                    .or()
                    .like(Vehicle::getModel, keyword));
        }

        // 先查询出所有符合条件的车辆
        Page<Vehicle> tempPage = page(page, wrapper);

        // 通过customerId筛选属于当前门店的车辆
        if (storeId != null && !tempPage.getRecords().isEmpty()) {
            List<Integer> customerIds = tempPage.getRecords().stream()
                    .map(Vehicle::getCustomerId)
                    .distinct()
                    .collect(Collectors.toList());

            // 查询这些客户所属的门店
            List<Customer> customers = customerMapper.selectBatchIds(customerIds);
            List<Integer> validCustomerIds = customers.stream()
                    .filter(c -> c.getStoreId().equals(storeId))
                    .map(Customer::getId)
                    .collect(Collectors.toList());

            // 过滤车辆
            List<Vehicle> filteredRecords = tempPage.getRecords().stream()
                    .filter(v -> validCustomerIds.contains(v.getCustomerId()))
                    .collect(Collectors.toList());

            tempPage.setRecords(filteredRecords);
            tempPage.setTotal((long) filteredRecords.size());
        }

        return tempPage;
    }

    //新增车辆
    @Override
    public boolean save(Vehicle entity) {
        validateVehicle(entity);
        checkPlateNumberExist(entity.getPlateNumber());
        return super.save(entity);
    }

    //修改车辆信息
    @Override
    public boolean updateById(Vehicle entity) {
        if (entity.getPlateNumber() != null) {
            Vehicle exist = lambdaQuery()
                    .eq(Vehicle::getPlateNumber, entity.getPlateNumber())
                    .ne(Vehicle::getId, entity.getId())
                    .one();
            if (exist != null) {
                throw new BusinessException("车牌号已存在");
            }
        }
        return super.updateById(entity);
    }

    //车辆数据的基本校验，确保车辆必须关联客户且有车牌号，防止不完整数据写入数据库（AccountService）
    private void validateVehicle(Vehicle entity) {
        if (entity.getCustomerId() == null) {
            throw new BusinessException("客户ID不能为空");
        }
        if (!StringUtils.hasText(entity.getPlateNumber())) {
            throw new BusinessException("车牌号不能为空");
        }
    }

    //唯一性校验，确保车牌号不重复，避免一辆车被多次登记
    private void checkPlateNumberExist(String plateNumber) {
        Vehicle exist = lambdaQuery()
                .eq(Vehicle::getPlateNumber, plateNumber)
                .one();
        if (exist != null) {
            throw new BusinessException("车牌号已存在");
        }
    }
}
