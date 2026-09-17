package com.repair.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.repair.common.PageResult;
import com.repair.entity.RepairCategory;
import com.repair.entity.RepairOrder;
import com.repair.entity.SysUser;
import com.repair.mapper.RepairOrderMapper;
import com.repair.mapper.RepairCategoryMapper;
import com.repair.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RepairOrderServiceImpl extends ServiceImpl<RepairOrderMapper, RepairOrder>
        implements IRepairOrderService {

    private final RepairOrderMapper repairOrderMapper;
    private final SysUserMapper sysUserMapper;
    private final RepairCategoryMapper repairCategoryMapper;
    private final RestTemplate restTemplate;

    @Value("${ai.service-url}")
    private String aiServiceUrl;

    @Value("${ai.nlu-path}")
    private String nluPath;

    @Value("${ai.matcher-path}")
    private String matcherPath;

    @Override
    public Long submitOrder(RepairOrder order, Long userId) {
        // 生成工单号
        String orderNo = "RP" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                + String.format("%04d", this.count() + 1);
        order.setOrderNo(orderNo);
        order.setUserId(userId);
        order.setStatus(0); // 待受理
        order.setCreateTime(LocalDateTime.now());

        // AI自动分类（优先调用外部AI，失败则使用内置规则）
        if (order.getDescription() != null && !order.getDescription().isEmpty()) {
            Map<String, Object> aiResult = aiClassify(order.getDescription());
            order.setAiCategory((String) aiResult.get("category"));
            order.setAiConfidence(
                new BigDecimal(aiResult.getOrDefault("confidence", 0).toString())
            );
        }

        // 默认优先级为普通
        if (order.getPriorityLevel() == null) {
            order.setPriorityLevel(1);
        }

        this.save(order);
        return order.getId();
    }

    @Override
    public PageResult<RepairOrder> pageOrders(Map<String, Object> params) {
        int current = Integer.parseInt(params.getOrDefault("current", "1").toString());
        int size = Integer.parseInt(params.getOrDefault("size", "10").toString());
        String status = params.containsKey("status") ? params.get("status").toString() : null;
        String keyword = params.containsKey("keyword") ? params.get("keyword").toString() : null;

        LambdaQueryWrapper<RepairOrder> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(RepairOrder::getDeleted, 0)
               .orderByDesc(RepairOrder::getCreateTime);

        // 按状态过滤
        if (status != null && !status.isEmpty()) {
            wrapper.eq(RepairOrder::getStatus, Integer.parseInt(status));
        }
        // 按关键字搜索标题/工单号
        if (keyword != null && !keyword.isEmpty()) {
            wrapper.and(w -> w.like(RepairOrder::getTitle, keyword)
                    .or().like(RepairOrder::getOrderNo, keyword));
        }

        Page<RepairOrder> page = new Page<>(current, size);
        Page<RepairOrder> result = this.page(page, wrapper);

        // 填充展示字段
        List<RepairOrder> records = result.getRecords();
        for (RepairOrder order : records) {
            fillOrderDisplayData(order);
        }

        return PageResult.of(records, result.getTotal(), result.getCurrent(), result.getSize());
    }

    @Override
    public RepairOrder getOrderDetail(Long orderId) {
        RepairOrder order = this.getById(orderId);
        if (order == null) {
            throw new RuntimeException("工单不存在");
        }
        fillOrderDisplayData(order);
        return order;
    }

    @Override
    public void acceptOrder(Long orderId, Long operatorId) {
        RepairOrder order = this.getById(orderId);
        if (order == null || order.getStatus() != 0) {
            throw new RuntimeException("工单状态不正确");
        }
        order.setStatus(1); // 已受理
        order.setAcceptTime(LocalDateTime.now());
        this.updateById(order);
    }

    @Override
    public void assignWorker(Long orderId, Long workerId, String method) {
        RepairOrder order = this.getById(orderId);
        if (order == null) {
            throw new RuntimeException("工单不存在");
        }
        order.setWorkerId(workerId);
        order.setDispatchMethod(method != null ? method : "MANUAL");
        if (order.getStatus() == 1) {
            order.setStatus(2); // 处理中
        }
        this.updateById(order);
    }

    @Override
    public void startProcess(Long orderId, Long workerId) {
        RepairOrder order = this.getById(orderId);
        if (order == null) {
            throw new RuntimeException("工单不存在");
        }
        order.setStatus(2); // 处理中
        order.setStartTime(LocalDateTime.now());
        this.updateById(order);
    }

    @Override
    public void completeOrder(Long orderId, Long workerId, String remark) {
        RepairOrder order = this.getById(orderId);
        if (order == null) {
            throw new RuntimeException("工单不存在");
        }
        order.setStatus(3); // 已完成
        order.setCompleteTime(LocalDateTime.now());
        this.updateById(order);
    }

    @Override
    public void evaluateOrder(Long orderId, Integer score, String comment, Long userId) {
        RepairOrder order = this.getById(orderId);
        if (order == null || order.getStatus() != 3) {
            throw new RuntimeException("工单状态不能评价");
        }
        order.setEvaluationScore(score);
        order.setEvaluationComment(comment);
        order.setEvaluateTime(LocalDateTime.now());
        order.setStatus(4); // 已评价
        this.updateById(order);
    }

    @Override
    public void cancelOrder(Long orderId, Long userId) {
        RepairOrder order = this.getById(orderId);
        if (order == null) {
            throw new RuntimeException("工单不存在");
        }
        order.setStatus(5); // 已取消
        this.updateById(order);
    }

    @Override
    public Map<String, Object> aiClassify(String description) {
        try {
            // 先尝试调用外部 AI 服务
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
            // AI服务不可用时，使用内置关键词匹配规则
            System.out.println("AI服务不可用，使用内置规则: " + e.getMessage());
        }

        // === 内置NLP规则引擎 ===
        return classifyByKeywords(description);
    }

    /**
     * 内置关键词匹配分类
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
    public List<Map<String, Object>> aiMatchWorkers(Long categoryId, Long buildingId) {
        // 查询所有可用维修人员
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
            // TODO: 后续加入负载、距离等计算
            item.put("score", 0.8);
            suggestions.add(item);
            }

        return suggestions;
    }

    /**
     * 填充工单展示字段
     */
    private void fillOrderDisplayData(RepairOrder order) {
        // 报修人姓名
        SysUser user = sysUserMapper.selectById(order.getUserId());
        if (user != null) {
            order.setUserName(user.getRealName());
        }

        // 分类名称
        RepairCategory category = repairCategoryMapper.selectById(order.getCategoryId());
        if (category != null) {
            order.setCategoryName(category.getName());
        }

        // 状态文字
        switch (order.getStatus()) {
            case 0: order.setStatusLabel("待受理"); break;
            case 1: order.setStatusLabel("已受理"); break;
            case 2: order.setStatusLabel("处理中"); break;
            case 3: order.setStatusLabel("已完成"); break;
            case 4: order.setStatusLabel("已评价"); break;
            case 5: order.setStatusLabel("已取消"); break;
        }
    }
}

