<template>
  <div class="page-container">
    <div class="page-header">
      <div class="page-title">站内信</div>
      <el-tag v-if="!isAdminOrLib" type="info">未读 {{ unread }}</el-tag>
      <el-tag v-else type="info">全部消息</el-tag>
    </div>

    <el-card shadow="never">
      <el-table :data="messages" v-loading="loading" stripe style="width: 100%">
        <el-table-column prop="createTime" label="时间" width="170" />
        <el-table-column prop="type" label="类型" width="120">
          <template #default="{ row }">
            <el-tag :type="typeType(row.type)" size="small">{{ typeText(row.type) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="title" label="标题" min-width="150" />
        <el-table-column prop="content" label="内容" min-width="220" />
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.readFlag === 1 ? 'success' : 'danger'" size="small">
              {{ row.readFlag === 1 ? '已读' : '未读' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="100" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.readFlag === 0" link type="primary" size="small" @click="doRead(row)">标已读</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import messageApi from '../api/message'
import { useUserStore } from '../store/user'

const store = useUserStore()
const loading = ref(false)
const messages = ref([])
const unread = ref(0)
const isAdminOrLib = computed(() => store.canManageBooks())

const typeMap = {
  OVERDUE_REMIND: { text: '逾期提醒', type: 'danger' },
  RESERVATION_NOTICE: { text: '到书通知', type: 'success' },
  FEE_NOTICE: { text: '欠费通知', type: 'warning' },
  SYSTEM: { text: '系统', type: 'info' }
}
const typeText = t => typeMap[t]?.text || t
const typeType = t => typeMap[t]?.type || 'info'

async function loadData() {
  loading.value = true
  try {
    if (isAdminOrLib.value) {
      const res = await messageApi.listAll()
      messages.value = res.data
    } else {
      const res = await messageApi.mine()
      messages.value = res.data.records
      unread.value = res.data.unread
    }
  } finally {
    loading.value = false
  }
}

async function doRead(row) {
  await messageApi.read(row.id)
  row.readFlag = 1
  ElMessage.success('已标记已读')
  loadData()
}

onMounted(loadData)
</script>
