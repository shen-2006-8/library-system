import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '../store/user'

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('../views/Login.vue'),
    meta: { public: true }
  },
  {
    path: '/',
    component: () => import('../layout/index.vue'),
    redirect: '/dashboard',
    children: [
      { path: 'dashboard', name: 'Dashboard', component: () => import('../views/Dashboard.vue'), meta: { title: '首页概览', icon: 'DataLine' } },
      { path: 'books', name: 'Books', component: () => import('../views/Books.vue'), meta: { title: '图书管理', icon: 'Reading' } },
      { path: 'borrows', name: 'Borrows', component: () => import('../views/Borrows.vue'), meta: { title: '借阅管理', icon: 'Tickets' } },
      { path: 'reservations', name: 'Reservations', component: () => import('../views/Reservations.vue'), meta: { title: '预约管理', icon: 'Calendar' } },
      { path: 'fees', name: 'Fees', component: () => import('../views/Fees.vue'), meta: { title: '费用明细', icon: 'Wallet' } },
      { path: 'messages', name: 'Messages', component: () => import('../views/Messages.vue'), meta: { title: '站内信', icon: 'Bell' } },
      { path: 'users', name: 'Users', component: () => import('../views/Users.vue'), meta: { title: '用户管理', icon: 'User', roles: ['ADMIN'] } },
      { path: 'profile', name: 'Profile', component: () => import('../views/Profile.vue'), meta: { title: '个人中心', icon: 'Setting' } }
    ]
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

// 路由守卫：未登录跳转登录页；角色不符跳转首页（角色统一从 meta.roles 读取）
router.beforeEach((to, from, next) => {
  const store = useUserStore()
  if (to.meta.public) {
    next()
    return
  }
  if (!store.token) {
    next('/login')
    return
  }
  if (to.meta.roles && !to.meta.roles.includes(store.userInfo?.role)) {
    next('/dashboard')
    return
  }
  next()
})

export default router
