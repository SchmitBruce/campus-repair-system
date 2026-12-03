<template>
  <el-card v-loading="loading" class="detail-card">
    <template #header>
      <div class="detail-header">
        <span class="detail-title">工单详情 {{ order.orderNo }}</span>
        <el-button @click="router.back()">返回</el-button>
      </div>
    </template>

    <el-descriptions :column="descriptionColumns" border>
      <el-descriptions-item label="工单号">{{ order.orderNo }}</el-descriptions-item>
      <el-descriptions-item label="状态">
        <el-tag :type="statusType(order.status)">{{ order.statusLabel }}</el-tag>
      </el-descriptions-item>
      <el-descriptions-item label="标题">{{ order.title }}</el-descriptions-item>
      <el-descriptions-item label="优先级">
        <el-tag :type="order.priorityLevel === 3 ? 'danger' : order.priorityLevel === 2 ? 'warning' : 'info'" size="small">
          {{ order.priorityLevel === 3 ? '特急' : order.priorityLevel === 2 ? '紧急' : '普通' }}
        </el-tag>
      </el-descriptions-item>
      <el-descriptions-item label="报修人">{{ order.userName }}</el-descriptions-item>
      <el-descriptions-item label="维修人员">{{ order.workerName || '未指派' }}</el-descriptions-item>
      <el-descriptions-item label="维修分类">{{ order.categoryName || '-' }}</el-descriptions-item>
      <el-descriptions-item label="AI分类">
        <span v-if="order.aiCategory">
          {{ order.aiCategory }}
          <el-tag size="small" type="success" v-if="order.aiConfidence">
            {{ (order.aiConfidence * 100).toFixed(0) }}%
          </el-tag>
        </span>
        <span v-else>-</span>
      </el-descriptions-item>
      <el-descriptions-item label="位置">
        {{ order.buildingName ? order.buildingName + ' ' : '' }}{{ order.locationDetail || '-' }}
      </el-descriptions-item>
      <el-descriptions-item label="创建时间">{{ order.createTime }}</el-descriptions-item>
      <el-descriptions-item label="详细描述" :span="descriptionColumns">{{ order.description }}</el-descriptions-item>
      <el-descriptions-item label="现场照片" :span="descriptionColumns">
        <div v-if="orderImages.length" class="image-list">
          <el-image
            v-for="(img, idx) in orderImages"
            :key="idx"
            :src="img"
            :preview-src-list="orderImages"
            :initial-index="idx"
            fit="cover"
            class="order-image"
            preview-teleported
          />
        </div>
        <span v-else>-</span>
      </el-descriptions-item>
    </el-descriptions>

    <!-- 状态时间线 -->
    <el-divider>处理进度</el-divider>
    <el-steps
      :active="stepActive"
      :align-center="!isMobile"
      :direction="isMobile ? 'vertical' : 'horizontal'"
      finish-status="success"
      class="order-steps"
    >
      <el-step title="提交报修" :description="order.createTime" />
      <el-step title="受理" :description="order.acceptTime || ''" />
      <el-step title="处理中" :description="order.startTime || ''" />
      <el-step title="完成" :description="order.completeTime || ''" />
      <el-step title="评价" :description="order.evaluateTime || ''" />
    </el-steps>

    <!-- 操作日志 -->
    <el-divider>处理记录</el-divider>
    <el-empty v-if="logs.length === 0" description="暂无处理记录" :image-size="72" />
    <el-timeline v-else class="order-timeline">
      <el-timeline-item
        v-for="log in logs"
        :key="log.id"
        :timestamp="log.createTime"
        :type="logType(log.action)"
        placement="top"
      >
        <div class="log-title">{{ log.actionLabel || '操作记录' }}</div>
        <div class="log-meta">操作人：{{ log.operatorName || '系统' }}</div>
        <div v-if="log.remark" class="log-remark">{{ log.remark }}</div>
        <div v-if="log.oldValue || log.newValue" class="log-change">
          <span>{{ log.oldValue || '无' }}</span>
          <span class="log-arrow">至</span>
          <span>{{ log.newValue || '无' }}</span>
        </div>
      </el-timeline-item>
    </el-timeline>

    <!-- 评价区域 -->
    <template v-if="order.status === 4">
      <el-divider>我的评价</el-divider>
      <el-rate :model-value="order.evaluationScore" disabled />
      <p class="evaluation-comment">{{ order.evaluationComment }}</p>
    </template>

    <!-- 操作按钮：按三端角色严格控制可见性 -->
    <div class="actions" v-if="hasActions">
      <!-- 仅管理员可受理 / 指派 / 改派 -->
      <el-button v-if="isAdmin && order.status === 0" type="primary" @click="handleAccept">受理工单</el-button>
      <el-button
        v-if="isAdmin && [0, 1, 2].includes(order.status)"
        type="success"
        plain
        @click="openAssignDialog"
      >{{ order.workerId ? '改派维修工' : '指派维修工' }}</el-button>
      <!-- 学生与管理员可取消待受理工单 -->
      <el-button v-if="(isStudent || isAdmin) && order.status === 0" type="danger" @click="handleCancel">取消工单</el-button>
      <!-- 仅学生可评价已完成工单 -->
      <el-button v-if="isStudent && order.status === 3" type="primary" @click="showEvaluate = true">评价工单</el-button>
    </div>

    <!-- 评价对话框 -->
    <el-dialog v-model="showEvaluate" title="评价工单" width="420px">
      <el-form label-width="80px">
        <el-form-item label="评分">
          <el-rate v-model="evalForm.score" show-text />
        </el-form-item>
        <el-form-item label="评价">
          <el-input v-model="evalForm.comment" type="textarea" :rows="3" placeholder="维修师傅服务如何？" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showEvaluate = false">取消</el-button>
        <el-button type="primary" @click="submitEvaluate">提交评价</el-button>
      </template>
    </el-dialog>

    <!-- 派单 / 改派对话框 -->
    <el-dialog v-model="assignVisible" :title="assignDialogTitle" width="560px">
      <!-- AI 推荐结果：点击即可一键选中 -->
      <div v-if="aiRecommendations.length" class="ai-recommend">
        <div class="ai-recommend-title">
          <el-tag type="success" size="small" effect="plain">AI 智能推荐</el-tag>
          <span class="ai-recommend-tip">按当前负载排序，点击即可选用</span>
        </div>
        <div class="ai-recommend-list">
          <div
            v-for="item in aiRecommendations"
            :key="item.workerId"
            class="ai-recommend-item"
            :class="{ active: assignForm.workerId === item.workerId }"
            @click="selectAiWorker(item)"
          >
            <span class="ai-worker-name">{{ item.workerName }}</span>
            <span class="ai-worker-meta">负载 {{ item.load }} · 评分 {{ item.score }}</span>
          </div>
        </div>
      </div>

      <el-form label-width="90px">
        <el-form-item label="维修人员">
          <el-select
            v-model="assignForm.workerId"
            placeholder="请选择维修人员"
            style="width: 100%"
            @change="handleWorkerChange"
          >
            <el-option
              v-for="worker in workers"
              :key="worker.id"
              :label="worker.realName || worker.username"
              :value="worker.id"
            >
              <span>{{ worker.realName || worker.username }}</span>
              <span v-if="worker.phone" class="worker-phone">{{ worker.phone }}</span>
            </el-option>
          </el-select>
        </el-form-item>
        <el-form-item label="派单方式">
          <el-radio-group v-model="assignForm.method" @change="handleMethodChange">
            <el-radio value="MANUAL">手动派单</el-radio>
            <el-radio value="AI">AI 智能调度</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="assignVisible = false">取消</el-button>
        <el-button
          type="success"
          :loading="assignLoading"
          :disabled="!aiRecommendations.length"
          @click="autoAiAssign"
        >
          一键 AI 自动派单
        </el-button>
        <el-button type="primary" :loading="assignLoading" @click="submitAssign">确认派单</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup>
import { ref, reactive, computed, onMounted, onBeforeUnmount } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { orderApi, userApi } from '@/api'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const loading = ref(false)
const order = ref({})
const logs = ref([])
const showEvaluate = ref(false)
const evalForm = reactive({ score: 5, comment: '' })

// 角色判断：仅 ADMIN 可受理/指派，仅 STUDENT 可评价
const isAdmin = computed(() => userStore.role === 'ADMIN')
const isStudent = computed(() => userStore.role === 'STUDENT')

// 操作区是否展示：学生看可评价/可取消的工单，管理员看可受理/指派的工单
const hasActions = computed(() => {
  const status = order.value.status
  return (isStudent.value && [0, 3].includes(status)) ||
    (isAdmin.value && [0, 1, 2].includes(status))
})

// 派单对话框状态
const assignVisible = ref(false)
const assignLoading = ref(false)
const workers = ref([])
const aiRecommendations = ref([])
const assignForm = reactive({ workerId: null, method: 'MANUAL' })

const assignDialogTitle = computed(() => (order.value.workerId ? '改派维修工' : '指派维修工'))
const isMobile = ref(window.innerWidth <= 768)
const descriptionColumns = computed(() => isMobile.value ? 1 : 2)

const stepActive = computed(() => {
  const s = order.value.status
  if (s === 0) return 1
  if (s === 1) return 2
  if (s === 2) return 3
  if (s === 3) return 4
  if (s === 4) return 5
  return 1
})

const orderImages = computed(() => {
  const raw = order.value.images
  if (!raw) return []
  try {
    const arr = JSON.parse(raw)
    return Array.isArray(arr) ? arr : []
  } catch (e) {
    return []
  }
})

function handleResize() {
  isMobile.value = window.innerWidth <= 768
}

function statusType(status) {
  const map = { 0: 'danger', 1: 'warning', 2: '', 3: 'success', 4: 'info', 5: 'info' }
  return map[status] || ''
}

function logType(action) {
  const map = {
    CREATE: 'primary',
    DISPATCH: 'warning',
    STATUS_CHANGE: 'success',
    COMMENT: 'danger'
  }
  return map[action] || ''
}

async function fetchDetail() {
  loading.value = true
  try {
    const res = await orderApi.detail(route.params.id)
    order.value = res.data

    try {
      const logsRes = await orderApi.logs(route.params.id)
      logs.value = logsRes.data || []
    } catch (e) {
      logs.value = []
    }
  } catch (e) {
    ElMessage.error('加载工单详情失败（后端是否已启动？）')
  } finally {
    loading.value = false
  }
}

async function handleCancel() {
  try {
    await ElMessageBox.confirm('确定要取消该工单吗？', '提示', { type: 'warning' })
    await orderApi.cancel(order.value.id)
    ElMessage.success('已取消')
    await fetchDetail()
  } catch (e) {
    // 取消操作或确认框关闭。
  }
}

async function submitEvaluate() {
  try {
    await orderApi.evaluate(order.value.id, evalForm)
    ElMessage.success('评价成功')
    showEvaluate.value = false
    await fetchDetail()
  } catch (e) {
    // 错误提示已由 Axios 拦截器统一处理。
  }
}

// 管理员受理工单
async function handleAccept() {
  try {
    await ElMessageBox.confirm('确定受理该工单吗？', '提示', { type: 'info' })
    await orderApi.accept(order.value.id)
    ElMessage.success('已受理')
    await fetchDetail()
  } catch (e) {
    // 取消操作或确认框关闭。
  }
}

// 打开派单对话框：并行加载启用中的维修工与 AI 推荐
async function openAssignDialog() {
  assignForm.workerId = null
  assignForm.method = 'MANUAL'
  workers.value = []
  aiRecommendations.value = []
  assignVisible.value = true
  await Promise.all([loadWorkers(), loadAiRecommendations()])
}

async function loadWorkers() {
  try {
    const res = await userApi.page({ current: 1, size: 100, role: 'WORKER', status: 1 })
    // 双保险：再次过滤启用状态的维修工
    workers.value = (res.data.records || []).filter(w => w.role === 'WORKER' && w.status === 1)
  } catch (e) {
    workers.value = []
  }
}

async function loadAiRecommendations() {
  try {
    const res = await orderApi.aiMatch(order.value.categoryId, order.value.buildingId)
    aiRecommendations.value = res.data || []
  } catch (e) {
    // AI 推荐失败时静默降级，不影响手动选择
    aiRecommendations.value = []
  }
}

// 点击 AI 推荐卡片：一键选中并标记派单方式为 AI
function selectAiWorker(item) {
  assignForm.workerId = item.workerId
  assignForm.method = 'AI'
}

// 手动选择维修工：派单方式切换回 MANUAL
function handleWorkerChange() {
  assignForm.method = 'MANUAL'
}

// 切换派单方式：选为 AI 时自动套用推荐分最高（列表首位）的维修工
function handleMethodChange(method) {
  if (method !== 'AI') return
  if (aiRecommendations.value.length > 0) {
    const best = aiRecommendations.value[0]
    assignForm.workerId = best.workerId
    ElMessage.info(`已由 AI 自动匹配最优维修工：${best.workerName}`)
  } else if (workers.value.length > 0) {
    ElMessage.warning('暂无可用维修工，请稍后再试')
  }
}

// 一键 AI 自动派单：直接取推荐首位并提交
async function autoAiAssign() {
  const best = aiRecommendations.value[0]
  if (!best) {
    ElMessage.warning('暂无可用的 AI 推荐结果')
    return
  }
  assignForm.workerId = best.workerId
  assignForm.method = 'AI'
  assignLoading.value = true
  try {
    await orderApi.assign(order.value.id, { workerId: best.workerId, method: 'AI' })
    ElMessage.success(`AI 已自动派单给 ${best.workerName}`)
    assignVisible.value = false
    // 刷新工单详情与操作日志
    await fetchDetail()
  } catch (e) {
    // 错误提示已由 Axios 拦截器统一处理。
  } finally {
    assignLoading.value = false
  }
}

async function submitAssign() {
  // AI 模式下未选人时，兜底补全为推荐首位
  if (assignForm.method === 'AI' && !assignForm.workerId && aiRecommendations.value.length > 0) {
    assignForm.workerId = aiRecommendations.value[0].workerId
  }
  if (!assignForm.workerId) {
    ElMessage.warning('请选择维修人员')
    return
  }
  assignLoading.value = true
  try {
    await orderApi.assign(order.value.id, {
      workerId: assignForm.workerId,
      method: assignForm.method
    })
    ElMessage.success('派单成功')
    assignVisible.value = false
    // 刷新工单详情与操作日志
    await fetchDetail()
  } catch (e) {
    // 错误提示已由 Axios 拦截器统一处理。
  } finally {
    assignLoading.value = false
  }
}

onMounted(() => {
  fetchDetail()
  window.addEventListener('resize', handleResize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
})
</script>

<style scoped>
.detail-header {
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  align-items: center;
  gap: 10px;
}

.detail-title {
  min-width: 0;
  word-break: break-all;
}

.detail-card :deep(.el-descriptions__content) {
  min-width: 0;
  word-break: break-word;
}

.actions {
  margin-top: 24px;
  text-align: right;
}

.image-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.order-image {
  width: 88px;
  height: 88px;
  border-radius: 4px;
  border: 1px solid #ebeef5;
}

.order-timeline {
  padding: 4px 8px 0;
}

.log-title {
  color: #303133;
  font-size: 14px;
  font-weight: 600;
}

.log-meta {
  margin-top: 4px;
  color: #909399;
  font-size: 13px;
}

.log-remark {
  margin-top: 6px;
  color: #606266;
  line-height: 1.6;
  word-break: break-word;
}

.log-change {
  display: inline-flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
  margin-top: 8px;
  padding: 3px 8px;
  color: #606266;
  font-size: 13px;
  background: #f5f7fa;
  border-radius: 4px;
}

.log-arrow {
  color: #a8abb2;
}

.evaluation-comment {
  margin-top: 8px;
  color: #606266;
}

.ai-recommend {
  margin-bottom: 16px;
  padding: 12px;
  background: #f0f9eb;
  border-radius: 4px;
}

.ai-recommend-title {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 10px;
}

.ai-recommend-tip {
  color: #909399;
  font-size: 12px;
}

.ai-recommend-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.ai-recommend-item {
  display: flex;
  flex-direction: column;
  gap: 2px;
  padding: 6px 12px;
  background: #fff;
  border: 1px solid #e1f3d8;
  border-radius: 4px;
  cursor: pointer;
  transition: all 0.2s;
}

.ai-recommend-item:hover,
.ai-recommend-item.active {
  border-color: #67c23a;
  box-shadow: 0 0 0 1px #67c23a;
}

.ai-worker-name {
  font-size: 13px;
  color: #303133;
}

.ai-worker-meta {
  font-size: 12px;
  color: #909399;
}

.worker-phone {
  float: right;
  color: #909399;
  font-size: 12px;
}

@media (max-width: 768px) {
  .detail-card :deep(.el-card__header),
  .detail-card :deep(.el-card__body) {
    padding: 14px;
  }

  .detail-card :deep(.el-descriptions__label) {
    width: 82px;
    min-width: 82px;
    padding: 10px 8px;
  }

  .detail-card :deep(.el-descriptions__content) {
    padding: 10px 8px;
  }

  .order-steps {
    padding: 4px 2px;
  }

  .order-timeline {
    padding: 4px 0 0;
  }

  .actions {
    text-align: left;
  }
}
</style>
