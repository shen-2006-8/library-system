<template>
  <div class="page-container">
    <div class="page-header">
      <div class="page-title">日志检索</div>
      <el-tag type="info">仅管理员可查看</el-tag>
    </div>

    <el-card shadow="never">
      <el-tabs v-model="activeTab" @tab-change="reload">
        <el-tab-pane label="操作日志" name="operation">
          <div class="filter-row">
            <el-input v-model="query.username" placeholder="用户名" clearable style="width: 160px" @keyup.enter="reload" @clear="reload" />
            <el-input v-model="query.action" placeholder="动作，如 book:add" clearable style="width: 200px" @keyup.enter="reload" @clear="reload" />
            <el-select v-model="query.success" placeholder="结果" clearable style="width: 130px" @change="reload">
              <el-option label="成功" :value="1" />
              <el-option label="失败" :value="0" />
            </el-select>
            <el-button type="primary" @click="reload">查询</el-button>
          </div>
          <el-table :data="rows" v-loading="loading" stripe style="width: 100%">
            <el-table-column prop="id" label="编号" width="70" />
            <el-table-column prop="username" label="用户" width="120" />
            <el-table-column prop="action" label="动作" width="140" />
            <el-table-column prop="targetType" label="对象类型" width="110" />
            <el-table-column prop="targetId" label="对象ID" width="100" />
            <el-table-column prop="requestUri" label="路径" min-width="180" show-overflow-tooltip />
            <el-table-column label="结果" width="90">
              <template #default="{ row }">
                <el-tag :type="row.resultStatus === 1 ? 'success' : 'danger'" size="small">
                  {{ row.resultStatus === 1 ? '成功' : '失败' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="createTime" label="时间" width="170" />
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="登录日志" name="login">
          <div class="filter-row">
            <el-input v-model="query.username" placeholder="用户名" clearable style="width: 160px" @keyup.enter="reload" @clear="reload" />
            <el-select v-model="query.success" placeholder="结果" clearable style="width: 130px" @change="reload">
              <el-option label="成功" :value="1" />
              <el-option label="失败" :value="0" />
            </el-select>
            <el-button type="primary" @click="reload">查询</el-button>
          </div>
          <el-table :data="rows" v-loading="loading" stripe style="width: 100%">
            <el-table-column prop="id" label="编号" width="70" />
            <el-table-column prop="username" label="用户" width="140" />
            <el-table-column label="结果" width="90">
              <template #default="{ row }">
                <el-tag :type="row.success === 1 ? 'success' : 'danger'" size="small">
                  {{ row.success === 1 ? '成功' : '失败' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="message" label="说明" min-width="180" show-overflow-tooltip />
            <el-table-column prop="ip" label="IP" width="140" />
            <el-table-column prop="createTime" label="时间" width="170" />
          </el-table>
        </el-tab-pane>
      </el-tabs>

      <div class="pagination">
        <el-pagination v-model:current-page="current" v-model:page-size="size"
                       :page-sizes="[10, 20, 50]" :total="total"
                       layout="total, sizes, prev, pager, next"
                       @size-change="reload" @current-change="reload" />
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import logApi from '../api/log'

const activeTab = ref('operation')
const loading = ref(false)
const rows = ref([])
const total = ref(0)
const current = ref(1)
const size = ref(10)
const query = reactive({ username: '', action: '', success: null })

async function reload() {
  loading.value = true
  try {
    const params = { current: current.value, size: size.value, username: query.username || undefined }
    if (query.success !== null && query.success !== '') params.success = query.success
    let res
    if (activeTab.value === 'operation') {
      params.action = query.action || undefined
      res = await logApi.operation(params)
    } else {
      res = await logApi.login(params)
    }
    rows.value = res.data.records || []
    total.value = res.data.total || 0
  } finally {
    loading.value = false
  }
}

onMounted(reload)
</script>

<style scoped>
.filter-row { display: flex; gap: 12px; margin-bottom: 16px; flex-wrap: wrap; }
.pagination { display: flex; justify-content: flex-end; margin-top: 16px; }
</style>
