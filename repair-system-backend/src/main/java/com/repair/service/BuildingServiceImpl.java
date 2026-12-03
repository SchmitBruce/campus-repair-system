package com.repair.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.repair.entity.Building;
import com.repair.mapper.BuildingMapper;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 楼栋服务实现
 */
@Service
public class BuildingServiceImpl extends ServiceImpl<BuildingMapper, Building>
        implements IBuildingService {

    @Override
    public List<Building> listBuildings(Integer status) {
        LambdaQueryWrapper<Building> wrapper = new LambdaQueryWrapper<>();
        if (status != null) {
            wrapper.eq(Building::getStatus, status);
        }
        wrapper.orderByAsc(Building::getSortOrder).orderByAsc(Building::getId);
        return this.list(wrapper);
    }

    @Override
    public Building getBuilding(Long id) {
        return this.getById(id);
    }

    @Override
    public Long createBuilding(Building building) {
        // 未指定状态与排序号时给出默认值
        if (building.getStatus() == null) {
            building.setStatus(1);
        }
        if (building.getSortOrder() == null) {
            building.setSortOrder(0);
        }
        this.save(building);
        return building.getId();
    }

    @Override
    public void updateBuilding(Long id, Building building) {
        building.setId(id);
        this.updateById(building);
    }

    @Override
    public void deleteBuilding(Long id) {
        this.removeById(id);
    }
}
