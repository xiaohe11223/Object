package com.repair.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.repair.common.PageResult;
import com.repair.common.Result;
import com.repair.entity.Customer;
import com.repair.service.CustomerService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/customers")
public class CustomerController {

    @Autowired
    private CustomerService customerService;

    //分页查询当前店铺下的客户列表
    @GetMapping("/page")
    public Result<PageResult<Customer>> getPage(
            @RequestAttribute(required = false) Integer storeId,
            @RequestParam(defaultValue = "1") int current,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword
    ) {
        Page<Customer> page = customerService.getPage(current, size, storeId, keyword);
        return Result.success(PageResult.of(page.getTotal(), page.getRecords()));
    }

    //查询单个客户
    @GetMapping("/{id}")
    public Result<Customer> getById(@RequestAttribute(required = false) Integer storeId, @PathVariable Integer id) {
        Customer customer = customerService.getById(id);
        if (customer == null) {
            return Result.error("客户不存在");
        }
        // 校验是否属于当前门店（超级管理员storeId为null时跳过校验）
        if (storeId != null && !customer.getStoreId().equals(storeId)) {
            return Result.error("无权访问该客户");
        }
        return Result.success(customer);
    }

    //新增客户
    @PostMapping
    public Result<Void> save(@RequestAttribute(required = false) Integer storeId, @Valid @RequestBody Customer customer) {
        if (storeId == null) {
            return Result.error("超级管理员不能直接新增客户");
        }
        customer.setStoreId(storeId);
        customerService.save(customer);
        return Result.success();
    }

    //修改客户
    @PutMapping
    public Result<Void> update(@RequestAttribute(required = false) Integer storeId, @Valid @RequestBody Customer customer) {
        if (customer.getId() == null) {
            return Result.error("ID不能为空");
        }

        Customer existingCustomer = customerService.getById(customer.getId());
        if (existingCustomer == null) {
            return Result.error("客户不存在");
        }
        if (storeId != null && !existingCustomer.getStoreId().equals(storeId)) {
            return Result.error("无权修改该客户");
        }

        customerService.updateById(customer);
        return Result.success();
    }

    //删除客户
    @DeleteMapping("/{id}")
    public Result<Void> delete(@RequestAttribute(required = false) Integer storeId, @PathVariable Integer id) {
        Customer customer = customerService.getById(id);
        if (customer == null) {
            return Result.error("客户不存在");
        }
        if (storeId != null && !customer.getStoreId().equals(storeId)) {
            return Result.error("无权删除该客户");
        }
        customerService.removeById(id);
        return Result.success();
    }
}
