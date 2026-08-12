package com.repair.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.repair.entity.Account;
import com.repair.exception.BusinessException;
import com.repair.mapper.AccountMapper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class AccountService extends ServiceImpl<AccountMapper, Account> {

    //分页查询
    public Page<Account> getPage(int current, int size, Integer storeId, String keyword, boolean isSuperUser) {
        Page<Account> page = new Page<>(current, size);
        LambdaQueryWrapper<Account> wrapper = new LambdaQueryWrapper<>();

        if (storeId != null) {
            wrapper.eq(Account::getStoreId, storeId);
        }

        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(Account::getUsername, keyword)
                    .or()
                    .like(Account::getName, keyword)
                    .or()
                    .like(Account::getPhone, keyword));
        }

        // 超级管理员只能看到所有门店的店长，看不到普通员工
        if (isSuperUser) {
            wrapper.eq(Account::getRole, "OWNER");
        }

        return page(page, wrapper);
    }

    //新增员工
    @Override
    public boolean save(Account entity) {
        validateAccount(entity);
        checkUsernameExist(entity.getUsername());
        return super.save(entity);
    }

    //修改员工
    @Override
    public boolean updateById(Account entity) {
        validateAccount(entity);

        if (entity.getUsername() != null) {
            Account exist = lambdaQuery()
                    .eq(Account::getUsername, entity.getUsername())
                    .ne(Account::getId, entity.getId())
                    .one();
            if (exist != null) {
                throw new BusinessException("用户名已存在");
            }
        }

        return super.updateById(entity);
    }

    //数据校验
    private void validateAccount(Account entity) {
        if (entity.getStoreId() == null) {
            throw new BusinessException("门店ID不能为空");
        }
        if (!StringUtils.hasText(entity.getUsername())) {
            throw new BusinessException("用户名不能为空");
        }
        if (!StringUtils.hasText(entity.getPassword())) {
            throw new BusinessException("密码不能为空");
        }
    }

    //唯一性检查
    private void checkUsernameExist(String username) {
        Account exist = lambdaQuery()
                .eq(Account::getUsername, username)
                .one();
        if (exist != null) {
            throw new BusinessException("用户名已存在");
        }
    }

    //重置密码
    public void resetPassword(Integer targetId, Integer operatorId, String operatorRole, Integer operatorStoreId) {
        Account targetAccount = getById(targetId);
        if (targetAccount == null) {
            throw new BusinessException("账户不存在");
        }

        // 超级管理员（userId == 999999）可以重置任何店长的密码
        boolean isSuperUser = operatorId.equals(999999);
        if (isSuperUser) {
            // 超级管理员只能重置店长的密码
            if (!"OWNER".equals(targetAccount.getRole())) {
                throw new BusinessException("超级管理员只能重置店长的密码");
            }
        } else {
            // 非超级管理员（店长）的权限检查
            if (!"OWNER".equals(operatorRole)) {
                throw new BusinessException("只有店长或超级管理员才能重置密码");
            }

            // 店长只能重置自己门店的员工
            if (!targetAccount.getStoreId().equals(operatorStoreId)) {
                throw new BusinessException("无权重置其他门店员工的密码");
            }

            // 店长不能重置自己的密码
            if (targetId.equals(operatorId)) {
                throw new BusinessException("不能重置自己的密码");
            }

            // 店长不能重置其他店长的密码
            if ("OWNER".equals(targetAccount.getRole())) {
                throw new BusinessException("无权重置其他店长的密码");
            }
        }

        // 重置密码为1234
        targetAccount.setPassword("1234");
        updateById(targetAccount);
    }

    //修改自己的密码
    public void changePassword(Integer userId, String oldPassword, String newPassword) {
        Account account = getById(userId);
        if (account == null) {
            throw new BusinessException("账户不存在");
        }

        // 验证旧密码
        if (!account.getPassword().equals(oldPassword)) {
            throw new BusinessException("旧密码不正确");
        }

        // 新密码不能与旧密码相同
        if (newPassword.equals(oldPassword)) {
            throw new BusinessException("新密码不能与旧密码相同");
        }

        // 更新密码
        account.setPassword(newPassword);
        updateById(account);
    }
}
