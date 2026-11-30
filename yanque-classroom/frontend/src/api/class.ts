import http, { request } from './http'
import type { PageResult } from '@/types/api'
import type {
  ClassDuty, ClassDutyRequest, ClassLecturer, ClassOptions, ClassQuery, ClassRecord,
  ClassSaveRequest, ClassSchedule, ClassScheduleSummary, ClassScheduleType, ClassStage, ClassStageTeacherAssignment,
} from '@/types/class'

const CLASS_PATH = '/api/classes'

/** 分页查询班级：GET /api/classes。 */
export const getClassPage = (params: ClassQuery) =>
  request<PageResult<ClassRecord>>(http.get(CLASS_PATH, { params }))

/** 查询班级详情：GET /api/classes/{id}。 */
export const getClassById = (id: number) =>
  request<ClassRecord>(http.get(`${CLASS_PATH}/${id}`))

/** 查询全部关联选项：GET /api/classes/options。 */
export const getClassOptions = () =>
  request<ClassOptions>(http.get(`${CLASS_PATH}/options`))

/** 新增班级：POST /api/classes。 */
export const createClass = (data: ClassSaveRequest) =>
  request<number>(http.post(CLASS_PATH, data))

/** 修改班级：PUT /api/classes/{id}。 */
export const updateClass = (id: number, data: Partial<ClassSaveRequest>) =>
  request<void>(http.put(`${CLASS_PATH}/${id}`, data))

/** 删除班级：DELETE /api/classes/{id}。 */
export const deleteClass = (id: number) =>
  request<void>(http.delete(`${CLASS_PATH}/${id}`))

/** 查询实际讲师：GET /api/classes/{id}/teachers。 */
export const getClassLecturers = (id: number) =>
  request<ClassLecturer[]>(http.get(`${CLASS_PATH}/${id}/teachers`))

/** 查询班级值班，可选日期范围。 */
export const getClassDuties = (id: number, dateFrom?: string, dateTo?: string) =>
  request<ClassDuty[]>(http.get(`${CLASS_PATH}/${id}/duties`, { params: { dateFrom, dateTo } }))

/** 新增班级值班。 */
export const createClassDuty = (id: number, data: ClassDutyRequest) =>
  request<number>(http.post(`${CLASS_PATH}/${id}/duties`, data))

/** 修改班级值班。 */
export const updateClassDuty = (id: number, dutyId: number, data: ClassDutyRequest) =>
  request<void>(http.put(`${CLASS_PATH}/${id}/duties/${dutyId}`, data))

/** 删除班级值班。 */
export const deleteClassDuty = (id: number, dutyId: number) =>
  request<void>(http.delete(`${CLASS_PATH}/${id}/duties/${dutyId}`))

/** 查询班级实际课表。 */
export const getClassSchedules = (id: number) =>
  request<ClassSchedule[]>(http.get(`${CLASS_PATH}/${id}/schedules`))

/** 根据第一天上课日期生成或显式覆盖课表。 */
export const generateClassSchedules = (id: number, firstClassDate: string, overwrite = false) =>
  request<ClassScheduleSummary>(http.put(`${CLASS_PATH}/${id}/schedules`, { firstClassDate, overwrite }))

/** 修改某一天的类型，并由后端动态重排后续课程。 */
export const adjustClassSchedule = (id: number, scheduleDate: string, classType: ClassScheduleType) =>
  request<ClassScheduleSummary>(http.put(`${CLASS_PATH}/${id}/schedules/${scheduleDate}`, { classType }))

/** 给班级某一天的正常课程分配或改派讲师。 */
export const assignClassScheduleTeacher = (id: number, scheduleDate: string, teacherId: number) =>
  request<void>(http.put(`${CLASS_PATH}/${id}/schedules/${scheduleDate}/teacher`, { teacherId }))
/** 清空没有值班引用的课表。 */
export const clearClassSchedules = (id: number) =>
  request<void>(http.delete(`${CLASS_PATH}/${id}/schedules`))

/** 查询班级课程阶段及讲师分配。 */
export const getClassStages = (id: number) =>
  request<ClassStage[]>(http.get(`${CLASS_PATH}/${id}/stages`))

/** 为一个课程阶段统一分配讲师。 */
export const assignClassStageTeacher = (id: number, stageName: string, teacherId: number) =>
  request<void>(http.put(`${CLASS_PATH}/${id}/stages/${encodeURIComponent(stageName)}/teacher`, { teacherId }))

/** 事务型批量保存班级全部课程阶段讲师。 */
export const assignClassStageTeachers = (id: number, assignments: ClassStageTeacherAssignment[]) =>
  request<void>(http.put(`${CLASS_PATH}/${id}/stages/teachers`, { assignments }))
