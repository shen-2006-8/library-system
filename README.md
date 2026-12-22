# 图书管理系统（SSM + Vue 3 前后端分离）

> 公网部署（GitHub Pages + Render + 云 MySQL，全免费）请看 **[DEPLOY.md](./DEPLOY.md)**：
> 前端 `https://<用户名>.github.io/<仓库名>/` → 后端 `https://<服务名>.onrender.com` → 云 MySQL，
> 含 Dockerfile、CORS/SameSite 跨站 Session 配置、CI 工作流、云端导库脚本与验证清单。

## 一、项目简介

在现有 SSM 骨架工程上改造的图书管理系统，覆盖完整借阅闭环：

**登录 → 浏览馆藏 → 借书 → 续借 → 还书 → 逾期结算 → 缴费**，并配套图书管理、用户管理、角色权限、系统参数、操作/登录日志与看板统计。

内置四类角色，基于 RBAC 做菜单与接口双重鉴权：

| 角色编码 | 角色 | 主要职责 |
| --- | --- | --- |
| ADMIN | 系统管理员 | 全部权限：用户、角色、配置、日志、图书定价 |
| LIBRARIAN | 图书管理员 | 图书新增/编辑/删除、全部借阅记录与统计查看 |
| FINANCE | 财务 | 费用对账、缴费登记、借阅统计 |
| READER | 普通读者 | 浏览图书、借阅/续借/归还、查看本人借阅与费用 |

## 二、技术栈

### 后端 `bussiness-server`（Maven war）

- Spring 5.3.x + Spring MVC（javax 命名空间，**不使用 Spring Boot / jakarta**）
- MyBatis 3.5 + MyBatis-Spring 2.0，Druid 连接池，PageHelper 分页插件 6.1
- 认证方式：**HttpSession + HandlerInterceptor**（不使用 Spring Security / JWT）
- 构建：JDK 17，Maven 打包为 war，部署到 **Tomcat 9**（javax 兼容；Tomcat 10 为 jakarta 命名空间，不可用）
- JSON：FastJson；事务：Spring 注解式事务

### 前端 `bussiness-vue3`（Vite）

- Vue 3.5 + Vite 8 + vue-router 4 + axios
- 本地开发端口 5173，代理 `/bussiness-server` → `http://localhost:8080`
- 路由守卫按角色裁剪菜单；会话存于 localStorage，请求携带会话 Cookie（`withCredentials`）

> 约束：技术栈严格沿用骨架，未引入 Spring Boot、MyBatis-Plus、Spring Security、JWT、BCrypt。

## 三、目录结构

```
ZongHeShiXun/
├── bussiness-server/                # 后端 SSM 工程
│   ├── src/main/java/com/imeic/book/
│   │   ├── config/                  # Spring/SpringMVC/拦截器/全局异常
│   │   ├── common/                  # Result、RoleGuard、CurrentUser、异常、分页
│   │   ├── entity/                  # 实体（11 个）
│   │   ├── dao/                     # MyBatis Mapper 接口
│   │   ├── service/                 # 业务服务与事务边界
│   │   └── controller/              # REST 控制器（/api 前缀）
│   ├── src/main/resources/
│   │   ├── jdbc.properties          # 数据库连接
│   │   ├── application.properties   # 上传目录等运行参数
│   │   └── mapper/                  # MyBatis Mapper XML（11 个）
│   └── pom.xml
├── bussiness-vue3/                  # 前端 Vue 3 工程
│   ├── src/
│   │   ├── api/                     # 9 个接口模块
│   │   ├── views/                   # 11 个视图
│   │   ├── router/                  # 路由与角色守卫
│   │   ├── store/                   # 本地用户态
│   │   ├── utils/request.js         # axios 实例（baseURL / 凭据 / 错误处理）
│   │   └── constants/               # 分类等字典
│   └── vite.config.js                # 端口与代理
└── sql/
    ├── schema.sql                   # 11 张表结构 DDL（含建库语句）
    └── webdb_seed.sql               # 演示账号、RBAC 角色/权限、系统参数种子（幂等）
```

## 四、数据库初始化

数据库：MySQL 8.0，库名 `webdb`（本机 root，密码见 `jdbc.properties`）。

1. 建表：执行 `sql/schema.sql`（自动 `CREATE DATABASE IF NOT EXISTS webdb` 并 `USE webdb`）。
2. 种子数据：执行 `sql/webdb_seed.sql`（演示账号密码归一化为 MD5(123456)、补齐 RBAC 关联与系统参数，不删历史业务数据，可重复执行）。

### 演示账号（初始密码均为 `123456`）

| 账号 | 角色 | 姓名 |
| --- | --- | --- |
| admin | ADMIN | 系统管理员 |
| librarian | LIBRARIAN | 图书管理员 |
| finance | FINANCE | 财务人员 |
| reader | READER | 普通读者 |
| wang | READER | 红太狼 |
| yang | READER | 杨丁 |

密码方案：`MD5(明文)`，与 SSM 骨架原有口径一致；`123456` 的 MD5 为 `e10adc3949ba59abbe56e057f20f883e`。

## 五、本地启动

### 1. 后端

前置：JDK 17、Maven、Tomcat 9.0.120。

```bash
# 在 bussiness-server 目录打包（跳过测试）
mvn package -DskipTests
```

把生成的 `target/bussiness-server.war` 复制到 Tomcat 9 的 `webapps/` 目录，启动 Tomcat；上下文路径为 `/bussiness-server`，端口 `8080`。

> 注意：本机环境变量 `CATALINA_HOME/CATALINA_BASE` 可能指向 Tomcat 10，启动 Tomcat 9 前需先覆盖为 9 的安装目录，避免拉起 10。

### 2. 前端

```bash
cd bussiness-vue3
npm install
npm run dev
```

浏览器访问 `http://localhost:5173`；开发态接口经 Vite 代理转发到 `http://localhost:8080/bussiness-server`。

生产构建：`npm run build`，产物在 `dist/`。

## 六、主要接口清单（上下文 `/bussiness-server`，前缀 `/api`）

### 认证 `/api/auth`

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | `/auth/login` | 登录，会话落当前用户 |
| POST | `/auth/register` | 自助注册读者 |
| POST | `/auth/logout` | 退出登录 |
| GET | `/auth/me` | 当前登录用户 |
| PUT | `/auth/profile` | 修改本人资料 |

### 图书 `/api/books`

| 方法 | 路径 | 权限 |
| --- | --- | --- |
| GET | `/books` | 登录用户可浏览（分页/关键词/ISBN/分类） |
| GET | `/books/{id}` | 登录用户 |
| POST | `/books` | ADMIN / LIBRARIAN |
| PUT | `/books/{id}` | ADMIN / LIBRARIAN |
| PUT | `/books/{id}/price` | ADMIN |
| DELETE | `/books/{id}` | ADMIN / LIBRARIAN |

### 借阅 `/api/borrows`

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/borrows` | 本人记录（馆员/财务可见全部） |
| POST | `/borrows` | 借书（校验黑名单、欠费、在借上限、库存/定价、重复借阅） |
| POST | `/borrows/{id}/renew` | 续借（校验归属、在借状态、续借次数上限） |
| POST | `/borrows/{id}/return` | 还书（归属先于状态校验，结算逾期费、回补库存） |
| GET | `/borrows/statistics` | 借阅统计（馆员/财务/管理员） |
| GET | `/borrows/options` | 借阅下拉选项 |

### 费用 `/api/fees`

| 方法 | 路径 | 权限 |
| --- | --- | --- |
| GET | `/fees/mine` | 本人费用 |
| GET | `/fees` | FINANCE / ADMIN（全馆费用） |
| POST | `/fees/{id}/pay` | 本人或财务登记缴费（防重复缴费） |

### 管理端 `/api/admin`

| 方法 | 路径 | 权限 |
| --- | --- | --- |
| GET/POST/PUT | `/admin/users` | ADMIN 用户列表/新增/编辑 |
| PUT | `/admin/users/{id}/role` | ADMIN 调整角色 |
| PUT | `/admin/users/{id}/password` | ADMIN 重置密码 |
| DELETE | `/admin/users/{id}` | ADMIN 删除（管理员账号受保护） |
| PUT | `/admin/users/{id}/block` · `/unblock` | ADMIN 拉黑/解封 |
| GET | `/admin/users/distribution` | ADMIN 角色分布 |
| GET | `/admin/roles` · `/admin/roles/permissions` · `/admin/roles/{roleCode}/permissions` | ADMIN |
| PUT | `/admin/roles/{roleCode}/permissions` | ADMIN 回写角色权限 |
| GET/PUT | `/admin/config` | ADMIN 系统参数查询/更新 |
| GET | `/admin/logs/operation` · `/admin/logs/login` | ADMIN 操作/登录日志 |

### 统计 `/api/stats`

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/stats/dashboard` | 看板汇总（馆藏、在借/已归还/逾期/未缴、月度趋势、状态分布、角色分布） |

## 七、业务规则要点

- 借阅天数、读者/员工在借上限、最大借阅天数、续借次数、逾期费单价与封顶倍数均由系统参数表驱动，可在「系统配置」在线调整。
- 逾期费 = 逾期天数 × 每日单价；封顶 = 封顶倍数 × 图书定价。
- 存在未结清费用时不允许借书；黑名单、禁用账号按规则拦截。
- 借阅记录唯一索引 `(user_id, book_id, active)` 防止同一本重复在借；归还后 `active` 置空。
- 管理员账号受保护，不可禁用、拉黑、删除或变更角色；系统仅允许一个超级管理员。
