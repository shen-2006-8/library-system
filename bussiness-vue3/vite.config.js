import { fileURLToPath, URL } from 'node:url'

import { defineConfig, loadEnv } from 'vite'
import vue from '@vitejs/plugin-vue'
import vueDevTools from 'vite-plugin-vue-devtools'

// https://vite.dev/config/
export default defineConfig(({ mode }) => {
  // 第三个参数传空串：把 .env 里所有变量都读进来（不限 VITE_ 前缀），这里只用到 VITE_BASE_PATH
  const env = loadEnv(mode, process.cwd(), '')

  // GitHub Pages 是「子路径」部署：https://<用户名>.github.io/<仓库名>/
  // 所以构建时必须把 base 设成 /<仓库名>/，否则 js/css 会 404。
  // 本地 dev 与默认构建都回落到 '/'。
  const base = env.VITE_BASE_PATH || '/'

  return {
    base,
    plugins: [
      vue(),
      vueDevTools(),
    ],
    resolve: {
      alias: {
        '@': fileURLToPath(new URL('./src', import.meta.url)),
      },
    },
    server: {
      port: 5173,
      proxy: {
        // 仅本地 dev 生效：/bussiness-server 开头的请求转发到本机 Tomcat。
        // 生产环境前端直连 Render 域名（见 .env.production 的 VITE_API_BASE_URL），不再走代理。
        '/bussiness-server': {
          target: 'http://localhost:8080',
          changeOrigin: true
        }
      }
    }
  }
})
