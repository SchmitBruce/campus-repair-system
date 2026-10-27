<template>
  <el-card>
    <template #header>
      <div class="list-header">
        <span>我的报修工单</span>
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
      <el-table-column label="操作" width="100" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" size="small" @click="viewDetail(row.id)">详情</el-button>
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
  </el-card>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { orderApi } from '@/api'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const userStore = useUserStore()
const loading = ref(false)
const orders = ref([])

const queryParams = reactive({
  status: '',
  keyword: ''
})

const pagination = reactive({
  current: 1,
  size: 10,
  total: 0
})

async function fetchOrders() {
  const userId = userStore.userInfo && userStore.userInfo.id
  if (!userId) {
    ElMessage.warning('登录信息已失效，请重新登录')
    return
  }
  loading.value = true
  try {
    const params = {
      current: pagination.current,
      size: pagination.size,
      userId,
      status: queryParams.status !== '' && queryParams.status !== null ? queryParams.status : undefined,
      keyword: queryParams.keyword || undefined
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
