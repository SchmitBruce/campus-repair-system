package com.repair.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.repair.entity.Notification;
import com.repair.mapper.NotificationMapper;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 站内通知服务实现
 */
@Service
public class NotificationServiceImpl extends ServiceImpl<NotificationMapper, Notification>
        implements INotificationService {

    @Override
    public List<Notification> listLatestByUser(Long userId, int limit) {
        return this.list(new LambdaQueryWrapper<Notification>()
                .eq(Notification::getUserId, userId)
                .orderByDesc(Notification::getCreateTime)
                .last("limit " + limit));
    }

    @Override
    public long countUnread(Long userId) {
        return this.count(new LambdaQueryWrapper<Notification>()
                .eq(Notification::getUserId, userId)
                .eq(Notification::getIsRead, 0));
    }

    @Override
    public boolean markRead(Long userId, Long notificationId) {
        Notification notification = this.getById(notificationId);
        // 仅允许操作本人的通知
        if (notification == null || !userId.equals(notification.getUserId())) {
            return false;
        }
        notification.setIsRead(1);
        this.updateById(notification);
        return true;
    }

    @Override
    public void markAllRead(Long userId) {
        this.update(new LambdaUpdateWrapper<Notification>()
                .eq(Notification::getUserId, userId)
                .eq(Notification::getIsRead, 0)
                .set(Notification::getIsRead, 1));
    }
}
