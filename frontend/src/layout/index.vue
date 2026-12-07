<template>
  <el-container class="layout">
    <el-aside :width="isCollapse ? '64px' : '220px'" class="aside">
      <div class="logo" @click="isCollapse = !isCollapse">
        <el-icon :size="24"><Reading /></el-icon>
        <span v-if="!isCollapse">图书管理系统</span>
      </div>
      <el-menu
        :default-active="route.path"
        :collapse="isCollapse"
        :collapse-transition="false"
        router
        background-color="#001529"
        text-color="#bfcbd9"
        active-text-color="#409eff"
      >
        <el-menu-item v-for="item in menuItems" :key="item.path" :index="'/' + item.path">
          <el-icon><component :is="item.meta.icon" /></el-icon>
          <template #title>{{ item.meta.title }}</template>
        </el-menu-item>
      </el-menu>
    </el-aside>

    <el-container>
      <el-header class="header">
        <div class="header-left">
          <el-icon class="toggle-btn" @click="isCollapse = !isCollapse">
            <component :is="isCollapse ? 'Expand' : 'Fold'" />
          </el-icon>
          <span class="breadcrumb">{{ currentTitle }}</span>
        </div>
        <div class="header-right">
          <el-tag :type="roleTagType" size="small">{{ roleLabel }}</el-tag>
          <el-dropdown @command="handleCommand">
            <span class="user-info">
              <el-avatar :size="32" class="avatar">{{ store.userInfo?.avatar }}</el-avatar>
              <span class="user-name">{{ store.userInfo?.realName || store.userInfo?.username }}</span>
              <el-icon><ArrowDown /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="profile">个人中心</el-dropdown-item>
                <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>

      <el-main class="main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessageBox } from 'element-plus'
import { useUserStore } from '../store/user'

const route = useRoute()
const router = useRouter()
const store = useUserStore()
const isCollapse = ref(false)

const menuItems = computed(() => {
  const routes = router.options.routes.find(r => r.path === '/')?.children || []
  const roles = store.userInfo?.roles || []
  return routes.filter(r => {
    if (!r.meta?.roles) return true
    if (r.meta.roles.includes(store.userInfo?.role)) return true
    return roles.some(role => r.meta.roles.includes(role))
  })
})

const currentTitle = computed(() => route.meta.title || '首页')
const ROLE_LABELS = {
  ADMIN: '系统管理员', LIBRARIAN: '图书管理员', FINANCE: '财务人员', READER: '读者'
}
const ROLE_TYPES = {
  ADMIN: 'danger', LIBRARIAN: 'warning', FINANCE: 'success', READER: 'success'
}
const activeRole = computed(() => store.userInfo?.role || (store.userInfo?.roles || [])[0])
const roleLabel = computed(() => ROLE_LABELS[activeRole.value] || '用户')
const roleTagType = computed(() => ROLE_TYPES[activeRole.value] || 'info')

function handleCommand(cmd) {
  if (cmd === 'profile') router.push('/profile')
  if (cmd === 'logout') {
    ElMessageBox.confirm('确认退出登录？', '提示', { type: 'warning' }).then(() => {
      store.logout()
      router.push('/login')
    }).catch(() => {})
  }
}

// 移动端默认折叠
function checkScreen() {
  isCollapse.value = window.innerWidth < 768
}
onMounted(checkScreen)
watch(() => window.innerWidth, checkScreen)
</script>

<style scoped>
.layout { height: 100vh; }
.aside {
  background: #001529;
  transition: width 0.3s;
  overflow: hidden;
}
.logo {
  height: 60px;
  display: flex;
  align-items: center;
  gap: 10px;
  padding-left: 20px;
  color: #fff;
  font-size: 16px;
  font-weight: 600;
  cursor: pointer;
  white-space: nowrap;
  border-bottom: 1px solid rgba(255,255,255,0.1);
}
.logo .el-icon { color: #409eff; flex-shrink: 0; }
.el-menu { border-right: none; }
.header {
  background: #fff;
  display: flex;
  align-items: center;
  justify-content: space-between;
  box-shadow: 0 1px 4px rgba(0,0,0,0.08);
  padding: 0 20px;
}
.header-left, .header-right { display: flex; align-items: center; gap: 14px; }
.toggle-btn { font-size: 20px; cursor: pointer; }
.breadcrumb { font-size: 16px; font-weight: 500; color: #303133; }
.user-info { display: flex; align-items: center; gap: 8px; cursor: pointer; }
.user-name { font-size: 14px; color: #606266; }
.avatar { background: linear-gradient(135deg, #667eea, #764ba2); }
.main { background: #f0f2f5; padding: 0; overflow-y: auto; }

@media (max-width: 768px) {
  .user-name { display: none; }
  .breadcrumb { font-size: 14px; }
}
</style>
