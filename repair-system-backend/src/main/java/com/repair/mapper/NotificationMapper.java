package com.repair.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.repair.entity.Notification;
import org.apache.ibatis.annotations.Mapper;

/**
 * 通知消息 Mapper
 */
@Mapper
public interface NotificationMapper extends BaseMapper<Notification> {
}
