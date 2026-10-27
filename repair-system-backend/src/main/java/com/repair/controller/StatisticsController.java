package com.repair.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.repair.common.Result;
import com.repair.entity.Building;
import com.repair.entity.RepairCategory;
import com.repair.entity.RepairOrder;
import com.repair.entity.SysUser;
import com.repair.mapper.BuildingMapper;
import com.repair.mapper.RepairCategoryMapper;
import com.repair.mapper.RepairOrderMapper;
import com.repair.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 统计报表接口
 * GET /api/statistics/overview — 一次性返回大屏/报表所需的全部聚合数据
 */
@RestController
@RequestMapping("/api/statistics")
@RequiredArgsConstructor
public class StatisticsController {

    private final RepairOrderMapper repairOrderMapper;
    private final RepairCategoryMapper repairCategoryMapper;
    private final BuildingMapper buildingMapper;
    private final SysUserMapper sysUserMapper;

    @GetMapping("/overview")
    public Result<Map<String, Object>> overview() {
        List<RepairOrder> orders = repairOrderMapper.selectList(
                new LambdaQueryWrapper<RepairOrder>().orderByDesc(RepairOrder::getCreateTime));

        Map<String, Object> data = new LinkedHashMap<>();

        long total = orders.size();
        long pending = orders.stream().filter(o -> status(o) == 0 || status(o) == 1).count();
        long processing = orders.stream().filter(o -> status(o) == 2).count();
        long completed = orders.stream().filter(o -> status(o) == 3 || status(o) == 4).count();
        long evaluated = orders.stream().filter(o -> status(o) == 4).count();
        long cancelled = orders.stream().filter(o -> status(o) == 5).count();

        data.put("total", total);
        data.put("pending", pending);
        data.put("processing", processing);
        data.put("completed", completed);
        data.put("evaluated", evaluated);
        data.put("cancelled", cancelled);
        data.put("completionRate", percent(completed, total));

        // 平均响应时长（提交 → 受理）与平均完成时长（提交 → 完成），单位小时
        data.put("avgResponseHours", round(orders.stream()
                .filter(o -> o.getCreateTime() != null && o.getAcceptTime() != null)
                .mapToDouble(o -> hoursBetween(o.getCreateTime(), o.getAcceptTime()))
                .average().orElse(0)));
        data.put("avgCompleteHours", round(orders.stream()
                .filter(o -> o.getCreateTime() != null && o.getCompleteTime() != null)
                .mapToDouble(o -> hoursBetween(o.getCreateTime(), o.getCompleteTime()))
                .average().orElse(0)));

        // 平均评分
        data.put("avgScore", round(orders.stream()
                .filter(o -> o.getEvaluationScore() != null)
                .mapToInt(RepairOrder::getEvaluationScore)
                .average().orElse(0)));

        // 分类分布
        Map<Long, String> categoryNames = repairCategoryMapper.selectList(null).stream()
                .collect(Collectors.toMap(RepairCategory::getId, RepairCategory::getName, (a, b) -> a));
        Map<String, Long> byCategory = new LinkedHashMap<>();
        for (RepairOrder o : orders) {
            String name = null;
            if (o.getCategoryId() != null) {
                name = categoryNames.get(o.getCategoryId());
            }
            if (name == null || name.isEmpty()) {
                name = o.getAiCategory();
            }
            if (name == null || name.isEmpty()) {
                name = "未分类";
            }
            byCategory.merge(name, 1L, Long::sum);
        }
        data.put("categoryDistribution", toNameCountList(byCategory));

        // 楼栋分布（取前 10）
        Map<Long, String> buildingNames = buildingMapper.selectList(null).stream()
                .collect(Collectors.toMap(Building::getId, Building::getName, (a, b) -> a));
        Map<String, Long> byBuilding = new LinkedHashMap<>();
        for (RepairOrder o : orders) {
            String name = o.getBuildingId() == null ? null : buildingNames.get(o.getBuildingId());
            if (name == null || name.isEmpty()) {
                name = "未指定楼栋";
            }
            byBuilding.merge(name, 1L, Long::sum);
        }
        data.put("buildingDistribution", toNameCountList(byBuilding).stream()
                .sorted((a, b) -> Long.compare(((Number) b.get("count")).longValue(), ((Number) a.get("count")).longValue()))
                .limit(10)
                .collect(Collectors.toList()));

        // 优先级分布
        Map<String, Long> byPriority = new LinkedHashMap<>();
        for (RepairOrder o : orders) {
            int p = o.getPriorityLevel() == null ? 1 : o.getPriorityLevel();
            String label = p == 3 ? "特急" : (p == 2 ? "紧急" : "普通");
            byPriority.merge(label, 1L, Long::sum);
        }
        List<Map<String, Object>> priorityList = new ArrayList<>();
        for (String key : new String[]{"普通", "紧急", "特急"}) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("name", key);
            item.put("count", byPriority.getOrDefault(key, 0L));
            priorityList.add(item);
        }
        data.put("priorityDistribution", priorityList);

        // 近 6 个月趋势
        List<Map<String, Object>> trend = new ArrayList<>();
        YearMonth now = YearMonth.now();
        for (int i = 5; i >= 0; i--) {
            YearMonth ym = now.minusMonths(i);
            long created = orders.stream()
                    .filter(o -> o.getCreateTime() != null && YearMonth.from(o.getCreateTime()).equals(ym))
                    .count();
            long done = orders.stream()
                    .filter(o -> o.getCompleteTime() != null && YearMonth.from(o.getCompleteTime()).equals(ym))
                    .count();
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("month", ym.getMonthValue() + "月");
            item.put("created", created);
            item.put("completed", done);
            trend.add(item);
        }
        data.put("monthlyTrend", trend);

        // 维修工绩效
        Map<Long, String> userNames = sysUserMapper.selectList(null).stream()
                .collect(Collectors.toMap(SysUser::getId, u -> u.getRealName() == null ? u.getUsername() : u.getRealName(), (a, b) -> a));
        Map<Long, List<RepairOrder>> byWorker = orders.stream()
                .filter(o -> o.getWorkerId() != null)
                .collect(Collectors.groupingBy(RepairOrder::getWorkerId));

        List<Map<String, Object>> rankings = new ArrayList<>();
        for (Map.Entry<Long, List<RepairOrder>> e : byWorker.entrySet()) {
            List<RepairOrder> list = e.getValue();
            long doneCount = list.stream().filter(o -> status(o) == 3 || status(o) == 4).count();
            double avgHours = round(list.stream()
                    .filter(o -> o.getCreateTime() != null && o.getCompleteTime() != null)
                    .mapToDouble(o -> hoursBetween(o.getCreateTime(), o.getCompleteTime()))
                    .average().orElse(0));
            double avgScore = round(list.stream()
                    .filter(o -> o.getEvaluationScore() != null)
                    .mapToInt(RepairOrder::getEvaluationScore)
                    .average().orElse(0));

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("workerId", e.getKey());
            item.put("name", userNames.getOrDefault(e.getKey(), "未知"));
            item.put("total", (long) list.size());
            item.put("completed", doneCount);
            item.put("rate", percent(doneCount, list.size()));
            item.put("avgHours", avgHours);
            item.put("avgScore", avgScore);
            rankings.add(item);
        }
        rankings.sort((a, b) -> Long.compare(((Number) b.get("completed")).longValue(), ((Number) a.get("completed")).longValue()));
        data.put("workerRankings", rankings);

        return Result.success(data);
    }

    private int status(RepairOrder order) {
        return order.getStatus() == null ? -1 : order.getStatus();
    }

    private double hoursBetween(LocalDateTime from, LocalDateTime to) {
        return Duration.between(from, to).toMinutes() / 60.0;
    }

    private double percent(long part, long total) {
        if (total <= 0) {
            return 0;
        }
        return Math.round(part * 1000.0 / total) / 10.0;
    }

    private double round(double value) {
        return Math.round(value * 10.0) / 10.0;
    }

    private List<Map<String, Object>> toNameCountList(Map<String, Long> source) {
        List<Map<String, Object>> list = new ArrayList<>();
        for (Map.Entry<String, Long> e : source.entrySet()) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("name", e.getKey());
            item.put("count", e.getValue());
            list.add(item);
        }
        return list;
    }
}
