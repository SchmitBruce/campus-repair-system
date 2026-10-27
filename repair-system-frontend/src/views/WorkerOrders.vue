<template>
  <el-card>
    <template #header>
      <div class="list-header">
        <span>维修工单大厅</span>
        <el-button type="primary" @click="fetchOrders">刷新</el-button>
      </div>
    </template>

    <el-form :inline="true" :model="queryParams">
      <el-form-item label="状态">
        <el-select v-model="queryParams.status" placeholder="全部" clearable @change="fetchOrders">
          <el-option label="待受理" :value="0" />
          <el-option label="已受理" :value="1" />
          <el-option label="处理中" :value="2" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-checkbox v-model="onlyMine" @change="fetchOrders">只看我的工单</el-checkbox>
      </el-form-item>
    </el-form>

    <el-table :data="orders" stripe v-loading="loading">
      <el-table-column prop="orderNo" label="工单号" width="180" />
      <el-table-column prop="title" label="标题" min-width="150" show-overflow-tooltip />
      <el-table-column prop="description" label="描述" min-width="200" show-overflow-tooltip />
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
      <el-table-column prop="buildingName" label="楼栋" width="130" show-overflow-tooltip />
      <el-table-column prop="locationDetail" label="位置" width="150" show-overflow-tooltip />
      <el-table-column prop="workerName" label="维修人" width="100">
        <template #default="{ row }">{{ row.workerName || '待接单' }}</template>
      </el-table-column>
      <el-table-column prop="createTime" label="创建时间" width="170" />
      <el-table-column label="操作" width="220" fixed="right">
        <template #default="{ row }">
          <el-button v-if="canClaim(row)" link type="warning" size="small" @click="claimOrder(row.id)">接单</el-button>
          <el-button v-if="canStart(row)" link type="primary" size="small" @click="startProcess(row.id)">开始处理</el-button>
          <el-button v-if="canComplete(row)" link type="success" size="small" @click="completeOrder(row.id)">完成</el-button>
          <el-button link type="primary" size="small" @click="$router.push(`/order-detail/${row.id}`)">详情</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination
      v-model:current-page="pagination.current"
      v-model:page-size="pagination.size"
      :total="pagination.total"
      layout="total, sizes, prev, pager, next"
      class="pagination"
      @size-change="fetchOrders"
      @current-change="fetchOrders"
    />
  </el-card>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { orderApi } from '@/api'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()
const loading = ref(false)
const orders = ref([])
const onlyMine = ref(false)

const queryParams = reactive({ status: '' })
const pagination = reactive({ current: 1, size: 10, total: 0 })

const myId = () => userStore.userInfo && userStore.userInfo.id

function isMine(row) {
  return row.workerId && Number(row.workerId) === Number(myId())
}

function canClaim(row) {
  return !row.workerId && (row.status === 0 || row.status === 1)
}

function canStart(row) {
  return isMine(row) && (row.status === 1 || row.status === 0)
}

function canComplete(row) {
  return isMine(row) && row.status === 2
}

async function fetchOrders() {
  loading.value = true
  try {
    const params = {
      current: pagination.current,
      size: pagination.size,
      status: queryParams.status !== '' && queryParams.status !== null ? queryParams.status : undefined
    }
    if (onlyMine.value && myId()) {
      params.workerId = myId()
    }
    const res = await orderApi.list(params)
    orders.value = res.data.records
    pagination.total = res.data.total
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

async function claimOrder(id) {
  try {
    await ElMessageBox.confirm('确定接下这个工单吗？', '接单确认', { type: 'info' })
    await orderApi.claim(id)
    ElMessage.success('接单成功，工单已进入处理中')
    fetchOrders()
  } catch (e) {
    // 取消或接口报错
  }
}

async function startProcess(id) {
  try {
    await ElMessageBox.confirm('确定开始处理该工单？', '提示', { type: 'info' })
    await orderApi.start(id)
    ElMessage.success('已开始处理')
    fetchOrders()
  } catch (e) {}
}

async function completeOrder(id) {
  try {
    await ElMessageBox.confirm('确定该工单已维修完成？', '提示', { type: 'success' })
    await orderApi.complete(id, { remark: '维修完成' })
    ElMessage.success('工单已完成')
    fetchOrders()
  } catch (e) {}
}

onMounted(fetchOrders)
</script>

<style scoped>
.list-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.pagination {
  margin-top: 20px;
  display: flex;
  justify-content: flex-end;
}
</style>
