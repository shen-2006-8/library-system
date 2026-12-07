# 现代化图书管理系统

Spring Boot 3 + Vue 3 前后端分离架构，支持三种角色权限管理、JWT 无状态认证、ECharts 数据可视化。

## ✨ 功能特性

- 🎨 **现代化 UI**：基于 Element Plus 的美观界面
- 🔐 **安全认证**：JWT + Spring Security 无状态认证
- 👥 **多角色支持**：读者、图书管理员、系统管理员三种角色
- 📊 **数据可视化**：ECharts 实现借阅趋势、状态分布、角色分布图表
- 📱 **响应式设计**：适配桌面与移动端屏幕
- 🔄 **前后端分离**：RESTful API 设计，易于扩展维护

## 📁 项目结构

```
Web2026/
├── backend/                    # Spring Boot 后端（唯一后端工程）
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/imeic/library/
│       │   ├── common/         # 统一响应、异常处理
│       │   ├── config/         # Security/CORS/MyBatis-Plus/数据初始化
│       │   ├── controller/     # RESTful 控制器
│       │   ├── dto/            # 数据传输对象
│       │   ├── entity/         # 实体类
│       │   ├── mapper/         # MyBatis-Plus Mapper
│       │   ├── security/       # JWT 过滤器与认证
│       │   └── service/        # 业务逻辑层
│       └── resources/
│           ├── application.yml
│           └── db-init.sql     # 数据库初始化脚本
├── frontend/                   # Vue 3 前端
│   ├── src/api/                # API 调用封装
│   ├── src/router/             # 路由与权限守卫
│   ├── src/store/              # Pinia 状态管理
│   ├── src/views/              # 页面组件
│   └── src/layout/             # 主布局
├── legacy/                     # 旧版 Servlet/JSP 作业归档（仅供参考，不参与构建）
│   ├── src/                    # 旧版 Java / JSP 源码
│   ├── 教材代码提取/            # 教材参考代码
│   ├── pom.xml / settings.xml  # 旧版 Maven 配置
│   ├── Web2026.iml             # 旧模块文件
│   ├── .smarttomcat/           # 旧 Tomcat 插件配置
│   └── build-output/           # 旧构建产物（out / target）
├── README.md                   # 本文档
└── mavendemo.iml               # IDEA 模块配置（已排除 legacy/node_modules/dist）
```

## 🚀 快速开始

### 1. 准备数据库

确保本机 MySQL 已启动，然后初始化数据库（会创建 `users`、`borrow_record` 表，并为 `bookinfo` 增加 `stock` 字段）：

```bash
mysql -uroot -p webdb < backend/src/main/resources/db-init.sql
```

> 数据库密码通过环境变量 `DB_PASSWORD` 注入，本机真实密码不写入代码库（见下文配置说明）。

### 2. 启动后端

```bash
cd backend
mvn spring-boot:run
```

后端服务地址：`http://localhost:8080/api`

### 3. 启动前端

```bash
cd frontend
npm install
npm run dev
```

前端页面：`http://localhost:5173`

> Vite 已配置代理，`/api` 请求会自动转发到后端 `http://localhost:8080`。

### 4. 登录系统

| 账号 | 密码 | 角色 | 权限 |
|------|------|------|------|
| admin | 123456 | 系统管理员 | 全部功能：用户管理、图书管理、借阅管理、统计 |
| librarian | 123456 | 图书管理员 | 图书管理、借阅管理、统计 |
| reader | 123456 | 读者 | 浏览/借阅图书、查看个人借阅 |

> 演示账号由后端启动时自动创建并校验密码，无需手动插入。

## 🔑 权限说明

| 功能 | 读者 | 图书管理员 | 系统管理员 |
|------|------|:---:|:---:|
| 浏览图书 / 搜索 | ✅ | ✅ | ✅ |
| 借阅 / 归还图书 | ✅ | ✅ | ✅ |
| 查看借阅记录（全部） | ❌ | ✅ | ✅ |
| 查看借阅统计图表 | ❌ | ✅ | ✅ |
| 新增/编辑/删除图书 | ❌ | ✅ | ✅ |
| 用户管理（角色/状态） | ❌ | ❌ | ✅ |

后端通过 `@PreAuthorize` 注解与 URL 规则双重控制，前端通过路由守卫与菜单过滤控制，前后端均做权限校验。

## ⚙️ 配置说明

`backend/src/main/resources/application.yml` 中的敏感配置均支持环境变量覆盖：

| 配置项 | 环境变量 | 默认值 |
|--------|----------|--------|
| 数据库密码 | `DB_PASSWORD` | 无默认值，环境变量注入，禁止入库 |
| JWT 签名密钥 | `JWT_SECRET` | 无内置默认（≥32 字节随机串，生产务必更换） |
| 演示账号初始化 | `app.init-demo-accounts` | true |

## 📡 主要 API

| 方法 | 路径 | 说明 | 权限 |
|------|------|------|------|
| POST | `/api/auth/login` | 登录 | 公开 |
| POST | `/api/auth/register` | 注册（读者） | 公开 |
| GET | `/api/auth/me` | 当前用户信息 | 登录 |
| GET | `/api/books` | 图书分页列表（支持 keyword） | 登录 |
| POST | `/api/books` | 新增图书 | 管理员/图书管理员 |
| PUT | `/api/books/{id}` | 编辑图书 | 管理员/图书管理员 |
| DELETE | `/api/books/{id}` | 删除图书 | 管理员/图书管理员 |
| POST | `/api/borrows/borrow/{bookId}` | 借阅图书 | 登录 |
| POST | `/api/borrows/return/{recordId}` | 归还图书 | 登录 |
| GET | `/api/borrows` | 借阅记录 | 登录 |
| GET | `/api/stats/dashboard` | 仪表盘统计数据 | 登录 |
| GET | `/api/admin/users` | 用户列表 | 管理员 |

## 🛠️ 生产环境建议

- 修改 `JWT_SECRET` 为高强度随机密钥，并妥善保管
- 数据库密码通过环境变量注入，不写入代码库
- CORS 允许来源改为真实前端域名（当前配置见 `CorsConfig.java`）
- 关闭演示账号自动初始化：`app.init-demo-accounts: false`
- 前端 `npm run build` 后部署 `dist/` 目录到 Nginx 等静态服务器
