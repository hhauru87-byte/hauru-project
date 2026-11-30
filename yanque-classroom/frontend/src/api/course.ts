import http, { ApiError, request } from './http'
import type { ApiResponse, PageResult } from '@/types/api'
import type {
  Course, CourseClass, CourseCreateRequest, CourseDetail, CourseDetailRequest,
  CourseExportFile, CourseQuery, CourseTeacher, CourseUpdateRequest,
} from '@/types/course'

const COURSE_PATH = '/api/courses'

/** 分页查询课程：GET /api/courses。 */
export const getCoursePage = (params: CourseQuery) =>
  request<PageResult<Course>>(http.get(COURSE_PATH, { params }))

/** 查询单个课程：GET /api/courses/{id}。 */
export const getCourseById = (id: number) =>
  request<Course>(http.get(`${COURSE_PATH}/${id}`))

/** 新增课程：POST /api/courses。 */
export const createCourse = (data: CourseCreateRequest) =>
  request<number>(http.post(COURSE_PATH, data))

/** 修改课程：PUT /api/courses/{id}。 */
export const updateCourse = (id: number, data: CourseUpdateRequest) =>
  request<void>(http.put(`${COURSE_PATH}/${id}`, data))

/** 删除课程：DELETE /api/courses/{id}。 */
export const deleteCourse = (id: number) =>
  request<void>(http.delete(`${COURSE_PATH}/${id}`))

/** 查询课程大纲：GET /api/courses/{courseId}/details。 */
export const getCourseDetails = (courseId: number) =>
  request<CourseDetail[]>(http.get(`${COURSE_PATH}/${courseId}/details`))

/** 新增课程大纲：POST /api/courses/{courseId}/details。 */
export const createCourseDetail = (courseId: number, data: CourseDetailRequest) =>
  request<number>(http.post(`${COURSE_PATH}/${courseId}/details`, data))

/** 修改课程大纲：PUT /api/courses/{courseId}/details/{detailId}。 */
export const updateCourseDetail = (courseId: number, detailId: number, data: CourseDetailRequest) =>
  request<void>(http.put(`${COURSE_PATH}/${courseId}/details/${detailId}`, data))

/** 移动课程大纲：PUT /api/courses/{courseId}/details/{detailId}/position。 */
export const moveCourseDetail = (courseId: number, detailId: number, dayNumber: number) =>
  request<void>(http.put(`${COURSE_PATH}/${courseId}/details/${detailId}/position`, { dayNumber }))

/** 删除课程大纲：DELETE /api/courses/{courseId}/details/{detailId}。 */
export const deleteCourseDetail = (courseId: number, detailId: number) =>
  request<void>(http.delete(`${COURSE_PATH}/${courseId}/details/${detailId}`))

/** 查询课程关联班级：GET /api/courses/{id}/classes。 */
export const getCourseClasses = (id: number) =>
  request<CourseClass[]>(http.get(`${COURSE_PATH}/${id}/classes`))

/** 查询课程实际讲师：GET /api/courses/{id}/teachers。 */
export const getCourseTeachers = (id: number) =>
  request<CourseTeacher[]>(http.get(`${COURSE_PATH}/${id}/teachers`))

/**
 * 下载课表 Excel。二进制接口发生业务错误时，先把 JSON Blob 还原成统一 ApiError。
 */
export async function exportCourseSchedule(id: number): Promise<CourseExportFile> {
  const response = await http.get<Blob>(`${COURSE_PATH}/${id}/schedule.xlsx`, { responseType: 'blob' })
  const contentType = String(response.headers['content-type'] || '')
  if (contentType.includes('application/json')) {
    const result = JSON.parse(await response.data.text()) as ApiResponse<unknown>
    throw new ApiError(result.message || '课表导出失败', result.code)
  }

  const disposition = String(response.headers['content-disposition'] || '')
  const utf8Name = disposition.match(/filename\*=UTF-8''([^;]+)/i)?.[1]
  const quotedName = disposition.match(/filename="?([^";]+)"?/i)?.[1]
  const fileName = utf8Name ? decodeURIComponent(utf8Name) : quotedName || '课程课表.xlsx'
  return { blob: response.data, fileName }
}

/** 创建临时下载地址并立即触发浏览器保存。 */
export function saveCourseExport(file: CourseExportFile) {
  const url = URL.createObjectURL(file.blob)
  const anchor = document.createElement('a')
  anchor.href = url
  anchor.download = file.fileName
  document.body.appendChild(anchor)
  anchor.click()
  anchor.remove()
  URL.revokeObjectURL(url)
}
