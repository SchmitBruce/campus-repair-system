package com.repair.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.repair.common.Result;
import com.repair.entity.Notification;
import com.repair.mapper.NotificationMapper;
import com.repair.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 站内通知接口
 */
@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationMapper notificationMapper;
    private final JwtUtil jwtUtil;

    /**
     * GET /api/notifications — 当前用户的通知列表（最新 50 条）
     */
    @GetMapping
    public Result<List<Notification>> list(
            @RequestHeader(value = "Authorization", defaultValue = "") String authHeader) {
        Long userId = extractUserId(authHeader);
        List<Notification> list = notificationMapper.selectList(
                new LambdaQueryWrapper<Notification>()
                        .eq(Notification::getUserId, userId)
                        .orderByDesc(Notification::getCreateTime)
                        .last("limit 50"));
        return Result.success(list);
    }

    /**
     * GET /api/notifications/unread-count — 未读数量
     */
    @GetMapping("/unread-count")
    public Result<Map<String, Object>> unreadCount(
            @RequestHeader(value = "Authorization", defaultValue = "") String authHeader) {
        Long userId = extractUserId(authHeader);
        long count = notificationMapper.selectCount(
                new LambdaQueryWrapper<Notification>()
                        .eq(Notification::getUserId, userId)
                        .eq(Notification::getIsRead, 0));
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("count", count);
        return Result.success(data);
    }

    /**
     * PUT /api/notifications/{id}/read — 标记单条已读
     */
    @PutMapping("/{id}/read")
    public Result<String> markRead(@PathVariable Long id,
                                   @RequestHeader(value = "Authorization", defaultValue = "") String authHeader) {
        Long userId = extractUserId(authHeader);
        Notification n = notificationMapper.selectById(id);
        if (n == null || !userId.equals(n.getUserId())) {
            return Result.error("通知不存在");
        }
        n.setIsRead(1);
        notificationMapper.updateById(n);
        return Result.success("已读");
    }

    /**
     * PUT /api/notifications/read-all — 全部标为已读
     */
    @PutMapping("/read-all")
    public Result<String> markAllRead(
            @RequestHeader(value = "Authorization", defaultValue = "") String authHeader) {
        Long userId = extractUserId(authHeader);
        notificationMapper.update(null,
                new LambdaUpdateWrapper<Notification>()
                        .eq(Notification::getUserId, userId)
                        .eq(Notification::getIsRead, 0)
                        .set(Notification::getIsRead, 1));
        return Result.success("全部已读");
    }

    private Long extractUserId(String authHeader) {
        if (authHeader.isEmpty() || !authHeader.startsWith("Bearer ")) {
            throw new RuntimeException("未提供认证Token");
        }
        return jwtUtil.getUserIdFromToken(authHeader.substring(7));
    }
}
