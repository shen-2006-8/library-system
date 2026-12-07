<template>
  <div class="page-container">
    <div class="page-header">
      <div class="page-title">数据备份</div>
      <el-button type="primary" :loading="backing" @click="doBackup">立即备份</el-button>
    </div>

    <el-alert type="info" :closable="false" show-icon
              title="恢复属于危险操作，不在页面开放；如需回滚，请通过命令行/脚本执行 mysqldump 导入（步骤见阶段4交付报告）。"
              style="margin-bottom: 16px" />

    <el-card shadow="never">
      <el-table :data="backups" v-loading="loading" stripe style="width: 100%">
        <el-table-column prop="fileName" label="备份文件" min-width="280" />
        <el-table-column label="大小" width="120">
          <template #default="{ row }">{{ formatSize(row.sizeBytes) }}</template>
        </el-table-column>
        <el-table-column prop="method" label="方式" width="120">
          <template #default="{ row }">
            <el-tag size="small" :type="row.method === 'mysqldump' ? 'success' : 'warning'">
              {{ row.method === 'mysqldump' ? 'mysqldump' : 'JDBC-SQL' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="备份时间" width="200" />
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import backupApi from '../api/backup'

const loading = ref(false)
const backing = ref(false)
const backups = ref([])

async function load() {
  loading.value = true
  try {
    const res = await backupApi.list()
    backups.value = res.data
  } finally {
    loading.value = false
  }
}

async function doBackup() {
  try {
    await ElMessageBox.confirm('确认立即生成一次数据库备份？超出保留份数的旧备份将被自动清理。', '备份确认', {
      type: 'warning', confirmButtonText: '确认备份', cancelButtonText: '取消'
    })
    backing.value = true
    const res = await backupApi.trigger()
    ElMessage.success(`备份完成：${res.data.fileName}`)
    load()
  } catch (e) {
    // 取消或错误由拦截器提示
  } finally {
    backing.value = false
  }
}

function formatSize(bytes) {
  if (!bytes) return '0 B'
  if (bytes < 1024) return bytes + ' B'
  if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(1) + ' KB'
  return (bytes / 1024 / 1024).toFixed(2) + ' MB'
}

onMounted(load)
</script>
