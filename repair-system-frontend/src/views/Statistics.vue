<template>
  <div class="statistics">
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
          <div class="ov-value">{{ stats.rate }}%</div>
          <div class="ov-label">完成率</div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="overview-card">
          <div class="ov-value">{{ stats.avgTime }}</div>
          <div class="ov-label">平均响应(h)</div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="20">
      <!-- 按分类统计柱状图 -->
      <el-col :span="12">
        <el-card shadow="never">
          <template #header>各分类工单分布</template>
          <div ref="barChartRef" style="height: 350px;"></div>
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
      <!-- 维修人员绩效排行 -->
      <el-col :span="12">
        <el-card shadow="never">
          <template #header>维修人员绩效排行</template>
          <el-table :data="workerRankings" stripe>
            <el-table-column type="index" label="排名" width="60" />
            <el-table-column prop="name" label="姓名" />
            <el-table-column prop="completed" label="完成数" align="right" />
            <el-table-column prop="rate" label="完成率" align="right">
              <template #default="{ row }">
                <el-progress :percentage="row.rate" :stroke-width="8" style="width: 100px; display: inline-block; vertical-align: middle;" />
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-col>

      <!-- 楼栋报修热力图（简化版表格） -->
      <el-col :span="12">
        <el-card shadow="never">
          <template #header>各楼栋报修数量</template>
          <el-table :data="buildingStats" stripe>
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
import { ref, onMounted } from 'vue'
import * as echarts from 'echarts'

const barChartRef = ref(null)
const lineChartRef = ref(null)

const stats = ref({
  total: 156,
  pending: 23,
  rate: 78.5,
  avgTime: 4.2
})

const workerRankings = ref([
  { name: '张师傅', completed: 45, rate: 92 },
  { name: '李师傅', completed: 38, rate: 85 },
  { name: '王师傅', completed: 30, rate: 78 },
  { name: '赵师傅', completed: 25, rate: 70 }
])

const buildingStats = ref([
  { name: '1栋宿舍', count: 32 },
  { name: '2栋宿舍', count: 28 },
  { name: '3栋宿舍', count: 25 },
  { name: '4栋宿舍', count: 22 },
  { name: '食堂', count: 18 }
])

onMounted(() => {
  // 分类分布 - 柱状图
  if (barChartRef.value) {
    const barChart = echarts.init(barChartRef.value)
    barChart.setOption({
      tooltip: { trigger: 'axis' },
      xAxis: {
        type: 'category',
        data: ['水电', '家具家电', '网络设施', '建筑维护', '消防安全']
      },
      yAxis: { type: 'value' },
      series: [{
        type: 'bar',
        data: [52, 38, 22, 28, 16],
        itemStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: '#409EFF' },
            { offset: 1, color: '#a0cfff' }
          ])
        }
      }]
    })
  }

  // 月度趋势 - 折线图
  if (lineChartRef.value) {
    const lineChart = echarts.init(lineChartRef.value)
    lineChart.setOption({
      tooltip: { trigger: 'axis' },
      legend: { data: ['新增工单', '已完成'] },
      xAxis: { type: 'category', data: ['4月', '5月', '6月', '7月', '8月', '9月'] },
      yAxis: { type: 'value' },
      series: [
        {
          name: '新增工单',
          type: 'line',
          smooth: true,
          data: [22, 35, 28, 30, 32, 25],
          itemStyle: { color: '#409EFF' }
        },
        {
          name: '已完成',
          type: 'line',
          smooth: true,
          data: [18, 30, 26, 28, 30, 22],
          itemStyle: { color: '#67C23A' }
        }
      ]
    })
  }
})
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
</style>

