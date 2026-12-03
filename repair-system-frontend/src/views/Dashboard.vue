<template>
  <div class="dashboard">
    <!-- 统计卡片 -->
    <el-row :gutter="20" class="stat-cards">
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card pending">
          <div class="stat-icon">📋</div>
          <div class="stat-info">
            <div class="stat-value">{{ stats.pending }}</div>
            <div class="stat-label">待处理工单</div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card processing">
          <div class="stat-icon">🔧</div>
          <div class="stat-info">
            <div class="stat-value">{{ stats.processing }}</div>
            <div class="stat-label">处理中</div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card completed">
          <div class="stat-icon">✅</div>
          <div class="stat-info">
            <div class="stat-value">{{ stats.completed }}</div>
            <div class="stat-label">已完成</div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card total">
          <div class="stat-icon">📊</div>
          <div class="stat-info">
            <div class="stat-value">{{ stats.total }}</div>
            <div class="stat-label">总工单数</div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 快捷入口 -->
    <el-card shadow="never" class="shortcut-card">
      <template #header>
        <span>快捷操作</span>
      </template>
      <el-row :gutter="16">
        <!-- 学生/教职工：提交报修、我的工单 -->
        <template v-if="isStudent">
          <el-col :span="12">
            <el-button type="primary" plain icon="DocumentAdd" size="large" class="shortcut-btn" @click="$router.push('/order-submit')">
              提交报修
            </el-button>
          </el-col>
          <el-col :span="12">
            <el-button type="success" plain icon="List" size="large" class="shortcut-btn" @click="$router.push('/my-orders')">
              我的工单
            </el-button>
          </el-col>
        </template>

        <!-- 维修人员：维修接单大厅 -->
        <template v-else-if="isWorker">
          <el-col :span="24">
            <el-button type="warning" plain icon="Tools" size="large" class="shortcut-btn" @click="$router.push('/worker-orders')">
              维修接单大厅
            </el-button>
          </el-col>
        </template>

        <!-- 管理员：工单调度管理、用户管理、统计分析 -->
        <template v-else-if="isAdmin">
          <el-col :span="8">
            <el-button type="primary" plain icon="List" size="large" class="shortcut-btn" @click="$router.push('/my-orders')">
              工单调度管理
            </el-button>
          </el-col>
          <el-col :span="8">
            <el-button type="success" plain icon="User" size="large" class="shortcut-btn" @click="$router.push('/admin-users')">
              用户管理
            </el-button>
          </el-col>
          <el-col :span="8">
            <el-button type="warning" plain icon="DataAnalysis" size="large" class="shortcut-btn" @click="$router.push('/statistics')">
              统计分析
            </el-button>
          </el-col>
        </template>
      </el-row>
    </el-card>

    <!-- 最新工单列表 -->
    <el-card shadow="never" class="recent-orders-card">
      <template #header>
        <div class="card-header">
          <span>最新工单</span>
          <el-button text @click="$router.push(recentOrdersPath)">查看全部 →</el-button>
        </div>
      </template>
      <el-table :data="recentOrders" stripe v-loading="loading" show-empty empty-text="暂无工单">
        <el-table-column prop="orderNo" label="工单号" width="180" />
        <el-table-column prop="title" label="标题" show-overflow-tooltip />
        <el-table-column prop="categoryName" label="分类" width="100">
          <template #default="{ row }">{{ row.categoryName || row.aiCategory || '-' }}</template>
        </el-table-column>
        <el-table-column prop="statusLabel" label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="statusType(row.status)">{{ row.statusLabel }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="180" />
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { orderApi, statisticsApi } from '@/api'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()
const loading = ref(false)
const recentOrders = ref([])
const stats = ref({ pending: 0, processing: 0, completed: 0, total: 0 })

// 三端角色：学生/教职工、维修人员、管理员
const isStudent = computed(() => userStore.role === 'STUDENT')
const isWorker = computed(() => userStore.role === 'WORKER')
const isAdmin = computed(() => userStore.role === 'ADMIN')

// “查看全部”去向：维修人员进入接单大厅，其余进入工单列表
const recentOrdersPath = computed(() => (isWorker.value ? '/worker-orders' : '/my-orders'))

async function fetchDashboard() {
  loading.value = true
  try {
    // 真实统计数据
    const s = await statisticsApi.overview()
    stats.value = {
      pending: s.data.pending || 0,
      processing: s.data.processing || 0,
      completed: s.data.completed || 0,
      total: s.data.total || 0
    }
    // 最近 5 条工单
    const res = await orderApi.list({ current: 1, size: 5 })
    recentOrders.value = res.data.records || []
  } catch (e) {
    // 拦截器已提示
  } finally {
    loading.value = false
  }
}

function statusType(status) {
  const map = { 0: 'danger', 1: 'warning', 2: '', 3: 'success', 4: 'info', 5: 'info' }
  return map[status] || ''
}

onMounted(fetchDashboard)
</script>

<style scoped>
.dashboard {
  padding-bottom: 20px;
}

.stat-cards {
  margin-bottom: 20px;
}

.stat-card {
  display: flex;
  align-items: center;
  gap: 16px;
  cursor: default;
}

.stat-icon {
  font-size: 36px;
  width: 56px;
  height: 56px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 8px;
  background-color: rgba(0,0,0,0.04);
}

.stat-value {
  font-size: 28px;
  font-weight: bold;
  color: #303133;
}

.stat-label {
  font-size: 13px;
  color: #909399;
  margin-top: 4px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.shortcut-card {
  margin-bottom: 20px;
}

.shortcut-btn {
  width: 100%;
}
</style>
