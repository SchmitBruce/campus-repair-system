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

      <el-form-item label="AI智能分析">
        <div v-if="aiResult" class="ai-result">
          <el-alert
            :title="`分类: ${aiResult.category} | 置信度: ${(aiResult.confidence * 100).toFixed(1)}%`"
            :type="aiResult.confidence >= 0.7 ? 'success' : 'warning'"
            show-icon
            closable
          />
        </div>
        <el-button v-else link type="primary" @click="previewAiClassify" :disabled="!form.description">
          🔍 预览AI分类结果
        </el-button>
      </el-form-item>

      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item label="维修分类" prop="categoryId">
            <el-select v-model="form.categoryId" placeholder="请选择维修分类" clearable>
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
            <el-select v-model="form.buildingId" placeholder="请选择楼栋" clearable @change="handleBuildingChange">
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

      <el-form-item label="上传图片">
        <el-upload
          action="/api/upload"
          list-type="picture-card"
          :auto-upload="false"
          :on-change="handleFileChange"
          :limit="5"
          :file-list="fileList"
        >
          <el-icon><Plus /></el-icon>
        </el-upload>
      </el-form-item>

      <el-form-item>
        <el-button type="primary" size="large" :loading="submitting" @click="handleSubmit">
          {{ submitting ? '提交中...' : '提交报修' }}
        </el-button>
        <el-button size="large" @click="$router.back()">返回</el-button>
      </el-form-item>
    </el-form>
  </el-card>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { orderApi, buildingApi } from '@/api'

const formRef = ref(null)
const submitting = ref(false)
const aiResult = ref(null)
const fileList = ref([])
const categories = ref([])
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

// 预览 AI 分类
async function previewAiClassify() {
  try {
    const res = await orderApi.aiClassify(form.description)
    aiResult.value = res.data
  } catch (e) {
    // 忽略错误
  }
}

// 加载分类和楼栋数据
async function loadDict() {
  // TODO: 后端需要先实现分类和楼栋的查询接口
}

function handleBuildingChange(val) {
  // 联动房间下拉
}

function handleFileChange(file, files) {
  fileList.value = files
}

async function handleSubmit() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  submitting.value = true
  try {
    const payload = {
      ...form,
      images: JSON.stringify(fileList.value.map(f => f.name))
    }
    await orderApi.submit(payload)
    ElMessage.success('报修工单提交成功！')
    $router.push('/my-orders')
  } catch (err) {
    ElMessage.error(err.message || '提交失败')
  } finally {
    submitting.value = false
  }
}

onMounted(loadDict)
</script>

<style scoped>
.ai-result {
  margin-top: 8px;
}
</style>

