package com.repair.service;

import java.util.List;
import java.util.Map;

/**
 * AI 调度服务接口：负责工单智能分类与维修人员负载匹配。
 */
public interface IAiDispatchService {

    /**
     * AI 自动分类（优先调用外部 AI 服务，不可用时降级为内置关键词规则）
     *
     * @param description 报修问题描述
     * @return 包含 category、confidence 的分类结果
     */
    Map<String, Object> classify(String description);

    /**
     * 根据维修工当前负载推荐维修人员，按匹配得分降序排列
     *
     * @param categoryId 报修分类 ID（预留，当前按负载排序）
     * @param buildingId 楼栋 ID（预留，当前按负载排序）
     * @return 维修人员负载与得分列表
     */
    List<Map<String, Object>> matchWorkers(Long categoryId, Long buildingId);
}
