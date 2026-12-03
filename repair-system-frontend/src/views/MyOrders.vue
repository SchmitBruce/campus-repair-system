<template>
  <el-card>
    <template #header>
      <div class="list-header">
        <div class="header-left">
          <span>{{ headerTitle }}</span>
          <!-- 管理员可在全部工单与自己的工单之间切换 -->
          <el-radio-group
            v-if="isAdmin"
            v-model="viewScope"
            size="small"
            @change="handleScopeChange"
          >
            <el-radio-button value="all">全部工单</el-radio-button>
            <el-radio-button value="mine">我的工单</el-radio-button>
          </el-radio-group>
        </div>
        <el-button type="primary" @click="$router.push('/order-submit')">提交新报修</el-button>
      </div>
    </template>

    <!-- 筛选栏 -->
    <el-form :inline="true" :model="queryParams">
      <el-form-item label="状态">
        <el-select v-model="queryParams.status" placeholder="全部" clearable @change="fetchOrders">
          <el-option label="待受理" :value="0" />
          <el-option label="已受理" :value="1" />
          <el-option label="处理中" :value="2" />
          <el-option label="已完成" :value="3" />
          <el-option label="已评价" :value="4" />
          <el-option label="已取消" :value="5" />
        </el-select>
      </el-form-item>
      <el-form-item label="搜索">
        <el-input
          v-model="queryParams.keyword"
          placeholder="工单号/标题"
          clearable
          @clear="fetchOrders"
          @keyup.enter="fetchOrders"
          style="width: 200px"
        />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="fetchOrders">搜索</el-button>
      </el-form-item>
    </el-form>

    <!-- 工单表格 -->
    <el-table :data="orders" stripe v-loading="loading">
      <el-table-column prop="orderNo" label="工单号" width="180" />
      <el-table-column prop="title" label="标题" min-width="150" show-overflow-tooltip />
      <!-- 管理员视角展示报修人 -->
      <el-table-column v-if="isAdmin" prop="userName" label="报修人" width="100" show-overflow-tooltip />
      <el-table-column prop="categoryName" label="分类" width="100" />
      <el-table-column prop="aiCategory" label="AI分类" width="100" />
      <el-table-column prop="priorityLevel" label="优先级" width="80">
        <template #default="{ row }">
          <el-tag :type="row.priorityLevel === 3 ? 'danger' : row.priorityLevel === 2 ? 'warning' : 'info'" size="small">
            {{ row.priorityLevel === 3 ? '特急' : row.priorityLevel === 2 ? '紧急' : '普通' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="statusLabel" label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="statusType(row.status)" size="small">{{ row.statusLabel }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="buildingName" label="位置" width="120" show-overflow-tooltip />
      <el-table-column prop="workerName" label="维修人" width="100">
        <template #default="{ row }">{{ row.workerName || '-' }}</template>
      </el-table-column>
      <el-table-column prop="createTime" label="创建时间" width="170" />
      <el-table-column label="操作" width="200" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" size="small" @click="viewDetail(row.id)">详情</el-button>
          <el-button
            v-if="isAdmin && row.status === 0"
            link
            type="success"
            size="small"
            @click="acceptOrder(row)"
          >受理</el-button>
          <el-button
            v-if="isAdmin && [0, 1, 2].includes(row.status)"
            link
            type="warning"
            size="small"
            @click="openAssignDialog(row)"
          >{{ row.workerId ? '改派' : '派单' }}</el-button>
          <el-button v-if="row.status === 0" link type="danger" size="small" @click="cancelOrder(row.id)">取消</el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 分页 -->
    <el-pagination
      v-model:current-page="pagination.current"
      v-model:page-size="pagination.size"
      :total="pagination.total"
      :page-sizes="[10, 20, 50]"
      layout="total, sizes, prev, pager, next, jumper"
      class="pagination"
      @size-change="fetchOrders"
      @current-change="fetchOrders"
    />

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
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { orderApi, userApi } from '@/api'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const userStore = useUserStore()
const loading = ref(false)
const orders = ref([])

// 仅管理员（ADMIN）可查看并处理全部工单
const isAdmin = computed(() => userStore.role === 'ADMIN')
// 管理员默认查看全部工单，可切换到“我的工单”
const viewScope = ref('all')

const queryParams = reactive({
  status: '',
  keyword: ''
})

const pagination = reactive({
  current: 1,
  size: 10,
  total: 0
})

// 派单对话框状态
const assignVisible = ref(false)
const assignLoading = ref(false)
const workers = ref([])
const aiRecommendations = ref([])
const currentOrder = ref({})
const assignForm = reactive({ workerId: null, method: 'MANUAL' })

const headerTitle = computed(() => {
  if (!isAdmin.value) return '我的报修工单'
  return viewScope.value === 'all' ? '全部报修工单' : '我的报修工单'
})

const assignDialogTitle = computed(() => (currentOrder.value.workerId ? '改派维修工' : '指派维修工'))

function handleScopeChange() {
  pagination.current = 1
  fetchOrders()
}

async function fetchOrders() {
  const userId = userStore.userInfo && userStore.userInfo.id
  // 管理员在“全部工单”视图下不传 userId，查询全量用户工单
  const queryAll = isAdmin.value && viewScope.value === 'all'
  if (!queryAll && !userId) {
    ElMessage.warning('登录信息已失效，请重新登录')
    return
  }
  loading.value = true
  try {
    const params = {
      current: pagination.current,
      size: pagination.size,
      status: queryParams.status !== '' && queryParams.status !== null ? queryParams.status : undefined,
      keyword: queryParams.keyword || undefined
    }
    if (!queryAll) {
      params.userId = userId
    }
    const res = await orderApi.list(params)
    orders.value = res.data.records
    pagination.total = res.data.total
  } catch (e) {
    // 错误提示已由 axios 拦截器统一处理
  } finally {
    loading.value = false
  }
}

function statusType(status) {
  const map = { 0: 'danger', 1: 'warning', 2: '', 3: 'success', 4: 'info', 5: 'info' }
  return map[status] || ''
}

function viewDetail(id) {
  router.push(`/order-detail/${id}`)
}

// 管理员受理工单
async function acceptOrder(row) {
  try {
    await ElMessageBox.confirm('确定受理该工单吗？', '提示', { type: 'info' })
    await orderApi.accept(row.id)
    ElMessage.success('已受理')
    fetchOrders()
  } catch (e) {
    // 用户点击取消或接口报错
  }
}

async function cancelOrder(id) {
  try {
    await ElMessageBox.confirm('确定要取消该工单吗？', '提示', { type: 'warning' })
    await orderApi.cancel(id)
    ElMessage.success('已取消')
    fetchOrders()
  } catch (e) {
    // 用户点击取消或接口报错
  }
}

// 打开派单对话框：并行加载启用中的维修工与 AI 推荐
async function openAssignDialog(row) {
  currentOrder.value = row
  assignForm.workerId = null
  assignForm.method = 'MANUAL'
  workers.value = []
  aiRecommendations.value = []
  assignVisible.value = true
  await Promise.all([loadWorkers(), loadAiRecommendations(row)])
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

async function loadAiRecommendations(row) {
  try {
    const res = await orderApi.aiMatch(row.categoryId, row.buildingId)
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
    await orderApi.assign(currentOrder.value.id, { workerId: best.workerId, method: 'AI' })
    ElMessage.success(`AI 已自动派单给 ${best.workerName}`)
    assignVisible.value = false
    fetchOrders()
  } catch (e) {
    // 错误提示已由 axios 拦截器统一处理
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
    await orderApi.assign(currentOrder.value.id, {
      workerId: assignForm.workerId,
      method: assignForm.method
    })
    ElMessage.success('派单成功')
    assignVisible.value = false
    fetchOrders()
  } catch (e) {
    // 错误提示已由 axios 拦截器统一处理
  } finally {
    assignLoading.value = false
  }
}

onMounted(fetchOrders)
</script>

<style scoped>
.list-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

.pagination {
  margin-top: 20px;
  display: flex;
  justify-content: flex-end;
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
</style>
