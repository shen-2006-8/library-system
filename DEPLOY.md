# 三端免费部署手册：GitHub Pages（前端）+ Render（SSM 后端）+ 云 MySQL（数据库）

> 目标形态：零服务器、全免费，技术栈一点不动（Spring 5.3 + javax + MyBatis + Druid + PageHelper + FastJson + HttpSession；前端 Vue3 + Vite + vue-router + axios）。
>
> 访问链路：
> `https://<用户名>.github.io/<仓库名>/#/books` → axios 直连 `https://<服务名>.onrender.com/api/...` → 云 MySQL

本文所有代码都已经落到本仓库里，第 8 节是原文摘录，方便直接复制到别处或对照修改。

---

## 0. 改造点总览

| # | 文件 | 作用 |
|---|---|---|
| 1 | `bussiness-vue3/vite.config.js` | `base` 按环境切 `/` 或 `/<仓库名>/`；dev 代理保留 |
| 2 | `bussiness-vue3/.env.development` | 开发：`VITE_API_BASE_URL=/bussiness-server` |
| 3 | `bussiness-vue3/.env.production` | 生产：`VITE_API_BASE_URL=https://<服务名>.onrender.com` |
| 4 | `bussiness-vue3/src/utils/request.js` | baseURL 走环境变量；`withCredentials: true`；401 回登录页 |
| 5 | `bussiness-vue3/src/router/index.js` | `createWebHistory` → `createWebHashHistory`（刷新不 404） |
| 6 | `.github/workflows/deploy-frontend.yml` | push main 自动构建并发布 GitHub Pages |
| 7 | `.github/workflows/wake-backend.yml` | 每 10 分钟 curl `/api/health` 防休眠 |
| 8 | `bussiness-server/Dockerfile` | 多阶段构建，Tomcat 9 + JDK17，war 以 ROOT.war 部署 |
| 9 | `bussiness-server/docker/entrypoint.sh` | 把 Tomcat 端口换成 Render 的 `$PORT` |
| 10 | `bussiness-server/docker/ROOT.xml` | `SameSite=None; Secure` + `RemoteIpValve`（跨站 Cookie 关键） |
| 11 | `bussiness-server/.../config/CorsFilter.java` | 回显 Origin + `Allow-Credentials`，预检直接 200 |
| 12 | `bussiness-server/.../config/WebAppInitializer.java` | 注册 CorsFilter |
| 13 | `bussiness-server/.../config/SpringConfig.java` | `DB_URL / DB_USERNAME / DB_PASSWORD` 覆盖本地配置 |
| 14 | `bussiness-server/src/main/resources/jdbc.properties` | 去掉明文密码，只留本地默认值 |
| 15 | `bussiness-server/src/main/resources/jdbc-local.properties` | 本机真实密码，**已 gitignore** |
| 16 | `bussiness-server/.../controller/HealthController.java` | `GET /api/health`，不进登录拦截器 |
| 17 | `render.yaml` | Render Blueprint，声明 Web Service 与环境变量 |
| 18 | `sql/deploy/webdb_dump.sql` | 云端导入用的干净快照（11 张业务表） |

---

## 1. 为什么跨域 Session 这么麻烦（先理解再动手）

浏览器把 `github.io` 和 `onrender.com` 视为**不同站点**，所以一个跨站请求要同时满足三件事，`JSESSIONID` 才会被带上：

1. **响应头回显具体 Origin**：`Access-Control-Allow-Origin: https://xxx.github.io`（带凭据时禁止用 `*`）
2. **允许凭据**：`Access-Control-Allow-Credentials: true`，同时前端 `withCredentials: true`
3. **Cookie 属性允许跨站**：`SameSite=None; Secure`（默认的 `Lax` 会在跨站请求里丢掉 Cookie）

对应实现：

- 第 1、2 条 → `CorsFilter`
- 第 3 条 → `docker/ROOT.xml`（`CookieProcessor sameSiteCookies="none"`）
- `Secure` 需要 HTTPS 上下文 → `RemoteIpValve` 让 Tomcat 相信 Render 传来的 `X-Forwarded-Proto: https`
- 预检 `OPTIONS` 由 `CorsFilter` 直接 200 返回，不会撞到登录拦截器

---

## 2. 数据库（先做，后端启动就要连它）

### 2.1 Railway 免费 MySQL

1. 打开 <https://railway.app>，用 GitHub 账号登录。
2. `New Project` → `Provision MySQL`（模板名可能显示 `MySQL` / `Deploy a MySQL database`）。
3. 进入 MySQL 服务 → `Variables` 或 `Connect` 面板，拿到 5 个值：
   - `MYSQLHOST`（host）
   - `MYSQLPORT`（port）
   - `MYSQLDATABASE`（库名，通常是 `railway`）
   - `MYSQLUSER`
   - `MYSQLPASSWORD`
4. 在 `Connect` 里选 `Public Networking`，等它分配出公网 `host:port`（**必须开公网，否则 Render 连不上**）。
5. 拼出 JDBC 连接串（注意 4 个参数一个都不能少）：

```
jdbc:mysql://<MYSQLHOST>:<MYSQLPORT>/webdb?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true
```

> 免费层限制：数据库实例长时间无流量会休眠，恢复需要几秒到十几秒；免费额度按小时计。答辩前建议提前唤醒一次。

### 2.2 备选：腾讯云 MySQL 免费试用

- 控制台搜「云数据库 MySQL」→ 选「免费试用」规格（通常 1 个月，1 核 1G）。
- 创建时把**外网地址**打开并加白名单（`0.0.0.0/0` 仅用于临时演示，用完请收紧）。
- 库名建 `webdb`，字符集 `utf8mb4`。

### 2.3 备选：Oracle Cloud Always Free（MySQL HeatWave）

- 永久免费额度，但**需要信用卡验证**，创建流程比 Railway 长（VCN → 子网 → HeatWave → 允许公网访问）。
- 演示够用，答辩前一周准备更稳妥。

### 2.4 导入数据（两种方式）

**方式一（推荐）：导入现成快照，和答辩演示的数据完全一致**

```bash
# 1) 建库（Cloud Shell / 本地 mysql 客户端都行）
mysql -h <HOST> -P <PORT> -u <USER> -p -e \
  "CREATE DATABASE IF NOT EXISTS webdb DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;"

# 2) 导入 11 张业务表（含 188 本书、8 个账号、四角色权限矩阵、审批单、日志）
mysql -h <HOST> -P <PORT> -u <USER> -p --default-character-set=utf8mb4 webdb < sql/deploy/webdb_dump.sql

# 3) 补一个审批单对外命名视图 approval_request（只读映射，不复制数据）
mysql -h <HOST> -P <PORT> -u <USER> -p --default-character-set=utf8mb4 webdb < sql/deploy/approval_request_view.sql
```

**方式二：从零建表 + 种子（数据量少，适合只要结构）**

```bash
mysql -h <HOST> -P <PORT> -u <USER> -p --default-character-set=utf8mb4 < sql/schema.sql      # 建库 + 11 张表
mysql -h <HOST> -P <PORT> -u <USER> -p --default-character-set=utf8mb4 webdb < sql/upgrade/rbac_separation.sql  # 三权分立权限矩阵 + sys_approval
# 如需演示图书与借阅数据，再按顺序补：
#   sql/restore/restore_rbac_seed.sql → restore_bookinfo.sql → books_addendum.sql
#   → restore_borrow_record.sql → restore_fees_and_close.sql → restore_operation_log.sql → restore_login_log.sql
```

> `schema.sql` 里有 `DROP TABLE`，**只能对空库执行**，别对已有数据的库跑。

导入后自检：

```sql
SELECT COUNT(*) FROM bookinfo;         -- 188
SELECT COUNT(*) FROM users;            -- 8
SELECT role_code, COUNT(*) FROM sys_role_permission GROUP BY role_code;  -- ADMIN 8 / LIBRARIAN 10 / FINANCE 6 / READER 2
SELECT type, status, COUNT(*) FROM approval_request GROUP BY type, status;  -- 8 条历史审批单的对外视图
```

> 权限核验与部署自检脚本在 `scripts/verify/`（`audit_three_powers_full.ps1` 45 项越权探测、`preflight_deploy.ps1` 产物自检），详见 `三权分立核验报告.md`。

---

## 3. 后端：部署到 Render

### 3.1 方式 A：Blueprint（用仓库里的 `render.yaml`）

1. Render 控制台 → `New` → `Blueprint` → 选你的 GitHub 仓库。
2. Render 读到 `render.yaml`，提示填写 `sync: false` 的变量（见 3.3 表）。
3. 点 `Apply`，开始构建（首次拉 Maven 依赖较慢，约 5–10 分钟）。

### 3.2 方式 B：控制台手动建

1. `New` → `Web Service` → 选仓库。
2. `Language` 选 `Docker`。
3. `Dockerfile Path` 填 `bussiness-server/Dockerfile`，`Docker Build Context Directory` 填 `bussiness-server`。
4. `Health Check Path` 填 `/api/health`。
5. `Instance Type` 选 `Free`，`Region` 选 `Singapore`（或离你最近的免费区域）。
6. 填环境变量（见下表）→ `Create Web Service`。

### 3.3 环境变量清单（Render → Environment）

| Key | 值 | 说明 |
|---|---|---|
| `DB_URL` | `jdbc:mysql://<HOST>:<PORT>/webdb?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true` | 必填，密码等敏感信息只在这里 |
| `DB_USERNAME` | 云库用户名 | 必填 |
| `DB_PASSWORD` | 云库密码 | 必填，别写进代码 |
| `CORS_ALLOWED_ORIGINS` | `https://<用户名>.github.io` | 可留空（默认放行任意 `*.github.io`） |
| `CORS_STRICT` | `false` | 设 `true` 后只认上一行里列出的域名 |
| `TZ` | `Asia/Shanghai` | 日志时间对齐 |

> `PORT` 由 Render 自动注入，`entrypoint.sh` 会读它去改 Tomcat 监听端口，不用手填。

### 3.4 部署成功的判据

- Render 日志最后出现 `[entrypoint] starting Tomcat on port 10000` 和 `Server startup in xxx ms`
- 浏览器打开 `https://<服务名>.onrender.com/api/health` 返回：

```json
{"code":200,"data":{"status":"ok","app":"bussiness-server","time":"2026-12-22 12:00:00"},"message":"success"}
```

### 3.5 本地用 Docker 自测（可选，装了 Docker Desktop 再玩）

```bash
cd bussiness-server
docker build -t library-server .
docker run --rm -p 8080:8080 \
  -e PORT=8080 \
  -e DB_URL="jdbc:mysql://host.docker.internal:3306/webdb?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true" \
  -e DB_USERNAME=root -e DB_PASSWORD=你的密码 \
  library-server
```

---

## 4. 前端：发布到 GitHub Pages

### 4.1 推到 GitHub

仓库根目录请用 `ZongHeShiXun`（即本文所在目录），这样 `.github/workflows/` 才会被 GitHub 识别。

```bash
cd ZongHeShiXun
git init
git add .
git commit -m "feat: 三端免费部署改造（Pages + Render + 云 MySQL）"
git branch -M main
git remote add origin https://github.com/<用户名>/<仓库名>.git
git push -u origin main
```

> `.gitignore` 已排除 `node_modules/`、`dist/`、`target/`、`*.war`、`jdbc-local.properties`，真实密码不会被推上去。

### 4.2 打开 Pages

仓库 `Settings` → `Pages` → `Build and deployment` → `Source` 选 **GitHub Actions**。

### 4.3 配仓库变量

`Settings` → `Secrets and variables` → `Actions` → `Variables` → `New repository variable`：

| Name | Value |
|---|---|
| `VITE_API_BASE_URL` | `https://<服务名>.onrender.com`（**不要**带 `/bussiness-server`，war 是 ROOT.war，上下文路径就是 `/`） |
| `BACKEND_HEALTH_URL` | `https://<服务名>.onrender.com/api/health`（给防休眠用） |

### 4.4 触发构建

`Actions` → `Deploy Frontend to GitHub Pages` → `Run workflow`，或随便改点 `bussiness-vue3` 里的文件再 push。
构建完成后访问：`https://<用户名>.github.io/<仓库名>/`

### 4.5 收紧跨域（可选）

想只允许自己的 Pages 域名：Render 里把 `CORS_ALLOWED_ORIGINS` 设成 `https://<用户名>.github.io`，`CORS_STRICT` 设 `true`，然后手动重启服务。

---

## 5. 防休眠与冷启动

| 方案 | 做法 | 说明 |
|---|---|---|
| GitHub Actions 定时（已配置） | `.github/workflows/wake-backend.yml`，`cron: '*/10 * * * *'` | 免费；cron 高峰期可能延迟几分钟 |
| UptimeRobot | 新建 HTTP(s) 监控，URL 填 `/api/health`，间隔 5–10 分钟 | 免费 50 个监控，比 Actions 更准时 |

**必须知道的副作用**

- Render 免费实例 15 分钟无请求会休眠，**下次请求约 50 秒**才响应；页面首屏会卡一下，属正常。
- 本系统用 `HttpSession` 存登录态，**实例休眠/重启后会话丢失**，所有在线用户会被踢回登录页（前端收到 401 会自动跳 `#/login`）。
- 云 MySQL 若也休眠，第一次查询会额外等几秒；后端 Druid 已开 `testWhileIdle + SELECT 1`，会自动重连。
- 上传目录 `/uploads` 在 Render 容器里是**临时的**，实例重启后图片会丢（本系统图片只用于图书封面，演示可接受）。

---

## 6. 最终验证清单

| # | 操作 | 预期 |
|---|---|---|
| 1 | 打开 `https://<用户名>.github.io/<仓库名>/` | 出现登录页，Console 无 404（js/css 都是 `/<仓库名>/assets/...`） |
| 2 | 用 `admin / 123456` 登录 | 进入工作台；DevTools → Network 里 `/api/auth/login` 响应头含 `Access-Control-Allow-Origin`、`Access-Control-Allow-Credentials: true`，`Set-Cookie` 含 `SameSite=None; Secure` |
| 3 | 点「馆藏图书」 | 列表出现 188 本；管理员视角操作列是「只读」 |
| 4 | 退出 → 用 `reader / 123456` 登录 → 借一本书 | 借阅成功、库存 -1；再点「我的借阅」能看到记录 |
| 5 | 在 `/#/borrows` 按 F5 刷新 | 页面仍在借阅记录（hash 路由，不会 404） |
| 6 | 等 20 分钟（不唤醒）后刷新页面 | 首次请求约 50 秒后恢复；若会话被清，自动回登录页，重新登录即可 |
| 7 | 打开 `<服务名>.onrender.com/api/health` | `{"status":"ok"}`，200 |

命令行复核（本地就能验证跨域头，把域名换成你的 Pages 域名）：

```bash
curl -i -X OPTIONS "https://<服务名>.onrender.com/api/auth/login" \
  -H "Origin: https://<用户名>.github.io" \
  -H "Access-Control-Request-Method: POST" \
  -H "Access-Control-Request-Headers: content-type"
# 期望：HTTP 200 + Access-Control-Allow-Origin: https://<用户名>.github.io + Allow-Credentials: true
```

---

## 7. 故障排查

| 现象 | 大概率原因 | 处理 |
|---|---|---|
| Pages 打开白屏，Console 报 `Failed to load module .../assets/index-xxx.js 404` | `base` 不是 `/<仓库名>/` | 确认工作流里 `VITE_BASE_PATH` 生效；手动构建时自己设 `VITE_BASE_PATH=/<仓库名>/` |
| 登录接口 200，但后续接口全 401 | Cookie 没带上：`SameSite`/`Secure`/`Allow-Credentials` 任一缺失 | 看 `Set-Cookie` 是否有 `SameSite=None; Secure`；确认 Docker 里 `conf/Catalina/localhost/ROOT.xml` 存在 |
| 登录成功、跳进工作台，但**一刷新就掉登录态** | `Set-Cookie` 只有 `SameSite=None` 没有 `Secure`（浏览器会丢弃），一般因为 `RemoteIpValve` 不信任 Render 代理地址 | `ROOT.xml` 的 `RemoteIpValve` 必须带 `internalProxies=".*"`（见 8.9），改完重新 Deploy |
| 浏览器 Console 报 `blocked by CORS policy: The value of the 'Access-Control-Allow-Origin' header ...` | Origin 不在允许列表，或回成了 `*` | `CorsFilter` 只会回显允许的 Origin；把 Pages 域名加进 `CORS_ALLOWED_ORIGINS` |
| 登录请求直接 401 | 预检没过或拦截器拦了 OPTIONS | 已由 `CorsFilter` 直接返回 200；确认 war 是最新的（`/api/health` 能通说明新代码已上） |
| 页面刷新 404 | 仍在 history 模式 | 路由必须 `createWebHashHistory`；URL 里要有 `#` |
| Render 日志 `Access denied for user` | 环境变量没生效或密码含特殊字符 | 在 `DB_PASSWORD` 里用纯文本，别加引号；确认变量在 Environment 而不是 Build 阶段 |
| Render 日志 `Communications link failure` | 云库没开公网 / 白名单没放行 | Railway 开 Public Networking；腾讯云加 `0.0.0.0/0` |
| 构建卡在 `mvn dependency:go-offline` | Render 免费实例网络抖动 | 重新 Deploy；或本地 `docker build` 验证后再推 |
| 中文乱码 | 连接串少了 `characterEncoding=utf8` 或库不是 utf8mb4 | 用 2.1 里的完整连接串；库里执行 `SHOW CREATE DATABASE webdb` 确认 |

---

## 8. 附录：交付代码原文

### 8.1 `bussiness-vue3/vite.config.js`

```js
import { fileURLToPath, URL } from 'node:url'

import { defineConfig, loadEnv } from 'vite'
import vue from '@vitejs/plugin-vue'
import vueDevTools from 'vite-plugin-vue-devtools'

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), '')
  // GitHub Pages 是子路径部署：https://<用户>.github.io/<仓库>/，构建时必须带仓库名
  const base = env.VITE_BASE_PATH || '/'

  return {
    base,
    plugins: [vue(), vueDevTools()],
    resolve: {
      alias: { '@': fileURLToPath(new URL('./src', import.meta.url)) }
    },
    server: {
      port: 5173,
      proxy: {
        // 仅本地 dev：/bussiness-server → 本机 Tomcat
        '/bussiness-server': { target: 'http://localhost:8080', changeOrigin: true }
      }
    }
  }
})
```

### 8.2 `.env.development` / `.env.production`

```ini
# .env.development
VITE_BASE_PATH=/
VITE_API_BASE_URL=/bussiness-server
```

```ini
# .env.production
# war 以 ROOT.war 部署，上下文路径为 "/"，所以只写域名
VITE_API_BASE_URL=https://your-service.onrender.com
# CI 会用仓库名覆盖成 /<仓库名>/
VITE_BASE_PATH=/
```

### 8.3 `bussiness-vue3/src/utils/request.js`

```js
import axios from 'axios'
import { userStore } from '../store/user'

const baseURL = import.meta.env.VITE_API_BASE_URL || '/bussiness-server'

const request = axios.create({
  baseURL,
  timeout: 15000,
  withCredentials: true   // 跨域也要带 JSESSIONID
})

request.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem('token')
    if (token) config.headers.Authorization = token
    return config
  },
  (error) => Promise.reject(error)
)

request.interceptors.response.use(
  (response) => response.data,
  (error) => {
    const status = error.response?.status
    if (status === 401) {
      userStore.clear()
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
```

### 8.4 `bussiness-vue3/src/router/index.js`（关键两行）

```js
import { createRouter, createWebHashHistory } from 'vue-router'

const router = createRouter({
  // GitHub Pages 没有服务端 rewrite，hash 模式才能保证刷新子路由不 404
  history: createWebHashHistory(),
  routes
})
```

### 8.5 `.github/workflows/deploy-frontend.yml`

```yaml
name: Deploy Frontend to GitHub Pages

on:
  push:
    branches: [main]
    paths:
      - 'bussiness-vue3/**'
      - '.github/workflows/deploy-frontend.yml'
  workflow_dispatch:

permissions:
  contents: read
  pages: write
  id-token: write

concurrency:
  group: pages
  cancel-in-progress: true

jobs:
  build:
    runs-on: ubuntu-latest
    defaults:
      run:
        working-directory: bussiness-vue3
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-node@v4
        with:
          node-version: 22
          cache: npm
          cache-dependency-path: bussiness-vue3/package-lock.json
      - run: npm ci
      - name: Build
        env:
          VITE_BASE_PATH: /${{ github.event.repository.name }}/
          VITE_API_BASE_URL: ${{ vars.VITE_API_BASE_URL || 'https://your-service.onrender.com' }}
        run: npm run build
      - name: 404 fallback
        run: cp dist/index.html dist/404.html
      - uses: actions/configure-pages@v5
      - uses: actions/upload-pages-artifact@v3
        with:
          path: bussiness-vue3/dist

  deploy:
    needs: build
    runs-on: ubuntu-latest
    environment:
      name: github-pages
      url: ${{ steps.deployment.outputs.page_url }}
    steps:
      - id: deployment
        uses: actions/deploy-pages@v4
```

### 8.6 `.github/workflows/wake-backend.yml`

```yaml
name: Keep Render Backend Awake

on:
  schedule:
    - cron: '*/10 * * * *'
  workflow_dispatch:

jobs:
  ping:
    runs-on: ubuntu-latest
    steps:
      - name: ping /api/health
        env:
          BACKEND_HEALTH_URL: ${{ vars.BACKEND_HEALTH_URL }}
        run: |
          if [ -z "$BACKEND_HEALTH_URL" ]; then
            echo "未配置仓库变量 BACKEND_HEALTH_URL，跳过本次唤醒"; exit 0
          fi
          curl -sS -m 90 -o /dev/null \
            -w "health check: HTTP %{http_code}, %{time_total}s\n" \
            "$BACKEND_HEALTH_URL" || echo "唤醒请求超时（冷启动中），下次再试"
```

### 8.7 `bussiness-server/Dockerfile`

```dockerfile
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build
COPY pom.xml .
RUN mvn -B -q -DskipTests dependency:go-offline
COPY src ./src
RUN mvn -B -q clean package -DskipTests

FROM tomcat:9-jdk17-openjdk
RUN rm -rf /usr/local/tomcat/webapps/*
COPY --from=build /build/target/*.war /usr/local/tomcat/webapps/ROOT.war
COPY docker/ROOT.xml /usr/local/tomcat/conf/Catalina/localhost/ROOT.xml
COPY docker/entrypoint.sh /usr/local/bin/entrypoint.sh
RUN chmod +x /usr/local/bin/entrypoint.sh
ENV PORT=8080
EXPOSE 8080
ENTRYPOINT ["/usr/local/bin/entrypoint.sh"]
```

### 8.8 `bussiness-server/docker/entrypoint.sh`

```sh
#!/bin/sh
set -e

PORT="${PORT:-8080}"
SERVER_XML="${CATALINA_HOME}/conf/server.xml"

if [ -f "$SERVER_XML" ]; then
  sed -i "s/port=\"8080\"/port=\"${PORT}\"/g" "$SERVER_XML"
fi

export CATALINA_OPTS="${CATALINA_OPTS} -Dfile.encoding=UTF-8 -Duser.timezone=Asia/Shanghai"

echo "[entrypoint] starting Tomcat on port ${PORT}"
exec "${CATALINA_HOME}/bin/catalina.sh" run
```

### 8.9 `bussiness-server/docker/ROOT.xml`（SameSite=None; Secure）

```xml
<?xml version="1.0" encoding="UTF-8"?>
<Context>
    <CookieProcessor className="org.apache.tomcat.util.http.Rfc6265CookieProcessor"
                     sameSiteCookies="none"/>

    <Valve className="org.apache.catalina.valves.RemoteIpValve"
           internalProxies=".*"
           protocolHeader="x-forwarded-proto"
           remoteIpHeader="x-forwarded-for"/>
</Context>
```

> `internalProxies=".*"` 不能省：`RemoteIpValve` 默认只信任 10.x/192.168.x/172.16–31.x 这些内网源地址。Render 的负载均衡源地址不保证落在这些网段，一旦不被信任，`X-Forwarded-Proto` 就被忽略，Cookie 不带 `Secure`，浏览器会直接丢掉 `SameSite=None` 的 Cookie，现象是「登录接口 200，但一刷新又回登录页」。本机已用 `X-Forwarded-Proto: https` 实测，`Set-Cookie` 为 `JSESSIONID=...; Path=/bussiness-server; Secure; HttpOnly; SameSite=None`。
>
> 只挂在 Docker 里（`conf/Catalina/localhost/ROOT.xml`），本机 Tomcat 不受影响，避免 http 环境下 `Secure` Cookie 失效。

### 8.10 `CorsFilter.java`（javax，完整代码）

路径：`bussiness-server/src/main/java/com/imeic/book/config/CorsFilter.java`

```java
package com.imeic.book.config;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * 跨域过滤器：GitHub Pages（前端）访问 Render（后端）时，
 * 回显具体 Origin 并允许携带凭据，否则跨站 Cookie 不生效。
 */
public class CorsFilter implements Filter {

    private static final String ENV_ALLOWED_ORIGINS = "CORS_ALLOWED_ORIGINS";
    private static final String GITHUB_PAGES_PATTERN = "^https://[a-zA-Z0-9-]+\\.github\\.io$";

    private final Set<String> allowedOrigins = new LinkedHashSet<>();
    private boolean allowGithubPages = true;

    @Override
    public void init(FilterConfig filterConfig) {
        String raw = System.getenv(ENV_ALLOWED_ORIGINS);
        if (raw == null || raw.trim().isEmpty()) {
            raw = System.getProperty("cors.allowed.origins");
        }
        if (raw != null) {
            for (String item : raw.split(",")) {
                String origin = normalize(item);
                if (!origin.isEmpty()) {
                    allowedOrigins.add(origin);
                }
            }
        }
        allowedOrigins.add("http://localhost:5173");
        allowedOrigins.add("http://127.0.0.1:5173");

        if ("true".equalsIgnoreCase(System.getenv("CORS_STRICT"))) {
            allowGithubPages = false;
        }
    }

    private static String normalize(String origin) {
        if (origin == null) return "";
        String value = origin.trim();
        while (value.endsWith("/")) {
            value = value.substring(0, value.length() - 1);
        }
        return value;
    }

    private boolean isAllowed(String origin) {
        String value = normalize(origin);
        if (value.isEmpty()) return false;
        if (allowedOrigins.contains(value)) return true;
        return allowGithubPages && value.matches(GITHUB_PAGES_PATTERN);
    }

    @Override
    public void doFilter(ServletRequest servletRequest, ServletResponse servletResponse, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) servletRequest;
        HttpServletResponse response = (HttpServletResponse) servletResponse;

        String origin = request.getHeader("Origin");
        if (isAllowed(origin)) {
            response.setHeader("Access-Control-Allow-Origin", origin);   // 必须是具体域名，不能是 *
            response.setHeader("Access-Control-Allow-Credentials", "true");
            response.setHeader("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS");
            response.setHeader("Access-Control-Allow-Headers", "Content-Type, X-Requested-With, Authorization");
            response.setHeader("Access-Control-Max-Age", "3600");
            response.setHeader("Vary", "Origin");
        }

        // 预检直接 200，避免被登录拦截器拦成 401
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            response.setStatus(HttpServletResponse.SC_OK);
            return;
        }

        chain.doFilter(request, response);
    }

    @Override
    public void destroy() {
        allowedOrigins.clear();
    }
}
```

注册位置：`bussiness-server/src/main/java/com/imeic/book/config/WebAppInitializer.java`

```java
@Override
protected Filter[] getServletFilters() {
    CharacterEncodingFilter encodingFilter = new CharacterEncodingFilter();
    encodingFilter.setEncoding("UTF-8");
    encodingFilter.setForceEncoding(true);

    // 跨域过滤器放在最外层，保证预检与 401 响应也带 CORS 头
    CorsFilter corsFilter = new CorsFilter();

    return new Filter[]{encodingFilter, corsFilter};
}
```

### 8.11 `jdbc.properties` + `SpringConfig` 读环境变量

`bussiness-server/src/main/resources/jdbc.properties`（提交到 Git，无密码）

```properties
jdbc.driver=com.mysql.cj.jdbc.Driver
jdbc.url=jdbc:mysql://localhost:3306/webdb?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true
jdbc.username=root
jdbc.password=
```

`bussiness-server/src/main/resources/jdbc-local.properties`（本机真实密码，已 gitignore）

```properties
jdbc.url=jdbc:mysql://localhost:3306/webdb?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true
jdbc.username=root
jdbc.password=你的本机密码
```

`SpringConfig.java` 关键改动

```java
@Configuration
@PropertySource(value = {
        "classpath:jdbc-local.properties",   // 放在前面，同名 key 时优先
        "classpath:jdbc.properties"
}, ignoreResourceNotFound = true)
public class SpringConfig {

    @Value("${jdbc.url}") private String url;
    @Value("${jdbc.username}") private String username;
    @Value("${jdbc.password}") private String password;

    private final Environment environment;

    public SpringConfig(Environment environment) {
        this.environment = environment;
    }

    private String envOrDefault(String envKey, String fallback) {
        String value = environment.getProperty(envKey);
        return (value == null || value.trim().isEmpty()) ? fallback : value.trim();
    }

    @Bean(destroyMethod = "close")
    public DataSource dataSource() {
        String finalUrl = envOrDefault("DB_URL", url);
        String finalUsername = envOrDefault("DB_USERNAME", username);
        String finalPassword = envOrDefault("DB_PASSWORD", password);

        DruidDataSource dataSource = new DruidDataSource();
        dataSource.setDriverClassName(driverClassName);
        dataSource.setUrl(finalUrl);
        dataSource.setUsername(finalUsername);
        dataSource.setPassword(finalPassword);
        // 其余连接池参数保持不变
        return dataSource;
    }
}
```

### 8.12 `render.yaml`

```yaml
services:
  - type: web
    name: library-server
    runtime: docker
    plan: free
    region: singapore
    branch: main
    dockerfilePath: ./bussiness-server/Dockerfile
    dockerContext: ./bussiness-server
    healthCheckPath: /api/health
    autoDeploy: true
    envVars:
      - key: DB_URL
        sync: false
      - key: DB_USERNAME
        sync: false
      - key: DB_PASSWORD
        sync: false
      - key: CORS_ALLOWED_ORIGINS
        sync: false
      - key: CORS_STRICT
        value: "false"
      - key: TZ
        value: Asia/Shanghai
```

### 8.13 云 MySQL 建库 + 导入命令（复制即用）

```bash
export HOST=<HOST>
export PORT=<PORT>
export USER=<USER>
export DB=webdb

mysql -h $HOST -P $PORT -u $USER -p -e \
  "CREATE DATABASE IF NOT EXISTS $DB DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;"

mysql -h $HOST -P $PORT -u $USER -p --default-character-set=utf8mb4 $DB < sql/deploy/webdb_dump.sql

# 自检
mysql -h $HOST -P $PORT -u $USER -p --default-character-set=utf8mb4 $DB -e \
  "SELECT COUNT(*) books FROM bookinfo; SELECT COUNT(*) users FROM users;"
```

---

## 9. 免费方案的固有边界（答辩时可直接讲）

1. **会话不持久**：HttpSession 存在 Tomcat 内存里，实例重启/休眠即失效；要彻底解决得上 Spring Session + Redis，超出本次"不引入新组件"的约束。
2. **冷启动 50 秒**：`wake-backend.yml` 每 10 分钟打一次只能大幅降低概率，GitHub Actions 的 cron 本身不保证准点。
3. **容器磁盘临时**：`/uploads` 下的封面图重启即丢，演示阶段可接受。
4. **云库免费层有配额/休眠**：演示前先手动打开一次 `/api/health` 和应用首页热身。
5. **把演示数据固定下来**：`sql/deploy/webdb_dump.sql` 就是当前答辩数据快照，重装环境直接导入即可复现。
