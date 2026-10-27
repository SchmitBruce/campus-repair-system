package com.repair.controller;

import com.repair.common.Result;
import com.repair.entity.RepairLog;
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

    /**
     * GET /api/orders/{id}/logs — 工单处理记录
     */
    @GetMapping("/{id}/logs")
    public Result<List<RepairLog>> logs(@PathVariable Long id) {
        return Result.success(orderLogService.getOrderLogs(id));
    }
}
