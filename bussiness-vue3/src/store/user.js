import { reactive } from 'vue'

const STORAGE_KEY = 'book_current_user'

function load() {
  try {
    return JSON.parse(localStorage.getItem(STORAGE_KEY) || 'null')
  } catch {
    return null
  }
}

export const userStore = reactive({
  user: load(),

  setUser(user) {
    this.user = user
    if (user) {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(user))
    } else {
      localStorage.removeItem(STORAGE_KEY)
    }
  },

  clear() {
    this.setUser(null)
  },

  get role() {
    return this.user?.role || ''
  },

  get roles() {
    return this.user?.roles || (this.role ? [this.role] : [])
  },

  hasRole(...roles) {
    return roles.includes(this.role)
  },

  /** 按权限码判定（后端 RBAC 下发的 permissions） */
  hasPerm(...codes) {
    const owned = this.user?.permissions || []
    return codes.some((code) => owned.includes(code))
  },

  get userId() {
    return this.user?.id || null
  },

  isStaff() {
    return this.hasRole('ADMIN', 'LIBRARIAN')
  },

  isFinance() {
    return this.hasRole('ADMIN', 'FINANCE')
  },

  get homePath() {
    if (this.hasRole('ADMIN', 'LIBRARIAN')) return '/dashboard'
    if (this.role === 'FINANCE') return '/fees'
    return '/books'
  }
})
