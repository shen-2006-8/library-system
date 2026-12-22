<template>
  <div>
    <div class="stat-grid">
      <div class="stat-card">
        <div class="stat-label">未缴笔数</div>
        <div class="stat-value">{{ unpaidCount }}</div>
      </div>
      <div class="stat-card">
        <div class="stat-label">未缴金额（元）</div>
        <div class="stat-value">{{ unpaidAmount }}</div>
      </div>
    </div>

    <div class="table-wrap" style="margin-top:16px">
      <table class="table">
        <thead>
          <tr>
            <th>书名</th>
            <th>缴费人</th>
            <th>金额</th>
            <th>逾期天数</th>
            <th>状态</th>
            <th>缴费时间</th>
            <th>备注</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="fee in list" :key="fee.id">
            <td>{{ fee.bookName }}</td>
            <td>{{ fee.realName || fee.username || '—' }}</td>
            <td>¥{{ Number(fee.amount).toFixed(2) }}</td>
            <td>{{ fee.feeDays || 0 }} 天</td>
            <td><span class="badge" :class="statusBadge(fee.status)">
              {{ statusText(fee.status) }}
            </span></td>
            <td class="muted">{{ fee.payTime || '—' }}</td>
            <td class="muted">{{ fee.remark || '—' }}</td>
            <td>
              <button v-if="fee.status === 'UNPAID'" class="btn btn-primary btn-sm" @click="onPay(fee)">
                {{ isFinance ? '登记缴费' : '缴费' }}
              </button>
              <span v-else class="muted">—</span>
            </td>
          </tr>
          <tr v-if="!list.length">
            <td colspan="8" class="empty">暂无费用记录</td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { myFees, allFees, payFee } from '../api/fee'
import { userStore } from '../store/user'

const isFinance = userStore.role === 'FINANCE'
const list = ref([])

function statusText(status) {
  if (status === 'PAID') return '已缴'
  if (status === 'WAIVED') return '已减免'
  return '未缴'
}

function statusBadge(status) {
  if (status === 'PAID') return 'badge-success'
  if (status === 'WAIVED') return 'badge-info'
  return 'badge-danger'
}

const unpaid = computed(() => list.value.filter((f) => f.status === 'UNPAID'))
const unpaidCount = computed(() => unpaid.value.length)
const unpaidAmount = computed(() =>
  unpaid.value.reduce((sum, f) => sum + Number(f.amount || 0), 0).toFixed(2)
)

async function load() {
  try {
    const res = isFinance ? await allFees() : await myFees()
    if (res.code === 200) list.value = res.data || []
  } catch (e) {
    console.error(e)
  }
}

async function onPay(fee) {
  if (!window.confirm(`确认缴纳《${fee.bookName}》欠费 ¥${Number(fee.amount).toFixed(2)}？`)) return
  try {
    const res = await payFee(fee.id)
    if (res.code === 200) {
      window.alert('缴费成功')
      load()
    } else {
      window.alert(res.message || '缴费失败')
    }
  } catch (e) {
    window.alert(e.message)
  }
}

onMounted(load)
</script>
