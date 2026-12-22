<template>
  <div>
    <div class="card explain">
      <div class="card-title">相互制衡说明</div>
      <p class="muted">
        任何跨权动作都不允许一个人闭环：<b>授权</b>由管理员提议、另一管理员复核；
        <b>减免</b>由图书管理员按业务事实提议、财务审批、系统核销；
        <b>参数</b>由业务方提议、管理员执行，<b>费率</b>还需财务先审核。
      </p>
    </div>

    <div class="toolbar" style="margin-top:16px">
      <select v-model="filterStatus" class="select" @change="load">
        <option value="">全部状态</option>
        <option value="PENDING">待复核</option>
        <option value="APPROVED">待执行</option>
        <option value="EXECUTED">已执行</option>
        <option value="REJECTED">已驳回</option>
        <option value="CANCELED">已撤销</option>
      </select>
      <button class="btn btn-primary" @click="load">刷新</button>
      <div class="spacer"></div>
      <button v-if="canConfig" class="btn btn-ghost" @click="openForm('CONFIG')">＋ 参数变更提议</button>
      <button v-if="canWaiver" class="btn btn-ghost" @click="openForm('FEE_WAIVER')">＋ 减免申请</button>
    </div>

    <div v-if="form.visible" class="card" style="margin-top:16px">
      <div class="card-title">{{ form.bizType === 'FEE_WAIVER' ? '减免申请（业务事实确认）' : '参数变更提议' }}</div>

      <template v-if="form.bizType === 'FEE_WAIVER'">
        <div class="form-group">
          <label>借阅记录编号</label>
          <input v-model="form.borrowRecordId" class="input" placeholder="在「借阅记录」页可查看编号" />
        </div>
      </template>

      <template v-else>
        <div class="form-group">
          <label>参数键</label>
          <input v-model="form.key" class="input" placeholder="如 borrow.days / overdue.fee.per.day" />
        </div>
        <div class="form-group">
          <label>新值</label>
          <input v-model="form.value" class="input" placeholder="如 30" />
        </div>
        <p class="muted small">
          提示：以 overdue.fee 开头的费率项，需财务审核后再由管理员执行；其余业务参数由管理员复核后，再由另一名管理员执行（复核人不能自己落地）。
        </p>
      </template>

      <div class="form-group">
        <label>提议理由</label>
        <input v-model="form.reason" class="input" placeholder="说明业务依据，便于复核人判断" />
      </div>

      <div class="modal-footer">
        <button class="btn btn-ghost" @click="form.visible = false">取消</button>
        <button class="btn btn-primary" :disabled="submitting" @click="submit">提交提议</button>
      </div>
    </div>

    <div class="table-wrap" style="margin-top:16px">
      <table class="table">
        <thead>
          <tr>
            <th>#</th>
            <th>类型</th>
            <th>事项</th>
            <th>提议人</th>
            <th>状态</th>
            <th>复核人</th>
            <th>执行人</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="row in list" :key="row.id">
            <td class="muted">{{ row.id }}</td>
            <td><span class="badge badge-info">{{ typeLabel(row.bizType) }}</span></td>
            <td>
              <div>{{ row.title }}</div>
              <div class="muted small">{{ row.reason || '—' }}</div>
            </td>
            <td>
              <div>{{ row.proposerName }}</div>
              <div class="muted small">{{ roleLabel(row.proposerRole) }}</div>
            </td>
            <td><span class="badge" :class="statusBadge(row.status)">{{ statusLabel(row.status) }}</span></td>
            <td>
              <div>{{ row.approverName || '—' }}</div>
              <div class="muted small">{{ row.approveTime || '' }}</div>
            </td>
            <td>
              <div>{{ row.executorName || '—' }}</div>
              <div class="muted small">{{ row.executeTime || '' }}</div>
            </td>
            <td class="actions">
              <template v-if="canApprove(row)">
                <button class="btn btn-primary btn-sm" @click="onApprove(row)">复核通过</button>
                <button class="btn btn-danger btn-sm" @click="onReject(row)">驳回</button>
              </template>
              <button v-if="canExecute(row)" class="btn btn-primary btn-sm" @click="onExecute(row)">执行</button>
              <button v-if="canCancel(row)" class="btn btn-ghost btn-sm" @click="onCancel(row)">撤销</button>
              <span v-if="!canApprove(row) && !canExecute(row) && !canCancel(row)" class="muted">—</span>
            </td>
          </tr>
          <tr v-if="!list.length">
            <td colspan="8" class="empty">暂无审批事项</td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import {
  listApprovals,
  proposeApproval,
  approveApproval,
  rejectApproval,
  executeApproval,
  cancelApproval
} from '../api/approval'
import { userStore } from '../store/user'

const list = ref([])
const filterStatus = ref('')
const submitting = ref(false)
const form = reactive({
  visible: false,
  bizType: 'CONFIG_RULE',
  key: '',
  value: '',
  borrowRecordId: '',
  reason: ''
})

const canConfig = computed(() => userStore.hasPerm('config:propose'))
const canWaiver = computed(() => userStore.hasPerm('fee:propose'))

const typeMap = {
  PRIVILEGE: '授权变更',
  FEE_WAIVER: '费用减免',
  CONFIG_RULE: '业务参数',
  CONFIG_FEE: '费率变更'
}
const statusMap = {
  PENDING: '待复核',
  APPROVED: '待执行',
  EXECUTED: '已执行',
  REJECTED: '已驳回',
  CANCELED: '已撤销'
}
const roleMap = {
  ADMIN: '系统管理员',
  LIBRARIAN: '图书管理员',
  FINANCE: '财务管理员',
  READER: '读者'
}

const typeLabel = (t) => typeMap[t] || t
const statusLabel = (s) => statusMap[s] || s
const roleLabel = (r) => roleMap[r] || r || '—'

function statusBadge(status) {
  if (status === 'EXECUTED') return 'badge-success'
  if (status === 'PENDING') return 'badge-warning'
  if (status === 'APPROVED') return 'badge-info'
  if (status === 'REJECTED') return 'badge-danger'
  return 'badge-info'
}

function canApprove(row) {
  return row.status === 'PENDING'
    && row.approverRole === userStore.role
    && row.proposerId !== userStore.userId
}

function canExecute(row) {
  return row.status === 'APPROVED'
    && row.executorRole === userStore.role
    && row.proposerId !== userStore.userId
    && row.approverId !== userStore.userId
}

function canCancel(row) {
  return row.status === 'PENDING' && row.proposerId === userStore.userId
}

async function load() {
  try {
    const params = filterStatus.value ? { status: filterStatus.value } : {}
    const res = await listApprovals(params)
    if (res.code === 200) list.value = res.data || []
  } catch (e) {
    console.error(e)
  }
}

function openForm(kind) {
  form.visible = true
  form.bizType = kind === 'FEE_WAIVER' ? 'FEE_WAIVER' : 'CONFIG_RULE'
  form.key = ''
  form.value = ''
  form.borrowRecordId = ''
  form.reason = ''
}

async function submit() {
  submitting.value = true
  try {
    let body
    if (form.bizType === 'FEE_WAIVER') {
      if (!form.borrowRecordId) {
        window.alert('请填写借阅记录编号')
        return
      }
      body = {
        bizType: 'FEE_WAIVER',
        bizKey: String(form.borrowRecordId).trim(),
        reason: form.reason,
        title: `费用减免申请（借阅记录 ${form.borrowRecordId}）`,
        payload: { borrowRecordId: String(form.borrowRecordId).trim() }
      }
    } else {
      if (!form.key || !form.value) {
        window.alert('请填写参数键与新值')
        return
      }
      const key = form.key.trim()
      body = {
        bizType: key.startsWith('overdue.fee') ? 'CONFIG_FEE' : 'CONFIG_RULE',
        bizKey: key,
        reason: form.reason,
        payload: { key, value: form.value.trim() }
      }
    }
    const res = await proposeApproval(body)
    if (res.code === 200) {
      window.alert('已提交，等待对应角色复核')
      form.visible = false
      load()
    } else {
      window.alert(res.message || '提交失败')
    }
  } catch (e) {
    window.alert(e.message)
  } finally {
    submitting.value = false
  }
}

async function onApprove(row) {
  const remark = window.prompt('复核意见（可留空）', '复核通过')
  if (remark === null) return
  const res = await approveApproval(row.id, remark)
  window.alert(res.code === 200 ? '已复核通过' : res.message || '操作失败')
  load()
}

async function onReject(row) {
  const remark = window.prompt('驳回理由', '')
  if (remark === null) return
  const res = await rejectApproval(row.id, remark)
  window.alert(res.code === 200 ? '已驳回' : res.message || '操作失败')
  load()
}

async function onExecute(row) {
  if (!window.confirm('确认执行该事项？执行后将写入正式数据。')) return
  const res = await executeApproval(row.id)
  window.alert(res.code === 200 ? '已执行落地' : res.message || '执行失败')
  load()
}

async function onCancel(row) {
  if (!window.confirm('确认撤销该提议？')) return
  const res = await cancelApproval(row.id)
  window.alert(res.code === 200 ? '已撤销' : res.message || '操作失败')
  load()
}

onMounted(load)
</script>

<style scoped>
.toolbar {
  display: flex;
  align-items: center;
  gap: 10px;
}

.spacer {
  flex: 1;
}

.actions {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}

.small {
  font-size: 12px;
}

.explain p {
  font-size: 13px;
  line-height: 1.7;
  margin: 0;
}
</style>
