package com.repair.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.repair.common.PageResult;
import com.repair.entity.Building;
import com.repair.entity.RepairCategory;
import com.repair.entity.RepairOrder;
import com.repair.entity.SysUser;
import com.repair.mapper.BuildingMapper;
import com.repair.mapper.RepairOrderMapper;
import com.repair.mapper.RepairCategoryMapper;
import com.repair.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
@RequiredArgsConstructor
public class RepairOrderServiceImpl extends ServiceImpl<RepairOrderMapper, RepairOrder>
        implements IRepairOrderService {

    private final RepairOrderMapper repairOrderMapper;
    private final SysUserMapper sysUserMapper;
    private final RepairCategoryMapper repairCategoryMapper;
    private final BuildingMapper buildingMapper;
    private final AuditService auditService;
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

        // 操作日志 + 通知管理员
        auditService.log(order.getId(), userId, "CREATE", null, "待受理",
                "提交报修：" + order.getTitle());
        notifyAdmins(order);

        return order.getId();
    }

    private void notifyAdmins(RepairOrder order) {
        List<SysUser> admins = sysUserMapper.selectList(
                new LambdaQueryWrapper<SysUser>()
                        .in(SysUser::getRole, Arrays.asList("ADMIN", "OPERATOR"))
                        .eq(SysUser::getStatus, 1));
        for (SysUser admin : admins) {
            auditService.notify(admin.getId(), "ORDER_CREATED", "新报修工单",
                    "工单 " + order.getOrderNo() + "（" + order.getTitle() + "）待受理",
                    order.getId());
        }
    }

    @Override
    public PageResult<RepairOrder> pageOrders(Map<String, Object> params) {
        int current = Integer.parseInt(params.getOrDefault("current", "1").toString());
        int size = Integer.parseInt(params.getOrDefault("size", "10").toString());

        // controller 里未传的过滤条件也会以 null 放进 map，这里必须判 null，
        // 不能用 containsKey（否则 toString() 会空指针，导致列表接口 500）。
        String status = str(params.get("status"));
        String keyword = str(params.get("keyword"));
        String userId = str(params.get("userId"));
        String workerId = str(params.get("workerId"));

        LambdaQueryWrapper<RepairOrder> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(RepairOrder::getDeleted, 0)
               .orderByDesc(RepairOrder::getCreateTime);

        if (userId != null && !userId.isEmpty()) {
            wrapper.eq(RepairOrder::getUserId, Long.valueOf(userId));
        }
        if (workerId != null && !workerId.isEmpty()) {
            wrapper.eq(RepairOrder::getWorkerId, Long.valueOf(workerId));
        }
        if (status != null && !status.isEmpty()) {
            wrapper.eq(RepairOrder::getStatus, Integer.parseInt(status));
        }
        if (keyword != null && !keyword.isEmpty()) {
            wrapper.and(w -> w.like(RepairOrder::getTitle, keyword)
                    .or().like(RepairOrder::getOrderNo, keyword));
        }

        Page<RepairOrder> page = new Page<>(current, size);
        Page<RepairOrder> result = this.page(page, wrapper);

        List<RepairOrder> records = result.getRecords();
        for (RepairOrder order : records) {
            fillOrderDisplayData(order);
        }

        return PageResult.of(records, result.getTotal(), result.getCurrent(), result.getSize());
    }

    private String str(Object o) {
        return o == null ? null : o.toString();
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

        auditService.log(orderId, operatorId, "STATUS_CHANGE", "待受理", "已受理", "管理员受理工单");
        auditService.notify(order.getUserId(), "STATUS_CHANGED", "工单已受理",
                "您的工单 " + order.getOrderNo() + " 已被受理", orderId);
    }

    @Override
    public void assignWorker(Long orderId, Long workerId, String method) {
        RepairOrder order = this.getById(orderId);
        if (order == null) {
            throw new RuntimeException("工单不存在");
        }
        order.setWorkerId(workerId);
        order.setDispatchMethod(method != null ? method : "MANUAL");
        if (order.getStatus() == 0) {
            order.setStatus(1); // 已受理
            order.setAcceptTime(LocalDateTime.now());
        }
        this.updateById(order);

        SysUser worker = sysUserMapper.selectById(workerId);
        String workerName = worker == null ? String.valueOf(workerId) : worker.getRealName();
        auditService.log(orderId, workerId, "DISPATCH", "未指派", workerName, "派单给 " + workerName);
        auditService.notify(workerId, "ORDER_ASSIGNED", "新工单指派",
                "工单 " + order.getOrderNo() + " 已指派给您", orderId);
        auditService.notify(order.getUserId(), "STATUS_CHANGED", "已安排维修人员",
                "您的工单已指派给 " + workerName, orderId);
    }

    @Override
    public void claimOrder(Long orderId, Long workerId) {
        RepairOrder order = this.getById(orderId);
        if (order == null) {
            throw new RuntimeException("工单不存在");
        }
        if (order.getStatus() != 0 && order.getStatus() != 1) {
            throw new RuntimeException("该工单已被接单或已结束");
        }
        if (order.getWorkerId() != null && !order.getWorkerId().equals(workerId)) {
            throw new RuntimeException("该工单已指派给其他维修人员");
        }
        String oldStatus = statusLabel(order.getStatus());
        order.setWorkerId(workerId);
        order.setDispatchMethod("SELF");
        if (order.getAcceptTime() == null) {
            order.setAcceptTime(LocalDateTime.now());
        }
        order.setStatus(2); // 处理中
        order.setStartTime(LocalDateTime.now());
        this.updateById(order);

        SysUser worker = sysUserMapper.selectById(workerId);
        String workerName = worker == null ? String.valueOf(workerId) : worker.getRealName();
        auditService.log(orderId, workerId, "DISPATCH", oldStatus, "处理中", workerName + " 自行接单");
        auditService.notify(order.getUserId(), "STATUS_CHANGED", "维修人员已接单",
                workerName + " 已接下您的工单 " + order.getOrderNo(), orderId);
    }

    @Override
    public void startProcess(Long orderId, Long workerId) {
        RepairOrder order = this.getById(orderId);
        if (order == null) {
            throw new RuntimeException("工单不存在");
        }
        String oldStatus = statusLabel(order.getStatus());
        order.setStatus(2); // 处理中
        order.setStartTime(LocalDateTime.now());
        this.updateById(order);

        auditService.log(orderId, workerId, "STATUS_CHANGE", oldStatus, "处理中", "开始处理工单");
        auditService.notify(order.getUserId(), "STATUS_CHANGED", "维修已开始",
                "工单 " + order.getOrderNo() + " 已开始处理", orderId);
    }

    @Override
    public void completeOrder(Long orderId, Long workerId, String remark) {
        RepairOrder order = this.getById(orderId);
        if (order == null) {
            throw new RuntimeException("工单不存在");
        }
        order.setStatus(3); // 已完成
        order.setCompleteTime(LocalDateTime.now());
        if (remark != null && !remark.isEmpty()) {
            order.setDispatchRemark(remark);
        }
        this.updateById(order);

        auditService.log(orderId, workerId, "STATUS_CHANGE", "处理中", "已完成",
                remark == null || remark.isEmpty() ? "维修完成" : remark);
        auditService.notify(order.getUserId(), "STATUS_CHANGED", "维修已完成",
                "工单 " + order.getOrderNo() + " 已完成，请评价", orderId);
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

        auditService.log(orderId, userId, "COMMENT", "已完成", "已评价",
                "评分 " + score + " 星" + (comment == null || comment.isEmpty() ? "" : "：" + comment));
        if (order.getWorkerId() != null) {
            auditService.notify(order.getWorkerId(), "EVALUATION", "收到新评价",
                    "工单 " + order.getOrderNo() + " 收到 " + score + " 星评价", orderId);
        }
    }

    @Override
    public void cancelOrder(Long orderId, Long userId) {
        RepairOrder order = this.getById(orderId);
        if (order == null) {
            throw new RuntimeException("工单不存在");
        }
        if (order.getStatus() != 0) {
            throw new RuntimeException("只有待受理的工单才能取消");
        }
        order.setStatus(5); // 已取消
        this.updateById(order);

        auditService.log(orderId, userId, "STATUS_CHANGE", "待受理", "已取消", "报修人取消工单");
        if (order.getWorkerId() != null) {
            auditService.notify(order.getWorkerId(), "STATUS_CHANGED", "工单已取消",
                    "工单 " + order.getOrderNo() + " 已被报修人取消", orderId);
        }
    }

    @Override
    public Map<String, Object> aiClassify(String description) {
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

            long load = this.count(new LambdaQueryWrapper<RepairOrder>()
                    .eq(RepairOrder::getWorkerId, worker.getId())
                    .in(RepairOrder::getStatus, 1, 2));
            double score = Math.max(0.1, 1.0 - load * 0.15);
            item.put("load", load);
            item.put("score", Math.round(score * 100) / 100.0);
            suggestions.add(item);
        }

        suggestions.sort((a, b) -> Double.compare(
                ((Number) b.get("score")).doubleValue(),
                ((Number) a.get("score")).doubleValue()));

        return suggestions;
    }

    /**
     * 填充工单展示字段（报修人、维修人员、分类、楼栋、状态文字）
     */
    private void fillOrderDisplayData(RepairOrder order) {
        if (order.getUserId() != null) {
            SysUser user = sysUserMapper.selectById(order.getUserId());
            if (user != null) {
                order.setUserName(user.getRealName());
            }
        }

        if (order.getWorkerId() != null) {
            SysUser worker = sysUserMapper.selectById(order.getWorkerId());
            if (worker != null) {
                order.setWorkerName(worker.getRealName());
            }
        }

        if (order.getCategoryId() != null) {
            RepairCategory category = repairCategoryMapper.selectById(order.getCategoryId());
            if (category != null) {
                order.setCategoryName(category.getName());
            }
        }

        if (order.getBuildingId() != null) {
            Building building = buildingMapper.selectById(order.getBuildingId());
            if (building != null) {
                order.setBuildingName(building.getName());
            }
        }

        order.setStatusLabel(statusLabel(order.getStatus()));
    }

    private String statusLabel(Integer status) {
        if (status == null) {
            return "未知";
        }
        switch (status) {
            case 0: return "待受理";
            case 1: return "已受理";
            case 2: return "处理中";
            case 3: return "已完成";
            case 4: return "已评价";
            case 5: return "已取消";
            default: return "未知";
        }
    }
}
