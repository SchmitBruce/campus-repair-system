package com.repair.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.repair.common.OrderStatus;
import com.repair.common.PriorityLevel;
import com.repair.entity.RepairOrder;
import com.repair.entity.SysUser;
import com.repair.mapper.RepairOrderMapper;
import com.repair.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.*;

/**
 * AI 调度服务实现：封装外部 AI 分类调用、关键词降级规则与维修工负载评分。
 * 工单优先级仍由工单服务按 {@link PriorityLevel} 处理，本类只负责 AI 相关调度。
 */
@Service
@RequiredArgsConstructor
public class AiDispatchServiceImpl implements IAiDispatchService {

    private final RestTemplate restTemplate;
    private final SysUserMapper sysUserMapper;
    private final RepairOrderMapper repairOrderMapper;

    @Value("${ai.service-url}")
    private String aiServiceUrl;

    @Value("${ai.nlu-path}")
    private String nluPath;

    @Override
    public Map<String, Object> classify(String description) {
        try {
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("input", description);
            requestBody.put("categories", Arrays.asList(
                    "水电维修", "家具家电", "网络设施", "建筑维护", "消防安全"
            ));

            ResponseEntity<Map> response = restTemplate.postForEntity(
                    aiServiceUrl + nluPath,
                    requestBody,
                    Map.class
            );

            if (response.getBody() != null) {
                return response.getBody();
            }
        } catch (Exception e) {
            System.out.println("AI服务不可用，使用内置规则: " + e.getMessage());
        }

        return classifyByKeywords(description);
    }

    /**
     * 内置关键词降级规则：外部 AI 不可用时按描述中的关键词推断分类与置信度。
     */
    private Map<String, Object> classifyByKeywords(String description) {
        Map<String, Object> result = new LinkedHashMap<>();
        String lowerDesc = description.toLowerCase();

        if (lowerDesc.contains("漏") || lowerDesc.contains("水") || lowerDesc.contains("管道") ||
                lowerDesc.contains("水龙头") || lowerDesc.contains("马桶") || lowerDesc.contains("水管")) {
            result.put("category", "水电维修");
            result.put("confidence", 0.85);
        } else if (lowerDesc.contains("电") || lowerDesc.contains("灯") || lowerDesc.contains("插座") ||
                lowerDesc.contains("开关") || lowerDesc.contains("漏电")) {
            result.put("category", "水电维修");
            result.put("confidence", 0.80);
        } else if (lowerDesc.contains("床") || lowerDesc.contains("桌椅") || lowerDesc.contains("柜") ||
                lowerDesc.contains("空调") || lowerDesc.contains("冰箱") || lowerDesc.contains("洗衣机")) {
            result.put("category", "家具家电");
            result.put("confidence", 0.82);
        } else if (lowerDesc.contains("网络") || lowerDesc.contains("wifi") || lowerDesc.contains("断网") ||
                lowerDesc.contains("路由器") || lowerDesc.contains("电脑")) {
            result.put("category", "网络设施");
            result.put("confidence", 0.78);
        } else if (lowerDesc.contains("墙") || lowerDesc.contains("门") || lowerDesc.contains("窗") ||
                lowerDesc.contains("楼梯") || lowerDesc.contains("天花") || lowerDesc.contains("地板")) {
            result.put("category", "建筑维护");
            result.put("confidence", 0.75);
        } else if (lowerDesc.contains("消防") || lowerDesc.contains("烟感") || lowerDesc.contains("灭火器") ||
                lowerDesc.contains("报警")) {
            result.put("category", "消防安全");
            result.put("confidence", 0.90);
        } else {
            result.put("category", "其他");
            result.put("confidence", 0.50);
        }

        return result;
    }

    @Override
    public List<Map<String, Object>> matchWorkers(Long categoryId, Long buildingId) {
        List<SysUser> workers = sysUserMapper.selectList(
                new LambdaQueryWrapper<SysUser>()
                        .eq(SysUser::getRole, "WORKER")
                        .eq(SysUser::getStatus, 1)
                        .eq(SysUser::getDeleted, 0)
        );

        List<Map<String, Object>> suggestions = new ArrayList<>();
        for (SysUser worker : workers) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("workerId", worker.getId());
            item.put("workerName", worker.getRealName());
            item.put("phone", worker.getPhone());

            // 统计该维修工当前进行中的工单数作为负载
            long load = repairOrderMapper.selectCount(new LambdaQueryWrapper<RepairOrder>()
                    .eq(RepairOrder::getWorkerId, worker.getId())
                    .in(RepairOrder::getStatus,
                            OrderStatus.ACCEPTED.getCode(), OrderStatus.PROCESSING.getCode()));
            double score = Math.max(0.1, 1.0 - load * 0.15);
            item.put("load", load);
            item.put("score", Math.round(score * 100) / 100.0);
            suggestions.add(item);
        }

        // 按得分降序，负载越低越靠前
        suggestions.sort((a, b) -> Double.compare(
                ((Number) b.get("score")).doubleValue(),
                ((Number) a.get("score")).doubleValue()));

        return suggestions;
    }
}
