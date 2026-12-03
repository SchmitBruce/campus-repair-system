package com.repair.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.repair.common.PageResult;
import com.repair.entity.RepairOrder;

import java.util.List;
import java.util.Map;

/**
 * 报修工单服务接口
 */
public interface IRepairOrderService extends IService<RepairOrder> {
    /**
     * 提交报修工单（触发AI分类与优先级计算）
     */
    Long submitOrder(RepairOrder order, Long userId);

    /**
     * 分页查询工单列表（支持 userId / workerId / status / keyword 过滤）
     */
    PageResult<RepairOrder> pageOrders(Map<String, Object> params);

    /**
     * 获取工单详情（含关联字段填充）
     */
    RepairOrder getOrderDetail(Long orderId);

    /**
     * 受理工单
     */
    void acceptOrder(Long orderId, Long operatorId);

    /**
     * 接单/派单
     */
    void assignWorker(Long orderId, Long workerId, String method);

    /**
     * 管理员派单/改派，并记录操作人
     */
    void assignWorker(Long orderId, Long workerId, String method, Long operatorId);

    /**
     * 维修人员自行接单（待受理/已受理 → 处理中）
     */
    void claimOrder(Long orderId, Long workerId);

    /**
     * 开始处理
     */
    void startProcess(Long orderId, Long workerId);

    /**
     * 完成工单
     */
    void completeOrder(Long orderId, Long workerId, String remark);

    /**
     * 评价工单
     */
    void evaluateOrder(Long orderId, Integer score, String comment, Long userId);

    /**
     * 取消工单
     */
    void cancelOrder(Long orderId, Long userId);

    /**
     * AI自动分类（调用外部AI服务或内置规则）
     */
    Map<String, Object> aiClassify(String description);

    /**
     * AI智能匹配推荐维修人员
     */
    List<Map<String, Object>> aiMatchWorkers(Long categoryId, Long buildingId);
}
