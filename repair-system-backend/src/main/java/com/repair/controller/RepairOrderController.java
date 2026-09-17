package com.repair.controller;

import com.repair.common.Result;
import com.repair.common.PageResult;
import com.repair.entity.RepairOrder;
import com.repair.service.IRepairOrderService;
import com.repair.util.JwtUtil;
import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 报修工单管理接口
 */
@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class RepairOrderController {

    private final IRepairOrderService orderService;
    private final JwtUtil jwtUtil;

    /**
     * POST /api/orders — 提交报修工单
     */
    @PostMapping
    public Result<Long> submit(@RequestBody RepairOrder order,
                               @RequestHeader(value = "Authorization", defaultValue = "") String authHeader) {
        Long userId = extractUserId(authHeader);
        Long id = orderService.submitOrder(order, userId);
        return Result.success(id);
    }

    /**
     * GET /api/orders — 分页查询工单列表
     */
    @GetMapping
    public Result<PageResult<RepairOrder>> list(
            @RequestParam(defaultValue = "1") int current,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword,
            @RequestHeader(value = "Authorization", defaultValue = "") String authHeader) {

        Map<String, Object> params = new HashMap<>();
        params.put("current", current);
        params.put("size", size);
        params.put("status", status);
        params.put("keyword", keyword);

        PageResult<RepairOrder> result = orderService.pageOrders(params);
        return Result.success(result);
    }

    /**
     * GET /api/orders/{id} — 工单详情
     */
    @GetMapping("/{id}")
    public Result<RepairOrder> detail(@PathVariable Long id) {
        RepairOrder order = orderService.getOrderDetail(id);
        return Result.success(order);
    }

    /**
     * PUT /api/orders/{id}/accept — 受理工单
     */
    @PutMapping("/{id}/accept")
    public Result<Void> accept(@PathVariable Long id,
                               @RequestHeader(value = "Authorization", defaultValue = "") String authHeader) {
        Long operatorId = extractUserId(authHeader);
        orderService.acceptOrder(id, operatorId);
        return Result.success();
    }

    /**
     * PUT /api/orders/{id}/assign — 派单给维修人员
     */
    @PutMapping("/{id}/assign")
    public Result<Void> assign(@PathVariable Long id,
                               @RequestBody Map<String, Object> body,
                               @RequestHeader(value = "Authorization", defaultValue = "") String authHeader) {
        Long workerId = Long.valueOf(body.get("workerId").toString());
        String method = (String) body.get("method");
        orderService.assignWorker(id, workerId, method);
        return Result.success();
    }

    /**
     * PUT /api/orders/{id}/start — 开始处理
     */
    @PutMapping("/{id}/start")
    public Result<Void> start(@PathVariable Long id,
                              @RequestHeader(value = "Authorization", defaultValue = "") String authHeader) {
        Long workerId = extractUserId(authHeader);
        orderService.startProcess(id, workerId);
        return Result.success();
    }

    /**
     * PUT /api/orders/{id}/complete — 完成工单
     */
    @PutMapping("/{id}/complete")
    public Result<Void> complete(@PathVariable Long id,
                                 @RequestBody Map<String, Object> body,
                                 @RequestHeader(value = "Authorization", defaultValue = "") String authHeader) {
        Long workerId = extractUserId(authHeader);
        String remark = (String) body.get("remark");
        orderService.completeOrder(id, workerId, remark);
        return Result.success();
    }

    /**
     * PUT /api/orders/{id}/evaluate — 评价工单
     */
    @PutMapping("/{id}/evaluate")
    public Result<Void> evaluate(@PathVariable Long id,
                                 @RequestBody Map<String, Object> body,
                                 @RequestHeader(value = "Authorization", defaultValue = "") String authHeader) {
        Long userId = extractUserId(authHeader);
        Integer score = Integer.valueOf(body.get("score").toString());
        String comment = (String) body.get("comment");
        orderService.evaluateOrder(id, score, comment, userId);
        return Result.success();
    }

    /**
     * PUT /api/orders/{id}/cancel — 取消工单
     */
    @PutMapping("/{id}/cancel")
    public Result<Void> cancel(@PathVariable Long id,
                               @RequestHeader(value = "Authorization", defaultValue = "") String authHeader) {
        Long userId = extractUserId(authHeader);
        orderService.cancelOrder(id, userId);
        return Result.success();
    }

    /**
     * GET /api/orders/ai/classify — AI自动分类
     */
    @GetMapping("/ai/classify")
    public Result<Map<String, Object>> aiClassify(@RequestParam String description) {
        Map<String, Object> result = orderService.aiClassify(description);
        return Result.success(result);
    }

    /**
     * GET /api/orders/ai/match — AI推荐维修人员
     */
    @GetMapping("/ai/match")
    public Result<List<Map<String, Object>>> aiMatch(
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Long buildingId) {
        List<Map<String, Object>> workers = orderService.aiMatchWorkers(categoryId, buildingId);
        return Result.success(workers);
    }

    /**
     * 从 Authorization Header 提取用户ID
     */
    private Long extractUserId(String authHeader) {
        if (authHeader.isEmpty() || !authHeader.startsWith("Bearer ")) {
            throw new RuntimeException("未提供认证Token");
        }
        return jwtUtil.getUserIdFromToken(authHeader.substring(7));
    }
}

