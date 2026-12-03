package com.repair.service;

import java.util.Map;

/**
 * 统计报表服务接口
 */
public interface IStatisticsService {

    /**
     * 获取大屏/报表所需的全部聚合数据
     */
    Map<String, Object> getOverview();
}
