package com.repair.service;

import com.repair.entity.Notification;
import com.repair.entity.RepairLog;
import com.repair.mapper.NotificationMapper;
import com.repair.mapper.RepairLogMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * 审计服务：统一写工单操作日志与站内通知
 */
@Service
@RequiredArgsConstructor
public class AuditService {

    private final RepairLogMapper repairLogMapper;
    private final NotificationMapper notificationMapper;

    /**
     * 写一条工单操作日志
     */
    public void log(Long orderId, Long operatorId, String action,
                    String oldValue, String newValue, String remark) {
        if (orderId == null) {
            return;
        }
        RepairLog log = new RepairLog();
        log.setOrderId(orderId);
        log.setOperatorId(operatorId);
        log.setAction(action);
        log.setOldValue(oldValue);
        log.setNewValue(newValue);
        log.setRemark(remark);
        log.setCreateTime(LocalDateTime.now());
        repairLogMapper.insert(log);
    }

    /**
     * 发一条站内通知
     */
    public void notify(Long userId, String type, String title, String content, Long relatedOrderId) {
        if (userId == null) {
            return;
        }
        Notification n = new Notification();
        n.setUserId(userId);
        n.setType(type);
        n.setTitle(title);
        n.setContent(content);
        n.setIsRead(0);
        n.setRelatedOrderId(relatedOrderId);
        n.setCreateTime(LocalDateTime.now());
        notificationMapper.insert(n);
    }
}
