/** 课程作业标准；线下按 dayNumber，线上按 stageName。 */
export interface CourseHomeworkTemplate {
  id: number
  courseId: number
  teachingMode: 'ONLINE' | 'OFFLINE'
  stageName: string | null
  dayNumber: number | null
  contentObjectKey: string
  contentFileName: string
  status: 'ACTIVE' | 'INACTIVE'
  remark: string | null
  createdAt: string
  updatedAt: string
}

/** 新增或修改课程作业标准的完整请求。 */
export interface CourseHomeworkTemplateRequest {
  stageName?: string
  dayNumber?: number
  contentObjectKey: string
  contentFileName: string
  status: 'ACTIVE' | 'INACTIVE'
  remark?: string
}

/** 上传预签名响应；headers 必须原样传给 TOS PUT。 */
export interface UploadPresignResult {
  uploadUrl: string
  objectKey: string
  expires: number
  headers: Record<string, string>
}

/** 下载或预览预签名响应。 */
export interface DownloadPresignResult {
  downloadUrl: string
  objectKey: string
  expires: number
}

/** 作业发布页的班级选项，选择后可直接展示课程与校区信息。 */
export interface HomeworkClassOption {
  classId: number
  classPeriod: string
  courseId: number
  courseName: string
  teachingMode: 'ONLINE' | 'OFFLINE'
  campusId: number
  campusLocation: string
  firstScheduleDate: string | null
  lastScheduleDate: string | null
  lessonCount: number
}

/** 班级课表中允许发布作业的正常上课日。 */
export interface HomeworkLesson {
  scheduleId: number
  classId: number
  scheduleDate: string
  courseDetailId: number | null
  stageName: string | null
  courseContent: string | null
  teacherId: number | null
  teacherName: string | null
  homeworkId: number | null
  alreadyPublished: boolean
}

/** 选择班级与上课日后由后端生成的可信预填数据。 */
export interface HomeworkPrepare {
  classId: number
  classPeriod: string
  courseId: number
  courseName: string
  teachingMode: 'ONLINE' | 'OFFLINE'
  homeworkDate: string
  stageName: string | null
  classContent: string
  teacherName: string | null
  defaultTitle: string
  startTime: string
  deadline: string
}

/** 作业管理列表记录。 */
export interface HomeworkRecord {
  id: number
  title: string
  contentObjectKey: string
  contentFileName: string
  answerObjectKey: string | null
  answerFileName: string | null
  answerStudentVisible: boolean
  classId: number
  classPeriod: string
  courseId: number
  courseName: string
  campusLocation: string
  homeworkDate: string
  classContent: string
  startTime: string
  deadline: string
  remark: string | null
  submissionCount: number
  gradedCount: number
  createdAt: string
  updatedAt: string
}

/** 作业列表筛选与分页参数。 */
export interface HomeworkQuery {
  pageNum?: number
  pageSize?: number
  title?: string
  classId?: number
  homeworkDate?: string
}

/** 发布作业请求；classContent 由后端根据实际课表补齐。 */
export interface HomeworkCreateRequest {
  title: string
  contentObjectKey: string
  contentFileName: string
  classId: number
  homeworkDate: string
  startTime: string
  deadline: string
  remark?: string
}

/** 发布或替换答案文件请求。 */
export interface HomeworkAnswerRequest {
  answerObjectKey: string
  answerFileName: string
  answerStudentVisible: boolean
}