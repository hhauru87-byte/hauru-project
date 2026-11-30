import http, { request } from './http'
import type { PageResult } from '@/types/api'
import type { ClassScheduleSummary } from '@/types/class'
import type { DailyDutyItemRequest, DailyDutyView, DutyQuery, DutyRecord, TeacherSchedule, TeacherScheduleSlot } from '@/types/teaching'

/** 查询老师视角课表，后端限制日期窗口最多 45 天。 */
export const getTeacherSchedules = (startDate: string, endDate: string) =>
  request<TeacherSchedule[]>(http.get('/api/teacher-schedules', { params: { startDate, endDate } }))

/** 查询范围内全部正常课程槽位，包含未分配和已分配讲师的课程。 */
export const getTeacherScheduleSlots = (startDate: string, endDate: string) =>
  request<TeacherScheduleSlot[]>(http.get('/api/teacher-schedules/slots', { params: { startDate, endDate } }))

/** 在某天插入临时课程，并顺延原课程内容。 */
export const addTemporaryLesson = (classId: number, scheduleDate: string, courseContent: string, teacherId: number) =>
  request<ClassScheduleSummary>(http.post(`/api/classes/${classId}/schedules/${scheduleDate}/temporary-lessons`, { courseContent, teacherId }))

/** 查询某天完整值班面板。 */
export const getDailyDuties = (dutyDate: string) =>
  request<DailyDutyView>(http.get('/api/duties/daily', { params: { dutyDate } }))

/** 覆盖保存某天班级值班与校区统一值班。 */
export const saveDailyDuties = (dutyDate: string, classDutyList: DailyDutyItemRequest[], campusDutyList: DailyDutyItemRequest[]) =>
  request<number>(http.put('/api/duties/daily', { dutyDate, classDutyList, campusDutyList }))

/** 分页查询值班历史。 */
export const getDutyPage = (params: DutyQuery) =>
  request<PageResult<DutyRecord>>(http.get('/api/duties', { params }))

/** 删除一条值班记录。 */
export const deleteDuty = (id: number) => request<void>(http.delete(`/api/duties/${id}`))
