<template>
  <el-card>
    <template #header>
      <h3 style="margin: 0; font-size: 18px;">提交报修工单</h3>
    </template>

    <el-form
      ref="formRef"
      :model="form"
      :rules="rules"
      label-width="100px"
      label-position="right"
    >
      <el-form-item label="报修标题" prop="title">
        <el-input v-model="form.title" placeholder="请简要描述报修内容" maxlength="200" show-word-limit />
      </el-form-item>

      <el-form-item label="详细描述" prop="description">
        <el-input
          v-model="form.description"
          type="textarea"
          :rows="6"
          placeholder="请详细描述故障情况...（AI将根据您的描述自动分类和定优先级）"
          maxlength="1000"
          show-word-limit
        />
      </el-form-item>

      <el-form-item label="现场照片">
        <div>
          <el-upload
            v-model:file-list="fileList"
            :class="{ 'hide-upload': fileList.length >= 3 }"
            :http-request="handleUpload"
            :on-error="handleUploadError"
            list-type="picture-card"
            accept="image/jpeg,image/png,image/gif,image/webp"
            :limit="3"
          >
            <el-icon><Plus /></el-icon>
          </el-upload>
          <div class="upload-tip">最多 3 张，支持 jpg / png / gif / webp，单张不超过 10MB</div>
        </div>
      </el-form-item>

      <el-form-item label="AI智能分析">
        <div v-if="aiResult" class="ai-result">
          <el-alert
            :title="`分类: ${aiResult.category} | 置信度: ${(aiResult.confidence * 100).toFixed(1)}%`"
            :type="aiResult.confidence >= 0.7 ? 'success' : 'warning'"
            show-icon
            closable
            @close="aiResult = null"
          />
        </div>
        <el-button v-else link type="primary" :disabled="!form.description" :loading="aiLoading" @click="previewAiClassify">
          预览AI分类结果
        </el-button>
      </el-form-item>

      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item label="维修分类" prop="categoryId">
            <el-select v-model="form.categoryId" placeholder="请选择维修分类" clearable style="width: 100%">
              <el-option
                v-for="cat in categories"
                :key="cat.id"
                :label="cat.name"
                :value="cat.id"
              />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="所在楼栋" prop="buildingId">
            <el-select
              v-model="form.buildingId"
              :placeholder="buildings.length ? '请选择楼栋' : '暂无楼栋，请联系管理员添加'"
              clearable
              style="width: 100%"
            >
              <el-option
                v-for="b in buildings"
                :key="b.id"
                :label="b.name"
                :value="b.id"
              />
            </el-select>
          </el-form-item>
        </el-col>
      </el-row>

      <el-form-item label="详细位置" prop="locationDetail">
        <el-input v-model="form.locationDetail" placeholder="如: 3栋201室 / 食堂一楼西侧" />
      </el-form-item>

      <el-form-item>
        <el-button type="primary" size="large" :loading="submitting" @click="handleSubmit">
          {{ submitting ? '提交中...' : '提交报修' }}
        </el-button>
        <el-button size="large" @click="router.back()">返回</el-button>
      </el-form-item>
    </el-form>
  </el-card>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { orderApi, buildingApi, uploadApi } from '@/api'

const router = useRouter()
const formRef = ref(null)
const submitting = ref(false)
const aiLoading = ref(false)
const aiResult = ref(null)
const fileList = ref([])
const categories = ref([
  { id: 1, name: '水电维修' },
  { id: 2, name: '家具家电' },
  { id: 3, name: '网络设施' },
  { id: 4, name: '建筑维护' },
  { id: 5, name: '消防安全' }
])
const buildings = ref([])

const form = reactive({
  title: '',
  description: '',
  categoryId: null,
  buildingId: null,
  locationDetail: ''
})

const rules = {
  title: [{ required: true, message: '请输入报修标题', trigger: 'blur' }],
  description: [{ required: true, message: '请输入详细描述', trigger: 'blur' }]
}

async function loadBuildings() {
  try {
    const res = await buildingApi.list()
    buildings.value = res.data || []
  } catch (e) {
    buildings.value = []
  }
}

/** 自定义上传：调后端 /api/upload/image */
async function handleUpload(options) {
  const fd = new FormData()
  fd.append('file', options.file)
  try {
    const res = await uploadApi.image(fd)
    options.onSuccess(res.data)
  } catch (e) {
    options.onError(e)
  }
}

function handleUploadError() {
  ElMessage.error('图片上传失败，可重试或先不传图片')
}

function imageUrls() {
  return fileList.value
    .map(f => (f.response && f.response.url) || f.url || '')
    .filter(u => u && u.indexOf('blob:') !== 0)
}

async function previewAiClassify() {
  aiLoading.value = true
  try {
    const res = await orderApi.aiClassify(form.description)
    aiResult.value = res.data
  } catch (e) {
    // 后端未启动时静默忽略
  } finally {
    aiLoading.value = false
  }
}

async function handleSubmit() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  // 还有图片正在上传时不允许提交
  const uploading = fileList.value.some(f => f.status === 'uploading' || f.status === 'ready')
  if (uploading) {
    ElMessage.warning('图片还在上传中，请稍后再提交')
    return
  }

  submitting.value = true
  try {
    const urls = imageUrls()
    const payload = { ...form, images: urls.length ? JSON.stringify(urls) : null }
    await orderApi.submit(payload)
    ElMessage.success('报修工单提交成功！')
    router.push('/my-orders')
  } catch (err) {
    // 拦截器已提示
  } finally {
    submitting.value = false
  }
}

onMounted(loadBuildings)
</script>

<style scoped>
.ai-result {
  margin-top: 8px;
}
.upload-tip {
  font-size: 12px;
  color: #909399;
  margin-top: 4px;
}
.hide-upload :deep(.el-upload--picture-card) {
  display: none;
}
</style>
