<template>
  <el-card>
    <template #header>
      <div class="list-header">
        <span>楼栋管理</span>
        <el-button type="primary" icon="Plus" @click="showAddDialog = true">添加楼栋</el-button>
      </div>
    </template>

    <el-table :data="buildings" stripe>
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
          <el-button link type="danger" size="small" @click="deleteBuilding(row.id)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 添加/编辑对话框 -->
    <el-dialog v-model="showAddDialog" title="添加楼栋" width="500px">
      <el-form :model="buildingForm" label-width="100px">
        <el-form-item label="楼栋名称">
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
      </el-form>
      <template #footer>
        <el-button @click="showAddDialog = false">取消</el-button>
        <el-button type="primary" @click="handleSaveBuilding">确定</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'

const showAddDialog = ref(false)
const buildings = ref([])

const buildingForm = reactive({
  id: null,
  name: '',
  address: '',
  floors: 1,
  type: 'DORMITORY',
  contact: ''
})

const typeMap = {
  DORMITORY: '宿舍',
  CANTEEN: '食堂',
  CLASSROOM: '教室',
  OFFICE: '办公室',
  OTHER: '其他'
}

function editBuilding(building) {
  Object.assign(buildingForm, building)
  showAddDialog.value = true
}

async function deleteBuilding(id) {
  await ElMessageBox.confirm('确定删除该楼栋吗？')
  ElMessage.info('删除功能待实现')
}

async function handleSaveBuilding() {
  // TODO: 调用后端 API
  ElMessage.success('保存成功（需后端支持）')
  showAddDialog.value = false
  resetForm()
}

function resetForm() {
  Object.assign(buildingForm, { id: null, name: '', address: '', floors: 1, type: 'DORMITORY', contact: '' })
}

// 模拟数据
onMounted(() => {
  buildings.value = [
    { id: 1, name: '1栋男生宿舍', address: '东区', floors: 6, type: 'DORMITORY', contact: '13800001111', status: 1, createTime: '2024-09-01' },
    { id: 2, name: '2栋女生宿舍', address: '东区', floors: 5, type: 'DORMITORY', contact: '13800002222', status: 1, createTime: '2024-09-01' },
    { id: 3, name: '图书馆', address: '中心广场', floors: 4, type: 'CLASSROOM', contact: '13800003333', status: 1, createTime: '2024-09-01' },
    { id: 4, name: '第一食堂', address: '南区', floors: 2, type: 'CANTEEN', contact: '13800004444', status: 1, createTime: '2024-09-01' }
  ]
})
</script>

<style scoped>
.list-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
</style>

