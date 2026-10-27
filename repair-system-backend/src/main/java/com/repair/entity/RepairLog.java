package com.repair.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 工单处理日志 - 对应 repair_log 表
 */
@Data
@TableName("repair_log")
public class RepairLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long orderId;

    private Long operatorId;

    /** STATUS_CHANGE / COMMENT / IMAGE_UPLOAD / DISPATCH / REASSIGN / CREATE */
    private String action;

    private String oldValue;

    private String newValue;

    private String remark;

    private String images;

    private LocalDateTime createTime;

    // 非数据库字段：前端展示用
    @TableField(exist = false)
    private String operatorName;

    @TableField(exist = false)
    private String actionLabel;
}
