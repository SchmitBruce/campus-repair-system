package com.repair.controller;

import com.repair.common.AuthContext;
import com.repair.common.PageResult;
import com.repair.common.RequireRole;
import com.repair.common.Result;
import com.repair.entity.SysUser;
import com.repair.service.ISysUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 用户管理接口 — 列表分页、新增、启用禁用、删除、修改个人资料
 */
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final ISysUserService userService;

    /**
     * GET /api/users — 分页查询用户（支持 role / status / keyword 过滤）
     */
    @RequireRole({"ADMIN"})
    @GetMapping
    public Result<PageResult<SysUser>> page(@RequestParam(defaultValue = "1") int current,
                                            @RequestParam(defaultValue = "10") int size,
                                            @RequestParam(required = false) String role,
                                            @RequestParam(required = false) Integer status,
                                            @RequestParam(required = false) String keyword) {
        // 分页与过滤逻辑统一由 Service 处理
        return Result.success(userService.pageUsers(current, size, role, status, keyword));
    }

    /**
     * POST /api/users — 新增用户（管理员专属，可创建 STUDENT / WORKER / ADMIN 账号）
     */
    @RequireRole({"ADMIN"})
    @PostMapping
    public Result<String> create(@RequestBody SysUser user) {
        try {
            userService.register(user);
            return Result.success("添加成功");
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * PUT /api/users/profile — 修改当前登录用户资料（三端均可操作）
     */
    @PutMapping("/profile")
    public Result<String> updateProfile(@RequestBody Map<String, Object> data) {
        // 身份由鉴权拦截器写入 AuthContext，无需再从请求头重复解析
        Long userId = AuthContext.getUserId();
        userService.updateProfile(userId, data);
        return Result.success("保存成功");
    }

    /**
     * PUT /api/users/{id}/status — 启用 / 禁用用户
     */
    @RequireRole({"ADMIN"})
    @PutMapping("/{id}/status")
    public Result<String> toggleStatus(@PathVariable Long id, @RequestParam Integer status) {
        SysUser user = userService.getById(id);
        if (user == null) {
            return Result.error("用户不存在");
        }
        user.setStatus(status);
        userService.updateById(user);
        return Result.success(status == 1 ? "已启用" : "已禁用");
    }

    /**
     * DELETE /api/users/{id} — 逻辑删除用户
     */
    @RequireRole({"ADMIN"})
    @DeleteMapping("/{id}")
    public Result<String> delete(@PathVariable Long id) {
        userService.removeById(id);
        return Result.success("删除成功");
    }
}
