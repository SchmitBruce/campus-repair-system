package com.repair.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.repair.entity.Notification;

import java.util.List;

/**
 * 站内通知服务接口
 */
public interface INotificationService extends IService<Notification> {

    /**
     * 查询指定用户最新的通知列表
     */
    List<Notification> listLatestByUser(Long userId, int limit);

    /**
     * 统计指定用户的未读通知数量
     */
    long countUnread(Long userId);

    /**
     * 标记单条通知已读，通知不存在或不属于该用户时返回 false
     */
    boolean markRead(Long userId, Long notificationId);

    /**
     * 将指定用户的全部未读通知标记为已读
     */
    void markAllRead(Long userId);
}
