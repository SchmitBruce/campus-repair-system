<template>
  <el-card>
    <template #header>
      <div class="list-header">
        <span>楼栋管理</span>
        <el-button type="primary" icon="Plus" @click="openAddDialog">添加楼栋</el-button>
      </div>
    </template>

    <el-table :data="buildings" stripe v-loading="loading">
      <el-table-column prop="id" label="ID" width="60" />
      <el-table-column prop="name" label="楼栋名称" />
      <el-table-column prop="address" label="地址" show-overflow-tooltip />
      <el-table-column prop="floors" label="楼层数" width="80" />
      <el-table-column prop="type" label="类型" width="100">
        <template #default="{ row }">
          <el-tag>{{ typeMap[row.type] || row.type }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="contact" label="联系电话" width="130" />
      <el-table-column prop="status" label="状态" width="80">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : 'danger'" size="small">
            {{ row.status === 1 ? '正常' : '停用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createTime" label="创建时间" width="170" />
      <el-table-column label="操作" width="150" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" size="small" @click="editBuilding(row)">编辑</el-button>
          <el-button link type="danger" size="small" @click="deleteBuilding(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-empty v-if="!loading && buildings.length === 0" description="暂无楼栋，点击右上角添加" />

    <!-- 添加/编辑对话框 -->
    <el-dialog v-model="showDialog" :title="buildingForm.id ? '编辑楼栋' : '添加楼栋'" width="500px">
      <el-form :model="buildingForm" label-width="100px">
        <el-form-item label="楼栋名称" required>
          <el-input v-model="buildingForm.name" placeholder="如: 3栋宿舍楼" />
        </el-form-item>
        <el-form-item label="地址">
          <el-input v-model="buildingForm.address" placeholder="详细地址" />
        </el-form-item>
        <el-form-item label="楼层数">
          <el-input-number v-model="buildingForm.floors" :min="1" :max="30" />
        </el-form-item>
        <el-form-item label="类型">
          <el-select v-model="buildingForm.type" style="width: 100%">
            <el-option label="宿舍" value="DORMITORY" />
            <el-option label="食堂" value="CANTEEN" />
            <el-option label="教室" value="CLASSROOM" />
            <el-option label="办公室" value="OFFICE" />
            <el-option label="其他" value="OTHER" />
          </el-select>
        </el-form-item>
        <el-form-item label="联系人电话">
          <el-input v-model="buildingForm.contact" placeholder="负责人联系电话" />
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="buildingForm.status" :active-value="1" :inactive-value="0" active-text="正常" inactive-text="停用" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showDialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="handleSaveBuilding">确定</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { buildingApi } from '@/api'

const loading = ref(false)
const saving = ref(false)
const showDialog = ref(false)
const buildings = ref([])

const buildingForm = reactive({
  id: null,
  name: '',
  address: '',
  floors: 1,
  type: 'DORMITORY',
  contact: '',
  status: 1
})

const typeMap = {
  DORMITORY: '宿舍',
  CANTEEN: '食堂',
  CLASSROOM: '教室',
  OFFICE: '办公室',
  OTHER: '其他'
}

async function fetchBuildings() {
  loading.value = true
  try {
    const res = await buildingApi.list()
    buildings.value = res.data || []
  } catch (e) {
    buildings.value = []
  } finally {
    loading.value = false
  }
}

function resetForm() {
  Object.assign(buildingForm, { id: null, name: '', address: '', floors: 1, type: 'DORMITORY', contact: '', status: 1 })
}

function openAddDialog() {
  resetForm()
  showDialog.value = true
}

function editBuilding(building) {
  Object.assign(buildingForm, {
    id: building.id,
    name: building.name,
    address: building.address,
    floors: building.floors,
    type: building.type,
    contact: building.contact,
    status: building.status
  })
  showDialog.value = true
}

async function handleSaveBuilding() {
  if (!buildingForm.name) {
    ElMessage.warning('请填写楼栋名称')
    return
  }
  saving.value = true
  try {
    const payload = {
      name: buildingForm.name,
      address: buildingForm.address,
      floors: buildingForm.floors,
      type: buildingForm.type,
      contact: buildingForm.contact,
      status: buildingForm.status
    }
    if (buildingForm.id) {
      await buildingApi.update(buildingForm.id, payload)
    } else {
      await buildingApi.create(payload)
    }
    ElMessage.success('保存成功')
    showDialog.value = false
    resetForm()
    fetchBuildings()
  } catch (e) {
    // 拦截器已提示
  } finally {
    saving.value = false
  }
}

async function deleteBuilding(building) {
  try {
    await ElMessageBox.confirm(`确定删除「${building.name}」吗？`, '警告', { type: 'warning' })
    await buildingApi.delete(building.id)
    ElMessage.success('删除成功')
    fetchBuildings()
  } catch (e) {}
}

onMounted(fetchBuildings)
</script>

<style scoped>
.list-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
</style>
