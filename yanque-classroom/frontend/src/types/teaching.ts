import type { ClassDutyType } from './class'

/** 老师课表中的单日课程。 */
export interface TeacherScheduleDetail { classId: number; classPeriod: string; teachingDate: string; courseContent: string }
export interface TeacherSchedule { teacherId: number; teacherName: string; teacherDetailList: TeacherScheduleDetail[] }

/** 老师排课工作台中的正常课程槽位，teacherId 为空表示尚未分配。 */
export interface TeacherScheduleSlot {
  classId: number; classPeriod: string; campusLocation: string; scheduleDate: string
  courseDetailId: number | null; stageName: string | null; courseContent: string
  teacherId: number | null; teacherName: string | null
}

export type DutyType = ClassDutyType | 'EVENING_STUDY_CAMPUS'
export interface DailyDutySlot {
  id: number | null; classId: number | null; classPeriod: string | null
  campusId: number; campusLocation: string; teacherId: number | null; teacherName: string | null
  scheduleType: 'CLASS' | 'SELF_STUDY'; dutyType: DutyType; startTime: string; endTime: string; remark: string | null
}
export interface DailyDutyView { dutyDate: string; classDutyList: DailyDutySlot[]; campusDutyList: DailyDutySlot[] }
export interface DailyDutyItemRequest { classId?: number; campusId?: number; teacherId: number; dutyType: DutyType; remark?: string }
export interface DutyRecord extends DailyDutySlot { dutyDate: string; createdAt: string; updatedAt: string }
export interface DutyQuery {
  pageNum: number; pageSize: number; classId?: number; campusId?: number; teacherId?: number
  dutyType?: DutyType; startDate?: string; endDate?: string
}
