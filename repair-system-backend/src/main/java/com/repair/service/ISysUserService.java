package com.repair.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.repair.common.PageResult;
import com.repair.entity.SysUser;

import java.util.Map;

/**
 * 用户服务接口
 */
public interface ISysUserService extends IService<SysUser> {
    /**
     * 登录：用户名+密码 → JWT Token
     */
    String login(String username, String password);

    /**
     * 注册新用户
     */
    void register(SysUser user);

    /**
     * 获取当前用户信息（根据 token）
     */
    SysUser getCurrentUser(Long userId);

    /**
     * 分页查询用户列表（支持 role / status / keyword 过滤）
     */
    PageResult<SysUser> pageUsers(int current, int size, String role, Integer status, String keyword);

    /**
     * 更新用户资料
     */
    void updateProfile(Long userId, Map<String, Object> data);
}

