package com.repair.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 报修工单实体类 - 对应 repair_order 表（核心）
 */
@Data
@TableName("repair_order")
public class RepairOrder {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 工单号 RP202609170001 */
    private String orderNo;

    /** 报修标题 */
    private String title;

    /** 详细描述 */
    private String description;

    /** 报修人ID */
    private Long userId;

    /** 维修分类ID */
    private Long categoryId;

    /** 所在楼栋ID */
    private Long buildingId;

    /** 所在房间ID */
    private Long roomId;

    /** 详细位置描述 */
    private String locationDetail;

    /** AI自动分类 */
    private String aiCategory;

    /** AI置信度 0-1.0 */
    private BigDecimal aiConfidence;

    /** 优先级 1-普通 2-紧急 3-特急 */
    private Integer priorityLevel;

    /** AI提取关键词 JSON */
    private String aiKeywords;

    /** 上报图片URL列表 JSON */
    private String images;

    /** 被指派维修人员ID */
    private Long workerId;

    /** 分配方式 MANUAL人工/AUTO智能/AI_RECOMMENDED推荐 */
    private String dispatchMethod;

    /** 派单备注 */
    private String dispatchRemark;

    /** 状态 0-待受理 1-已受理 2-处理中 3-已完成 4-已评价 5-已取消 */
    private Integer status;

    /** 受理时间 */
    private LocalDateTime acceptTime;

    /** 开始处理时间 */
    private LocalDateTime startTime;

    /** 完成时间 */
    private LocalDateTime completeTime;

    /** 期望完成时间 */
    private LocalDateTime deadline;

    /** 评分 1-5星 */
    private Integer evaluationScore;

    /** 评价内容 */
    private String evaluationComment;

    /** 评价时间 */
    private LocalDateTime evaluateTime;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableLogic
    private Integer deleted;

    // ========== 非数据库字段，用于展示 ==========

    @TableField(exist = false)
    private String userName; // 报修人姓名

    @TableField(exist = false)
    private String categoryName; // 分类名称

    @TableField(exist = false)
    private String buildingName; // 楼栋名称

    @TableField(exist = false)
    private String workerName; // 维修人员姓名

    @TableField(exist = false)
    private String statusLabel; // 状态文字描述
}

