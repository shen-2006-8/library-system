<template>
  <div class="page-container">
    <div class="page-header">
      <div class="page-title">预约管理</div>
      <el-tag type="info">{{ isAdminOrLib ? '全部预约' : '我的预约' }}</el-tag>
    </div>

    <el-card shadow="never">
      <el-table :data="reservations" v-loading="loading" stripe style="width: 100%">
        <el-table-column prop="id" label="编号" width="70" />
        <el-table-column prop="bookName" label="书名" min-width="150" />
        <el-table-column prop="username" label="预约人" width="120" />
        <el-table-column prop="queueNo" label="排队号" width="90" />
        <el-table-column prop="status" label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="statusType(row.status)" size="small">{{ statusText(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="notifyTime" label="通知时间" width="170">
          <template #default="{ row }">{{ row.notifyTime || '-' }}</template>
        </el-table-column>
        <el-table-column prop="holdDeadline" label="取书截止" width="110">
          <template #default="{ row }">{{ row.holdDeadline || '-' }}</template>
        </el-table-column>
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status === 'NOTIFIED'" link type="success" size="small"
                       @click="doPickup(row)">确认取走</el-button>
            <el-button v-if="row.status === 'PENDING' || row.status === 'NOTIFIED'" link type="danger" size="small"
                       @click="doCancel(row)">取消预约</el-button>
            <span v-if="row.status === 'CANCELLED' || row.status === 'EXPIRED' || row.status === 'DONE'" style="color:#c0c4cc">已结束</span>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import reservationApi from '../api/reservation'
import { useUserStore } from '../store/user'

const store = useUserStore()
const loading = ref(false)
const reservations = ref([])
const isAdminOrLib = computed(() => store.canManageBooks())

const statusMap = {
  PENDING: { text: '等待排队', type: 'warning' },
  NOTIFIED: { text: '已通知到书', type: 'success' },
  CANCELLED: { text: '已取消', type: 'info' },
  EXPIRED: { text: '已过期释放', type: 'danger' },
  DONE: { text: '已取走', type: 'success' }
}
const statusText = s => statusMap[s]?.text || s
const statusType = s => statusMap[s]?.type || 'info'

async function loadData() {
  loading.value = true
  try {
    const res = await reservationApi.list()
    reservations.value = res.data
  } finally {
    loading.value = false
  }
}

async function doCancel(row) {
  try {
    await ElMessageBox.confirm(`确认取消《${row.bookName}》的预约？`, '提示', { type: 'warning' })
    await reservationApi.cancel(row.id)
    ElMessage.success('已取消预约')
    loadData()
  } catch (e) {
    // 用户取消或业务失败
  }
}

async function doPickup(row) {
  try {
    await ElMessageBox.confirm(`确认已取走《${row.bookName}》？`, '取走确认', { type: 'success' })
    await reservationApi.pickup(row.id)
    ElMessage.success('已确认取走')
    loadData()
  } catch (e) {
    // 用户取消或业务失败
  }
}

onMounted(loadData)
</script>
