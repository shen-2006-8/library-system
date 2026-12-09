<template>
  <div class="page-container">
    <div class="page-header">
      <div class="page-title">费用明细</div>
      <el-tag v-if="canViewAll" type="info">全部费用</el-tag>
      <div v-if="canViewAll" class="header-actions">
        <el-input v-model="keyword" placeholder="搜索用户名/姓名" clearable style="width: 200px">
          <template #prefix><el-icon><Search /></el-icon></template>
        </el-input>
        <el-select v-model="statusFilter" placeholder="缴费状态" clearable style="width: 150px">
          <el-option label="未缴" value="UNPAID" />
          <el-option label="已缴" value="PAID" />
        </el-select>
      </div>
    </div>

    <el-alert v-if="!canViewAll && hasUnpaid" type="warning" :closable="false" show-icon
              :title="`存在未缴清逾期费 ¥${unpaidTotal}，缴清前将限制借阅。`" style="margin-bottom: 16px" />

    <el-card shadow="never">
      <el-table :data="filteredRecords" v-loading="loading" stripe style="width: 100%">
        <el-table-column prop="id" label="编号" width="70" />
        <el-table-column v-if="canViewAll" label="缴费人" width="130">
          <template #default="{ row }">{{ row.realName || row.username || '-' }}</template>
        </el-table-column>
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
        <el-table-column v-if="canPay" label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status !== 'PAID'" link type="primary" size="small"
                       @click="doPay(row)">登记缴费</el-button>
            <span v-else style="color:#c0c4cc">已缴清</span>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 扫码缴费弹窗：确认扫码后再登记收款 -->
    <el-dialog v-model="payVisible" title="扫码缴费" width="380px" align-center>
      <div class="pay-box">
        <div class="pay-amount">请扫码支付逾期费用：<span class="pay-num">¥{{ payRow.amount }}</span></div>
        <div class="pay-qr">
          <img v-if="payQrCode" :src="payQrCode" alt="收款二维码" />
        </div>
        <div class="pay-tip">请使用手机扫码完成支付，确认到账后点击下方按钮登记收款。</div>
      </div>
      <template #footer>
        <el-button @click="payVisible = false">取消</el-button>
        <el-button type="primary" :loading="paying" @click="confirmPay">我已确认收款</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import QRCode from 'qrcode'
import feeApi from '../api/fee'
import { useUserStore } from '../store/user'

const store = useUserStore()
const loading = ref(false)
const records = ref([])
const unpaidTotal = ref('0.00')
const hasUnpaid = ref(false)
const keyword = ref('')
const statusFilter = ref('')
const canViewAll = computed(() => store.canViewAllFees())
const canPay = computed(() => store.canPayFee())

const payVisible = ref(false)
const paying = ref(false)
const payQrCode = ref('')
const payRow = reactive({ id: null, bookName: '', amount: '0.00' })

const filteredRecords = computed(() => {
  let list = records.value
  if (canViewAll.value) {
    const kw = keyword.value.trim().toLowerCase()
    if (kw) {
      list = list.filter(r =>
        (r.username || '').toLowerCase().includes(kw) ||
        (r.realName || '').toLowerCase().includes(kw))
    }
    if (statusFilter.value) {
      list = list.filter(r => r.status === statusFilter.value)
    }
  }
  return list
})

async function loadData() {
  loading.value = true
  try {
    if (canViewAll.value) {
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
  payRow.id = row.id
  payRow.bookName = row.bookName
  payRow.amount = row.amount
  payQrCode.value = ''
  payVisible.value = true
  try {
    const text = `library://mock-pay/fee/${row.id}?amount=${row.amount}`
    payQrCode.value = await QRCode.toDataURL(text, {
      width: 180,
      margin: 1,
      color: { dark: '#1f2d3d', light: '#ffffff' }
    })
  } catch (e) {
    // 二维码生成失败不阻塞后续确认收款
  }
}

async function confirmPay() {
  paying.value = true
  try {
    await feeApi.pay(payRow.id)
    ElMessage.success('缴费登记成功')
    payVisible.value = false
    loadData()
  } finally {
    paying.value = false
  }
}

onMounted(loadData)
</script>

<style scoped>
.header-actions { display: flex; gap: 10px; align-items: center; flex-wrap: wrap; }
.pay-box { display: flex; flex-direction: column; align-items: center; gap: 14px; padding: 6px 0; }
.pay-amount { font-size: 15px; color: #303133; }
.pay-num { font-weight: 700; color: #e6a23c; }
.pay-qr { padding: 12px; border: 1px solid #ebeef5; border-radius: 10px; background: #fff; }
.pay-qr img { display: block; width: 180px; height: 180px; }
.pay-tip { font-size: 12px; color: #909399; text-align: center; }
</style>
