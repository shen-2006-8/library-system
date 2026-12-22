<template>
  <div>
    <div class="toolbar">
      <input v-model="filters.keyword" class="input" placeholder="搜索账号 / 姓名" @keyup.enter="onSearch" />
      <select v-model="filters.role" class="select">
        <option value="">全部角色</option>
        <option v-for="r in roleOptions" :key="r.code" :value="r.code">{{ r.name }}</option>
      </select>
      <button class="btn btn-primary" @click="onSearch">查询</button>
      <div class="spacer"></div>
      <button class="btn btn-primary" @click="openModal()">＋ 新增用户</button>
    </div>

    <div class="table-wrap">
      <table class="table">
        <thead>
          <tr>
            <th>账号</th>
            <th>姓名</th>
            <th>角色</th>
            <th>电话</th>
            <th>邮箱</th>
            <th>部门</th>
            <th>状态</th>
            <th>黑名单</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="u in list" :key="u.id">
            <td>{{ u.username }}</td>
            <td>{{ u.realName }}</td>
            <td><span class="badge badge-info">{{ roleName(u.role) }}</span></td>
            <td class="muted">{{ u.phone || '—' }}</td>
            <td class="muted">{{ u.email || '—' }}</td>
            <td class="muted">{{ u.department || '—' }}</td>
            <td><span class="badge" :class="u.status === 1 ? 'badge-success' : 'badge-info'">
              {{ u.status === 1 ? '正常' : '禁用' }}
            </span></td>
            <td><span class="badge" :class="u.blacklist === 1 ? 'badge-danger' : 'badge-success'">
              {{ u.blacklist === 1 ? '已拉黑' : '正常' }}
            </span></td>
            <td class="actions">
              <button class="btn btn-ghost btn-sm" @click="openModal(u)">编辑</button>
              <button class="btn btn-ghost btn-sm" @click="onResetPassword(u)">重置密码</button>
              <button v-if="u.blacklist === 1" class="btn btn-ghost btn-sm" @click="onUnblock(u)">解除拉黑</button>
              <button v-else class="btn btn-warning btn-sm" @click="onBlock(u)">拉黑</button>
              <button class="btn btn-danger btn-sm" @click="onDelete(u)">删除</button>
            </td>
          </tr>
          <tr v-if="!list.length">
            <td colspan="9" class="empty">暂无用户</td>
          </tr>
        </tbody>
      </table>
    </div>

    <div v-if="modal.visible" class="modal-mask" @click.self="closeModal">
      <div class="modal">
        <div class="modal-header">
          <h3>{{ modal.editing ? '编辑用户' : '新增用户' }}</h3>
          <button class="btn btn-ghost btn-sm" @click="closeModal">✕</button>
        </div>
        <form @submit.prevent="onSave">
          <div class="form-row">
            <div class="form-group">
              <label>账号 *</label>
              <input v-model="form.username" class="input" :disabled="!!modal.editing" />
            </div>
            <div class="form-group">
              <label>姓名 *</label>
              <input v-model="form.realName" class="input" />
            </div>
          </div>
          <div class="form-row">
            <div class="form-group">
              <label>角色</label>
              <select v-model="form.role" class="select">
                <option v-for="r in roleOptions" :key="r.code" :value="r.code">{{ r.name }}</option>
              </select>
            </div>
            <div class="form-group">
              <label>电话</label>
              <input v-model="form.phone" class="input" />
            </div>
          </div>
          <div class="form-row">
            <div class="form-group">
              <label>邮箱</label>
              <input v-model="form.email" class="input" />
            </div>
            <div class="form-group">
              <label>部门</label>
              <input v-model="form.department" class="input" />
            </div>
          </div>
          <div class="form-group" v-if="!modal.editing">
            <label>初始密码（不少于 6 位，留空默认 123456）</label>
            <input v-model="form.password" type="password" class="input" />
          </div>
          <div v-if="modal.error" class="error">{{ modal.error }}</div>
          <div class="modal-footer">
            <button type="button" class="btn btn-ghost" @click="closeModal">取消</button>
            <button type="submit" class="btn btn-primary" :disabled="modal.saving">保存</button>
          </div>
        </form>
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { listUsers, createUser, updateUser, resetUserPassword, blockUser, unblockUser, removeUser } from '../api/user'
import { proposeApproval } from '../api/approval'
import { warn, ok } from '../utils/toast'

const roleOptions = [
  { code: 'READER', name: '读者' },
  { code: 'LIBRARIAN', name: '图书管理员' },
  { code: 'FINANCE', name: '财务' },
  { code: 'ADMIN', name: '系统管理员' }
]

const filters = reactive({ keyword: '', role: '' })
const list = ref([])

const modal = reactive({ visible: false, editing: null, saving: false, error: '' })
const form = reactive(blankForm())

function blankForm() {
  return { username: '', realName: '', role: 'READER', phone: '', email: '', department: '', password: '' }
}

function roleName(code) {
  return roleOptions.find((r) => r.code === code)?.name || code
}

async function load() {
  try {
    const res = await listUsers({ page: 1, size: 100, keyword: filters.keyword, role: filters.role })
    if (res.code === 200) list.value = res.data.list || []
  } catch (e) {
    console.error(e)
  }
}

function onSearch() {
  load()
}

function openModal(u) {
  modal.error = ''
  if (u) {
    modal.editing = u
    Object.assign(form, {
      username: u.username,
      realName: u.realName,
      role: u.role,
      phone: u.phone || '',
      email: u.email || '',
      department: u.department || '',
      password: ''
    })
  } else {
    modal.editing = null
    Object.assign(form, blankForm())
  }
  modal.visible = true
}

function closeModal() {
  modal.visible = false
  modal.editing = null
}

async function onSave() {
  if (!form.username.trim() || !form.realName.trim()) {
    modal.error = '账号和姓名为必填项'
    return
  }
  modal.saving = true
  modal.error = ''
  // phase 用于区分"保存资料"与"提交审批"两步各自的失败，避免第二步失败时用户误以为资料没存
  let phase = 'save'
  let roleFlow = false
  try {
    const payload = { ...form }
    if (modal.editing) {
      const editing = modal.editing
      const originRole = editing.role
      const roleChanged = form.role !== originRole

      // 非 READER 岗位变更：先保住资料字段，再把岗位变更转成 PRIVILEGE 审批
      if (roleChanged && form.role !== 'READER') {
        roleFlow = true
        const confirmed = window.confirm(
          `把「${editing.username}」从「${roleName(originRole)}」调整为「${roleName(form.role)}」？\n\n` +
          '非 READER 岗位变更须走双人复核：确认后提交审批，由另一名管理员批准后由系统自动生效。'
        )
        if (!confirmed) {
          modal.saving = false
          return
        }
        const saved = await updateUser({ ...payload, role: originRole, id: editing.id })
        if (saved.code === 409) { warn(saved.message); return }
        if (saved.code !== 200) throw new Error(saved.message)

        // 第一步已落库，从这里起失败都属"资料已保存、审批未提交"
        phase = 'propose'
        const res = await proposeApproval({
          bizType: 'PRIVILEGE',
          bizKey: 'ROLE-' + editing.id,
          title: `角色调整（${editing.username} → ${roleName(form.role)}）`,
          reason: '用户管理页发起岗位变更',
          payload: { userId: editing.id, role: form.role }
        })
        if (res.code === 409) { warn(res.message); return }
        if (res.code !== 200) throw new Error(res.message)
        closeModal()
        load()
        ok('已提交审批中心，需另一名管理员复核后生效')
        return
      }

      const res = await updateUser({ ...payload, id: editing.id })
      if (res.code === 409) { warn(res.message); return }
      if (res.code !== 200) throw new Error(res.message)
    } else {
      const res = await createUser(payload)
      if (res.code !== 200) throw new Error(res.message)
    }
    closeModal()
    load()
  } catch (e) {
    let message
    if (roleFlow && phase === 'propose') {
      message = '资料已保存，岗位变更未提交成功，请到审批中心重新提交'
    } else if (roleFlow) {
      message = '保存失败，未提交岗位变更'
    } else {
      message = '保存失败：' + (e && e.message ? e.message : '请稍后重试')
    }
    modal.error = message
    warn(message)
    // 资料已落库但提案失败：刷新列表，让用户看到真实已保存的资料
    if (roleFlow && phase === 'propose') load()
  } finally {
    modal.saving = false
  }
}

async function onResetPassword(u) {
  const pwd = window.prompt(`为用户「${u.username}」设置新密码（不少于 6 位）：`)
  if (pwd === null) return
  if (pwd.length < 6) {
    window.alert('密码长度不能少于 6 位')
    return
  }
  try {
    const res = await resetUserPassword(u.id, pwd)
    if (res.code === 200) window.alert('密码已重置')
    else window.alert(res.message || '重置失败')
  } catch (e) {
    window.alert(e.message)
  }
}

async function onBlock(u) {
  const reason = window.prompt(`拉黑用户「${u.username}」的原因：`, '违反借阅规则')
  if (reason === null) return
  try {
    const res = await blockUser(u.id, reason)
    if (res.code === 200) load()
    else window.alert(res.message || '操作失败')
  } catch (e) {
    window.alert(e.message)
  }
}

async function onUnblock(u) {
  if (!window.confirm(`确认解除对「${u.username}」的拉黑？`)) return
  try {
    const res = await unblockUser(u.id)
    if (res.code === 200) load()
    else window.alert(res.message || '操作失败')
  } catch (e) {
    window.alert(e.message)
  }
}

async function onDelete(u) {
  if (!window.confirm(`确认删除用户「${u.username}」？该操作为逻辑删除，不可恢复。`)) return
  try {
    const res = await removeUser(u.id)
    if (res.code === 200) load()
    else window.alert(res.message || '删除失败')
  } catch (e) {
    window.alert(e.message)
  }
}

onMounted(load)
</script>

<style scoped>
.actions {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.error {
  background: var(--danger-soft);
  color: var(--danger);
  border-radius: var(--radius-control);
  padding: 10px 12px;
  font-size: 13px;
  margin-top: 16px;
}
</style>
