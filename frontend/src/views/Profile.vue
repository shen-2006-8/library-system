<template>
  <div class="page-container">
    <div class="page-title" style="margin-bottom: 20px">个人中心</div>

    <el-row :gutter="20">
      <el-col :xs="24" :md="8">
        <el-card class="profile-card" shadow="hover">
          <div class="profile-header">
            <el-avatar :size="80" class="profile-avatar">{{ info.realName?.[0] || info.username?.[0] }}</el-avatar>
            <h2>{{ info.realName || info.username }}</h2>
            <el-tag :type="roleTagType" size="small">{{ roleLabel }}</el-tag>
            <el-tag v-if="info.blacklist === 1" type="danger" size="small" style="margin-left:6px">已限制借阅</el-tag>
          </div>
          <el-descriptions :column="1" border class="profile-desc">
            <el-descriptions-item label="用户名">{{ info.username }}</el-descriptions-item>
            <el-descriptions-item label="电话">{{ info.phone || '未填写' }}</el-descriptions-item>
            <el-descriptions-item label="邮箱">{{ info.email || '未填写' }}</el-descriptions-item>
            <el-descriptions-item label="证件编号">UID-{{ String(info.userId || info.id || '').padStart(6, '0') }}</el-descriptions-item>
            <el-descriptions-item label="账号状态">
              <el-tag :type="info.status === 0 ? 'danger' : 'success'" size="small">
                {{ info.status === 0 ? '已禁用' : '正常' }}
              </el-tag>
            </el-descriptions-item>
            <el-descriptions-item v-if="info.blacklist === 1" label="限制原因">{{ info.blacklistReason || '-' }}</el-descriptions-item>
          </el-descriptions>
        </el-card>
      </el-col>

      <el-col :xs="24" :md="16">
        <el-card shadow="hover" style="margin-bottom: 20px">
          <template #header><div class="card-header">我的借阅记录</div></template>
          <el-table :data="borrows" v-loading="borrowLoading" stripe size="small">
            <el-table-column prop="bookName" label="书名" min-width="150" />
            <el-table-column prop="borrowDate" label="借阅日期" width="110" />
            <el-table-column prop="dueDate" label="应还日期" width="110" />
            <el-table-column label="归还日期" width="110">
              <template #default="{ row }">{{ row.returnDate || '-' }}</template>
            </el-table-column>
            <el-table-column label="状态" width="110">
              <template #default="{ row }">
                <el-tag :type="borrowStatusType(row.status)" size="small">{{ borrowStatusText(row.status) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="逾期费" width="90">
              <template #default="{ row }">
                <span v-if="row.overdueFee && row.overdueFee > 0">¥{{ row.overdueFee }}</span>
                <span v-else>-</span>
              </template>
            </el-table-column>
          </el-table>
        </el-card>

        <el-card shadow="hover" style="margin-bottom: 20px">
          <template #header><div class="card-header">我的预约</div></template>
          <el-table :data="reservations" v-loading="resvLoading" stripe size="small">
            <el-table-column prop="bookName" label="书名" min-width="150" />
            <el-table-column prop="queueNo" label="排队号" width="90" />
            <el-table-column label="状态" width="120">
              <template #default="{ row }">
                <el-tag :type="resvStatusType(row.status)" size="small">{{ resvStatusText(row.status) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="notifyTime" label="通知时间" width="160">
              <template #default="{ row }">{{ row.notifyTime || '-' }}</template>
            </el-table-column>
            <el-table-column prop="holdDeadline" label="取书截止" width="110">
              <template #default="{ row }">{{ row.holdDeadline || '-' }}</template>
            </el-table-column>
          </el-table>
        </el-card>

        <el-card shadow="hover">
          <template #header>
            <div class="card-header">欠费明细
              <el-tag v-if="hasUnpaid" type="danger" size="small" style="margin-left:8px">未缴 ¥{{ unpaidTotal }}</el-tag>
            </div>
          </template>
          <el-table :data="fees" v-loading="feeLoading" stripe size="small">
            <el-table-column prop="bookName" label="书名" min-width="150" />
            <el-table-column prop="feeDays" label="逾期天数" width="100" />
            <el-table-column label="金额" width="100">
              <template #default="{ row }">¥{{ row.amount }}</template>
            </el-table-column>
            <el-table-column label="状态" width="100">
              <template #default="{ row }">
                <el-tag :type="row.status === 'PAID' ? 'success' : 'danger'" size="small">
                  {{ row.status === 'PAID' ? '已缴' : '未缴' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="payTime" label="缴费时间" width="160">
              <template #default="{ row }">{{ row.payTime || '-' }}</template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useUserStore } from '../store/user'
import authApi from '../api/auth'
import borrowApi from '../api/borrow'
import reservationApi from '../api/reservation'
import feeApi from '../api/fee'

const store = useUserStore()
const info = ref(store.userInfo || {})

const borrows = ref([])
const reservations = ref([])
const fees = ref([])
const borrowLoading = ref(false)
const resvLoading = ref(false)
const feeLoading = ref(false)
const unpaidTotal = ref('0.00')
const hasUnpaid = ref(false)

const roleLabel = computed(() => ({ ADMIN: '系统管理员', LIBRARIAN: '图书管理员', READER: '读者' }[info.value.role] || '用户'))
const roleTagType = computed(() => ({ ADMIN: 'danger', LIBRARIAN: 'warning', READER: 'success' }[info.value.role] || 'info'))

const borrowStatusMap = {
  BORROWED: { text: '已借出', type: 'warning' },
  RETURNED: { text: '已归还', type: 'success' },
  OVERDUE: { text: '逾期未还', type: 'danger' },
  OVERDUE_RETURNED: { text: '逾期归还', type: 'info' }
}
const borrowStatusText = s => borrowStatusMap[s]?.text || s
const borrowStatusType = s => borrowStatusMap[s]?.type || 'info'

const resvStatusMap = {
  PENDING: { text: '等待排队', type: 'warning' },
  NOTIFIED: { text: '已通知到书', type: 'success' },
  CANCELLED: { text: '已取消', type: 'info' },
  EXPIRED: { text: '已过期释放', type: 'danger' },
  DONE: { text: '已取走', type: 'success' }
}
const resvStatusText = s => resvStatusMap[s]?.text || s
const resvStatusType = s => resvStatusMap[s]?.type || 'info'

async function loadProfile() {
  try {
    const res = await authApi.getCurrentUser()
    info.value = res.data
  } catch (e) {}
}

async function loadBorrows() {
  borrowLoading.value = true
  try {
    const res = await borrowApi.list()
    borrows.value = res.data || []
  } finally {
    borrowLoading.value = false
  }
}

async function loadReservations() {
  resvLoading.value = true
  try {
    const res = await reservationApi.list()
    reservations.value = res.data || []
  } finally {
    resvLoading.value = false
  }
}

async function loadFees() {
  feeLoading.value = true
  try {
    const res = await feeApi.mine()
    fees.value = res.data.records || []
    unpaidTotal.value = res.data.unpaidTotal
    hasUnpaid.value = res.data.hasUnpaid
  } finally {
    feeLoading.value = false
  }
}

onMounted(() => {
  loadProfile()
  loadBorrows()
  loadReservations()
  loadFees()
})
</script>

<style scoped>
.profile-card { text-align: center; }
.profile-header { padding: 20px 0; }
.profile-avatar { background: linear-gradient(135deg, #667eea, #764ba2); color: #fff; font-size: 32px; margin-bottom: 14px; }
.profile-header h2 { font-size: 20px; margin-bottom: 10px; }
.profile-desc { text-align: left; margin-top: 10px; }
.card-header { font-weight: 600; }
</style>
