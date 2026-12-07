<template>
  <div class="page-container">
    <div class="page-header">
      <div class="page-title">费用明细</div>
      <el-tag v-if="isAdminOrLib" type="info">全部费用</el-tag>
    </div>

    <el-alert v-if="!isAdminOrLib && hasUnpaid" type="warning" :closable="false" show-icon
              :title="`存在未缴清逾期费 ¥${unpaidTotal}，缴清前将限制借阅。`" style="margin-bottom: 16px" />

    <el-card shadow="never">
      <el-table :data="records" v-loading="loading" stripe style="width: 100%">
        <el-table-column prop="id" label="编号" width="70" />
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
        <el-table-column prop="payTime" label="缴费时间" width="170">
          <template #default="{ row }">{{ row.payTime || '-' }}</template>
        </el-table-column>
        <el-table-column v-if="isAdminOrLib" label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status !== 'PAID'" link type="primary" size="small"
                       @click="doPay(row)">登记缴费</el-button>
            <span v-else style="color:#c0c4cc">已缴清</span>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import feeApi from '../api/fee'
import { useUserStore } from '../store/user'

const store = useUserStore()
const loading = ref(false)
const records = ref([])
const unpaidTotal = ref('0.00')
const hasUnpaid = ref(false)
const isAdminOrLib = computed(() => store.canManageBooks())

async function loadData() {
  loading.value = true
  try {
    if (isAdminOrLib.value) {
      const res = await feeApi.listAll()
      records.value = res.data
    } else {
      const res = await feeApi.mine()
      records.value = res.data.records
      unpaidTotal.value = res.data.unpaidTotal
      hasUnpaid.value = res.data.hasUnpaid
    }
  } finally {
    loading.value = false
  }
}

async function doPay(row) {
  try {
    await ElMessageBox.confirm(`确认登记收取《${row.bookName}》逾期费 ¥${row.amount}？`, '缴费确认', { type: 'info' })
    await feeApi.pay(row.id)
    ElMessage.success('缴费登记成功')
    loadData()
  } catch (e) {
    // 用户取消或业务失败
  }
}

onMounted(loadData)
</script>
