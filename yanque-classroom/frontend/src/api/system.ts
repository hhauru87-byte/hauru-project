import http, { request } from './http'
import type { PageResult } from '@/types/api'
import type {
  ConfigQuery, ConfigSaveRequest, SystemConfig,
  PermissionCreateRequest, PermissionQuery, PermissionUpdateRequest,
  RoleCreateRequest, RoleQuery, RoleUpdateRequest, SystemPermission, SystemRole,
} from '@/types/system'

const ROLE_PATH = '/api/roles'
const PERMISSION_PATH = '/api/permissions'
const CONFIG_PATH = '/api/configs'

/** 角色 RESTful CRUD 接口。 */
export const getRolePage = (params: RoleQuery) =>
  request<PageResult<SystemRole>>(http.get(ROLE_PATH, { params }))
/** 分页读取全部角色，供用户角色选择器使用。 */
export async function getAllRoles() {
  const roles: SystemRole[] = []
  let pageNum = 1
  while (true) {
    const result = await getRolePage({ pageNum, pageSize: 100 })
    roles.push(...result.list)
    if (!result.list.length || roles.length >= result.total) break
    pageNum += 1
  }
  return roles
}

export const getRoleById = (id: number) =>
  request<SystemRole>(http.get(`${ROLE_PATH}/${id}`))
export const createRole = (data: RoleCreateRequest) =>
  request<number>(http.post(ROLE_PATH, data))
export const updateRole = (id: number, data: RoleUpdateRequest) =>
  request<void>(http.put(`${ROLE_PATH}/${id}`, data))
export const deleteRole = (id: number) =>
  request<void>(http.delete(`${ROLE_PATH}/${id}`))
export const getRolePermissionIds = (id: number) =>
  request<number[]>(http.get(`${ROLE_PATH}/${id}/permissions`))
export const assignRolePermissions = (id: number, permissionIds: number[]) =>
  request<void>(http.put(`${ROLE_PATH}/${id}/permissions`, { permissionIds }))

/** 权限 RESTful CRUD 接口。 */
export const getPermissionPage = (params: PermissionQuery) =>
  request<PageResult<SystemPermission>>(http.get(PERMISSION_PATH, { params }))
/**
 * 查询全部权限作为父级名称选项。
 * 后端单页最大 100 条，因此这里按页读取，前端最终仍然只提交对应的权限 ID。
 */
export async function getAllPermissions() {
  const permissions: SystemPermission[] = []
  let pageNum = 1
  while (true) {
    const result = await getPermissionPage({ pageNum, pageSize: 100 })
    permissions.push(...result.list)
    if (!result.list.length || permissions.length >= result.total) break
    pageNum += 1
  }
  return permissions
}

export const getPermissionById = (id: number) =>
  request<SystemPermission>(http.get(`${PERMISSION_PATH}/${id}`))
export const createPermission = (data: PermissionCreateRequest) =>
  request<number>(http.post(PERMISSION_PATH, data))
export const updatePermission = (id: number, data: PermissionUpdateRequest) =>
  request<void>(http.put(`${PERMISSION_PATH}/${id}`, data))
export const deletePermission = (id: number) =>
  request<void>(http.delete(`${PERMISSION_PATH}/${id}`))

/** 动态配置 RESTful CRUD 接口。 */
export const getConfigPage = (params: ConfigQuery) =>
  request<PageResult<SystemConfig>>(http.get(CONFIG_PATH, { params }))
export const getConfigById = (id: number) =>
  request<SystemConfig>(http.get(`${CONFIG_PATH}/${id}`))
export const createConfig = (data: ConfigSaveRequest) =>
  request<number>(http.post(CONFIG_PATH, data))
export const updateConfig = (id: number, data: Partial<ConfigSaveRequest>) =>
  request<void>(http.put(`${CONFIG_PATH}/${id}`, data))
export const deleteConfig = (id: number) =>
  request<void>(http.delete(`${CONFIG_PATH}/${id}`))