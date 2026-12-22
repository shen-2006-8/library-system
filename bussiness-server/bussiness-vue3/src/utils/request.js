import axios from 'axios'
import { userStore } from '../store/user'

// 通过 Vite 代理转发到后端；后端上下文路径为 /bussiness-server
// 认证方式：HttpSession 会话 Cookie（不使用 token / JWT）
const request = axios.create({
  baseURL: '/bussiness-server',
  timeout: 10000,
  withCredentials: true
})

// 响应拦截器：解包统一响应结构；401 清除会话并跳登录
request.interceptors.response.use(
  (response) => {
    const body = response.data
    if (body && body.code === 401) {
      userStore.clear()
      if (window.location.pathname !== '/login') {
        window.location.href = '/login'
      }
      return Promise.reject(new Error(body.message || '未登录'))
    }
    return body
  },
  (error) => {
    const status = error.response?.status
    if (status === 401) {
      userStore.clear()
      if (window.location.pathname !== '/login') {
        window.location.href = '/login'
      }
    }
    const msg = error.response?.data?.message || (status ? `请求错误 ${status}` : '网络异常，请稍后重试')
    console.error(msg, error)
    return Promise.reject(new Error(msg))
  }
)

export default request
