<template>
  <div class="layout">
    <aside class="sidebar">
      <div class="brand">📚 图书管理系统</div>
      <nav>
        <router-link
          v-for="item in menus"
          :key="item.path"
          :to="item.path"
          class="nav-item"
          active-class="active"
        >
          <span class="icon">{{ item.icon }}</span>
          <span>{{ item.label }}</span>
        </router-link>
      </nav>
    </aside>
    <div class="main">
      <header class="topbar">
        <div class="crumb">{{ route.meta.title || '工作台' }}</div>
        <div class="user-box">
          <span class="role-badge">{{ roleLabel }}</span>
          <span class="user-name">{{ userStore.user?.realName || userStore.user?.username }}</span>
          <button class="btn btn-ghost btn-sm" @click="onLogout">退出登录</button>
        </div>
      </header>
      <main class="content">
        <router-view />
      </main>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { logout } from '../api/auth'
import { userStore } from '../store/user'

const route = useRoute()
const router = useRouter()

const ALL_ROLES = ['ADMIN', 'LIBRARIAN', 'FINANCE', 'READER']

const menus = [
  { path: '/dashboard', label: '工作台', icon: '📊', roles: ['ADMIN', 'LIBRARIAN'] },
  { path: '/books', label: '馆藏图书', icon: '📖', roles: ['ADMIN', 'LIBRARIAN', 'READER'] },
  { path: '/borrows', label: '借阅记录', icon: '🔁', roles: ['LIBRARIAN', 'READER', 'FINANCE'] },
  { path: '/fees', label: '费用明细', icon: '💰', roles: ['FINANCE', 'READER'] },
  { path: '/approvals', label: '审批中心', icon: '⚖️', roles: ['ADMIN', 'LIBRARIAN', 'FINANCE'] },
  { path: '/users', label: '用户管理', icon: '👥', roles: ['ADMIN'] },
  { path: '/roles', label: '角色权限', icon: '🛡️', roles: ['ADMIN'] },
  { path: '/settings', label: '系统配置', icon: '⚙️', roles: ['ADMIN', 'LIBRARIAN', 'FINANCE'] },
  { path: '/logs', label: '系统日志', icon: '📜', roles: ['ADMIN'] },
  { path: '/profile', label: '个人资料', icon: '👤', roles: ALL_ROLES }
].filter((m) => m.roles.includes(userStore.role))

const roleLabelMap = {
  ADMIN: '系统管理员',
  LIBRARIAN: '图书管理员',
  FINANCE: '财务',
  READER: '读者'
}

const roleLabel = computed(() => roleLabelMap[userStore.role] || userStore.role)

async function onLogout() {
  try {
    await logout()
  } finally {
    userStore.clear()
    router.push('/login')
  }
}
</script>

<style scoped>
.layout {
  min-height: 100vh;
  display: grid;
  grid-template-columns: 230px 1fr;
}

.sidebar {
  background: var(--sidebar-bg);
  color: var(--sidebar-text);
  display: flex;
  flex-direction: column;
}

.brand {
  padding: 22px 20px;
  font-size: 17px;
  font-weight: 700;
  color: #fff;
  border-bottom: 1px solid rgba(255, 255, 255, 0.1);
}

nav {
  padding: 14px 10px;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.nav-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 11px 14px;
  border-radius: var(--radius-control);
  color: var(--sidebar-text);
  font-size: 14px;
}

.nav-item:hover {
  background: rgba(255, 255, 255, 0.08);
}

.nav-item.active {
  background: var(--sidebar-active);
  color: #fff;
}

.icon {
  font-size: 16px;
}

.main {
  display: flex;
  flex-direction: column;
  min-width: 0;
}

.topbar {
  height: 60px;
  background: #fff;
  border-bottom: 1px solid var(--border);
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 24px;
}

.crumb {
  font-size: 16px;
  font-weight: 600;
}

.user-box {
  display: flex;
  align-items: center;
  gap: 12px;
  font-size: 14px;
}

.role-badge {
  background: var(--primary-soft);
  color: var(--primary);
  padding: 3px 12px;
  border-radius: 999px;
  font-size: 12px;
}

.content {
  padding: 24px;
  flex: 1;
}

@media (max-width: 900px) {
  .layout {
    grid-template-columns: 1fr;
  }
  .sidebar {
    flex-direction: row;
    overflow-x: auto;
  }
  .brand {
    border-bottom: none;
    white-space: nowrap;
  }
  nav {
    flex-direction: row;
  }
}
</style>
