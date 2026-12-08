<template>
  <div class="page-container" v-loading="loading">
    <div class="page-header">
      <div>
        <div class="page-title">首页概览</div>
        <div class="welcome">欢迎回来，{{ store.userInfo?.realName || store.userInfo?.username }} 👋</div>
      </div>
      <div class="now-time" v-if="store.isAdmin()">{{ nowTime }}</div>
    </div>

    <!-- ================= 系统管理员 ADMIN ================= -->
    <template v-if="store.isAdmin()">
      <el-row :gutter="20" class="stat-row">
        <el-col :xs="12" :sm="12" :md="6" v-for="card in adminCards" :key="card.label">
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
      <el-row :gutter="20" class="chart-row">
        <el-col :xs="24" :md="16">
          <div class="chart-box">
            <div class="chart-title">近 7 天系统访问趋势</div>
            <div ref="adminLine" class="chart"></div>
          </div>
        </el-col>
        <el-col :xs="24" :md="8">
          <div class="chart-box">
            <div class="chart-title">用户角色分布</div>
            <div ref="adminPie" class="chart"></div>
          </div>
        </el-col>
      </el-row>
    </template>

    <!-- ================= 图书管理员 LIBRARIAN ================= -->
    <template v-else-if="store.canManageBooks()">
      <el-row :gutter="20" class="stat-row">
        <el-col :xs="12" :sm="12" :md="6" v-for="card in libCards" :key="card.label">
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
      <el-row :gutter="20" class="chart-row">
        <el-col :xs="24" :md="16">
          <div class="chart-box">
            <div class="chart-title">近 30 天借阅趋势</div>
            <div ref="libLine" class="chart"></div>
          </div>
        </el-col>
        <el-col :xs="24" :md="8">
          <div class="chart-box">
            <div class="chart-title">热门图书 TOP5</div>
            <div ref="libTop" class="chart"></div>
          </div>
        </el-col>
      </el-row>
    </template>

    <!-- ================= 财务管理员 FINANCE ================= -->
    <template v-else-if="store.canFinanceReport()">
      <el-row :gutter="20" class="stat-row">
        <el-col :xs="12" :sm="12" :md="6" v-for="card in finCards" :key="card.label">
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
      <el-row :gutter="20" class="chart-row">
        <el-col :xs="24" :md="16">
          <div class="chart-box">
            <div class="chart-title">近 30 天财务收入趋势</div>
            <div ref="finLine" class="chart"></div>
          </div>
        </el-col>
        <el-col :xs="24" :md="8">
          <div class="chart-box">
            <div class="chart-title">缴费状态分布</div>
            <div ref="finPie" class="chart"></div>
          </div>
        </el-col>
      </el-row>
    </template>

    <!-- ================= 普通读者 READER ================= -->
    <template v-else>
      <el-row :gutter="20" class="stat-row">
        <el-col :xs="12" :sm="12" :md="6" v-for="card in readerCards" :key="card.label">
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
      <el-row :gutter="20" class="chart-row">
        <el-col :xs="24" :md="10">
          <div class="chart-box">
            <div class="chart-title">个人借阅分类占比</div>
            <div ref="readerPie" class="chart"></div>
          </div>
        </el-col>
        <el-col :xs="24" :md="14">
          <div class="chart-box recent-box">
            <div class="chart-title">我的最近借阅</div>
            <el-table :data="dash.reader.recentBorrows" size="small" stripe empty-text="暂无借阅记录">
              <el-table-column prop="bookName" label="书名" min-width="150" show-overflow-tooltip />
              <el-table-column prop="borrowDate" label="借阅日期" width="110" />
              <el-table-column prop="dueDate" label="应还日期" width="110" />
              <el-table-column label="状态" width="100">
                <template #default="{ row }">{{ statusLabel(row.status) }}</template>
              </el-table-column>
              <el-table-column prop="renewCount" label="续借" width="70" align="center" />
            </el-table>
          </div>
        </el-col>
      </el-row>
    </template>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, onBeforeUnmount, nextTick } from 'vue'
import * as echarts from 'echarts'
import statsApi from '../api/stats'
import { useUserStore } from '../store/user'

const store = useUserStore()
const loading = ref(false)
const nowTime = ref('')

const dash = reactive({
  admin: { cards: {}, loginTrend: [], roleDistribution: {} },
  librarian: { cards: {}, borrowTrend: [], topBooks: [] },
  finance: { cards: {}, incomeTrend: [], feeStatusDist: [] },
  reader: { cards: {}, categoryShare: [], recentBorrows: [] }
})

// 莫兰迪低饱和配色
const PALETTE = ['#8b9dc3', '#93b7a8', '#d9a679', '#c9a3a3', '#a3b8c9', '#b8a9c9']
const ROLE_LABEL = { ADMIN: '系统管理员', LIBRARIAN: '图书管理员', FINANCE: '财务人员', READER: '普通读者' }
const STATUS_LABEL = { BORROWED: '已借出', RETURNED: '已归还', OVERDUE: '逾期', OVERDUE_RETURNED: '逾期归还' }

const adminCards = computed(() => [
  { label: '总用户数', value: dash.admin.cards.totalUsers ?? 0, icon: 'UserFilled', color: '#8b9dc3', bg: '#eef0f8' },
  { label: '今日登录', value: dash.admin.cards.todayLogins ?? 0, icon: 'Connection', color: '#93b7a8', bg: '#eef6f2' },
  { label: '操作日志数', value: dash.admin.cards.operationLogs ?? 0, icon: 'Document', color: '#d9a679', bg: '#faf3ec' },
  { label: '当前时间', value: '实时', icon: 'Clock', color: '#c9a3a3', bg: '#f8f0f0' }
])

const libCards = computed(() => [
  { label: '待定价新书', value: dash.librarian.cards.pendingPrice ?? 0, icon: 'DocumentAdd', color: '#8b9dc3', bg: '#eef0f8' },
  { label: '在借总册数', value: dash.librarian.cards.activeBorrowing ?? 0, icon: 'Tickets', color: '#93b7a8', bg: '#eef6f2' },
  { label: '今日到期', value: dash.librarian.cards.dueToday ?? 0, icon: 'Timer', color: '#d9a679', bg: '#faf3ec' },
  { label: '逾期未还', value: dash.librarian.cards.overdueUnreturned ?? 0, icon: 'Warning', color: '#c9a3a3', bg: '#f8f0f0' }
])

const finCards = computed(() => [
  { label: '今日收缴(元)', value: money(dash.finance.cards.todayCollected), icon: 'Wallet', color: '#93b7a8', bg: '#eef6f2' },
  { label: '未缴欠费总额(元)', value: money(dash.finance.cards.unpaidTotal), icon: 'Money', color: '#c9a3a3', bg: '#f8f0f0' },
  { label: '待缴费人数', value: dash.finance.cards.unpaidUsers ?? 0, icon: 'User', color: '#8b9dc3', bg: '#eef0f8' },
  { label: '待定价图书', value: dash.finance.cards.pendingPrice ?? 0, icon: 'PriceTag', color: '#d9a679', bg: '#faf3ec' }
])

const readerCards = computed(() => [
  { label: '当前在借', value: dash.reader.cards.activeCount ?? 0, icon: 'Tickets', color: '#8b9dc3', bg: '#eef0f8' },
  { label: '欠费状态', value: dash.reader.cards.hasUnpaid ? '有欠费' : '无欠费', icon: 'Wallet', color: dash.reader.cards.hasUnpaid ? '#c9a3a3' : '#93b7a8', bg: dash.reader.cards.hasUnpaid ? '#f8f0f0' : '#eef6f2' },
  { label: '可借额度(册)', value: dash.reader.cards.quotaLeft ?? 0, icon: 'CreditCard', color: '#93b7a8', bg: '#eef6f2' },
  { label: '本月新书推荐', value: dash.reader.cards.newRecommend ?? 0, icon: 'Star', color: '#d9a679', bg: '#faf3ec' }
])

let charts = []
let timer = null

function money(v) {
  if (v == null || v === '') return '0.00'
  return Number(v).toFixed(2)
}
function statusLabel(s) { return STATUS_LABEL[s] || s || '-' }

function lastNDays(n) {
  const arr = []
  const today = new Date()
  for (let i = n - 1; i >= 0; i--) {
    const d = new Date(today)
    d.setDate(d.getDate() - i)
    arr.push(d.toISOString().slice(0, 10))
  }
  return arr
}

function fillTrend(trend, days, key) {
  const axis = lastNDays(days)
  const map = Object.fromEntries(trend.map(i => [i.period, Number(i[key]) || 0]))
  return { axis, values: axis.map(d => map[d] || 0) }
}

async function loadData() {
  loading.value = true
  try {
    const res = await statsApi.dashboard()
    const d = res.data || {}
    if (d.admin) dash.admin = { ...dash.admin, ...d.admin }
    if (d.librarian) dash.librarian = { ...dash.librarian, ...d.librarian }
    if (d.finance) dash.finance = { ...dash.finance, ...d.finance }
    if (d.reader) dash.reader = { ...dash.reader, ...d.reader }
    await nextTick()
    renderCharts()
  } finally {
    loading.value = false
  }
}

function baseGrid() {
  return { left: '3%', right: '4%', bottom: '3%', containLabel: true }
}

function renderCharts() {
  charts.forEach(c => c.dispose())
  charts = []

  if (store.isAdmin()) {
    // 访问趋势折线
    const t = fillTrend(dash.admin.loginTrend, 7, 'count')
    if (adminLine.value) {
      const c = echarts.init(adminLine.value)
      c.setOption({
        tooltip: { trigger: 'axis' },
        grid: baseGrid(),
        xAxis: { type: 'category', data: t.axis.map(x => x.slice(5)), boundaryGap: false },
        yAxis: { type: 'value', minInterval: 1 },
        series: [{
          name: '访问量', type: 'line', smooth: true, data: t.values,
          areaStyle: { color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: 'rgba(139,157,195,0.4)' }, { offset: 1, color: 'rgba(139,157,195,0.05)' }]) },
          lineStyle: { color: '#8b9dc3', width: 3 }, itemStyle: { color: '#8b9dc3' }
        }]
      })
      charts.push(c)
    }
    // 角色分布饼图
    const dist = dash.admin.roleDistribution || {}
    const pieData = Object.keys(dist).map(k => ({ name: ROLE_LABEL[k] || k, value: Number(dist[k]) || 0 }))
    if (adminPie.value) {
      const c = echarts.init(adminPie.value)
      c.setOption({
        tooltip: { trigger: 'item' }, legend: { bottom: 0 }, color: PALETTE,
        series: [{ type: 'pie', radius: ['40%', '65%'], center: ['50%', '45%'],
          data: pieData.length ? pieData : [{ name: '暂无数据', value: 1 }], label: { formatter: '{b}: {c}' } }]
      })
      charts.push(c)
    }
  } else if (store.canManageBooks()) {
    const t = fillTrend(dash.librarian.borrowTrend, 30, 'count')
    if (libLine.value) {
      const c = echarts.init(libLine.value)
      c.setOption({
        tooltip: { trigger: 'axis' }, grid: baseGrid(),
        xAxis: { type: 'category', data: t.axis.map(x => x.slice(5)), boundaryGap: false },
        yAxis: { type: 'value', minInterval: 1 },
        series: [{
          name: '借阅量', type: 'line', smooth: true, data: t.values,
          areaStyle: { color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: 'rgba(147,183,168,0.4)' }, { offset: 1, color: 'rgba(147,183,168,0.05)' }]) },
          lineStyle: { color: '#93b7a8', width: 3 }, itemStyle: { color: '#93b7a8' }
        }]
      })
      charts.push(c)
    }
    const top = dash.librarian.topBooks || []
    if (libTop.value) {
      const c = echarts.init(libTop.value)
      c.setOption({
        tooltip: { trigger: 'axis' }, grid: { left: '3%', right: '8%', bottom: '3%', containLabel: true },
        xAxis: { type: 'value', minInterval: 1 },
        yAxis: { type: 'category', inverse: true, data: top.map(i => i.bookname || '未命名') },
        series: [{
          type: 'bar', barWidth: '55%', data: top.map(i => Number(i.borrowCount) || 0),
          itemStyle: { color: '#8b9dc3', borderRadius: [0, 6, 6, 0] }, label: { show: true, position: 'right' }
        }]
      })
      charts.push(c)
    }
  } else if (store.canFinanceReport()) {
    const t = fillTrend(dash.finance.incomeTrend, 30, 'amount')
    if (finLine.value) {
      const c = echarts.init(finLine.value)
      c.setOption({
        tooltip: { trigger: 'axis' }, grid: baseGrid(),
        xAxis: { type: 'category', data: t.axis.map(x => x.slice(5)), boundaryGap: false },
        yAxis: { type: 'value' },
        series: [{
          name: '收缴金额', type: 'line', smooth: true, data: t.values,
          areaStyle: { color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: 'rgba(217,166,121,0.4)' }, { offset: 1, color: 'rgba(217,166,121,0.05)' }]) },
          lineStyle: { color: '#d9a679', width: 3 }, itemStyle: { color: '#d9a679' }
        }]
      })
      charts.push(c)
    }
    const dist = dash.finance.feeStatusDist || []
    const statusMap = { UNPAID: '未缴费', PAID: '已缴费' }
    const pieData = dist.map(i => ({ name: statusMap[i.status] || i.status, value: Number(i.count) || 0 }))
    if (finPie.value) {
      const c = echarts.init(finPie.value)
      c.setOption({
        tooltip: { trigger: 'item' }, legend: { bottom: 0 }, color: ['#c9a3a3', '#93b7a8'],
        series: [{ type: 'pie', radius: ['40%', '65%'], center: ['50%', '45%'],
          data: pieData.length ? pieData : [{ name: '暂无数据', value: 1 }], label: { formatter: '{b}: {c}' } }]
      })
      charts.push(c)
    }
  } else {
    const share = dash.reader.categoryShare || []
    const pieData = share.map(i => ({ name: i.category, value: Number(i.count) || 0 }))
    if (readerPie.value) {
      const c = echarts.init(readerPie.value)
      c.setOption({
        tooltip: { trigger: 'item' }, legend: { bottom: 0 }, color: PALETTE,
        series: [{ type: 'pie', radius: ['40%', '65%'], center: ['50%', '45%'],
          data: pieData.length ? pieData : [{ name: '暂无数据', value: 1 }], label: { formatter: '{b}: {c}' } }]
      })
      charts.push(c)
    }
  }
}

function refreshTime() {
  nowTime.value = new Date().toLocaleString('zh-CN', { hour12: false })
}

onMounted(() => {
  loadData()
  refreshTime()
  timer = setInterval(refreshTime, 1000)
  window.addEventListener('resize', onResize)
})

function onResize() { charts.forEach(c => c.resize()) }

onBeforeUnmount(() => {
  if (timer) clearInterval(timer)
  window.removeEventListener('resize', onResize)
  charts.forEach(c => c.dispose())
  charts = []
})

// 图表容器引用（按角色声明）
const adminLine = ref(); const adminPie = ref()
const libLine = ref(); const libTop = ref()
const finLine = ref(); const finPie = ref()
const readerPie = ref()
</script>

<style scoped>
.welcome { color: #909399; font-size: 14px; margin-top: 6px; }
.now-time { color: #8b9dc3; font-size: 14px; font-weight: 600; }
.stat-row { margin-bottom: 20px; }
.stat-item { display: flex; align-items: center; gap: 16px; }
.stat-icon { width: 56px; height: 56px; border-radius: 14px; display: flex; align-items: center; justify-content: center; flex-shrink: 0; }
.stat-number { font-size: 24px; font-weight: 700; color: #303133; }
.stat-label { font-size: 13px; color: #909399; margin-top: 2px; }
.chart-row { margin-bottom: 20px; }
.chart { height: 300px; }
.chart-box { background: #fff; border-radius: 12px; padding: 18px; height: 100%; }
.chart-title { font-size: 15px; font-weight: 600; color: #303133; margin-bottom: 12px; }
.recent-box .el-table { margin-top: 4px; }
</style>
