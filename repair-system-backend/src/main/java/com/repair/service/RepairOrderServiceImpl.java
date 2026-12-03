package com.repair.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.repair.common.AuthContext;
import com.repair.common.OrderStatus;
import com.repair.common.PageResult;
import com.repair.common.PriorityLevel;
import com.repair.entity.Building;
import com.repair.entity.RepairCategory;
import com.repair.entity.RepairOrder;
import com.repair.entity.SysUser;
import com.repair.mapper.BuildingMapper;
import com.repair.mapper.RepairOrderMapper;
import com.repair.mapper.RepairCategoryMapper;
import com.repair.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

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
    private final IAiDispatchService aiDispatchService;

    @Override
    public Long submitOrder(RepairOrder order, Long userId) {
        // 生成工单号
        String orderNo = "RP" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                + String.format("%04d", this.count() + 1);
        order.setOrderNo(orderNo);
        order.setUserId(userId);
        order.setStatus(OrderStatus.PENDING.getCode()); // 待受理
        order.setCreateTime(LocalDateTime.now());

        // AI自动分类（优先调用外部AI，失败则使用内置规则）
        if (order.getDescription() != null && !order.getDescription().isEmpty()) {
            Map<String, Object> aiResult = aiClassify(order.getDescription());
            order.setAiCategory((String) aiResult.get("category"));
            order.setAiConfidence(
                new BigDecimal(aiResult.getOrDefault("confidence", 0).toString())
            );
        }

        // 默认优先级为一般
        if (order.getPriorityLevel() == null) {
            order.setPriorityLevel(PriorityLevel.LOW.getCode());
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
        String workerScopeUserId = str(params.get("workerScopeUserId"));

        LambdaQueryWrapper<RepairOrder> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(RepairOrder::getDeleted, 0)
               .orderByDesc(RepairOrder::getCreateTime);

        if (userId != null && !userId.isEmpty()) {
            wrapper.eq(RepairOrder::getUserId, Long.valueOf(userId));
        }
        // 维修工视角：本人负责的工单 + 可接单的未指派工单；显式指定 workerId 时强制为本人
        if (workerScopeUserId != null && !workerScopeUserId.isEmpty()) {
            Long scopeWorkerId = Long.valueOf(workerScopeUserId);
            if (workerId != null && !workerId.isEmpty()) {
                wrapper.eq(RepairOrder::getWorkerId, scopeWorkerId);
            } else {
                wrapper.and(w -> w.eq(RepairOrder::getWorkerId, scopeWorkerId)
                        .or(x -> x.isNull(RepairOrder::getWorkerId)
                                .in(RepairOrder::getStatus,
                                        OrderStatus.PENDING.getCode(), OrderStatus.ACCEPTED.getCode())));
            }
        } else if (workerId != null && !workerId.isEmpty()) {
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
        if (order == null || order.getStatus() != OrderStatus.PENDING.getCode()) {
            throw new RuntimeException("工单状态不正确");
        }
        order.setStatus(OrderStatus.ACCEPTED.getCode()); // 已受理
        order.setAcceptTime(LocalDateTime.now());
        this.updateById(order);

        auditService.log(orderId, operatorId, "STATUS_CHANGE", "待受理", "已受理", "管理员受理工单");
        auditService.notify(order.getUserId(), "STATUS_CHANGED", "工单已受理",
                "您的工单 " + order.getOrderNo() + " 已被受理", orderId);
    }

    @Override
    public void assignWorker(Long orderId, Long workerId, String method) {
        // 兼容旧调用：无操作人时由服务层回退为维修工本人
        assignWorker(orderId, workerId, method, null);
    }

    @Override
    public void assignWorker(Long orderId, Long workerId, String method, Long operatorId) {
        RepairOrder order = this.getById(orderId);
        if (order == null) {
            throw new RuntimeException("工单不存在");
        }

        // 已完成/已评价/已取消的终态工单不再允许指派
        int status = order.getStatus() == null ? -1 : order.getStatus();
        if (status == OrderStatus.COMPLETED.getCode()
                || status == OrderStatus.EVALUATED.getCode()
                || status == OrderStatus.CANCELLED.getCode()) {
            throw new RuntimeException("当前状态的工单不允许指派维修人员");
        }

        // 校验目标维修人员：存在、状态正常、角色为维修工
        SysUser worker = sysUserMapper.selectById(workerId);
        if (worker == null || worker.getStatus() == null || worker.getStatus() != 1
                || !"WORKER".equals(worker.getRole())) {
            throw new RuntimeException("指定的维修人员不存在或不可用");
        }

        // 记录原维修人姓名，用于操作日志的变更前取值
        String oldWorkerName = "未指派";
        if (order.getWorkerId() != null) {
            SysUser oldWorker = sysUserMapper.selectById(order.getWorkerId());
            oldWorkerName = oldWorker == null
                    ? String.valueOf(order.getWorkerId())
                    : oldWorker.getRealName();
        }

        order.setWorkerId(workerId);
        order.setDispatchMethod(method != null && !method.isEmpty() ? method : "MANUAL");
        if (status == OrderStatus.PENDING.getCode()) {
            order.setStatus(OrderStatus.ACCEPTED.getCode()); // 已受理
            order.setAcceptTime(LocalDateTime.now());
        }
        this.updateById(order);

        // 操作人优先取当前管理员，未提供时回退为维修工本人
        Long logOperatorId = operatorId != null ? operatorId : workerId;
        String workerName = worker.getRealName();
        auditService.log(orderId, logOperatorId, "DISPATCH", oldWorkerName, workerName,
                "派单给 " + workerName);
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
        if (order.getStatus() != OrderStatus.PENDING.getCode()
                && order.getStatus() != OrderStatus.ACCEPTED.getCode()) {
            throw new RuntimeException("该工单已被接单或已结束");
        }
        if (order.getWorkerId() != null && !order.getWorkerId().equals(workerId)) {
            throw new RuntimeException("该工单已指派给其他维修人员");
        }
        String oldStatus = OrderStatus.labelOf(order.getStatus());
        order.setWorkerId(workerId);
        order.setDispatchMethod("SELF");
        if (order.getAcceptTime() == null) {
            order.setAcceptTime(LocalDateTime.now());
        }
        order.setStatus(OrderStatus.PROCESSING.getCode()); // 处理中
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
        // 水平越权校验：只能操作指派给本人的工单
        if (workerId == null || !workerId.equals(order.getWorkerId())) {
            throw new RuntimeException("无权限操作非本人负责的工单");
        }
        String oldStatus = OrderStatus.labelOf(order.getStatus());
        order.setStatus(OrderStatus.PROCESSING.getCode()); // 处理中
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
        // 水平越权校验：只能完成指派给本人的工单
        if (workerId == null || !workerId.equals(order.getWorkerId())) {
            throw new RuntimeException("无权限操作非本人负责的工单");
        }
        order.setStatus(OrderStatus.COMPLETED.getCode()); // 已完成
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
        if (order == null || order.getStatus() != OrderStatus.COMPLETED.getCode()) {
            throw new RuntimeException("工单状态不能评价");
        }
        // 水平越权校验：只能评价自己发起的工单
        if (userId == null || !userId.equals(order.getUserId())) {
            throw new RuntimeException("无权限评价他人工单");
        }
        order.setEvaluationScore(score);
        order.setEvaluationComment(comment);
        order.setEvaluateTime(LocalDateTime.now());
        order.setStatus(OrderStatus.EVALUATED.getCode()); // 已评价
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
        if (order.getStatus() != OrderStatus.PENDING.getCode()) {
            throw new RuntimeException("只有待受理的工单才能取消");
        }
        // 水平越权校验：学生只能取消本人发起的工单，管理员不受限
        if ("STUDENT".equals(AuthContext.getRole())
                && (userId == null || !userId.equals(order.getUserId()))) {
            throw new RuntimeException("无权限取消他人工单");
        }
        order.setStatus(OrderStatus.CANCELLED.getCode()); // 已取消
        this.updateById(order);

        auditService.log(orderId, userId, "STATUS_CHANGE", "待受理", "已取消", "报修人取消工单");
        if (order.getWorkerId() != null) {
            auditService.notify(order.getWorkerId(), "STATUS_CHANGED", "工单已取消",
                    "工单 " + order.getOrderNo() + " 已被报修人取消", orderId);
        }
    }

    @Override
    public Map<String, Object> aiClassify(String description) {
        // 委托给 AI 调度模块，保持返回结构不变
        return aiDispatchService.classify(description);
    }

    @Override
    public List<Map<String, Object>> aiMatchWorkers(Long categoryId, Long buildingId) {
        // 委托给 AI 调度模块，保持返回结构不变
        return aiDispatchService.matchWorkers(categoryId, buildingId);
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

        order.setStatusLabel(OrderStatus.labelOf(order.getStatus()));
    }
}
