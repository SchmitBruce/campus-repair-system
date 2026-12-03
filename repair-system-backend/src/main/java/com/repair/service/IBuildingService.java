package com.repair.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.repair.entity.Building;

import java.util.List;

/**
 * 楼栋服务接口
 */
public interface IBuildingService extends IService<Building> {

    /**
     * 查询楼栋列表（可按状态过滤，按排序号升序）
     */
    List<Building> listBuildings(Integer status);

    /**
     * 查询楼栋详情，不存在时返回 null
     */
    Building getBuilding(Long id);

    /**
     * 新增楼栋（补全默认状态与排序号），返回新楼栋 ID
     */
    Long createBuilding(Building building);

    /**
     * 修改楼栋信息
     */
    void updateBuilding(Long id, Building building);

    /**
     * 逻辑删除楼栋
     */
    void deleteBuilding(Long id);
}
