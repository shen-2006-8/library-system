<template>
  <div class="role-grid">
    <div class="card" v-for="role in roles" :key="role.roleCode">
      <div class="card-title">
        {{ role.roleName }}
        <span class="badge badge-info">{{ role.roleCode }}</span>
      </div>
      <p class="muted desc">{{ role.description || '暂无说明' }}</p>

      <div class="perm-group" v-for="group in permGroups" :key="group.type">
        <div class="group-label">{{ group.label }}</div>
        <div class="perm-list">
          <label v-for="perm in permsByType(group.type)" :key="perm.permissionCode" class="perm-item">
            <input
              type="checkbox"
              :checked="isChecked(role.roleCode, perm.permissionCode)"
              @change="toggle(role.roleCode, perm.permissionCode)"
            />
            <span>{{ perm.permissionName }}</span>
            <span class="perm-code muted">{{ perm.permissionCode }}</span>
          </label>
        </div>
      </div>

      <div class="modal-footer">
        <button class="btn btn-primary" :disabled="saving[role.roleCode]" @click="onSave(role)">
          提交复核
        </button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { listRoles, listPermissions, permissionsOfRole, assignRolePermissions } from '../api/role'

const roles = ref([])
const perms = ref([])
const selected = reactive({})
const saving = reactive({})

const permGroups = [
  { type: 'MENU', label: '菜单权限' },
  { type: 'BUTTON', label: '操作权限' }
]

function permsByType(type) {
  return perms.value.filter((p) => p.permissionType === type)
}

function isChecked(roleCode, code) {
  return (selected[roleCode] || []).includes(code)
}

function toggle(roleCode, code) {
  const list = selected[roleCode] || []
  selected[roleCode] = list.includes(code) ? list.filter((c) => c !== code) : [...list, code]
}

async function load() {
  try {
    const [roleRes, permRes] = await Promise.all([listRoles(), listPermissions()])
    if (roleRes.code === 200) roles.value = roleRes.data || []
    if (permRes.code === 200) perms.value = permRes.data || []
    for (const role of roles.value) {
      const res = await permissionsOfRole(role.roleCode)
      selected[role.roleCode] = res.code === 200 ? res.data || [] : []
    }
  } catch (e) {
    console.error(e)
  }
}

async function onSave(role) {
  const codes = selected[role.roleCode] || []
  const ok = window.confirm(
    `将提交「${role.roleName}」的权限调整供另一名管理员复核。\n` +
    '复核通过前权限不会生效，且不能由本人自批。是否继续？'
  )
  if (!ok) return
  saving[role.roleCode] = true
  try {
    const res = await assignRolePermissions(role.roleCode, codes)
    window.alert(res.code === 200 ? (res.message || '已提交复核') : (res.message || '提交失败'))
  } catch (e) {
    window.alert(e.message)
  } finally {
    saving[role.roleCode] = false
  }
}

onMounted(load)
</script>

<style scoped>
.role-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(360px, 1fr));
  gap: 16px;
}

.desc {
  font-size: 13px;
  margin-bottom: 16px;
}

.perm-group {
  margin-bottom: 16px;
}

.group-label {
  font-size: 13px;
  color: var(--text-muted);
  margin-bottom: 8px;
}

.perm-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.perm-item {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
  cursor: pointer;
}

.perm-code {
  font-size: 12px;
}
</style>
