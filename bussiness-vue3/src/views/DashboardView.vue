<template>
  <div class="dashboard">
    <div class="stat-grid">
      <div class="stat-card" v-for="card in cards" :key="card.label">
        <div class="stat-label">{{ card.label }}</div>
        <div class="stat-value">{{ card.value }}</div>
      </div>
    </div>

    <div class="panels">
      <div class="card">
        <div class="card-title">月度借阅趋势</div>
        <div v-if="monthly.length" class="trend">
          <div v-for="m in monthly" :key="m.month" class="trend-item">
            <div class="bar" :style="{ height: barHeight(m.count) }"></div>
            <div class="trend-label">{{ m.month }}</div>
            <div class="trend-count">{{ m.count }}</div>
          </div>
        </div>
        <div v-else class="empty">暂无借阅数据</div>
      </div>

      <div class="card">
        <div class="card-title">借阅状态分布</div>
        <div v-if="statusGroup.length" class="status-group">
          <div v-for="s in statusGroup" :key="s.status" class="status-row">
            <span class="badge" :class="statusBadge(s.status)">{{ statusText(s.status) }}</span>
            <span class="status-count">{{ s.count }} 册</span>
          </div>
        </div>
        <div v-else class="empty">暂无状态数据</div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { dashboard } from '../api/stats'

const stats = ref({})
const monthly = ref([])
const statusGroup = ref([])

const cards = computed(() => [
  { label: '馆藏总量', value: stats.value.totalBooks ?? 0 },
  { label: '在借中', value: stats.value.activeBorrow ?? 0 },
  { label: '已归还', value: stats.value.returned ?? 0 },
  { label: '逾期记录', value: stats.value.overdue ?? 0 },
  { label: '未缴费用', value: stats.value.unpaidFees ?? 0 },
  { label: '注册用户', value: stats.value.totalUsers ?? 0 }
])

function barHeight(count) {
  const max = Math.max(1, ...monthly.value.map((m) => Number(m.count) || 0))
  const h = Math.round((Number(count) || 0) / max * 120)
  return `${Math.max(6, h)}px`
}

function statusText(status) {
  const map = {
    BORROWED: '在借',
    RETURNED: '已归还',
    OVERDUE: '逾期未还',
    OVERDUE_RETURNED: '逾期归还'
  }
  return map[status] || status
}

function statusBadge(status) {
  const map = {
    BORROWED: 'badge-info',
    RETURNED: 'badge-success',
    OVERDUE: 'badge-danger',
    OVERDUE_RETURNED: 'badge-warning'
  }
  return map[status] || 'badge-info'
}

onMounted(async () => {
  try {
    const res = await dashboard()
    if (res.code === 200) {
      stats.value = res.data || {}
      monthly.value = stats.value.monthly || []
      statusGroup.value = stats.value.statusGroup || []
    }
  } catch (e) {
    console.error(e)
  }
})
</script>

<style scoped>
.dashboard {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.panels {
  display: grid;
  grid-template-columns: 2fr 1fr;
  gap: 16px;
}

.trend {
  display: flex;
  align-items: flex-end;
  gap: 18px;
  height: 180px;
  padding: 10px 4px 0;
}

.trend-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  flex: 1;
}

.bar {
  width: 28px;
  background: linear-gradient(180deg, #2563eb, #93c5fd);
  border-radius: 6px 6px 0 0;
}

.trend-label {
  font-size: 12px;
  color: var(--text-muted);
}

.trend-count {
  font-size: 12px;
  font-weight: 600;
}

.status-group {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.status-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.status-count {
  color: var(--text-muted);
  font-size: 14px;
}

@media (max-width: 900px) {
  .panels {
    grid-template-columns: 1fr;
  }
}
</style>
