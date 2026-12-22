<template>
  <div>
    <div class="toolbar">
      <div class="tabs">
        <button class="tab" :class="{ active: tab === 'operation' }" @click="switchTab('operation')">操作日志</button>
        <button class="tab" :class="{ active: tab === 'login' }" @click="switchTab('login')">登录日志</button>
      </div>
      <input v-model="username" class="input" placeholder="按账号筛选" @keyup.enter="load" />
      <button class="btn btn-primary" @click="load">刷新</button>
    </div>

    <div class="table-wrap" v-if="tab === 'operation'">
      <table class="table">
        <thead>
          <tr>
            <th>时间</th>
            <th>操作人</th>
            <th>动作</th>
            <th>对象</th>
            <th>方法 / 地址</th>
            <th>结果</th>
            <th>消息</th>
            <th>IP</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="log in operationLogs" :key="log.id">
            <td class="muted">{{ log.createTime }}</td>
            <td>{{ log.username || '—' }}</td>
            <td><span class="badge badge-info">{{ log.action }}</span></td>
            <td class="muted">{{ [log.targetType, log.targetId].filter(Boolean).join(' / ') || '—' }}</td>
            <td class="muted">{{ [log.method, log.requestUri].filter(Boolean).join(' ') || '—' }}</td>
            <td><span class="badge" :class="log.resultStatus === 1 ? 'badge-success' : 'badge-danger'">
              {{ log.resultStatus === 1 ? '成功' : '失败' }}
            </span></td>
            <td class="muted">{{ log.message || '—' }}</td>
            <td class="muted">{{ log.ip || '—' }}</td>
          </tr>
          <tr v-if="!operationLogs.length">
            <td colspan="8" class="empty">暂无操作日志</td>
          </tr>
        </tbody>
      </table>
    </div>

    <div class="table-wrap" v-else>
      <table class="table">
        <thead>
          <tr>
            <th>时间</th>
            <th>账号</th>
            <th>结果</th>
            <th>消息</th>
            <th>IP</th>
            <th>终端</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="log in loginLogs" :key="log.id">
            <td class="muted">{{ log.createTime }}</td>
            <td>{{ log.username }}</td>
            <td><span class="badge" :class="log.success === 1 ? 'badge-success' : 'badge-danger'">
              {{ log.success === 1 ? '成功' : '失败' }}
            </span></td>
            <td class="muted">{{ log.message || '—' }}</td>
            <td class="muted">{{ log.ip || '—' }}</td>
            <td class="muted ua">{{ log.userAgent || '—' }}</td>
          </tr>
          <tr v-if="!loginLogs.length">
            <td colspan="6" class="empty">暂无登录日志</td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { listOperationLogs, listLoginLogs } from '../api/log'

const tab = ref('operation')
const username = ref('')
const operationLogs = ref([])
const loginLogs = ref([])

function switchTab(t) {
  tab.value = t
  load()
}

async function load() {
  try {
    if (tab.value === 'operation') {
      const res = await listOperationLogs({ username: username.value })
      if (res.code === 200) operationLogs.value = res.data || []
    } else {
      const res = await listLoginLogs({ username: username.value })
      if (res.code === 200) loginLogs.value = res.data || []
    }
  } catch (e) {
    console.error(e)
  }
}

onMounted(load)
</script>

<style scoped>
.tabs {
  display: flex;
  gap: 4px;
  background: var(--info-soft);
  border-radius: var(--radius-control);
  padding: 4px;
}

.tab {
  border: none;
  background: transparent;
  padding: 7px 16px;
  border-radius: 6px;
  cursor: pointer;
  font-size: 14px;
  color: var(--text-muted);
}

.tab.active {
  background: #fff;
  color: var(--primary);
  font-weight: 600;
  box-shadow: var(--shadow-card);
}

.ua {
  max-width: 260px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
</style>
