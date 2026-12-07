<template>
  <div class="page-container">
    <div class="page-header">
      <div class="page-title">参数设置</div>
      <el-tag type="info">仅管理员可配置</el-tag>
    </div>

    <el-card shadow="never" style="margin-bottom: 16px">
      <div class="scan-row">
        <div>
          <div class="scan-title">逾期扫描任务</div>
          <div class="scan-desc">定时任务每日 01:00 自动扫描逾期记录、释放过期预约并按规则自动拉黑；也可在此手动立即触发一次。</div>
        </div>
        <el-button type="primary" :loading="scanning" @click="doScan">立即执行一次扫描</el-button>
      </div>
    </el-card>

    <el-card shadow="never">
      <el-table :data="configs" v-loading="loading" stripe style="width: 100%">
        <el-table-column prop="configName" label="配置项" min-width="160" />
        <el-table-column prop="configKey" label="配置键" min-width="200" />
        <el-table-column label="取值" width="200">
          <template #default="{ row }">
            <el-switch v-if="isBool(row)" v-model="boolMap[row.configKey]" @change="v => saveBool(row, v)" />
            <el-input v-else v-model="row.configValue" size="small" placeholder="配置值" />
          </template>
        </el-table-column>
        <el-table-column prop="remark" label="说明" min-width="200">
          <template #default="{ row }">{{ row.remark || '-' }}</template>
        </el-table-column>
        <el-table-column label="操作" width="100" fixed="right">
          <template #default="{ row }">
            <el-button v-if="!isBool(row)" link type="primary" size="small" @click="save(row)">保存</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import configApi from '../api/config'
import scheduleApi from '../api/schedule'

const loading = ref(false)
const scanning = ref(false)
const configs = ref([])
const boolMap = reactive({})

const BOOL_KEYS = ['blacklist.auto.enabled', 'notification.sms.enabled']

function isBool(row) {
  return BOOL_KEYS.includes(row.configKey) || row.configValue === 'true' || row.configValue === 'false'
}

async function loadData() {
  loading.value = true
  try {
    const res = await configApi.list()
    configs.value = res.data
    res.data.forEach(c => {
      boolMap[c.configKey] = c.configValue === 'true'
    })
  } finally {
    loading.value = false
  }
}

async function save(row) {
  try {
    await configApi.update(row.configKey, row.configValue)
    ElMessage.success(`「${row.configName}」已保存`)
    loadData()
  } catch (e) {
    // 错误信息由拦截器提示
  }
}

async function saveBool(row, value) {
  try {
    await configApi.update(row.configKey, String(value))
    ElMessage.success(`「${row.configName}」已${value ? '开启' : '关闭'}`)
    row.configValue = String(value)
  } catch (e) {
    boolMap[row.configKey] = !value
  }
}

async function doScan() {
  scanning.value = true
  try {
    await scheduleApi.scanOverdue()
    ElMessage.success('逾期扫描已执行完成')
  } catch (e) {
    // 拦截器提示
  } finally {
    scanning.value = false
  }
}

onMounted(loadData)
</script>

<style scoped>
.scan-row { display: flex; align-items: center; justify-content: space-between; gap: 16px; }
.scan-title { font-size: 15px; font-weight: 600; margin-bottom: 6px; }
.scan-desc { font-size: 13px; color: #606266; }
</style>
