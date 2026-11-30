import http, { request } from './http'
import type { LoginRequest, LoginResponse, PageResult } from '@/types/api'
import type { SystemUser, UserCreateRequest, UserQuery, UserUpdateRequest } from '@/types/user'

const USER_PATH = '/api/sysUser'

export const login = (data: LoginRequest) =>
  request<LoginResponse>(http.post(`${USER_PATH}/login`, data))

export const getUserPage = (params: UserQuery) =>
  request<PageResult<SystemUser>>(http.get(USER_PATH, { params }))

export const getUserById = (id: number) =>
  request<SystemUser>(http.get(`${USER_PATH}/${id}`))

export const createUser = (data: UserCreateRequest) =>
  request<number>(http.post(USER_PATH, data))

export const updateUser = (id: number, data: UserUpdateRequest) =>
  request<void>(http.put(`${USER_PATH}/${id}`, data))

export const deleteUser = (id: number) =>
  request<void>(http.delete(`${USER_PATH}/${id}`))

/** 查询用户当前角色，支持单独的角色分配页面或交互。 */
export const getUserRoleIds = (id: number) =>
  request<number[]>(http.get(`${USER_PATH}/${id}/roles`))

/** 用完整角色集合替换用户原有角色，传空数组表示清空。 */
export const assignUserRoles = (id: number, roleIds: number[]) =>
  request<void>(http.put(`${USER_PATH}/${id}/roles`, { roleIds }))
