/** 当前用户动态菜单与路由鉴权所需的访问快照。 */
export interface CurrentUserAccess {
  superAdmin: boolean
  permissionCodes: string[]
}
