<template>
  <div class="profile-wrap">
    <div class="card">
      <div class="card-title">个人资料</div>
      <div class="profile-head">
        <div class="avatar">{{ initial }}</div>
        <div>
          <div class="profile-name">{{ form.realName || form.username }}</div>
          <div class="muted">{{ form.username }} · {{ roleLabel }}</div>
        </div>
      </div>

      <form @submit.prevent="onSave">
        <div class="form-row">
          <div class="form-group">
            <label>账号</label>
            <input class="input" :value="form.username" disabled />
          </div>
          <div class="form-group">
            <label>姓名 *</label>
            <input v-model="form.realName" class="input" />
          </div>
        </div>
        <div class="form-row">
          <div class="form-group">
            <label>电话</label>
            <input v-model="form.phone" class="input" />
          </div>
          <div class="form-group">
            <label>邮箱</label>
            <input v-model="form.email" class="input" />
          </div>
        </div>
        <div class="form-row">
          <div class="form-group">
            <label>部门</label>
            <input v-model="form.department" class="input" />
          </div>
        </div>
        <div v-if="error" class="error">{{ error }}</div>
        <div class="modal-footer">
          <button type="submit" class="btn btn-primary" :disabled="saving">保存资料</button>
        </div>
      </form>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { me, updateProfile } from '../api/auth'
import { userStore } from '../store/user'

const form = reactive({ username: '', realName: '', phone: '', email: '', department: '' })
const error = ref('')
const saving = ref(false)

const roleLabelMap = {
  ADMIN: '系统管理员',
  LIBRARIAN: '图书管理员',
  FINANCE: '财务',
  READER: '读者'
}
const roleLabel = computed(() => roleLabelMap[userStore.role] || userStore.role)
const initial = computed(() => (form.realName || form.username || '?').charAt(0).toUpperCase())

async function load() {
  try {
    const res = await me()
    if (res.code === 200) {
      const u = res.data
      Object.assign(form, {
        username: u.username,
        realName: u.realName || '',
        phone: u.phone || '',
        email: u.email || '',
        department: u.department || ''
      })
      userStore.setUser(u)
    }
  } catch (e) {
    console.error(e)
  }
}

async function onSave() {
  if (!form.realName.trim()) {
    error.value = '姓名不能为空'
    return
  }
  saving.value = true
  error.value = ''
  try {
    const res = await updateProfile({ ...form })
    if (res.code === 200) {
      userStore.setUser(res.data)
      window.alert('资料已保存')
    } else {
      error.value = res.message || '保存失败'
    }
  } catch (e) {
    error.value = e.message
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.profile-wrap {
  max-width: 680px;
}

.profile-head {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 24px;
}

.avatar {
  width: 56px;
  height: 56px;
  border-radius: 50%;
  background: var(--primary);
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 24px;
  font-weight: 700;
}

.profile-name {
  font-size: 18px;
  font-weight: 600;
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
