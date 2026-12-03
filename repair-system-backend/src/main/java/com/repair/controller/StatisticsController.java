package com.repair.controller;

import com.repair.common.Result;
import com.repair.service.IStatisticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 统计报表接口
 * GET /api/statistics/overview — 一次性返回大屏/报表所需的全部聚合数据
 */
@RestController
@RequestMapping("/api/statistics")
@RequiredArgsConstructor
public class StatisticsController {

    private final IStatisticsService statisticsService;

    /**
     * GET /api/statistics/overview — 工作台/统计页聚合数据。
     * 学生、维修工的工作台也需要统计卡片，故此处仅要求登录，不加 @RequireRole({"ADMIN"})。
     */
    @GetMapping("/overview")
    public Result<Map<String, Object>> overview() {
        return Result.success(statisticsService.getOverview());
    }
}
