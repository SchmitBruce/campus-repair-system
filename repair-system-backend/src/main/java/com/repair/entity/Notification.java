package com.repair.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 消息通知 - 对应 notification 表
 */
@Data
@TableName("notification")
public class Notification {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    /** ORDER_CREATED / ORDER_ASSIGNED / STATUS_CHANGED / EVALUATION */
    private String type;

    private String title;

    private String content;

    /** 0-未读 1-已读 */
    private Integer isRead;

    private Long relatedOrderId;

    private LocalDateTime createTime;
}
