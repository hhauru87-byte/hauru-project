/** 班级主资料以及后端聚合的课表、讲师和值班统计。 */
export interface ClassRecord {
  id: number
  classPeriod: string
  headTeacherId: number
  headTeacherName: string | null
  campusId: number
  campusLocation: string | null
  courseId: number
  courseName: string | null
  teachingMode: 'ONLINE' | 'OFFLINE' | null
  scheduleCount: number
  lecturerCount: number
  dutyCount: number
  firstScheduleDate: string | null
  lastScheduleDate: string | null
  createdAt: string
  updatedAt: string
}

/** 班级分页筛选参数。 */
export interface ClassQuery {
  pageNum: number
  pageSize: number
  keyword?: string
  headTeacherId?: number
  campusId?: number
  courseId?: number
}

/** 新增班级必须明确关联校区、课程和班主任。 */
export interface ClassSaveRequest {
  classPeriod: string
  headTeacherId: number
  campusId: number
  courseId: number
}

/** 通用关联选项；extra 展示手机号或授课方式等辅助信息。 */
export interface ClassOption {
  id: number
  name: string
  extra: string | null
}

export interface ClassOptions {
  campuses: ClassOption[]
  courses: ClassOption[]
  headTeachers: ClassOption[]
  teachers: ClassOption[]
}

/** 从实际课表聚合出的班级讲师，而不是一张额外的班级讲师关系表。 */
export interface ClassLecturer {
  id: number
  teacherName: string
  phone: string | null
  stageNames: string | null
  lessonCount: number
}

export type ClassDutyType = 'EVENING_STUDY_CLASS' | 'SELF_STUDY_CLASS'

/** 班级值班记录，时间由后端根据值班类型自动生成。 */
export interface ClassDuty {
  id: number
  classId: number
  campusId: number
  teacherId: number
  teacherName: string | null
  dutyDate: string
  dutyType: ClassDutyType
  startTime: string
  endTime: string
  remark: string | null
  createdAt: string
  updatedAt: string
}

export interface ClassDutyRequest {
  teacherId: number
  dutyDate: string
  dutyType: ClassDutyType
  remark?: string
}

export type ClassScheduleType = 'CLASS' | 'SELF_STUDY' | 'REST' | 'HOLIDAY'

/** 班级实际日程快照，后续课表管理模块直接使用此数据。 */
export interface ClassSchedule {
  id: number
  classId: number
  teacherId: number | null
  teacherName: string | null
  scheduleDate: string
  courseDetailId: number | null
  stageName: string | null
  courseContent: string
  classType: ClassScheduleType
}

/** 课表数量与日期范围汇总。 */
export interface ClassScheduleSummary {
  totalCount: number
  classCount: number
  selfStudyCount: number
  restCount: number
  holidayCount: number
  assignedCount: number
  firstScheduleDate: string | null
  lastScheduleDate: string | null
}

/** 批量保存阶段讲师时提交的一条关系。 */
export interface ClassStageTeacherAssignment { stageName: string; teacherId: number }

/** 课程阶段的讲师分配状态。 */
export interface ClassStage {
  stageName: string
  firstScheduleDate: string
  lastScheduleDate: string
  lessonCount: number
  teacherId: number | null
  teacherName: string | null
  mixedAssignment: boolean
}
