import axios from 'axios'
import { userStore } from '../store/user'

// 接口根地址由环境变量决定：
//   开发：/bussiness-server          （vite 代理 → http://localhost:8080）
//   生产：https://xxx.onrender.com   （GitHub Pages 上的静态页直连 Render 后端）
const baseURL = import.meta.env.VITE_API_BASE_URL || '/bussiness-server'

const request = axios.create({
  baseURL,
  timeout: 15000,
  // 跨域也要带上 JSESSIONID，否则后端 HttpSession 认不出人（配合后端 CorsFilter 的 Allow-Credentials）
  withCredentials: true
})

// 请求拦截器：预留 token 注入（本项目用 Session，不依赖它）
request.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem('token')
    if (token) {
      config.headers.Authorization = token
    }
    return config
  },
  (error) => Promise.reject(error)
)

// 响应拦截器：统一解包与错误提示
request.interceptors.response.use(
  (response) => response.data,
  (error) => {
    const status = error.response?.status

    // 会话失效（Render 免费实例重启 / 会话过期）→ 回登录页
    if (status === 401) {
      userStore.clear()
      // 路由用的是 hash 模式，所以改 hash 而不是 location.href
      if (window.location.hash.indexOf('#/login') !== 0) {
        window.location.hash = '#/login'
      }
    }

    const msg = status
      ? `请求错误 ${status}`
      : '网络异常，后端可能正在冷启动（Render 免费实例休眠后首次请求约需 50 秒），请稍后重试'
    console.error(msg, error)
    return Promise.reject(error)
  }
)

export default request
