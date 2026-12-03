package com.repair.controller;

import com.repair.common.RequireRole;
import com.repair.common.Result;
import com.repair.entity.Building;
import com.repair.service.IBuildingService;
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

    private final IBuildingService buildingService;

    /**
     * GET /api/buildings — 楼栋列表（三端登录可查）
     */
    @GetMapping
    public Result<List<Building>> list(@RequestParam(required = false) Integer status) {
        return Result.success(buildingService.listBuildings(status));
    }

    /**
     * GET /api/buildings/{id} — 楼栋详情（三端登录可查）
     */
    @GetMapping("/{id}")
    public Result<Building> detail(@PathVariable Long id) {
        Building building = buildingService.getBuilding(id);
        if (building == null) {
            return Result.error("楼栋不存在");
        }
        return Result.success(building);
    }

    /**
     * POST /api/buildings — 新增楼栋（管理员专属）
     */
    @RequireRole({"ADMIN"})
    @PostMapping
    public Result<Long> create(@RequestBody Building building) {
        return Result.success(buildingService.createBuilding(building));
    }

    /**
     * PUT /api/buildings/{id} — 修改楼栋（管理员专属）
     */
    @RequireRole({"ADMIN"})
    @PutMapping("/{id}")
    public Result<String> update(@PathVariable Long id, @RequestBody Building building) {
        buildingService.updateBuilding(id, building);
        return Result.success("保存成功");
    }

    /**
     * DELETE /api/buildings/{id} — 逻辑删除楼栋（管理员专属）
     */
    @RequireRole({"ADMIN"})
    @DeleteMapping("/{id}")
    public Result<String> delete(@PathVariable Long id) {
        buildingService.deleteBuilding(id);
        return Result.success("删除成功");
    }
}
