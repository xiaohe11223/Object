package com.repair.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.repair.common.PageResult;
import com.repair.common.Result;
import com.repair.entity.Customer;
import com.repair.entity.Vehicle;
import com.repair.service.CustomerService;
import com.repair.service.VehicleService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/vehicles")
public class VehicleController {

    @Autowired
    private VehicleService vehicleService;

    @Autowired
    private CustomerService customerService;

    //分页查询
    @GetMapping("/page")
    public Result<PageResult<Vehicle>> getPage(
            @RequestAttribute Integer storeId,
            @RequestParam(defaultValue = "1") int current,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) Integer customerId,
            @RequestParam(required = false) String keyword
    ) {
        Page<Vehicle> page = vehicleService.getPage(current, size, customerId, keyword, storeId);
        return Result.success(PageResult.of(page.getTotal(), page.getRecords()));
    }

    //根据id查询车辆
    @GetMapping("/{id}")
    public Result<Vehicle> getById(@RequestAttribute Integer storeId, @PathVariable Integer id) {
        Vehicle vehicle = vehicleService.getById(id);
        if (vehicle == null) {
            return Result.error("车辆不存在");
        }
        // 校验所属客户是否属于当前门店
        Customer customer = customerService.getById(vehicle.getCustomerId());
        if (customer == null || !customer.getStoreId().equals(storeId)) {
            return Result.error("无权访问该车辆");
        }
        return Result.success(vehicle);
    }

    //新增车辆
    @PostMapping
    public Result<Void> save(@RequestAttribute Integer storeId, @Valid @RequestBody Vehicle vehicle) {
        // 校验所属客户是否属于当前门店
        Customer customer = customerService.getById(vehicle.getCustomerId());
        if (customer == null || !customer.getStoreId().equals(storeId)) {
            return Result.error("所属客户不属于当前门店");
        }
        vehicleService.save(vehicle);
        return Result.success();
    }

    //修改车辆
    @PutMapping
    public Result<Void> update(@RequestAttribute Integer storeId, @Valid @RequestBody Vehicle vehicle) {
        if (vehicle.getId() == null) {
            return Result.error("ID不能为空");
        }

        // 校验所属客户是否属于当前门店
        Customer customer = customerService.getById(vehicle.getCustomerId());
        if (customer == null || !customer.getStoreId().equals(storeId)) {
            return Result.error("所属客户不属于当前门店");
        }

        vehicleService.updateById(vehicle);
        return Result.success();
    }

    //删除车辆
    @DeleteMapping("/{id}")
    public Result<Void> delete(@RequestAttribute Integer storeId, @PathVariable Integer id) {
        Vehicle vehicle = vehicleService.getById(id);
        if (vehicle == null) {
            return Result.error("车辆不存在");
        }
        // 校验所属客户是否属于当前门店
        Customer customer = customerService.getById(vehicle.getCustomerId());
        if (customer == null || !customer.getStoreId().equals(storeId)) {
            return Result.error("无权删除该车辆");
        }
        vehicleService.removeById(id);
        return Result.success();
    }
}
