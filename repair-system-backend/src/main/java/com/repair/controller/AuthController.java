package com.repair.controller;

import com.repair.common.Result;
import com.repair.entity.SysUser;
import com.repair.service.ISysUserService;
import com.repair.util.JwtUtil;
import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * 认证接口 — 登录、注册、获取当前用户
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final ISysUserService userService;
    private final JwtUtil jwtUtil;

    /**
     * POST /api/auth/login
     * 登录 → 返回 { code, data: { token, userInfo } }
     */
    @PostMapping("/login")
    public Result<Map<String, Object>> login(@RequestBody Map<String, String> body) {
        String username = body.get("username");
        String password = body.get("password");

        try {
            String token = userService.login(username, password);
            SysUser user = userService.getOne(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<SysUser>()
                    .eq(SysUser::getUsername, username)
            );
            // 密码字段已标记 WRITE_ONLY，序列化时自动忽略

            Map<String, Object> data = new HashMap<>();
            data.put("token", token);
            data.put("userInfo", user);
            return Result.success(data);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * POST /api/auth/register
     * 公开注册接口，仅允许注册学生或维修人员，防止越权注册管理员
     */
    @PostMapping("/register")
    public Result<String> register(@RequestBody SysUser user) {
        String role = user.getRole();
        if (role == null || role.trim().isEmpty()) {
            // 未指定角色时默认学生
            user.setRole("STUDENT");
        } else if (!"STUDENT".equals(role) && !"WORKER".equals(role)) {
            return Result.error(403, "仅支持注册学生或维修人员账号");
        }
        try {
            userService.register(user);
            return Result.success("注册成功");
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * GET /api/auth/info
     * 根据请求头中的 Token 获取当前用户信息
     */
    @GetMapping("/info")
    public Result<Map<String, Object>> getUserInfo(@RequestHeader(value = "Authorization", defaultValue = "") String authHeader) {
        if (authHeader.isEmpty() || !authHeader.startsWith("Bearer ")) {
            return Result.error(401, "未登录");
        }

        String token = authHeader.substring(7);
        if (!jwtUtil.validateToken(token)) {
            return Result.error(401, "Token无效或已过期");
        }

        Claims claims = jwtUtil.parseToken(token);
        Long userId = Long.valueOf(claims.get("userId").toString());
        SysUser user = userService.getCurrentUser(userId);
        if (user == null) {
            return Result.error(401, "用户不存在");
        }
        // 密码字段已标记 WRITE_ONLY，序列化时自动忽略

        Map<String, Object> data = new HashMap<>();
        data.put("userInfo", user);
        data.put("role", claims.get("role"));
        return Result.success(data);
    }

    /**
     * POST /api/auth/logout
     * 注销（前端删除本地Token即可，服务端可选做黑名单）
     */
    @PostMapping("/logout")
    public Result<String> logout() {
        return Result.success("退出成功");
    }
}
