package com.repair.controller;

import com.repair.common.AuthContext;
import com.repair.common.OrderStatus;
import com.repair.common.Result;
import com.repair.common.PageResult;
import com.repair.common.RequireRole;
import com.repair.entity.RepairOrder;
import com.repair.service.IRepairOrderService;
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

    /**
     * POST /api/orders — 提交报修工单（学生专属）
     */
    @RequireRole({"STUDENT"})
    @PostMapping
    public Result<Long> submit(@RequestBody RepairOrder order) {
        // 报修人始终取当前登录用户，避免请求体伪造 userId
        Long userId = AuthContext.getUserId();
        Long id = orderService.submitOrder(order, userId);
        return Result.success(id);
    }

    /**
     * GET /api/orders — 分页查询工单列表
     * 支持 current/size/status/keyword/userId/workerId
     */
    @GetMapping
    public Result<PageResult<RepairOrder>> list(
            @RequestParam(defaultValue = "1") int current,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) Long workerId) {

        Map<String, Object> params = new HashMap<>();
        params.put("current", current);
        params.put("size", size);
        params.put("status", status);
        params.put("keyword", keyword);
        params.put("userId", userId);
        params.put("workerId", workerId);

        // 身份由鉴权拦截器写入，这里不再解析请求头
        Long currentUserId = AuthContext.getUserId();
        String currentRole = AuthContext.getRole();

        if ("STUDENT".equals(currentRole)) {
            // 学生只能查看自己发起的工单，强制覆盖 userId 防止越权查询
            if (currentUserId == null) {
                return Result.error(403, "未登录或Token无效");
            }
            params.put("userId", currentUserId);
        } else if ("WORKER".equals(currentRole)) {
            // 维修工只看本人负责的工单，以及尚可接单的未指派工单（在 Service 层拼装条件）
            if (currentUserId == null) {
                return Result.error(403, "未登录或Token无效");
            }
            params.put("workerScopeUserId", currentUserId);
        }
        // ADMIN 不限制，可查全量

        PageResult<RepairOrder> result = orderService.pageOrders(params);
        return Result.success(result);
    }

    /**
     * GET /api/orders/{id} — 工单详情（含水平越权校验）
     */
    @GetMapping("/{id}")
    public Result<RepairOrder> detail(@PathVariable Long id) {
        RepairOrder order = orderService.getOrderDetail(id);
        if (!canViewOrder(order, AuthContext.getUserId(), AuthContext.getRole())) {
            return Result.error(403, "无权限查看该工单");
        }
        return Result.success(order);
    }

    /**
     * PUT /api/orders/{id}/accept — 受理工单（管理员专属）
     */
    @RequireRole({"ADMIN"})
    @PutMapping("/{id}/accept")
    public Result<String> accept(@PathVariable Long id) {
        Long operatorId = AuthContext.getUserId();
        orderService.acceptOrder(id, operatorId);
        return Result.success("已受理");
    }

    /**
     * PUT /api/orders/{id}/assign — 派单给维修人员（管理员专属）
     */
    @RequireRole({"ADMIN"})
    @PutMapping("/{id}/assign")
    public Result<String> assign(@PathVariable Long id,
                                 @RequestBody Map<String, Object> body) {
        Long workerId = Long.valueOf(body.get("workerId").toString());
        String method = (String) body.get("method");
        Long operatorId = AuthContext.getUserId();
        orderService.assignWorker(id, workerId, method, operatorId);
        return Result.success("派单成功");
    }

    /**
     * PUT /api/orders/{id}/claim — 维修人员自行接单（维修工专属）
     */
    @RequireRole({"WORKER"})
    @PutMapping("/{id}/claim")
    public Result<String> claim(@PathVariable Long id) {
        Long workerId = AuthContext.getUserId();
        orderService.claimOrder(id, workerId);
        return Result.success("接单成功");
    }

    /**
     * PUT /api/orders/{id}/start — 开始处理（维修工专属）
     */
    @RequireRole({"WORKER"})
    @PutMapping("/{id}/start")
    public Result<String> start(@PathVariable Long id) {
        Long workerId = AuthContext.getUserId();
        orderService.startProcess(id, workerId);
        return Result.success("已开始处理");
    }

    /**
     * PUT /api/orders/{id}/complete — 完成工单（维修工专属）
     */
    @RequireRole({"WORKER"})
    @PutMapping("/{id}/complete")
    public Result<String> complete(@PathVariable Long id,
                                   @RequestBody Map<String, Object> body) {
        Long workerId = AuthContext.getUserId();
        String remark = (String) body.get("remark");
        orderService.completeOrder(id, workerId, remark);
        return Result.success("工单已完成");
    }

    /**
     * PUT /api/orders/{id}/evaluate — 评价工单（学生专属）
     */
    @RequireRole({"STUDENT"})
    @PutMapping("/{id}/evaluate")
    public Result<String> evaluate(@PathVariable Long id,
                                   @RequestBody Map<String, Object> body) {
        Long userId = AuthContext.getUserId();
        Integer score = Integer.valueOf(body.get("score").toString());
        String comment = (String) body.get("comment");
        orderService.evaluateOrder(id, score, comment, userId);
        return Result.success("评价成功");
    }

    /**
     * PUT /api/orders/{id}/cancel — 取消工单（学生本人或管理员）
     */
    @RequireRole({"STUDENT", "ADMIN"})
    @PutMapping("/{id}/cancel")
    public Result<String> cancel(@PathVariable Long id) {
        Long userId = AuthContext.getUserId();
        orderService.cancelOrder(id, userId);
        return Result.success("已取消");
    }

    /**
     * GET /api/orders/ai/classify — AI自动分类（学生报修、管理员后台使用）
     */
    @RequireRole({"STUDENT", "ADMIN"})
    @GetMapping("/ai/classify")
    public Result<Map<String, Object>> aiClassify(@RequestParam String description) {
        Map<String, Object> result = orderService.aiClassify(description);
        return Result.success(result);
    }

    /**
     * GET /api/orders/ai/match — AI推荐维修人员（管理员专属）
     */
    @RequireRole({"ADMIN"})
    @GetMapping("/ai/match")
    public Result<List<Map<String, Object>>> aiMatch(
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Long buildingId) {
        List<Map<String, Object>> workers = orderService.aiMatchWorkers(categoryId, buildingId);
        return Result.success(workers);
    }

    /**
     * 水平越权校验：学生仅限本人工单；维修工限本人负责或尚可接单的未指派工单；管理员放行
     */
    private boolean canViewOrder(RepairOrder order, Long currentUserId, String role) {
        if ("ADMIN".equals(role)) {
            return true;
        }
        if (currentUserId == null || order == null) {
            return false;
        }
        if ("STUDENT".equals(role)) {
            return currentUserId.equals(order.getUserId());
        }
        if ("WORKER".equals(role)) {
            if (currentUserId.equals(order.getWorkerId())) {
                return true;
            }
            // 未指派的待受理/已受理工单允许维修工查看，便于接单
            Integer status = order.getStatus();
            return order.getWorkerId() == null && status != null
                    && (status == OrderStatus.PENDING.getCode() || status == OrderStatus.ACCEPTED.getCode());
        }
        return false;
    }
}
