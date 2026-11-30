/** 后端 sys_campus 表对应的校区资料。 */
export interface Campus {
  id: number
  campusLocation: string
  managerName: string
  managerPhone: string
  createdAt: string
  updatedAt: string
}

/** 校区分页查询参数，与后端 CampusQueryReq 保持一致。 */
export interface CampusQuery {
  pageNum: number
  pageSize: number
  campusLocation?: string
  managerName?: string
  managerPhone?: string
}

/** 新增校区请求。 */
export interface CampusCreateRequest {
  campusLocation: string
  managerName: string
  managerPhone: string
}

/** 编辑校区允许按需更新字段。 */
export type CampusUpdateRequest = Partial<CampusCreateRequest>
