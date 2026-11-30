import http, { request } from './http'
import type { PageResult } from '@/types/api'
import type {
  Campus, CampusCreateRequest, CampusQuery, CampusUpdateRequest,
} from '@/types/campus'

const CAMPUS_PATH = '/api/campuses'

/** 分页查询校区：GET /api/campuses。 */
export const getCampusPage = (params: CampusQuery) =>
  request<PageResult<Campus>>(http.get(CAMPUS_PATH, { params }))

/** 查询校区详情：GET /api/campuses/{id}。 */
export const getCampusById = (id: number) =>
  request<Campus>(http.get(`${CAMPUS_PATH}/${id}`))

/** 新增校区：POST /api/campuses。 */
export const createCampus = (data: CampusCreateRequest) =>
  request<number>(http.post(CAMPUS_PATH, data))

/** 修改校区：PUT /api/campuses/{id}。 */
export const updateCampus = (id: number, data: CampusUpdateRequest) =>
  request<void>(http.put(`${CAMPUS_PATH}/${id}`, data))

/** 删除校区：DELETE /api/campuses/{id}。 */
export const deleteCampus = (id: number) =>
  request<void>(http.delete(`${CAMPUS_PATH}/${id}`))
