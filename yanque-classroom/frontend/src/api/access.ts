import http, { request } from './http'
import type { CurrentUserAccess } from '@/types/access'

/** 查询当前登录用户通过角色获得的权限编码，后端数据优先来自 Redis。 */
export const getCurrentUserAccess = () =>
  request<CurrentUserAccess>(http.get('/api/access/me'))
