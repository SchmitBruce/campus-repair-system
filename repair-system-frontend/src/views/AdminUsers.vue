<template>
  <el-card>
    <template #header>
      <div class="list-header">
        <span>用户管理</span>
        <el-button type="primary" icon="Plus" @click="showAddDialog = true">添加用户</el-button>
      </div>
    </template>

    <el-form :inline="true" :model="queryParams">
      <el-form-item label="角色">
        <el-select v-model="queryParams.role" placeholder="全部" clearable @change="fetchUsers">
          <el-option label="学生" value="STUDENT" />
          <el-option label="维修师傅" value="WORKER" />
          <el-option label="业务管理员" value="OPERATOR" />
          <el-option label="系统管理员" value="ADMIN" />
        </el-select>
      </el-form-item>
      <el-form-item label="状态">
        <el-select v-model="queryParams.status" placeholder="全部" clearable @change="fetchUsers">
          <el-option label="正常" :value="1" />
          <el-option label="禁用" :value="0" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="fetchUsers">搜索</el-button>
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
      <el-table-column prop="createTime" label="创建时间" width="170" />
      <el-table-column label="操作" width="150" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" size="small" @click="toggleStatus(row)">
            {{ row.status === 1 ? '禁用' : '启用' }}
          </el-button>
          <el-button link type="danger" size="small" @click="deleteUser(row.id)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination
      v-model:current-page="pagination.current"
      v-model:page-size="pagination.size"
      :total="pagination.total"
      layout="total, sizes, prev, pager, next"
      class="pagination"
      @size-change="fetchUsers"
      @current-change="fetchUsers"
    />

    <!-- 添加用户对话框 -->
    <el-dialog v-model="showAddDialog" title="添加用户" width="400px">
      <el-form :model="addForm" label-width="80px">
        <el-form-item label="用户名">
          <el-input v-model="addForm.username" />
        </el-form-item>
        <el-form-item label="密码">
          <el-input v-model="addForm.password" type="password" />
        </el-form-item>
        <el-form-item label="姓名">
          <el-input v-model="addForm.realName" />
        </el-form-item>
        <el-form-item label="角色">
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
        <el-button type="primary" @click="handleAddUser">确定</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { userApi } from '@/api'

const loading = ref(false)
const users = ref([])
const showAddDialog = ref(false)

const queryParams = reactive({ role: '', status: '' })
const pagination = reactive({ current: 1, size: 10, total: 0 })
const addForm = reactive({ username: '', password: '', realName: '', role: 'STUDENT' })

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
      ...queryParams
    }
    // TODO: 后端需要先实现 /api/users 分页查询接口
  } finally {
    loading.value = false
  }
}

async function toggleStatus(user) {
  const action = user.status === 1 ? '禁用' : '启用'
  await ElMessageBox.confirm(`确定要${action}该用户吗？`)
  ElMessage.info(`${action}功能待实现`)
}

async function deleteUser(id) {
  await ElMessageBox.confirm('确定要删除该用户吗？此操作不可恢复。', '警告', { type: 'warning' })
  ElMessage.info('删除功能待实现')
}

async function handleAddUser() {
  // 使用 register API
  try {
    await userApi.register(addForm)
    ElMessage.success('添加成功')
    showAddDialog.value = false
    fetchUsers()
  } catch (e) {
    ElMessage.error(e.message || '添加失败')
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

