/** 系统资源统一使用的启停状态。 */
export type ResourceStatus = 'ACTIVE' | 'INACTIVE'

/** 后端支持的三种权限类型。 */
export type PermissionType = 'API' | 'MENU' | 'BUTTON'

/** 角色列表与详情接口返回结构。 */
export interface SystemRole {
  id: number
  roleCode: string
  roleName: string
  description: string | null
  status: ResourceStatus
  /** 详情接口返回的权限 ID，用于编辑表单回显。 */
  permissionIds?: number[]
  /** 当前角色绑定的权限数量。 */
  permissionCount: number
  createdAt: string
  updatedAt: string
}

/** 角色分页查询参数。 */
export interface RoleQuery {
  pageNum: number
  pageSize: number
  keyword?: string
  status?: ResourceStatus | ''
}

/** 新增角色请求。 */
export interface RoleCreateRequest {
  roleCode: string
  roleName: string
  description?: string
  status?: ResourceStatus
  /** 角色初始权限，空数组表示创建空角色。 */
  permissionIds?: number[]
}

/** 编辑角色允许按需更新字段。 */
export type RoleUpdateRequest = Partial<RoleCreateRequest>

/** 权限列表与详情接口返回结构。 */
export interface SystemPermission {
  id: number
  parentId: number
  permissionCode: string
  permissionName: string
  permissionType: PermissionType
  apiPath: string | null
  sortNum: number
  description: string | null
  status: ResourceStatus
  /** 详情接口返回的权限 ID，用于编辑表单回显。 */
  permissionIds?: number[]
  /** 当前角色绑定的权限数量。 */
  permissionCount: number
  createdAt: string
  updatedAt: string
}

/** 权限分页查询参数。 */
export interface PermissionQuery {
  pageNum: number
  pageSize: number
  keyword?: string
  parentId?: number
  permissionType?: PermissionType | ''
  status?: ResourceStatus | ''
}

/** 新增权限请求，字段与后端 SysPermissionCreateReq 保持一致。 */
export interface PermissionCreateRequest {
  parentId?: number
  permissionCode: string
  permissionName: string
  permissionType: PermissionType
  apiPath?: string
  sortNum?: number
  description?: string
  status?: ResourceStatus
}

/** 编辑权限允许按需更新字段。 */
export type PermissionUpdateRequest = Partial<PermissionCreateRequest>

/** sys_config 动态配置及后端推断的展示类型。 */
export interface SystemConfig {
  id: number
  configKey: string
  configValue: string
  valueType: 'TEXT' | 'NUMBER' | 'BOOLEAN' | 'JSON'
  builtIn: boolean
}

export interface ConfigQuery {
  pageNum: number
  pageSize: number
  keyword?: string
}

export interface ConfigSaveRequest {
  configKey: string
  configValue: string
}