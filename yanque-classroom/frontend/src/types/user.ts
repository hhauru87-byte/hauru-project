export type UserStatus = 'ACTIVE' | 'INACTIVE'

export interface SystemUser {
  id: number
  username: string
  password?: null
  nickname: string | null
  realName: string | null
  phone: string | null
  email: string | null
  unionId: string | null
  status: UserStatus
  /** 详情接口返回的角色 ID，用于编辑表单回显。 */
  roleIds?: number[]
  /** 列表接口返回的角色名称摘要。 */
  roleNames: string | null
  createdAt: string
  updatedAt: string
}

export interface UserQuery {
  pageNum: number
  pageSize: number
  username?: string
  nickname?: string
  phone?: string
  status?: UserStatus | ''
}

export interface UserCreateRequest {
  username: string
  password: string
  nickname?: string
  realName?: string
  phone?: string
  email?: string
  unionId?: string
  status?: UserStatus
  /** 新用户初始角色，空数组表示暂不授权。 */
  roleIds?: number[]
}

export interface UserUpdateRequest {
  username?: string
  password?: string
  nickname?: string
  realName?: string
  phone?: string
  email?: string
  unionId?: string
  status?: UserStatus
  /** 修改后的完整角色集合，空数组表示清空角色。 */
  roleIds?: number[]
}
