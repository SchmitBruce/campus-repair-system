package com.repair.controller;

import com.repair.common.Result;
import com.repair.entity.Notification;
import com.repair.service.INotificationService;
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

    /** 通知列表最多返回条数 */
    private static final int LATEST_LIMIT = 50;

    private final INotificationService notificationService;
    private final JwtUtil jwtUtil;

    /**
     * GET /api/notifications — 当前用户的通知列表（最新 50 条）
     */
    @GetMapping
    public Result<List<Notification>> list(
            @RequestHeader(value = "Authorization", defaultValue = "") String authHeader) {
        Long userId = jwtUtil.extractUserId(authHeader);
        return Result.success(notificationService.listLatestByUser(userId, LATEST_LIMIT));
    }

    /**
     * GET /api/notifications/unread-count — 未读数量
     */
    @GetMapping("/unread-count")
    public Result<Map<String, Object>> unreadCount(
            @RequestHeader(value = "Authorization", defaultValue = "") String authHeader) {
        Long userId = jwtUtil.extractUserId(authHeader);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("count", notificationService.countUnread(userId));
        return Result.success(data);
    }

    /**
     * PUT /api/notifications/{id}/read — 标记单条已读
     */
    @PutMapping("/{id}/read")
    public Result<String> markRead(@PathVariable Long id,
                                   @RequestHeader(value = "Authorization", defaultValue = "") String authHeader) {
        Long userId = jwtUtil.extractUserId(authHeader);
        if (!notificationService.markRead(userId, id)) {
            return Result.error("通知不存在");
        }
        return Result.success("已读");
    }

    /**
     * PUT /api/notifications/read-all — 全部标为已读
     */
    @PutMapping("/read-all")
    public Result<String> markAllRead(
            @RequestHeader(value = "Authorization", defaultValue = "") String authHeader) {
        Long userId = jwtUtil.extractUserId(authHeader);
        notificationService.markAllRead(userId);
        return Result.success("全部已读");
    }
}
