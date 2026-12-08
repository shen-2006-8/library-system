<template>
  <div class="login-page">
    <div class="login-card">
      <div class="login-brand">
        <div class="brand-icon"><el-icon :size="32"><Reading /></el-icon></div>
        <h1>图书管理系统</h1>
        <p>Library Management System</p>
      </div>

      <el-form ref="formRef" :model="form" :rules="rules" class="login-form" @keyup.enter="handleLogin">
        <el-form-item prop="username">
          <el-input v-model="form.username" placeholder="请输入用户名" size="large" prefix-icon="User" />
        </el-form-item>
        <el-form-item prop="password">
          <el-input v-model="form.password" type="password" placeholder="请输入密码" size="large"
                    prefix-icon="Lock" show-password />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" size="large" class="login-btn" :loading="loading" @click="handleLogin">
            登 录
          </el-button>
        </el-form-item>
      </el-form>

      <div class="demo-tips">
        <div class="tips-title">演示账号（密码均为 123456）</div>
        <div class="tips-grid">
          <div @click="fill('admin')"><el-icon><UserFilled /></el-icon> 系统管理员</div>
          <div @click="fill('librarian')"><el-icon><Avatar /></el-icon> 图书管理员</div>
          <div @click="fill('finance')"><el-icon><Wallet /></el-icon> 财务管理员</div>
          <div @click="fill('reader')"><el-icon><User /></el-icon> 普通读者</div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '../store/user'

const router = useRouter()
const store = useUserStore()
const formRef = ref()
const loading = ref(false)
const form = reactive({ username: '', password: '' })
const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

function fill(username) {
  form.username = username
  form.password = '123456'
}

async function handleLogin() {
  await formRef.value.validate(async valid => {
    if (!valid) return
    loading.value = true
    try {
      await store.login(form.username, form.password)
      ElMessage.success('登录成功')
      router.push('/dashboard')
    } catch (e) {
      // 错误信息已由拦截器处理
    } finally {
      loading.value = false
    }
  })
}
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  padding: 20px;
}
.login-card {
  width: 100%;
  max-width: 420px;
  background: #fff;
  border-radius: 20px;
  padding: 40px;
  box-shadow: 0 20px 60px rgba(0, 0, 0, 0.2);
}
.login-brand {
  text-align: center;
  margin-bottom: 32px;
}
.brand-icon {
  width: 64px;
  height: 64px;
  margin: 0 auto 16px;
  border-radius: 16px;
  background: linear-gradient(135deg, #667eea, #764ba2);
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
}
.login-brand h1 {
  font-size: 24px;
  color: #303133;
  margin-bottom: 6px;
}
.login-brand p {
  color: #909399;
  font-size: 13px;
}
.login-btn {
  width: 100%;
}
.demo-tips {
  margin-top: 24px;
  padding-top: 20px;
  border-top: 1px dashed #dcdfe6;
}
.tips-title {
  font-size: 13px;
  color: #909399;
  text-align: center;
  margin-bottom: 14px;
}
.tips-grid {
  display: flex;
  justify-content: space-between;
  gap: 8px;
}
.tips-grid > div {
  flex: 1;
  text-align: center;
  padding: 10px 4px;
  border-radius: 8px;
  background: #f5f7fa;
  color: #606266;
  font-size: 12px;
  cursor: pointer;
  transition: all 0.2s;
}
.tips-grid > div:hover {
  background: #ecf0ff;
  color: #667eea;
}
</style>
