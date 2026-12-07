<template>
  <div class="page-container">
    <div class="page-title" style="margin-bottom: 20px">个人中心</div>
    <el-row :gutter="20">
      <el-col :xs="24" :md="8">
        <el-card class="profile-card" shadow="hover">
          <div class="profile-header">
            <el-avatar :size="80" class="profile-avatar">{{ info.avatar }}</el-avatar>
            <h2>{{ info.realName || info.username }}</h2>
            <el-tag :type="roleTagType" size="small">{{ roleLabel }}</el-tag>
          </div>
          <el-descriptions :column="1" border class="profile-desc">
            <el-descriptions-item label="用户名">{{ info.username }}</el-descriptions-item>
            <el-descriptions-item label="电话">{{ info.phone || '未填写' }}</el-descriptions-item>
            <el-descriptions-item label="邮箱">{{ info.email || '未填写' }}</el-descriptions-item>
          </el-descriptions>
        </el-card>
      </el-col>
      <el-col :xs="24" :md="16">
        <el-card shadow="hover">
          <template #header><div class="card-header">账号信息</div></template>
          <el-descriptions :column="2" border>
            <el-descriptions-item label="用户ID">{{ info.userId }}</el-descriptions-item>
            <el-descriptions-item label="账号状态"><el-tag type="success" size="small">正常</el-tag></el-descriptions-item>
            <el-descriptions-item label="所属角色">{{ roleLabel }}</el-descriptions-item>
            <el-descriptions-item label="权限说明">{{ permissionDesc }}</el-descriptions-item>
          </el-descriptions>
          <div class="tip-box">
            <el-icon><InfoFilled /></el-icon>
            <span>如需修改个人信息或密码，请联系系统管理员。</span>
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useUserStore } from '../store/user'
import authApi from '../api/auth'

const store = useUserStore()
const info = ref(store.userInfo || {})

const roleLabel = computed(() => ({ ADMIN: '系统管理员', LIBRARIAN: '图书管理员', READER: '读者' }[info.value.role] || '用户'))
const roleTagType = computed(() => ({ ADMIN: 'danger', LIBRARIAN: 'warning', READER: 'success' }[info.value.role] || 'info'))
const permissionDesc = computed(() => ({
  ADMIN: '全部权限：用户管理、图书管理、借阅管理、统计查看',
  LIBRARIAN: '图书管理、借阅管理、统计查看',
  READER: '浏览图书、借阅图书、查看个人借阅'
}[info.value.role] || '普通权限'))

onMounted(async () => {
  try {
    const res = await authApi.getCurrentUser()
    info.value = res.data
  } catch (e) {}
})
</script>

<style scoped>
.profile-card { text-align: center; }
.profile-header { padding: 20px 0; }
.profile-avatar { background: linear-gradient(135deg, #667eea, #764ba2); color: #fff; font-size: 32px; margin-bottom: 14px; }
.profile-header h2 { font-size: 20px; margin-bottom: 10px; }
.profile-desc { text-align: left; margin-top: 10px; }
.card-header { font-weight: 600; }
.tip-box { margin-top: 20px; padding: 12px; background: #f4f4f5; border-radius: 8px; color: #909399; font-size: 13px; display: flex; align-items: center; gap: 8px; }
</style>
