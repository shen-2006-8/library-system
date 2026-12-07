<template>
  <div class="page-container">
    <div class="page-header">
      <div class="page-title">借阅管理</div>
      <el-tag type="info">{{ isAdminOrLib ? '全部借阅记录' : '我的借阅' }}</el-tag>
    </div>

    <el-card shadow="never">
      <el-table :data="records" v-loading="loading" stripe style="width: 100%">
        <el-table-column prop="id" label="编号" width="70" />
        <el-table-column prop="bookName" label="书名" min-width="150" />
        <el-table-column prop="username" label="借阅人" width="120" />
        <el-table-column prop="borrowDate" label="借阅日期" width="110" />
        <el-table-column prop="dueDate" label="应还日期" width="110" />
        <el-table-column prop="returnDate" label="归还日期" width="110">
          <template #default="{ row }">{{ row.returnDate || '-' }}</template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="statusType(row.status)" size="small">{{ statusText(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="逾期费" width="100">
          <template #default="{ row }">
            <span v-if="row.overdueFee && row.overdueFee > 0">¥{{ row.overdueFee }}</span>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column label="费用状态" width="100">
          <template #default="{ row }">
            <el-tag v-if="row.feeStatus === 'UNPAID' && row.overdueFee > 0" type="danger" size="small">未缴</el-tag>
            <el-tag v-else-if="row.feeStatus === 'PAID'" type="success" size="small">已缴</el-tag>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status === 'BORROWED'" link type="primary" size="small"
                       @click="doRenew(row)">续借</el-button>
            <el-button v-if="row.status === 'BORROWED' || row.status === 'OVERDUE'" link type="warning" size="small"
                       @click="doReturn(row)">归还</el-button>
            <span v-if="row.status === 'RETURNED' || row.status === 'OVERDUE_RETURNED'" style="color:#c0c4cc">已完成</span>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import borrowApi from '../api/borrow'
import { useUserStore } from '../store/user'

const store = useUserStore()
const loading = ref(false)
const records = ref([])
const isAdminOrLib = computed(() => store.canManageBooks())

const statusMap = {
  BORROWED: { text: '已借出', type: 'warning' },
  RETURNED: { text: '已归还', type: 'success' },
  OVERDUE: { text: '逾期未还', type: 'danger' },
  OVERDUE_RETURNED: { text: '逾期归还', type: 'info' }
}
const statusText = s => statusMap[s]?.text || s
const statusType = s => statusMap[s]?.type || 'info'

async function loadData() {
  loading.value = true
  try {
    const res = await borrowApi.list()
    records.value = res.data
  } finally {
    loading.value = false
  }
}

async function doReturn(row) {
  try {
    await ElMessageBox.confirm(`确认归还《${row.bookName}》？`, '提示', { type: 'info' })
    await borrowApi.returnBook(row.id)
    ElMessage.success('归还成功')
    loadData()
  } catch (e) {
    // 用户取消或业务失败（拦截器已提示）
  }
}

async function doRenew(row) {
  try {
    await ElMessageBox.confirm(`确认续借《${row.bookName}》？`, '续借确认', { type: 'info' })
    await borrowApi.renew(row.id)
    ElMessage.success('续借成功')
    loadData()
  } catch (e) {
    // 用户取消或业务失败（拦截器已提示）
  }
}

onMounted(loadData)
</script>
