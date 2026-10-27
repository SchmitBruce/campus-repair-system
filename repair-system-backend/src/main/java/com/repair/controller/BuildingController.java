package com.repair.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.repair.common.Result;
import com.repair.entity.Building;
import com.repair.mapper.BuildingMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 楼栋管理接口 — 列表、详情、新增、修改、删除
 */
@RestController
@RequestMapping("/api/buildings")
@RequiredArgsConstructor
public class BuildingController {

    private final BuildingMapper buildingMapper;

    /**
     * GET /api/buildings — 楼栋列表（可按状态过滤）
     */
    @GetMapping
    public Result<List<Building>> list(@RequestParam(required = false) Integer status) {
        LambdaQueryWrapper<Building> wrapper = new LambdaQueryWrapper<>();
        if (status != null) {
            wrapper.eq(Building::getStatus, status);
        }
        wrapper.orderByAsc(Building::getSortOrder).orderByAsc(Building::getId);
        return Result.success(buildingMapper.selectList(wrapper));
    }

    /**
     * GET /api/buildings/{id} — 楼栋详情
     */
    @GetMapping("/{id}")
    public Result<Building> detail(@PathVariable Long id) {
        Building building = buildingMapper.selectById(id);
        if (building == null) {
            return Result.error("楼栋不存在");
        }
        return Result.success(building);
    }

    /**
     * POST /api/buildings — 新增楼栋
     */
    @PostMapping
    public Result<Long> create(@RequestBody Building building) {
        if (building.getStatus() == null) {
            building.setStatus(1);
        }
        if (building.getSortOrder() == null) {
            building.setSortOrder(0);
        }
        buildingMapper.insert(building);
        return Result.success(building.getId());
    }

    /**
     * PUT /api/buildings/{id} — 修改楼栋
     */
    @PutMapping("/{id}")
    public Result<String> update(@PathVariable Long id, @RequestBody Building building) {
        building.setId(id);
        buildingMapper.updateById(building);
        return Result.success("保存成功");
    }

    /**
     * DELETE /api/buildings/{id} — 逻辑删除楼栋
     */
    @DeleteMapping("/{id}")
    public Result<String> delete(@PathVariable Long id) {
        buildingMapper.deleteById(id);
        return Result.success("删除成功");
    }
}
