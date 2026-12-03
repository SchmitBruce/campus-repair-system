package com.repair.controller;

import com.repair.common.AuthContext;
import com.repair.common.OrderStatus;
import com.repair.common.Result;
import com.repair.entity.RepairLog;
import com.repair.entity.RepairOrder;
import com.repair.service.IRepairOrderService;
import com.repair.service.OrderLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 工单处理记录接口。
 */
@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderLogController {

    private final OrderLogService orderLogService;
    private final IRepairOrderService orderService;

    /**
     * GET /api/orders/{id}/logs — 工单处理记录（含水平越权校验）
     */
    @GetMapping("/{id}/logs")
    public Result<List<RepairLog>> logs(@PathVariable Long id) {
        RepairOrder order = orderService.getOrderDetail(id);
        if (!canViewOrder(order, AuthContext.getUserId(), AuthContext.getRole())) {
            return Result.error(403, "无权限查看该工单");
        }
        return Result.success(orderLogService.getOrderLogs(id));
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
