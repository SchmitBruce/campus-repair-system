package com.repair.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.repair.entity.RepairCategory;
import org.apache.ibatis.annotations.Mapper;

/**
 * 维修分类 Mapper
 */
@Mapper
public interface RepairCategoryMapper extends BaseMapper<RepairCategory> {
}

