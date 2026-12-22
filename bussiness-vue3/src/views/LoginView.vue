<template>
  <div class="login-page">
    <div class="brand-panel">
      <div class="brand-inner">
        <div class="brand-logo">📚</div>
        <h1>图书管理系统</h1>
        <p>借书 · 续借 · 还书 · 逾期缴费 全流程闭环管理</p>
      </div>
    </div>
    <div class="form-panel">
      <div class="login-card">
        <h2>账号登录</h2>
        <p class="muted">请使用分配给您的账号登录系统</p>
        <form @submit.prevent="onSubmit">
          <div class="form-group">
            <label>账号</label>
            <input v-model="form.username" class="input" placeholder="请输入账号" autocomplete="username" />
          </div>
          <div class="form-group">
            <label>密码</label>
            <input v-model="form.password" type="password" class="input" placeholder="请输入密码" autocomplete="current-password" />
          </div>
          <div v-if="error" class="error">{{ error }}</div>
          <button class="btn btn-primary submit" type="submit" :disabled="loading">
            {{ loading ? '登录中…' : '登 录' }}
          </button>
        </form>
        <div class="demo-hints">
          演示账号：admin / librarian / finance / reader，初始密码 123456
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { login } from '../api/auth'
import { userStore } from '../store/user'

const router = useRouter()
const form = reactive({ username: '', password: '' })
const error = ref('')
const loading = ref(false)

async function onSubmit() {
  if (!form.username.trim() || !form.password) {
    error.value = '账号和密码不能为空'
    return
  }
  loading.value = true
  error.value = ''
  try {
    const res = await login({ username: form.username.trim(), password: form.password })
    if (res.code === 200) {
      userStore.setUser(res.data)
      router.push(userStore.homePath)
    } else {
      error.value = res.message || '登录失败'
    }
  } catch (e) {
    error.value = e.message
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  display: grid;
  grid-template-columns: 1.1fr 1fr;
}

.brand-panel {
  background: linear-gradient(150deg, #1e293b 0%, #2563eb 100%);
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
}

.brand-inner {
  text-align: center;
  padding: 40px;
}

.brand-logo {
  font-size: 56px;
  margin-bottom: 18px;
}

.brand-inner h1 {
  font-size: 32px;
  font-weight: 700;
  margin-bottom: 12px;
}

.brand-inner p {
  opacity: 0.85;
  font-size: 15px;
}

.form-panel {
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--bg);
  padding: 24px;
}

.login-card {
  width: 100%;
  max-width: 380px;
  background: #fff;
  border: 1px solid var(--border);
  border-radius: var(--radius-card);
  padding: 32px;
  box-shadow: var(--shadow-card);
}

.login-card h2 {
  font-size: 22px;
  font-weight: 600;
  margin-bottom: 6px;
}

.login-card form {
  margin-top: 22px;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.error {
  background: var(--danger-soft);
  color: var(--danger);
  border-radius: var(--radius-control);
  padding: 10px 12px;
  font-size: 13px;
}

.submit {
  width: 100%;
  padding: 11px;
  font-size: 15px;
}

.demo-hints {
  margin-top: 18px;
  font-size: 12px;
  color: var(--text-faint);
  text-align: center;
}

@media (max-width: 860px) {
  .login-page {
    grid-template-columns: 1fr;
  }
  .brand-panel {
    display: none;
  }
}
</style>
