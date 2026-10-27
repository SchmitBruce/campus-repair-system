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

    <!-- 操作按钮 -->
    <div class="actions" v-if="order.status === 0 || order.status === 3">
      <el-button v-if="order.status === 0" type="danger" @click="handleCancel">取消工单</el-button>
      <el-button v-if="order.status === 3" type="primary" @click="showEvaluate = true">评价工单</el-button>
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
  </el-card>
</template>

<script setup>
import { ref, reactive, computed, onMounted, onBeforeUnmount } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { orderApi } from '@/api'

const route = useRoute()
const router = useRouter()
const loading = ref(false)
const order = ref({})
const logs = ref([])
const showEvaluate = ref(false)
const evalForm = reactive({ score: 5, comment: '' })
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
