package com.repair.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.repair.common.PageResult;
import com.repair.common.Result;
import com.repair.entity.Store;
import com.repair.service.StoreService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/stores")
public class StoreController {

    @Autowired
    private StoreService storeService;

    //分页查询
    @GetMapping("/page")
    public Result<PageResult<Store>> getPage(
            @RequestParam(defaultValue = "1") int current,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword
    ) {
        Page<Store> page = storeService.getPage(current, size, keyword);
        return Result.success(PageResult.of(page.getTotal(), page.getRecords()));
    }

    //根据id查询门店
    @GetMapping("/{id}")
    public Result<Store> getById(@PathVariable Integer id) {
        Store store = storeService.getById(id);
        if (store == null) {
            return Result.error("门店不存在");
        }
        return Result.success(store);
    }

    //新增门店
    @PostMapping
    public Result<Void> save(@Valid @RequestBody Store store) {
        storeService.save(store);
        return Result.success();
    }

    //修改门店
    @PutMapping
    public Result<Void> update(@Valid @RequestBody Store store) {
        if (store.getId() == null) {
            return Result.error("ID不能为空");
        }
        storeService.updateById(store);
        return Result.success();
    }

    //删除门店
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Integer id) {
        storeService.removeById(id);
        return Result.success();
    }
}
