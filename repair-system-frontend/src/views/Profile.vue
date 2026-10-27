<template>
  <el-card>
    <template #header>
      <h3 style="margin: 0; font-size: 18px;">个人中心</h3>
    </template>

    <el-descriptions :column="2" border class="profile-info">
      <el-descriptions-item label="用户名">{{ userStore.userInfo.username }}</el-descriptions-item>
      <el-descriptions-item label="角色">{{ roleMap[userStore.userInfo.role] || userStore.userInfo.role }}</el-descriptions-item>
      <el-descriptions-item label="真实姓名">{{ userStore.userInfo.realName }}</el-descriptions-item>
      <el-descriptions-item label="手机号">{{ userStore.userInfo.phone || '-' }}</el-descriptions-item>
      <el-descriptions-item label="邮箱">{{ userStore.userInfo.email || '-' }}</el-descriptions-item>
      <el-descriptions-item label="创建时间">{{ userStore.userInfo.createTime }}</el-descriptions-item>
    </el-descriptions>

    <el-divider />

    <h4 style="margin-bottom: 16px;">修改资料</h4>
    <el-form :model="editForm" label-width="100px" style="max-width: 500px">
      <el-form-item label="姓名">
        <el-input v-model="editForm.realName" />
      </el-form-item>
      <el-form-item label="手机号">
        <el-input v-model="editForm.phone" />
      </el-form-item>
      <el-form-item label="邮箱">
        <el-input v-model="editForm.email" />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" :loading="saving" @click="handleSave">保存修改</el-button>
      </el-form-item>
    </el-form>
  </el-card>
</template>

<script setup>
import { reactive, ref, onMounted } from 'vue'
import { useUserStore } from '@/stores/user'
import { ElMessage } from 'element-plus'
import { userApi } from '@/api'

const userStore = useUserStore()
const saving = ref(false)
const roleMap = { STUDENT: '学生/教职工', WORKER: '维修师傅', OPERATOR: '业务管理员', ADMIN: '系统管理员' }

const editForm = reactive({
  realName: userStore.userInfo.realName || '',
  phone: userStore.userInfo.phone || '',
  email: userStore.userInfo.email || ''
})

function syncFormFromStore() {
  editForm.realName = userStore.userInfo.realName || ''
  editForm.phone = userStore.userInfo.phone || ''
  editForm.email = userStore.userInfo.email || ''
}

async function handleSave() {
  if (!editForm.realName) {
    ElMessage.warning('姓名不能为空')
    return
  }
  saving.value = true
  try {
    await userApi.updateProfile({ ...editForm })
    // 重新拉取用户信息，同步 Pinia 与 localStorage
    await userStore.fetchUserInfo()
    syncFormFromStore()
    ElMessage.success('保存成功')
  } catch (e) {
    // 拦截器已提示
  } finally {
    saving.value = false
  }
}

onMounted(async () => {
  syncFormFromStore()
  // 进入页面时刷新一次，确保显示最新资料
  try {
    await userStore.fetchUserInfo()
    syncFormFromStore()
  } catch (e) {}
})
</script>

<style scoped>
.profile-info {
  margin-bottom: 20px;
}
</style>
