<template>
  <div>
    <div class="toolbar">
      <select v-model="filterStatus" class="select">
        <option value="">全部状态</option>
        <option value="BORROWED">在借</option>
        <option value="OVERDUE">逾期未还</option>
        <option value="RETURNED">已归还</option>
        <option value="OVERDUE_RETURNED">逾期归还</option>
      </select>
      <button class="btn btn-primary" @click="load">刷新</button>
    </div>

    <div class="table-wrap">
      <table class="table">
        <thead>
          <tr>
            <th>编号</th>
            <th>书名</th>
            <th>借阅人</th>
            <th>借阅日期</th>
            <th>应还日期</th>
            <th>归还日期</th>
            <th>状态</th>
            <th>续借次数</th>
            <th>费用状态</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="record in filteredList" :key="record.id">
            <td class="muted">{{ record.id }}</td>
            <td>{{ record.bookName }}</td>
            <td>{{ record.username || '—' }}</td>
            <td class="muted">{{ record.borrowDate }}</td>
            <td class="muted">{{ record.dueDate }}</td>
            <td class="muted">{{ record.returnDate || '—' }}</td>
            <td><span class="badge" :class="statusBadge(record.status)">{{ statusText(record.status) }}</span></td>
            <td>{{ record.renewCount || 0 }}</td>
            <td><span class="badge" :class="feeBadge(record.feeStatus)">{{ feeText(record.feeStatus) }}</span></td>
            <td class="actions">
              <button class="btn btn-ghost btn-sm" :disabled="!renewable(record)" @click="onRenew(record)">续借</button>
              <button class="btn btn-primary btn-sm" :disabled="!returnable(record)" @click="onReturn(record)">归还</button>
              <button v-if="canWaive(record)" class="btn btn-ghost btn-sm" @click="onWaive(record)">申请减免</button>
            </td>
          </tr>
          <tr v-if="!filteredList.length">
            <td colspan="10" class="empty">暂无借阅记录</td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { listBorrows, renewBorrow, returnBorrow } from '../api/borrow'
import { proposeApproval } from '../api/approval'
import { userStore } from '../store/user'

const list = ref([])
const filterStatus = ref('')
// 减免只能由图书管理员"提议"，财务审批，系统核销
const waivable = userStore.hasPerm('fee:propose')

function canWaive(record) {
  return waivable && record.feeStatus === 'UNPAID'
}

async function onWaive(record) {
  const reason = window.prompt(
    `对《${record.bookName}》的未缴费用发起减免申请，请填写业务依据（将提交财务审批）：`,
    '读者特殊情况，申请减免'
  )
  if (reason === null) return
  try {
    const res = await proposeApproval({
      bizType: 'FEE_WAIVER',
      bizKey: String(record.id),
      title: `费用减免申请（借阅记录 ${record.id}）`,
      reason,
      payload: { borrowRecordId: String(record.id) }
    })
    window.alert(res.code === 200 ? '已提交，等待财务审批' : (res.message || '提交失败'))
  } catch (e) {
    window.alert(e.message)
  }
}

const filteredList = computed(() => {
  if (!filterStatus.value) return list.value
  return list.value.filter((r) => r.status === filterStatus.value)
})

async function load() {
  try {
    const res = await listBorrows()
    if (res.code === 200) list.value = res.data || []
  } catch (e) {
    console.error(e)
  }
}

function renewable(record) {
  return record.active === 1 && (record.status === 'BORROWED' || record.status === 'OVERDUE')
}

function returnable(record) {
  return record.active === 1
}

function statusText(status) {
  const map = {
    BORROWED: '在借',
    OVERDUE: '逾期未还',
    RETURNED: '已归还',
    OVERDUE_RETURNED: '逾期归还'
  }
  return map[status] || status
}

function statusBadge(status) {
  const map = {
    BORROWED: 'badge-info',
    OVERDUE: 'badge-danger',
    RETURNED: 'badge-success',
    OVERDUE_RETURNED: 'badge-warning'
  }
  return map[status] || 'badge-info'
}

function feeText(status) {
  const map = { PAID: '已结清', UNPAID: '未结清' }
  return map[status] || '—'
}

function feeBadge(status) {
  const map = { PAID: 'badge-success', UNPAID: 'badge-danger' }
  return map[status] || 'badge-info'
}

async function onRenew(record) {
  if (!window.confirm(`确认续借《${record.bookName}》？`)) return
  try {
    const res = await renewBorrow(record.id)
    if (res.code === 200) {
      window.alert('续借成功')
      load()
    } else {
      window.alert(res.message || '续借失败')
    }
  } catch (e) {
    window.alert(e.message)
  }
}

async function onReturn(record) {
  if (!window.confirm(`确认归还《${record.bookName}》？`)) return
  try {
    const res = await returnBorrow(record.id)
    if (res.code === 200) {
      window.alert('归还成功')
      load()
    } else {
      window.alert(res.message || '归还失败')
    }
  } catch (e) {
    window.alert(e.message)
  }
}

onMounted(load)
</script>

<style scoped>
/* 操作列可能同时出现"续借/归还/申请减免"，允许换行，避免按钮被挤出卡片 */
.actions {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
  align-items: center;
}
</style>
