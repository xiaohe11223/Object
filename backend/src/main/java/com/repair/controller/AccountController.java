package com.repair.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.repair.common.PageResult;
import com.repair.common.Result;
import com.repair.entity.Account;
import com.repair.service.AccountService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController//@Controller + @ResponseBody
//所有方法的 公共路径前缀
@RequestMapping("/accounts")
public class AccountController {

    @Autowired
    private AccountService accountService;

    //分页查询
    @GetMapping("/page")
    public Result<PageResult<Account>> getPage(
            @RequestAttribute Integer userId,
            @RequestAttribute(required = false) Integer storeId,
            @RequestParam(defaultValue = "1") int current,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword) {
        // 超级管理员（userId == 999999）可以查看所有门店的员工
        Integer queryStoreId = userId.equals(999999) ? null : storeId;
        boolean isSuperUser = userId.equals(999999);
        Page<Account> page = accountService.getPage(current, size, queryStoreId, keyword, isSuperUser);
        return Result.success(PageResult.of(page.getTotal(), page.getRecords()));
    }

    //根据 ID 查询单个账户
    @GetMapping("/{id}")
    public Result<Account> getById(
            @RequestAttribute Integer userId,
            @RequestAttribute(required = false) Integer storeId,
            @PathVariable Integer id) {
        Account account = accountService.getById(id);
        if (account == null) {
            return Result.error("账户不存在");
        }
        // 非超级管理员需要校验是否属于当前门店
        if (!userId.equals(999999) && !account.getStoreId().equals(storeId)) {
            return Result.error("无权访问该账户");
        }
        account.setPassword(null);
        return Result.success(account);
    }

    //新增员工
    @PostMapping
    public Result<Void> save(@RequestAttribute Integer userId, @RequestAttribute(required = false) Integer storeId, @Valid @RequestBody Account account) {
        // 超级管理员不能新增员工
        if (userId.equals(999999)) {
            return Result.error("无权操作");
        }
        account.setStoreId(storeId);
        accountService.save(account);
        return Result.success();
    }

    //修改员工
    @PutMapping
    public Result<Void> update(
            @RequestAttribute Integer userId,
            @RequestAttribute(required = false) Integer storeId,
            @RequestAttribute Integer operatorId,
            @Valid @RequestBody Account account) {
        // 超级管理员不能编辑员工
        if (userId.equals(999999)) {
            return Result.error("无权操作");
        }
        if (account.getId() == null) {
            return Result.error("ID不能为空");
        }

        // 校验账户是否存在
        Account existingAccount = accountService.getById(account.getId());
        if (existingAccount == null) {
            return Result.error("账户不存在");
        }

        // 非超级管理员需要校验是否属于当前门店
        if (!userId.equals(999999) && !existingAccount.getStoreId().equals(storeId)) {
            return Result.error("无权修改该账户");
        }

        // 禁止用户禁用自己
        if (account.getId().equals(operatorId) && account.getStatus() != null && account.getStatus() == 0) {
            return Result.error("不能禁用自己");
        }

        accountService.updateById(account);
        return Result.success();
    }

    //删除员工
    @DeleteMapping("/{id}")
    public Result<Void> delete(
            @RequestAttribute Integer userId,
            @RequestAttribute(required = false) Integer storeId,
            @PathVariable Integer id) {
        // 超级管理员不能删除员工
        if (userId.equals(999999)) {
            return Result.error("无权操作");
        }
        Account account = accountService.getById(id);
        if (account == null) {
            return Result.error("账户不存在");
        }
        // 非超级管理员需要校验是否属于当前门店
        if (!userId.equals(999999) && !account.getStoreId().equals(storeId)) {
            return Result.error("无权删除该账户");
        }
        accountService.removeById(id);
        return Result.success();
    }

    //重置密码
    @PostMapping("/{id}/reset-password")
    public Result<Void> resetPassword(
            @RequestAttribute Integer userId,
            @RequestAttribute String role,
            @RequestAttribute(required = false) Integer storeId,
            @PathVariable Integer id) {
        accountService.resetPassword(id, userId, role, storeId);
        return Result.success("密码重置成功，新密码为1234");
    }

    //修改自己的密码
    @PostMapping("/change-password")
    public Result<Void> changePassword(
            @RequestAttribute Integer userId,
            @RequestParam String oldPassword,
            @RequestParam String newPassword) {
        accountService.changePassword(userId, oldPassword, newPassword);
        return Result.success("密码修改成功");
    }
}
