<template>
  <div class="page-container" v-loading="loading">
    <div class="page-header">
      <div class="page-title">统计报表</div>
      <div class="filter-row" v-if="canLib">
        <el-date-picker v-model="dateRange" type="daterange" range-separator="至"
                        start-placeholder="开始" end-placeholder="结束" value-format="YYYY-MM-DD" />
        <el-select v-model="groupBy" style="width: 110px">
          <el-option label="按月" value="month" />
          <el-option label="按日" value="day" />
        </el-select>
        <el-button type="primary" @click="load">查询</el-button>
        <el-button @click="exportBorrow">导出借阅流水</el-button>
        <el-button @click="exportTop">导出热门图书</el-button>
      </div>
    </div>

    <!-- 概览卡片（管理员/馆员可见） -->
    <el-row :gutter="20" class="stat-row" v-if="canLib">
      <el-col :xs="12" :md="6" v-for="card in cards" :key="card.label">
        <el-card shadow="hover">
          <div class="stat-number">{{ card.value }}</div>
          <div class="stat-label">{{ card.label }}</div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="20" v-if="canLib">
      <el-col :xs="24" :md="16">
        <el-card shadow="never">
          <div class="chart-title">借阅量趋势</div>
          <div ref="trendChart" class="chart"></div>
        </el-card>
      </el-col>
      <el-col :xs="24" :md="8">
        <el-card shadow="never">
          <div class="chart-title">热门图书 TOP10</div>
          <el-table :data="topBooks" size="small" stripe>
            <el-table-column prop="bookname" label="书名" min-width="140" show-overflow-tooltip />
            <el-table-column prop="borrowCount" label="借阅" width="70" align="center" />
            <el-table-column prop="stock" label="库存" width="70" align="center" />
          </el-table>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="20" class="chart-row" v-if="canLib">
      <el-col :xs="24" :md="12">
        <el-card shadow="never">
          <div class="chart-title">分类资源利用率</div>
          <el-table :data="byCategory" size="small" stripe>
            <el-table-column prop="category" label="分类" min-width="110" />
            <el-table-column prop="bookCount" label="种数" width="70" align="center" />
            <el-table-column prop="stock" label="库存" width="70" align="center" />
            <el-table-column prop="borrowCount" label="在借" width="70" align="center" />
          </el-table>
        </el-card>
      </el-col>
      <el-col :xs="24" :md="12">
        <el-card shadow="never">
          <div class="chart-title">采购建议清单</div>
          <el-table :data="purchase" size="small" stripe>
            <el-table-column prop="bookname" label="书名" min-width="140" show-overflow-tooltip />
            <el-table-column prop="stock" label="库存" width="70" align="center" />
            <el-table-column prop="borrowCount" label="借阅次数" width="80" align="center" />
            <el-table-column prop="price" label="定价" width="80" align="center" />
          </el-table>
        </el-card>
      </el-col>
    </el-row>

    <el-card shadow="never" class="chart-row" v-if="canLib">
      <div class="chart-title">到馆人次（近似口径：成功登录 / 借阅行为，跨渠道不去重）</div>
      <el-table :data="visits" size="small" stripe>
        <el-table-column prop="period" label="日期" width="120" />
        <el-table-column prop="loginVisits" label="成功登录" width="100" align="center" />
        <el-table-column prop="borrowVisits" label="借阅行为" width="100" align="center" />
      </el-table>
    </el-card>

    <el-card shadow="never" v-if="canFinance">
      <div class="perm-header">
        <div class="chart-title">财务对账</div>
        <el-button v-if="canAdmin" link type="primary" @click="loadConsistency">一致性校验</el-button>
      </div>
      <el-descriptions :column="4" border size="small" v-if="finance">
        <el-descriptions-item label="欠费总额(元)">{{ finance.unpaidFee }}</el-descriptions-item>
        <el-descriptions-item label="累计缴费(元)">{{ finance.paidFee }}</el-descriptions-item>
        <el-descriptions-item label="欠费记录">{{ finance.unpaidRecords }}</el-descriptions-item>
        <el-descriptions-item label="欠费人数">{{ finance.unpaidUsers }}</el-descriptions-item>
      </el-descriptions>
      <el-table :data="unpaid" size="small" stripe style="margin-top: 12px">
        <el-table-column prop="username" label="读者" width="140" />
        <el-table-column prop="realName" label="姓名" width="120" />
        <el-table-column prop="unpaidRecords" label="欠费记录" width="100" align="center" />
        <el-table-column prop="unpaidFee" label="欠费金额(元)" width="120" align="center" />
      </el-table>
      <el-alert v-if="canAdmin && consistency" style="margin-top: 12px"
                :type="consistency.consistent ? 'success' : 'error'" :closable="false"
                :title="`流水条数 ${consistency.flowCount}，报表口径 ${consistency.reportCount}，${consistency.consistent ? '一致' : '不一致'}`" />
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, nextTick } from 'vue'
import * as echarts from 'echarts'
import reportApi from '../api/report'
import { useUserStore } from '../store/user'

const store = useUserStore()
const loading = ref(false)
const dateRange = ref([])
const groupBy = ref('month')
const overall = ref({})
const trendChart = ref()
let chart = null

const cards = computed(() => {
  const o = overall.value.utilizationOverall || {}
  return [
    { label: '图书种类', value: o.totalBooks ?? 0 },
    { label: '库存总量', value: o.totalStock ?? 0 },
    { label: '当前在借', value: o.borrowed ?? 0 },
    { label: '累计借阅', value: o.totalBorrow ?? 0 }
  ]
})
const topBooks = computed(() => overall.value.topBooks || [])
const byCategory = computed(() => overall.value.utilizationByCategory || [])
const purchase = computed(() => overall.value.purchaseSuggest || [])
const visits = computed(() => overall.value.visits || [])

const finance = ref(null)
const unpaid = ref([])
const consistency = ref(null)
const canFinance = computed(() => store.canFinanceReport())
const canLib = computed(() => store.canLibraryReport())
const canAdmin = computed(() => store.hasRole('ADMIN'))

function params() {
  const p = { groupBy: groupBy.value }
  if (dateRange.value && dateRange.value.length === 2) {
    p.start = dateRange.value[0]
    p.end = dateRange.value[1]
  }
  return p
}

async function load() {
  loading.value = true
  try {
    if (canLib.value) {
      const res = await reportApi.overview(params())
      overall.value = res.data
      await nextTick()
      renderTrend()
    }
    if (canFinance.value) {
      const [fo, fu] = await Promise.all([reportApi.financeOverview(), reportApi.unpaidDetails()])
      finance.value = fo.data
      unpaid.value = fu.data
    }
  } finally {
    loading.value = false
  }
}

function renderTrend() {
  const data = overall.value.trend || []
  if (!trendChart.value) return
  chart?.dispose()
  chart = echarts.init(trendChart.value)
  chart.setOption({
    tooltip: { trigger: 'axis' },
    grid: { left: '3%', right: '4%', bottom: '3%', containLabel: true },
    xAxis: { type: 'category', data: data.map(i => i.period), boundaryGap: false },
    yAxis: { type: 'value', minInterval: 1 },
    series: [{ name: '借阅量', type: 'line', smooth: true, data: data.map(i => i.count),
      areaStyle: { opacity: 0.15 } }]
  })
}

async function loadConsistency() {
  const res = await reportApi.consistency()
  consistency.value = res.data
}

function downloadBlob(res, filename) {
  // 兼容两种形态：拦截器返回完整 response（res.data 为 Blob），或直接返回 Blob
  const data = res && res.data instanceof Blob ? res.data : (res instanceof Blob ? res : null)
  if (!data) {
    ElMessage.error('导出失败，未获取到文件数据')
    return
  }
  const blob = new Blob([data], {
    type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'
  })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = filename
  a.click()
  URL.revokeObjectURL(url)
}

async function exportBorrow() {
  const res = await reportApi.exportBorrow(params())
  downloadBlob(res, '借阅流水报表.xlsx')
}

async function exportTop() {
  const res = await reportApi.exportTopBooks(params())
  downloadBlob(res, '热门图书报表.xlsx')
}

onMounted(load)
window.addEventListener('resize', () => chart?.resize())
</script>

<style scoped>
.stat-row { margin-bottom: 20px; }
.stat-number { font-size: 26px; font-weight: 700; color: #303133; }
.stat-label { color: #909399; font-size: 13px; margin-top: 4px; }
.chart-row { margin-bottom: 20px; }
.chart { height: 280px; }
.chart-title { font-size: 15px; font-weight: 600; margin-bottom: 12px; }
.filter-row { display: flex; gap: 12px; flex-wrap: wrap; }
.perm-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 12px; }
</style>
