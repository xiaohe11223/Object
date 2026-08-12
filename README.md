# 汽车维修经营管理平台

一套面向汽车维修门店的全栈管理系统，支持多门店、多角色协同，覆盖客户车辆、配件库存、维修订单、财务统计与 AI 维修助手等核心业务。

---

## 功能概览

| 模块 | 说明 |
|------|------|
| 首页仪表盘 | 营收趋势、配件消耗排行、库存预警，按角色展示不同指标 |
| 门店管理 | 多门店信息维护 |
| 员工管理 | 账号创建、角色分配、密码重置 |
| 客户 / 车辆 | 客户档案与车辆信息关联管理 |
| 配件管理 | 配件入库、出库、库存预警 |
| 维修订单 | 订单创建、状态流转、详情查看、Excel 导出 |
| 库存记录 | 出入库流水查询与导出 |
| 财务管理 | 收支记录、统计图表、报表导出 |
| AI 维修助手 | 基于 OpenAI 的流式对话，支持本地知识库降级 |
| 实时通知 | WebSocket 推送订单、库存等消息 |

---

## 技术栈

### 后端

- Java 17
- Spring Boot 3.2
- MyBatis-Plus 3.5
- MySQL 8.x
- Redis
- JWT 认证
- WebSocket（STOMP）
- EasyExcel

### 前端

- Vue 3
- Vite 5
- Element Plus
- Pinia
- Vue Router
- ECharts
- Axios

---

## 项目结构

```
run_system/
├── backend/                 # Spring Boot 后端
│   ├── src/main/java/       # 业务代码
│   └── src/main/resources/  # 配置文件、schema.sql
├── frontend/                # Vue 3 前端
│   └── src/
│       ├── api/             # 接口封装
│       ├── views/           # 页面组件
│       ├── router/          # 路由与权限
│       └── stores/          # Pinia 状态
└── operation_system.sql     # 完整数据库脚本（含演示数据）
```

---

## 环境要求

| 依赖 | 版本建议 |
|------|----------|
| JDK | 17+ |
| Maven | 3.8+ |
| Node.js | 18+ |
| MySQL | 8.0+ |
| Redis | 6.0+ |

---

## 快速开始

### 1. 克隆项目

```bash
git clone <your-repo-url>
cd run_system
```

### 2. 初始化数据库

创建数据库并导入脚本：

```sql
CREATE DATABASE operation_system DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
```

```bash
mysql -u root -p operation_system < operation_system.sql
```

### 3. 启动 Redis

```bash
redis-server
```

确认 Redis 运行在 `localhost:6379`。

### 4. 配置后端环境变量

后端通过环境变量读取敏感配置，启动前请设置：

| 变量名 | 说明 | 示例 |
|--------|------|------|
| `DB_PASSWORD` | MySQL 密码 | `your_password` |
| `JWT_SECRET` | JWT 签名密钥（建议 32 位以上） | `your-jwt-secret-key` |
| `SUPERUSER_USERNAME` | 超级管理员用户名 | `emergency` |
| `SUPERUSER_PASSWORD` | 超级管理员密码 | `your_super_password` |
| `OPENAI_API_KEY` | OpenAI API Key（可选） | `sk-xxx` |

**Windows（PowerShell）示例：**

```powershell
$env:DB_PASSWORD="123456"
$env:JWT_SECRET="repair-system-secret-key-2024-secure-256bits"
$env:SUPERUSER_USERNAME="emergency"
$env:SUPERUSER_PASSWORD="super123"
$env:OPENAI_API_KEY="sk-your-api-key"
```

**Linux / macOS 示例：**

```bash
export DB_PASSWORD=123456
export JWT_SECRET=repair-system-secret-key-2024-secure-256bits
export SUPERUSER_USERNAME=emergency
export SUPERUSER_PASSWORD=super123
export OPENAI_API_KEY=sk-your-api-key
```

> 未配置 `OPENAI_API_KEY` 时，AI 助手会自动使用内置本地知识库回答常见问题。

### 5. 启动后端

```bash
cd backend
mvn spring-boot:run
```

后端默认地址：`http://localhost:8080/api`

### 6. 启动前端

```bash
cd frontend
npm install
npm run dev
```

前端默认地址：`http://localhost:3000`

开发环境下，Vite 会将 `/api` 和 `/ws` 代理到后端。

---

## 演示账号

导入 `operation_system.sql` 后可使用以下账号（密码均为 `1234`）：

| 用户名 | 角色 | 说明 |
|--------|------|------|
| `admin` | OWNER | 店长，拥有全部权限 |
| `TECH` | TECH | 技师 |
| `RECEPTION` | RECEPTION | 前台 |
| `FINANCE` | FINANCE | 财务 |

超级管理员账号通过环境变量 `SUPERUSER_USERNAME` / `SUPERUSER_PASSWORD` 配置，不依赖数据库。

---

## 角色权限

| 角色 | 可访问模块 |
|------|------------|
| OWNER（店长） | 全部门店、员工、客户、车辆、配件、订单、库存、财务、AI 助手 |
| RECEPTION（前台） | 客户、车辆、配件、订单、AI 助手 |
| TECH（技师） | 配件、订单、AI 助手 |
| FINANCE（财务） | 配件、库存记录、财务、AI 助手 |

---

## 主要接口

后端统一前缀：`/api`

| 模块 | 路径示例 |
|------|----------|
| 认证 | `POST /login`、`POST /logout`、`GET /user/info` |
| 仪表盘 | `GET /dashboard/stats`、`GET /dashboard/revenue` |
| 订单 | `GET /orders/page`、`POST /orders` |
| 配件 | `GET /parts/page`、`POST /parts/inbound` |
| 财务 | `GET /finance/statistics`、`POST /finance/income` |
| AI 助手 | `POST /chat/send`（SSE 流式）、`GET /chat/history` |

请求头需携带 JWT：

```
Authorization: Bearer <token>
```

---

## 生产构建

**后端打包：**

```bash
cd backend
mvn clean package -DskipTests
java -jar target/repair-system-1.0.0.jar
```

**前端构建：**

```bash
cd frontend
npm run build
```

构建产物位于 `frontend/dist/`，可部署至 Nginx 等静态服务器，并将 `/api`、`/ws` 反向代理到后端。

---

## 常见问题

**1. 登录报数据库连接错误**

- 确认 MySQL 已启动，数据库 `operation_system` 已创建并导入脚本
- 检查 `DB_PASSWORD` 是否正确
- JDBC URL 已包含 `allowPublicKeyRetrieval=true`，适用于 MySQL 8 默认认证方式

**2. 登录后部分功能异常**

- 确认 Redis 已启动；Redis 用于 Token 黑名单、仪表盘缓存和对话历史缓存
- Redis 不可用时系统会降级到内存缓存，但不建议在生产环境长期依赖

**3. AI 助手无响应**

- 检查 `OPENAI_API_KEY` 是否有效
- 确认网络可访问 OpenAI API
- 开启 `openai.fallback-enabled: true` 时，API 不可用会自动使用本地知识库

**4. 前端端口被占用**

- Vite 会自动尝试下一个可用端口（如 3001）
- 可在 `frontend/vite.config.js` 中修改 `server.port`

---

## 开发说明

- 后端热重载：使用 IDE 的 Spring Boot 运行配置，或 `mvn spring-boot:run`
- 前端热重载：`npm run dev`
- 单元测试：`cd backend && mvn test`
- 数据库增量脚本：`backend/src/main/resources/schema.sql`（如 notifications 表）

---

## 许可证

本项目仅供学习与交流使用。如需商用，请自行完善安全策略、密码加密与权限审计等生产级能力。

---

## 贡献

欢迎提交 Issue 或 Pull Request。

如果这个项目对你有帮助，欢迎 Star ⭐
