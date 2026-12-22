<template>
  <div>
    <div v-for="group in groups" :key="group.key" class="card">
      <div class="card-title">{{ group.label }}</div>
      <div class="config-list">
        <div v-for="item in configsOf(group.key)" :key="item.configKey" class="config-row">
          <div class="config-meta">
            <div class="config-name">{{ item.configName }}</div>
            <div class="config-key muted">{{ item.configKey }}</div>
            <div class="config-remark muted">{{ item.remark || '—' }}</div>
          </div>
          <div class="config-value">
            <input v-model="draft[item.configKey]" class="input" :readonly="!canPropose" />
            <button
              v-if="canPropose"
              class="btn btn-primary btn-sm"
              :disabled="saving[item.configKey]"
              @click="onSave(item)"
            >
              提交变更
            </button>
            <span v-else class="muted read-only-tip">只读 · 由业务方提议后在此执行</span>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { listConfig, updateConfig } from '../api/config'
import { userStore } from '../store/user'

const groups = [
  { key: 'BORROW', label: '借阅规则' },
  { key: 'FEE', label: '费用规则' },
  { key: 'REPORT', label: '报表规则' },
  { key: 'SYSTEM', label: '系统规则' }
]

const configs = ref([])
const draft = reactive({})
const saving = reactive({})
// 能否发起参数变更提议：管理员只负责执行，提议权在业务方（馆员/财务）
const canPropose = userStore.hasPerm('config:propose')

function configsOf(group) {
  return configs.value.filter((c) => c.configGroup === group)
}

async function load() {
  try {
    const res = await listConfig()
    if (res.code === 200) {
      configs.value = res.data || []
      for (const item of configs.value) {
        draft[item.configKey] = item.configValue
      }
    }
  } catch (e) {
    console.error(e)
  }
}

async function onSave(item) {
  const value = (draft[item.configKey] ?? '').trim()
  saving[item.configKey] = true
  try {
    // 参数不允许单方直改：统一走审批链
    const bizType = item.configKey.startsWith('overdue.fee') ? 'CONFIG_FEE' : 'CONFIG_RULE'
    const res = await updateConfig(item.configKey, value, bizType)
    window.alert(res.code === 200 ? (res.message || '已提交审批') : (res.message || '提交失败'))
  } catch (e) {
    window.alert(e.message)
  } finally {
    saving[item.configKey] = false
  }
}

onMounted(load)
</script>

<style scoped>
.config-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.config-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  padding: 14px 0;
  border-bottom: 1px solid var(--border);
}

.config-row:last-child {
  border-bottom: none;
}

.config-meta {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.config-name {
  font-weight: 600;
}

.config-key {
  font-size: 12px;
}

.config-remark {
  font-size: 12px;
}

.config-value {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 260px;
}

.config-value .input {
  flex: 1;
}

.read-only-tip {
  font-size: 12px;
  white-space: nowrap;
}
</style>
