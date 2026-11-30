# 项目合集

仓库包含两个独立项目，各自维护业务代码、数据库脚本与运行说明。

| 项目 | 说明 | 入口 |
| --- | --- | --- |
| MCP 能力接入与治理平台 | 工具接入与调用、动态工具编排、认证权限、资源管理和调用审计 | [mcp-platform](./mcp-platform/) |
| 燕雀课堂 | 面向教学管理与在线学习的系统，包含管理后台、学员端和 AI 功能 | [yanque-classroom](./yanque-classroom/) |

## 目录结构

```text
hauru-project/
├── mcp-platform/          # MCP 能力接入与治理平台
│   ├── admin-web/        # 管理前端
│   ├── mcp/              # Java 后端
│   ├── database/         # 数据库结构
│   └── README.md         # 项目介绍和运行说明
├── yanque-classroom/     # 燕雀课堂
│   ├── frontend/         # 教学管理前端
│   ├── student-frontend/ # 学员端
│   ├── src/              # Java 后端
│   ├── sql/              # 数据库脚本
│   └── README.md         # 项目介绍
├── .gitignore
└── README.md
```

## 查看和运行

分别进入对应项目目录，按照项目内的 README 配置环境和启动服务：

- [MCP 平台说明](./mcp-platform/README.md)
- [燕雀课堂说明](./yanque-classroom/README.md)

两个项目独立配置、独立启动，仓库根目录不承担统一应用的启动入口。
