<template>
  <div class="statistics" v-loading="loading">
    <!-- 统计概览卡片 -->
    <el-row :gutter="20" class="overview-cards">
      <el-col :span="6">
        <el-card shadow="hover" class="overview-card">
          <div class="ov-value">{{ stats.total }}</div>
          <div class="ov-label">总工单</div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="overview-card">
          <div class="ov-value">{{ stats.pending }}</div>
          <div class="ov-label">待处理</div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="overview-card">
          <div class="ov-value">{{ stats.completionRate }}%</div>
          <div class="ov-label">完成率</div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="overview-card">
          <div class="ov-value">{{ stats.avgResponseHours }}</div>
          <div class="ov-label">平均响应(h)</div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 运行指标 -->
    <el-card shadow="never" class="metrics-card">
      <el-descriptions :column="5" border size="small">
        <el-descriptions-item label="处理中">{{ stats.processing }}</el-descriptions-item>
        <el-descriptions-item label="已完成">{{ stats.completed }}</el-descriptions-item>
        <el-descriptions-item label="已取消">{{ stats.cancelled }}</el-descriptions-item>
        <el-descriptions-item label="平均完成时长(h)">{{ stats.avgCompleteHours }}</el-descriptions-item>
        <el-descriptions-item label="平均评分">{{ stats.avgScore }}</el-descriptions-item>
      </el-descriptions>
    </el-card>

    <el-row :gutter="20">
      <!-- 按分类统计柱状图 -->
      <el-col :span="12">
        <el-card shadow="never">
          <template #header>各分类工单分布</template>
          <div v-if="categoryDistribution.length" ref="barChartRef" style="height: 350px;"></div>
          <el-empty v-else description="暂无数据" :image-size="80" />
        </el-card>
      </el-col>

      <!-- 按月趋势折线图 -->
      <el-col :span="12">
        <el-card shadow="never">
          <template #header>月度趋势 (近6月)</template>
          <div ref="lineChartRef" style="height: 350px;"></div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="20" style="margin-top: 20px;">
      <!-- 优先级分布饼图 -->
      <el-col :span="8">
        <el-card shadow="never">
          <template #header>优先级分布</template>
          <div v-if="stats.total" ref="pieChartRef" style="height: 320px;"></div>
          <el-empty v-else description="暂无数据" :image-size="80" />
        </el-card>
      </el-col>

      <!-- 维修人员绩效排行 -->
      <el-col :span="16">
        <el-card shadow="never">
          <template #header>维修人员绩效排行</template>
          <el-table :data="workerRankings" stripe show-empty empty-text="暂无维修人员数据">
            <el-table-column type="index" label="排名" width="60" />
            <el-table-column prop="name" label="姓名" width="100" />
            <el-table-column prop="total" label="接单数" width="90" align="right" />
            <el-table-column prop="completed" label="完成数" width="90" align="right" />
            <el-table-column prop="rate" label="完成率" width="150" align="right">
              <template #default="{ row }">
                <el-progress :percentage="Math.min(row.rate, 100)" :stroke-width="8" style="width: 100px; display: inline-block; vertical-align: middle;" />
              </template>
            </el-table-column>
            <el-table-column prop="avgHours" label="平均耗时(h)" width="110" align="right" />
            <el-table-column prop="avgScore" label="平均评分" align="right" />
          </el-table>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="20" style="margin-top: 20px;">
      <!-- 楼栋报修分布 -->
      <el-col :span="24">
        <el-card shadow="never">
          <template #header>各楼栋报修数量（前 10）</template>
          <el-table :data="buildingDistribution" stripe show-empty empty-text="暂无楼栋报修数据">
            <el-table-column prop="name" label="楼栋" />
            <el-table-column prop="count" label="报修数" align="right">
              <template #default="{ row }">
                <el-tag type="danger" size="small">{{ row.count }}</el-tag>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, nextTick, onMounted } from 'vue'
import * as echarts from 'echarts'
import { statisticsApi } from '@/api'

const loading = ref(false)
const barChartRef = ref(null)
const lineChartRef = ref(null)
const pieChartRef = ref(null)

const stats = ref({
  total: 0,
  pending: 0,
  processing: 0,
  completed: 0,
  cancelled: 0,
  completionRate: 0,
  avgResponseHours: 0,
  avgCompleteHours: 0,
  avgScore: 0
})
const categoryDistribution = ref([])
const monthlyTrend = ref([])
const priorityDistribution = ref([])
const workerRankings = ref([])
const buildingDistribution = ref([])

async function fetchStatistics() {
  loading.value = true
  try {
    const res = await statisticsApi.overview()
    const d = res.data || {}
    stats.value = {
      total: d.total || 0,
      pending: d.pending || 0,
      processing: d.processing || 0,
      completed: d.completed || 0,
      cancelled: d.cancelled || 0,
      completionRate: d.completionRate || 0,
      avgResponseHours: d.avgResponseHours || 0,
      avgCompleteHours: d.avgCompleteHours || 0,
      avgScore: d.avgScore || 0
    }
    categoryDistribution.value = d.categoryDistribution || []
    monthlyTrend.value = d.monthlyTrend || []
    priorityDistribution.value = d.priorityDistribution || []
    workerRankings.value = d.workerRankings || []
    buildingDistribution.value = d.buildingDistribution || []
    await nextTick()
    renderCharts()
  } catch (e) {
    // 拦截器已提示
  } finally {
    loading.value = false
  }
}

function renderCharts() {
  if (barChartRef.value && categoryDistribution.value.length) {
    const barChart = echarts.init(barChartRef.value)
    barChart.setOption({
      tooltip: { trigger: 'axis' },
      grid: { left: 40, right: 20, top: 30, bottom: 40 },
      xAxis: {
        type: 'category',
        data: categoryDistribution.value.map(i => i.name),
        axisLabel: { interval: 0 }
      },
      yAxis: { type: 'value', minInterval: 1 },
      series: [{
        type: 'bar',
        barMaxWidth: 48,
        data: categoryDistribution.value.map(i => i.count),
        itemStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: '#409EFF' },
            { offset: 1, color: '#a0cfff' }
          ])
        }
      }]
    })
    window.addEventListener('resize', () => barChart.resize())
  }

  if (lineChartRef.value) {
    const lineChart = echarts.init(lineChartRef.value)
    lineChart.setOption({
      tooltip: { trigger: 'axis' },
      legend: { data: ['新增工单', '已完成'] },
      grid: { left: 40, right: 20, top: 40, bottom: 40 },
      xAxis: { type: 'category', data: monthlyTrend.value.map(i => i.month) },
      yAxis: { type: 'value', minInterval: 1 },
      series: [
        {
          name: '新增工单',
          type: 'line',
          smooth: true,
          data: monthlyTrend.value.map(i => i.created),
          itemStyle: { color: '#409EFF' }
        },
        {
          name: '已完成',
          type: 'line',
          smooth: true,
          data: monthlyTrend.value.map(i => i.completed),
          itemStyle: { color: '#67C23A' }
        }
      ]
    })
    window.addEventListener('resize', () => lineChart.resize())
  }

  if (pieChartRef.value && stats.value.total) {
    const pieChart = echarts.init(pieChartRef.value)
    pieChart.setOption({
      tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)' },
      legend: { bottom: 0 },
      series: [{
        type: 'pie',
        radius: ['40%', '65%'],
        center: ['50%', '45%'],
        data: priorityDistribution.value.map(i => ({ name: i.name, value: i.count })),
        itemStyle: { borderColor: '#fff', borderWidth: 2 }
      }]
    })
    window.addEventListener('resize', () => pieChart.resize())
  }
}

onMounted(fetchStatistics)
</script>

<style scoped>
.statistics {
  padding-bottom: 20px;
}

.overview-cards {
  margin-bottom: 20px;
}

.overview-card {
  text-align: center;
  cursor: default;
}

.ov-value {
  font-size: 32px;
  font-weight: bold;
  color: #409EFF;
}

.ov-label {
  font-size: 14px;
  color: #909399;
  margin-top: 8px;
}

.metrics-card {
  margin-bottom: 20px;
}
</style>
