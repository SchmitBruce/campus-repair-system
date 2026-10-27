<template>
  <el-card>
    <template #header>
      <div class="list-header">
        <span>用户管理</span>
        <el-button type="primary" icon="Plus" @click="openAddDialog">添加用户</el-button>
      </div>
    </template>

    <el-form :inline="true" :model="queryParams">
      <el-form-item label="角色">
        <el-select v-model="queryParams.role" placeholder="全部" clearable @change="handleSearch">
          <el-option label="学生" value="STUDENT" />
          <el-option label="维修师傅" value="WORKER" />
          <el-option label="业务管理员" value="OPERATOR" />
          <el-option label="系统管理员" value="ADMIN" />
        </el-select>
      </el-form-item>
      <el-form-item label="状态">
        <el-select v-model="queryParams.status" placeholder="全部" clearable @change="handleSearch">
          <el-option label="正常" :value="1" />
          <el-option label="禁用" :value="0" />
        </el-select>
      </el-form-item>
      <el-form-item label="关键字">
        <el-input v-model="queryParams.keyword" placeholder="用户名/姓名" clearable @clear="handleSearch" @keyup.enter="handleSearch" style="width: 180px" />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="handleSearch">搜索</el-button>
      </el-form-item>
    </el-form>

    <el-table :data="users" stripe v-loading="loading">
      <el-table-column prop="id" label="ID" width="60" />
      <el-table-column prop="username" label="用户名" width="120" />
      <el-table-column prop="realName" label="姓名" width="100" />
      <el-table-column prop="phone" label="手机号" width="130" />
      <el-table-column prop="role" label="角色" width="100">
        <template #default="{ row }">
          <el-tag :type="roleTagType(row.role)">{{ roleMap[row.role] || row.role }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="status" label="状态" width="80">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : 'danger'" size="small">
            {{ row.status === 1 ? '正常' : '禁用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="lastLoginTime" label="最后登录" width="170">
        <template #default="{ row }">{{ row.lastLoginTime || '-' }}</template>
      </el-table-column>
      <el-table-column prop="createTime" label="创建时间" width="170" />
      <el-table-column label="操作" width="150" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" size="small" @click="toggleStatus(row)">
            {{ row.status === 1 ? '禁用' : '启用' }}
          </el-button>
          <el-button link type="danger" size="small" @click="deleteUser(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination
      v-model:current-page="pagination.current"
      v-model:page-size="pagination.size"
      :total="pagination.total"
      :page-sizes="[10, 20, 50]"
      layout="total, sizes, prev, pager, next"
      class="pagination"
      @size-change="fetchUsers"
      @current-change="fetchUsers"
    />

    <!-- 添加用户对话框 -->
    <el-dialog v-model="showAddDialog" title="添加用户" width="400px">
      <el-form :model="addForm" label-width="80px">
        <el-form-item label="用户名" required>
          <el-input v-model="addForm.username" />
        </el-form-item>
        <el-form-item label="密码" required>
          <el-input v-model="addForm.password" type="password" show-password />
        </el-form-item>
        <el-form-item label="姓名" required>
          <el-input v-model="addForm.realName" />
        </el-form-item>
        <el-form-item label="手机号">
          <el-input v-model="addForm.phone" />
        </el-form-item>
        <el-form-item label="角色" required>
          <el-select v-model="addForm.role" style="width: 100%">
            <el-option label="学生" value="STUDENT" />
            <el-option label="维修师傅" value="WORKER" />
            <el-option label="业务管理员" value="OPERATOR" />
            <el-option label="系统管理员" value="ADMIN" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showAddDialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="handleAddUser">确定</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { userApi } from '@/api'

const loading = ref(false)
const saving = ref(false)
const users = ref([])
const showAddDialog = ref(false)

const queryParams = reactive({ role: '', status: '', keyword: '' })
const pagination = reactive({ current: 1, size: 10, total: 0 })
const addForm = reactive({ username: '', password: '', realName: '', phone: '', role: 'STUDENT' })

const roleMap = { STUDENT: '学生', WORKER: '维修师傅', OPERATOR: '管理员', ADMIN: '超级管理员' }
function roleTagType(role) {
  const map = { STUDENT: 'info', WORKER: 'warning', OPERATOR: 'success', ADMIN: 'danger' }
  return map[role] || 'info'
}

async function fetchUsers() {
  loading.value = true
  try {
    const params = {
      current: pagination.current,
      size: pagination.size,
      role: queryParams.role || undefined,
      status: queryParams.status !== '' && queryParams.status !== null ? queryParams.status : undefined,
      keyword: queryParams.keyword || undefined
    }
    const res = await userApi.page(params)
    users.value = res.data.records
    pagination.total = res.data.total
  } catch (e) {
    // 拦截器已提示
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  pagination.current = 1
  fetchUsers()
}

function openAddDialog() {
  Object.assign(addForm, { username: '', password: '', realName: '', phone: '', role: 'STUDENT' })
  showAddDialog.value = true
}

async function toggleStatus(user) {
  const action = user.status === 1 ? '禁用' : '启用'
  try {
    await ElMessageBox.confirm(`确定要${action}用户「${user.username}」吗？`, '提示', { type: 'warning' })
    await userApi.updateStatus(user.id, user.status === 1 ? 0 : 1)
    ElMessage.success(`${action}成功`)
    fetchUsers()
  } catch (e) {}
}

async function deleteUser(user) {
  try {
    await ElMessageBox.confirm(`确定要删除用户「${user.username}」吗？`, '警告', { type: 'warning' })
    await userApi.remove(user.id)
    ElMessage.success('删除成功')
    fetchUsers()
  } catch (e) {}
}

async function handleAddUser() {
  if (!addForm.username || !addForm.password || !addForm.realName) {
    ElMessage.warning('用户名、密码、姓名为必填项')
    return
  }
  saving.value = true
  try {
    await userApi.create({ ...addForm })
    ElMessage.success('添加成功')
    showAddDialog.value = false
    fetchUsers()
  } catch (e) {
    // 拦截器已提示（如用户名已存在）
  } finally {
    saving.value = false
  }
}

onMounted(fetchUsers)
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
