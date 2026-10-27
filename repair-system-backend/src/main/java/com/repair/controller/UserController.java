package com.repair.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.repair.common.PageResult;
import com.repair.common.Result;
import com.repair.entity.SysUser;
import com.repair.service.ISysUserService;
import com.repair.util.JwtUtil;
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
    private final JwtUtil jwtUtil;

    /**
     * GET /api/users — 分页查询用户（支持 role / status / keyword 过滤）
     */
    @GetMapping
    public Result<PageResult<SysUser>> page(@RequestParam(defaultValue = "1") int current,
                                            @RequestParam(defaultValue = "10") int size,
                                            @RequestParam(required = false) String role,
                                            @RequestParam(required = false) Integer status,
                                            @RequestParam(required = false) String keyword) {
        Page<SysUser> page = new Page<>(current, size);
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();
        if (role != null && !role.isEmpty()) {
            wrapper.eq(SysUser::getRole, role);
        }
        if (status != null) {
            wrapper.eq(SysUser::getStatus, status);
        }
        if (keyword != null && !keyword.isEmpty()) {
            wrapper.and(w -> w.like(SysUser::getUsername, keyword)
                    .or().like(SysUser::getRealName, keyword));
        }
        wrapper.orderByDesc(SysUser::getCreateTime);

        Page<SysUser> result = userService.page(page, wrapper);

        // 不要把密码哈希返回给前端
        for (SysUser u : result.getRecords()) {
            u.setPassword(null);
        }

        return Result.success(PageResult.of(result.getRecords(), result.getTotal(),
                result.getCurrent(), result.getSize()));
    }

    /**
     * POST /api/users — 新增用户（管理员使用，密码会被 BCrypt 加密）
     */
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
     * PUT /api/users/profile — 修改当前登录用户资料
     */
    @PutMapping("/profile")
    public Result<String> updateProfile(@RequestBody Map<String, Object> data,
                                        @RequestHeader(value = "Authorization", defaultValue = "") String authHeader) {
        Long userId = extractUserId(authHeader);
        userService.updateProfile(userId, data);
        return Result.success("保存成功");
    }

    /**
     * PUT /api/users/{id}/status — 启用 / 禁用用户
     */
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
    @DeleteMapping("/{id}")
    public Result<String> delete(@PathVariable Long id) {
        userService.removeById(id);
        return Result.success("删除成功");
    }

    private Long extractUserId(String authHeader) {
        if (authHeader.isEmpty() || !authHeader.startsWith("Bearer ")) {
            throw new RuntimeException("未提供认证Token");
        }
        return jwtUtil.getUserIdFromToken(authHeader.substring(7));
    }
}
