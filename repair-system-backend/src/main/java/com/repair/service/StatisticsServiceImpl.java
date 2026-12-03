package com.repair.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.repair.common.AuthContext;
import com.repair.common.OrderStatus;
import com.repair.common.PriorityLevel;
import com.repair.entity.Building;
import com.repair.entity.RepairCategory;
import com.repair.entity.RepairOrder;
import com.repair.entity.SysUser;
import com.repair.mapper.BuildingMapper;
import com.repair.mapper.RepairCategoryMapper;
import com.repair.mapper.RepairOrderMapper;
import com.repair.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 统计报表服务实现
 * 汇总大屏/报表所需的各维度聚合数据，对外字段名保持稳定
 */
@Service
@RequiredArgsConstructor
public class StatisticsServiceImpl implements IStatisticsService {

    private final RepairOrderMapper repairOrderMapper;
    private final RepairCategoryMapper repairCategoryMapper;
    private final BuildingMapper buildingMapper;
    private final SysUserMapper sysUserMapper;

    @Override
    public Map<String, Object> getOverview() {
        // 按当前登录角色限定统计范围，学生/维修工只看到与本人相关的工单
        String role = AuthContext.getRole();
        Long userId = AuthContext.getUserId();

        LambdaQueryWrapper<RepairOrder> wrapper = new LambdaQueryWrapper<RepairOrder>()
                .orderByDesc(RepairOrder::getCreateTime);
        if ("STUDENT".equals(role) && userId != null) {
            // 学生：仅统计本人报修的工单
            wrapper.eq(RepairOrder::getUserId, userId);
        } else if ("WORKER".equals(role) && userId != null) {
            // 维修工：仅统计本人负责的工单
            wrapper.eq(RepairOrder::getWorkerId, userId);
        }
        // ADMIN 或未识别角色：统计全量工单（逻辑删除由 @TableLogic 自动过滤）

        // 一次性取出范围内工单，后续各维度均在内存中聚合
        List<RepairOrder> orders = repairOrderMapper.selectList(wrapper);

        Map<String, Object> data = new LinkedHashMap<>();
        fillStatusDistribution(orders, data);
        fillDurationStats(orders, data);
        data.put("avgScore", averageScore(orders));
        data.put("categoryDistribution", buildCategoryDistribution(orders));
        data.put("buildingDistribution", buildBuildingDistribution(orders));
        data.put("priorityDistribution", buildPriorityDistribution(orders));
        data.put("monthlyTrend", buildMonthlyTrend(orders));
        data.put("workerRankings", buildWorkerRankings(orders));
        return data;
    }

    /**
     * 各状态数量、总量与完成率
     */
    private void fillStatusDistribution(List<RepairOrder> orders, Map<String, Object> data) {
        long total = orders.size();
        long pending = orders.stream().filter(o ->
                status(o) == OrderStatus.PENDING.getCode()
                        || status(o) == OrderStatus.ACCEPTED.getCode()).count();
        long processing = orders.stream().filter(o -> status(o) == OrderStatus.PROCESSING.getCode()).count();
        long completed = orders.stream().filter(o ->
                status(o) == OrderStatus.COMPLETED.getCode()
                        || status(o) == OrderStatus.EVALUATED.getCode()).count();
        long evaluated = orders.stream().filter(o -> status(o) == OrderStatus.EVALUATED.getCode()).count();
        long cancelled = orders.stream().filter(o -> status(o) == OrderStatus.CANCELLED.getCode()).count();

        data.put("total", total);
        data.put("pending", pending);
        data.put("processing", processing);
        data.put("completed", completed);
        data.put("evaluated", evaluated);
        data.put("cancelled", cancelled);
        data.put("completionRate", percent(completed, total));
    }

    /**
     * 平均响应时长（提交 → 受理）与平均完成时长（提交 → 完成），单位小时
     */
    private void fillDurationStats(List<RepairOrder> orders, Map<String, Object> data) {
        data.put("avgResponseHours", round(orders.stream()
                .filter(o -> o.getCreateTime() != null && o.getAcceptTime() != null)
                .mapToDouble(o -> hoursBetween(o.getCreateTime(), o.getAcceptTime()))
                .average().orElse(0)));
        data.put("avgCompleteHours", round(orders.stream()
                .filter(o -> o.getCreateTime() != null && o.getCompleteTime() != null)
                .mapToDouble(o -> hoursBetween(o.getCreateTime(), o.getCompleteTime()))
                .average().orElse(0)));
    }

    /**
     * 平均评分
     */
    private double averageScore(List<RepairOrder> orders) {
        return round(orders.stream()
                .filter(o -> o.getEvaluationScore() != null)
                .mapToInt(RepairOrder::getEvaluationScore)
                .average().orElse(0));
    }

    /**
     * 分类分布：优先取分类表名称，其次取 AI 分类，均为空时归入“未分类”
     */
    private List<Map<String, Object>> buildCategoryDistribution(List<RepairOrder> orders) {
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
        return toNameCountList(byCategory);
    }

    /**
     * 楼栋分布（按数量倒序取前 10）
     */
    private List<Map<String, Object>> buildBuildingDistribution(List<RepairOrder> orders) {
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
        return toNameCountList(byBuilding).stream()
                .sorted((a, b) -> Long.compare(((Number) b.get("count")).longValue(), ((Number) a.get("count")).longValue()))
                .limit(10)
                .collect(Collectors.toList());
    }

    /**
     * 优先级分布（对外展示“普通”，保持与历史接口一致）
     */
    private List<Map<String, Object>> buildPriorityDistribution(List<RepairOrder> orders) {
        Map<String, Long> byPriority = new LinkedHashMap<>();
        for (RepairOrder o : orders) {
            int p = o.getPriorityLevel() == null
                    ? PriorityLevel.LOW.getCode() : o.getPriorityLevel();
            String label = p == PriorityLevel.HIGH.getCode() ? "特急"
                    : (p == PriorityLevel.MEDIUM.getCode() ? "紧急" : "普通");
            byPriority.merge(label, 1L, Long::sum);
        }
        List<Map<String, Object>> priorityList = new ArrayList<>();
        for (String key : new String[]{"普通", "紧急", "特急"}) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("name", key);
            item.put("count", byPriority.getOrDefault(key, 0L));
            priorityList.add(item);
        }
        return priorityList;
    }

    /**
     * 近 6 个月趋势：按月统计新建数与完成数
     */
    private List<Map<String, Object>> buildMonthlyTrend(List<RepairOrder> orders) {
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
        return trend;
    }

    /**
     * 维修工绩效：完成量、完成率、平均耗时与平均评分，按完成量倒序
     */
    private List<Map<String, Object>> buildWorkerRankings(List<RepairOrder> orders) {
        Map<Long, String> userNames = sysUserMapper.selectList(null).stream()
                .collect(Collectors.toMap(SysUser::getId, u -> u.getRealName() == null ? u.getUsername() : u.getRealName(), (a, b) -> a));
        Map<Long, List<RepairOrder>> byWorker = orders.stream()
                .filter(o -> o.getWorkerId() != null)
                .collect(Collectors.groupingBy(RepairOrder::getWorkerId));

        List<Map<String, Object>> rankings = new ArrayList<>();
        for (Map.Entry<Long, List<RepairOrder>> e : byWorker.entrySet()) {
            List<RepairOrder> list = e.getValue();
            long doneCount = list.stream().filter(o ->
                    status(o) == OrderStatus.COMPLETED.getCode()
                            || status(o) == OrderStatus.EVALUATED.getCode()).count();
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
        return rankings;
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
