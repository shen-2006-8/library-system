# 线上部署记录（2026-12-22）

本文件记录"GitHub Pages + Render + 云 MySQL"三端部署的真实进度与验收口径，配合 `DEPLOY.md`（操作手册）使用。

## 当前状态

| 环节 | 状态 | 证据 |
|---|---|---|
| 代码推送 GitHub | ✅ 完成 | 仓库 `https://github.com/shen-2006-8/library-system`，`main` = `7cdc771`（封板版），旧主线备份在分支 `legacy-v2`（`99a1f13`） |
| 仓库转 public | ✅ 完成 | Pages 免费版要求公开仓库；API `private=false / visibility=public` |
| Pages 启用 | ✅ 完成 | Settings → Pages → Source = **GitHub Actions**（`has_pages=true`） |
| 分支保护 / Actions | ✅ 默认可用 | 工作流文件已在 `main`：`deploy-frontend.yml`、`wake-backend.yml` |
| 仓库变量 `VITE_API_BASE_URL` | ⏳ 待填 | 需要 Render 域名，形如 `https://library-server.onrender.com` |
| 仓库变量 `BACKEND_HEALTH_URL` | ⏳ 待填 | `https://<render域名>/api/health` |
| 云 MySQL | ⏳ 待建 | 导入脚本已就绪：`scripts/deploy/import_remote_db.ps1` |
| Render 服务 | ⏳ 待建 | `render.yaml` / `DEPLOY.md` §3 已就绪 |

> 备注：GitHub 对新建账号的第三方 OAuth 授权有风控（授权页提示 *You can't perform that action at this time*，按钮置灰），因此 **TiDB Cloud 之类的 GitHub 一键登录走不通**，云数据库与 Render 请用**邮箱注册**（Aiven / Render 都支持邮箱 + 密码，不需要信用卡）。

## 一、云 MySQL（Aiven 免费 MySQL 8）

1. `https://console.aiven.io/signup` → **Continue with email** → 邮箱 + 密码 → 收邮件点验证链接。
2. 控制台 `Create service` → 选 **MySQL** → Plan 选 **Free** → 区域选离你近的（如 `Google asia-northeast1`）→ 创建。
3. 服务详情页 `Overview → Connection information` 抄下 4 个值：`Host`、`Port`、`User`（默认 `avnadmin`）、`Password`。
4. 导入数据（**本机执行一条命令即可**，脚本会自动建库、导 11 张表、建 `approval_request` 视图并自检行数）：

```powershell
cd 'F:\大学第3学期作业\网站开发综合实战\网站开发小组末作品\ZongHeShiXun'
.\scripts\deploy\import_remote_db.ps1 -DbHost <HOST> -Port <PORT> -User avnadmin -Password '<PASSWORD>'
```

预期输出：`bookinfo 188 / users 8 / borrow_record 39 / fee_record 10 / sys_approval 8 / operation_log 101 / login_log 129 / system_config 11 / approval_request 8 / ADMIN 权限数 8`，末行 **“云端库与快照完全一致”**。

## 二、Render 后端（Docker）

1. `https://dashboard.render.com/register` → 邮箱注册（或 GitHub 登录，若没被风控）。
2. `New → Web Service` → 选仓库 `library-system`。
3. 关键三项：
   - **Language**: `Docker`
   - **Root Directory**: `bussiness-server`（Dockerfile 在 `bussiness-server/Dockerfile`；若把 Dockerfile 挪到仓库根，则填 `./Dockerfile`、Context 留空）
   - **Health Check Path**: `/api/health`
4. Instance Type = `Free`，Region = `Singapore`（或最近区域）。
5. Environment 填 3 个必填项（值来自上一步）：

| Key | 值 |
|---|---|
| `DB_URL` | `jdbc:mysql://<HOST>:<PORT>/webdb?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=true&requireSSL=true&allowPublicKeyRetrieval=true` |
| `DB_USERNAME` | `avnadmin` |
| `DB_PASSWORD` | Aiven 给的密码 |

6. 部署完成判据：日志出现 `[entrypoint] starting Tomcat on port 10000` 与 `Server startup in ... ms`，浏览器打开 `https://<服务名>.onrender.com/api/health` 返回 `{"code":200,...}`。

## 三、Pages 变量与发布

仓库 `Settings → Secrets and variables → Actions → Variables` 新增：

| Name | Value |
|---|---|
| `VITE_API_BASE_URL` | `https://<服务名>.onrender.com`（**不带** `/bussiness-server`，war 以 ROOT.war 部署） |
| `BACKEND_HEALTH_URL` | `https://<服务名>.onrender.com/api/health` |

然后 `Actions → Deploy Frontend to GitHub Pages → Run workflow`。发布后地址：`https://shen-2006-8.github.io/library-system/`。

## 四、验收（答辩口径）

| # | 操作 | 预期 |
|---|---|---|
| 1 | 打开 Pages 地址 | 落在 `#/login` |
| 2 | `admin / 123456` 登录 | 进工作台；Network 中 `/api/auth/login` 响应带 `Access-Control-Allow-Credentials: true`，`Set-Cookie` 含 `SameSite=None; Secure` |
| 3 | 馆藏图书 | 188 本 |
| 4 | 借一本书 | 借阅成功、库存 -1 |
| 5 | F5 刷新借阅页 | 不掉登录态（hash 路由 + 跨站 Cookie） |
| 6 | 还书 | 状态回「已归还」，报表出现数据 |
| 7 | 15 分钟后访问 | `wake-backend.yml` 每 10 分钟打一次 `/api/health`，实例保持唤醒 |

## 五、已知边界（答辩可主动说）

- Render 免费实例 15 分钟无请求休眠，冷启动约 50 秒；会话存内存，休眠即失效（前端 401 自动回登录页）。
- 容器磁盘临时：`/uploads` 封面图重启即丢。
- Aiven 免费 MySQL 单节点、磁盘有限，演示数据（约 3 MB）足够。
