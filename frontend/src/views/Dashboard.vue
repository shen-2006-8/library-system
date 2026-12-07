<template>
  <div class="page-container" v-loading="loading">
    <div class="page-header">
      <div>
        <div class="page-title">首页概览</div>
        <div class="welcome">欢迎回来，{{ store.userInfo?.realName || store.userInfo?.username }} 👋</div>
      </div>
      <el-button type="primary" @click="router.push('/books')" v-if="store.canManageBooks()">
        <el-icon><Plus /></el-icon> 管理图书
      </el-button>
    </div>

    <!-- 统计卡片 -->
    <el-row :gutter="20" class="stat-row">
      <el-col :xs="24" :sm="12" :md="6" v-for="card in statCards" :key="card.label">
        <el-card class="stat-card" shadow="hover">
          <div class="stat-item">
            <div class="stat-icon" :style="{ background: card.bg }">
              <el-icon :size="26" :color="card.color"><component :is="card.icon" /></el-icon>
            </div>
            <div>
              <div class="stat-number">{{ card.value }}</div>
              <div class="stat-label">{{ card.label }}</div>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 图表区 -->
    <el-row :gutter="20" class="chart-row">
      <el-col :xs="24" :md="16">
        <div class="chart-box">
          <div class="chart-title">月度借阅趋势</div>
          <div ref="lineChart" class="chart"></div>
        </div>
      </el-col>
      <el-col :xs="24" :md="8">
        <div class="chart-box">
          <div class="chart-title">借阅状态分布</div>
          <div ref="pieChart" class="chart"></div>
        </div>
      </el-col>
    </el-row>

    <el-row :gutter="20" v-if="store.isAdmin()">
      <el-col :span="24">
        <div class="chart-box">
          <div class="chart-title">用户角色分布</div>
          <div ref="roleChart" class="chart chart-small"></div>
        </div>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import * as echarts from 'echarts'
import statsApi from '../api/stats'
import { useUserStore } from '../store/user'

const router = useRouter()
const store = useUserStore()
const loading = ref(false)
const lineChart = ref()
const pieChart = ref()
const roleChart = ref()
const stats = reactive({ totalBorrow: 0, currentBorrowing: 0, overdue: 0, totalBooks: 0 })

const statCards = computed(() => [
  { label: '图书总数', value: stats.totalBooks, icon: 'Reading', color: '#667eea', bg: '#eef0ff' },
  { label: '累计借阅', value: stats.totalBorrow, icon: 'Tickets', color: '#67c23a', bg: '#f0f9eb' },
  { label: '当前在借', value: stats.currentBorrowing, icon: 'Timer', color: '#e6a23c', bg: '#fdf6ec' },
  { label: '逾期记录', value: stats.overdue, icon: 'Warning', color: '#f56c6c', bg: '#fef0f0' }
])

let charts = []

async function loadData() {
  loading.value = true
  try {
    const res = await statsApi.dashboard()
    const d = res.data
    stats.totalBorrow = d.totalBorrow
    stats.currentBorrowing = d.currentBorrowing
    stats.overdue = d.overdue
    stats.totalBooks = d.totalBooks

    await nextTick()
    renderCharts(d)
  } finally {
    loading.value = false
  }
}

function renderCharts(d) {
  charts.forEach(c => c.dispose())
  charts = []

  // 月度趋势折线图
  const months = d.byMonth?.map(i => i.month) || []
  const counts = d.byMonth?.map(i => i.count) || []
  if (lineChart.value) {
    const c = echarts.init(lineChart.value)
    c.setOption({
      tooltip: { trigger: 'axis' },
      grid: { left: '3%', right: '4%', bottom: '3%', containLabel: true },
      xAxis: { type: 'category', data: months.length ? months : ['暂无数据'], boundaryGap: false },
      yAxis: { type: 'value', minInterval: 1 },
      series: [{
        name: '借阅量', type: 'line', smooth: true,
        data: counts.length ? counts : [0],
        areaStyle: { color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
          { offset: 0, color: 'rgba(102,126,234,0.4)' },
          { offset: 1, color: 'rgba(102,126,234,0.05)' }
        ]) },
        lineStyle: { color: '#667eea', width: 3 },
        itemStyle: { color: '#667eea' }
      }]
    })
    charts.push(c)
  }

  // 状态分布饼图
  const statusMap = { BORROWED: '已借出', RETURNED: '已归还', OVERDUE: '逾期', OVERDUE_RETURNED: '逾期归还' }
  const pieData = (d.byStatus || []).map(i => ({ name: statusMap[i.status] || i.status, value: i.count }))
  if (pieChart.value) {
    const c = echarts.init(pieChart.value)
    c.setOption({
      tooltip: { trigger: 'item' },
      legend: { bottom: 0 },
      color: ['#e6a23c', '#67c23a', '#f56c6c', '#c0c4cc'],
      series: [{
        type: 'pie', radius: ['40%', '65%'], center: ['50%', '45%'],
        data: pieData.length ? pieData : [{ name: '暂无数据', value: 1 }],
        label: { formatter: '{b}: {c}' }
      }]
    })
    charts.push(c)
  }

  // 角色分布柱状图
  if (roleChart.value && store.isAdmin()) {
    const roles = d.roleDistribution || {}
    const c = echarts.init(roleChart.value)
    c.setOption({
      tooltip: { trigger: 'axis' },
      grid: { left: '3%', right: '4%', bottom: '3%', containLabel: true },
      xAxis: { type: 'category', data: ['读者', '图书管理员', '系统管理员'] },
      yAxis: { type: 'value', minInterval: 1 },
      series: [{
        type: 'bar', barWidth: '40%',
        data: [roles.READER || 0, roles.LIBRARIAN || 0, roles.ADMIN || 0],
        itemStyle: { color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
          { offset: 0, color: '#667eea' }, { offset: 1, color: '#764ba2' }
        ]), borderRadius: [6, 6, 0, 0] }
      }]
    })
    charts.push(c)
  }
}

onMounted(loadData)

// 响应式重绘
window.addEventListener('resize', () => charts.forEach(c => c.resize()))
</script>

<style scoped>
.welcome { color: #909399; font-size: 14px; margin-top: 6px; }
.stat-row { margin-bottom: 20px; }
.stat-item { display: flex; align-items: center; gap: 16px; }
.stat-icon { width: 56px; height: 56px; border-radius: 14px; display: flex; align-items: center; justify-content: center; }
.chart-row { margin-bottom: 20px; }
.chart { height: 300px; }
.chart-small { height: 240px; }
</style>
