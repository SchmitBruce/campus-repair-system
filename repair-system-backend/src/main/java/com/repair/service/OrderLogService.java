package com.repair.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.repair.entity.RepairLog;
import com.repair.entity.SysUser;
import com.repair.mapper.RepairLogMapper;
import com.repair.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 工单处理记录查询服务。
 */
@Service
@RequiredArgsConstructor
public class OrderLogService {

    private final RepairLogMapper repairLogMapper;
    private final SysUserMapper sysUserMapper;

    /**
     * 按时间正序返回工单处理记录，并补齐前端展示字段。
     */
    public List<RepairLog> getOrderLogs(Long orderId) {
        List<RepairLog> logs = repairLogMapper.selectList(
                new LambdaQueryWrapper<RepairLog>()
                        .eq(RepairLog::getOrderId, orderId)
                        .orderByAsc(RepairLog::getCreateTime)
                        .orderByAsc(RepairLog::getId));

        for (RepairLog log : logs) {
            SysUser operator = log.getOperatorId() == null
                    ? null
                    : sysUserMapper.selectById(log.getOperatorId());
            log.setOperatorName(operator == null ? "系统" : operator.getRealName());
            log.setActionLabel(actionLabel(log.getAction()));
        }
        return logs;
    }

    private String actionLabel(String action) {
        if (action == null) {
            return "操作记录";
        }
        switch (action) {
            case "CREATE":
                return "提交报修";
            case "STATUS_CHANGE":
                return "状态变更";
            case "DISPATCH":
                return "接单/派单";
            case "COMMENT":
                return "工单评价";
            case "IMAGE_UPLOAD":
                return "上传图片";
            case "REASSIGN":
                return "工单改派";
            default:
                return action;
        }
    }
}
