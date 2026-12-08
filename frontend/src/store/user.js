import { defineStore } from 'pinia'
import { ref } from 'vue'
import authApi from '../api/auth'

export const useUserStore = defineStore('user', () => {
  const token = ref(localStorage.getItem('token') || '')
  const userInfo = ref(JSON.parse(localStorage.getItem('userInfo') || 'null'))

  async function login(username, password) {
    const res = await authApi.login({ username, password })
    token.value = res.data.token
    userInfo.value = {
      userId: res.data.userId,
      username: res.data.username,
      realName: res.data.realName,
      role: res.data.role,
      roles: res.data.roles || [],
      permissions: res.data.permissions || [],
      department: res.data.department || '',
      avatar: res.data.username.substring(0, 1).toUpperCase()
    }
    localStorage.setItem('token', token.value)
    localStorage.setItem('userInfo', JSON.stringify(userInfo.value))
    return userInfo.value
  }

  async function fetchUserInfo() {
    const res = await authApi.getCurrentUser()
    userInfo.value = {
      ...userInfo.value,
      ...res.data,
      roles: res.data.roles || [],
      permissions: res.data.permissions || []
    }
    localStorage.setItem('userInfo', JSON.stringify(userInfo.value))
    return userInfo.value
  }

  function logout() {
    token.value = ''
    userInfo.value = null
    localStorage.removeItem('token')
    localStorage.removeItem('userInfo')
  }

  function isAdmin() {
    return userInfo.value?.role === 'ADMIN'
  }

  function canManageBooks() {
    return userInfo.value?.role === 'LIBRARIAN'
  }

  /** 可修改图书基础信息（书名/作者/分类/库存等），仅图书管理员 */
  function canEditBookBasic() {
    return userInfo.value?.role === 'LIBRARIAN'
  }

  /** 可修改图书价格/财务信息，仅财务 */
  function canEditBookPrice() {
    return userInfo.value?.role === 'FINANCE'
  }

  /** 可查看全部费用明细（仅财务只读） */
  function canViewAllFees() {
    return userInfo.value?.role === 'FINANCE'
  }

  /** 可登记缴费（仅财务） */
  function canPayFee() {
    return userInfo.value?.role === 'FINANCE'
  }

  /** 可查看借阅趋势/热门/采购建议类报表（仅图书管理员） */
  function canLibraryReport() {
    return userInfo.value?.role === 'LIBRARIAN'
  }

  /** 可查看财务对账与欠费明细（仅财务） */
  function canFinanceReport() {
    return userInfo.value?.role === 'FINANCE'
  }

  /** 是否拥有指定权限码 */
  function hasPerm(perm) {
    return !!userInfo.value?.permissions?.includes(perm)
  }

  /** 是否拥有指定角色 */
  function hasRole(role) {
    return !!userInfo.value?.roles?.includes(role) || userInfo.value?.role === role
  }

  return { token, userInfo, login, fetchUserInfo, logout, isAdmin, canManageBooks, canEditBookBasic, canEditBookPrice, canViewAllFees, canPayFee, canLibraryReport, canFinanceReport, hasPerm, hasRole }
})
