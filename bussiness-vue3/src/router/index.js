import { createRouter, createWebHashHistory } from 'vue-router'
import { userStore } from '../store/user'

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/LoginView.vue'),
    meta: { title: '登录', public: true }
  },
  {
    path: '/',
    component: () => import('@/views/LayoutView.vue'),
    children: [
      {
        path: '',
        redirect: () => userStore.homePath
      },
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: () => import('@/views/DashboardView.vue'),
        meta: { title: '工作台', roles: ['ADMIN', 'LIBRARIAN'] }
      },
      {
        path: 'books',
        name: 'Books',
        component: () => import('@/views/BooksView.vue'),
        meta: { title: '馆藏图书', roles: ['ADMIN', 'LIBRARIAN', 'READER'] }
      },
      {
        path: 'borrows',
        name: 'Borrows',
        component: () => import('@/views/BorrowsView.vue'),
        meta: { title: '借阅记录', roles: ['LIBRARIAN', 'READER', 'FINANCE'] }
      },
      {
        path: 'fees',
        name: 'Fees',
        component: () => import('@/views/FeesView.vue'),
        meta: { title: '费用明细', roles: ['FINANCE', 'READER'] }
      },
      {
        path: 'approvals',
        name: 'Approvals',
        component: () => import('@/views/ApprovalsView.vue'),
        meta: { title: '审批中心', roles: ['ADMIN', 'LIBRARIAN', 'FINANCE'] }
      },
      {
        path: 'profile',
        name: 'Profile',
        component: () => import('@/views/ProfileView.vue'),
        meta: { title: '个人资料' }
      },
      {
        path: 'users',
        name: 'Users',
        component: () => import('@/views/UsersView.vue'),
        meta: { title: '用户管理', roles: ['ADMIN'] }
      },
      {
        path: 'roles',
        name: 'Roles',
        component: () => import('@/views/RolesView.vue'),
        meta: { title: '角色权限', roles: ['ADMIN'] }
      },
      {
        path: 'settings',
        name: 'Settings',
        component: () => import('@/views/SettingsView.vue'),
        meta: { title: '系统配置', roles: ['ADMIN', 'LIBRARIAN', 'FINANCE'] }
      },
      {
        path: 'logs',
        name: 'Logs',
        component: () => import('@/views/LogsView.vue'),
        meta: { title: '系统日志', roles: ['ADMIN'] }
      }
    ]
  }
]

const router = createRouter({
  // GitHub Pages 没有服务端 rewrite，用 hash 模式才能保证刷新子路由不 404
  // 访问形态：https://<用户名>.github.io/<仓库名>/#/books
  history: createWebHashHistory(),
  routes
})

router.beforeEach((to) => {
  if (to.meta.public) {
    return true
  }
  if (!userStore.user) {
    return { path: '/login' }
  }
  if (to.meta.roles && !to.meta.roles.includes(userStore.role)) {
    return { path: userStore.homePath }
  }
  return true
})

router.afterEach((to) => {
  document.title = to.meta.title ? `${to.meta.title} - 图书管理系统` : '图书管理系统'
})

export default router
