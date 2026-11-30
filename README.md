# MCP 能力接入与治理平台

面向 AI 应用的 MCP 能力接入与治理平台，提供统一的工具发现与调用、动态工具编排、用户认证、角色权限、资源管理和调用审计功能。项目包含 Vue 管理前端、Java 后端和数据库脚本。

## 主要功能

- **工具管理**：注册和调用内置工具，配置 HTTP 接口、外部数据源与 Groovy 动态工具。
- **权限管理**：支持后台 JWT 登录、用户与角色管理，以及 MCP Token 的能力授权。
- **资源管理**：管理 Resource、Prompt 和 Skill，为 AI 应用提供上下文与任务指引。
- **调用审计**：记录工具执行与访问行为，辅助排查问题。

## 技术栈

- 后端：Java 17、Spring Boot 3.3.0、Spring AI 1.1.0、MyBatis、Groovy、MySQL。
- 前端：Vue 3、Ant Design Vue、Vite。
- 协议：MCP Streamable HTTP。

## 项目结构

```text
hauru-project/
├── admin-web/                 # 管理前端
├── mcp/                       # Java 后端
│   ├── src/main/java/         # 业务代码
│   ├── src/main/resources/    # 服务配置与数据库脚本
│   ├── src/test/              # 测试代码
│   └── docs/                  # 说明与测试材料
└── database/                  # 数据库结构
```

## 本地运行

准备 JDK 17、Maven、Node.js/npm 和 MySQL。`database/mcp.sql` 包含数据库结构，不含原有业务数据。初始化和升级脚本位于 `mcp/src/main/resources/db/`，执行前需核对数据库版本与脚本对应关系；脚本包含删表语句，请使用专用测试库。首次使用需初始化用户与角色，演示账号和 Token 仅用于本地测试。

### 启动后端

配置数据库连接和 JWT 密钥，例如在 PowerShell 中执行：

```powershell
$env:DB_URL='jdbc:mysql://127.0.0.1:3306/mcp?useUnicode=true&characterEncoding=utf8&useSSL=false&serverTimezone=Asia/Shanghai'
$env:DB_USERNAME='your_database_user'
$env:DB_PASSWORD='your_database_password'
$env:BEAR_ADMIN_JWT_SECRET='replace_with_your_own_random_secret'
cd mcp
mvn spring-boot:run
```

后端默认端口为 `8091`，MCP 入口为 `http://localhost:8091/mcp`，使用支持 Streamable HTTP 的 MCP 客户端连接。对象存储参数通过 `BEAR_TOS_*` 环境变量配置，详见 `application.yml`。

### 启动前端

在另一个终端中执行：

```shell
cd admin-web
npm ci
npm run dev
```

前端默认端口为 `5173`，开发环境的 `/api` 请求代理至 `http://127.0.0.1:8091`。
