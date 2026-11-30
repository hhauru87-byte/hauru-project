/** 课程主表及后端汇总的关联统计。 */
export interface Course {
  id: number
  courseName: string
  courseDays: number
  teachingMode: 'ONLINE' | 'OFFLINE'
  materialPath: string
  detailCount: number
  classCount: number
  teacherCount: number
  createdAt: string
  updatedAt: string
}

/** 课程分页筛选参数。 */
export interface CourseQuery {
  pageNum: number
  pageSize: number
  keyword?: string
  teachingMode?: 'ONLINE' | 'OFFLINE'
}

/** 新增课程请求。 */
export interface CourseCreateRequest {
  courseName: string
  courseDays: number
  teachingMode: 'ONLINE' | 'OFFLINE'
  materialPath: string
}

/** 编辑课程允许按需更新字段。 */
export type CourseUpdateRequest = Partial<CourseCreateRequest>

/** 课程详情；线下课程使用 dayNumber 和 classContent，线上课程对应字段为 null。 */
export interface CourseDetail {
  id: number
  courseId: number
  stageName: string
  dayNumber: number | null
  classContent: string | null
  createdAt: string
  updatedAt: string
}

/** 新增或编辑课程详情的请求内容。 */
export interface CourseDetailRequest {
  stageName: string
  dayNumber?: number
  classContent?: string
}

/** 通过 sys_class.course_id 查询出的关联班级。 */
export interface CourseClass {
  id: number
  classPeriod: string
  campusId: number
  campusLocation: string | null
  headTeacherId: number
  headTeacherName: string | null
  scheduleCount: number
  firstScheduleDate: string | null
  lastScheduleDate: string | null
}

/** 从实际班级课表 teacher_id 汇总出的授课讲师。 */
export interface CourseTeacher {
  id: number
  teacherName: string
  phone: string | null
  classPeriods: string | null
  stageNames: string | null
  lessonCount: number
}

/** Excel 文件下载结果。 */
export interface CourseExportFile {
  blob: Blob
  fileName: string
}
