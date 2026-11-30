# 燕雀管理台前端

Vue 3 + TypeScript + Vite 实现的后台管理页面。当前已完成登录和用户管理 CRUD；角色管理、权限管理保留路由与占位页面，等待后端接口补齐。

## 本地启动

```bash
npm install
npm run dev
```

前端默认运行在 `http://localhost:5173`，并将 `/yq-admin` 代理到 `http://localhost:8080`。

## 接口对应

| 功能 | 方法 | 地址 |
| --- | --- | --- |
| 登录 | POST | `/yq-admin/api/sysUser/login` |
| 用户分页 | GET | `/yq-admin/api/sysUser` |
| 用户详情 | GET | `/yq-admin/api/sysUser/{id}` |
| 新增用户 | POST | `/yq-admin/api/sysUser` |
| 修改用户 | PUT | `/yq-admin/api/sysUser/{id}` |
| 删除用户 | DELETE | `/yq-admin/api/sysUser/{id}` |

登录成功后会保存 `token` 与 `signSecret`，业务请求自动添加 `Authorization: Bearer <token>`。

生产环境可用 `VITE_API_BASE_URL` 覆盖默认 API 根路径；同域部署时默认值 `/yq-admin` 可直接使用。
