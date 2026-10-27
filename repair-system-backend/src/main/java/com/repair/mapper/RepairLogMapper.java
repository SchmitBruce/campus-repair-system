package com.repair.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.repair.entity.RepairLog;
import org.apache.ibatis.annotations.Mapper;

/**
 * 工单日志 Mapper
 */
@Mapper
public interface RepairLogMapper extends BaseMapper<RepairLog> {
}
