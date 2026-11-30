import http, { request } from './http'
import type {
  CourseHomeworkTemplate, CourseHomeworkTemplateRequest,
  DownloadPresignResult, HomeworkAnswerRequest, HomeworkClassOption, HomeworkCreateRequest,
  HomeworkLesson, HomeworkPrepare, HomeworkQuery, HomeworkRecord, UploadPresignResult,
} from '@/types/homework'
import type { PageResult } from '@/types/api'

const courseTemplatePath = (courseId: number) => `/api/courses/${courseId}/homework-templates`

/** 查询指定课程的全部作业标准。 */
export const getCourseHomeworkTemplates = (courseId: number) =>
  request<CourseHomeworkTemplate[]>(http.get(courseTemplatePath(courseId)))

/** 新增某一天或阶段的作业标准。 */
export const createCourseHomeworkTemplate = (courseId: number, data: CourseHomeworkTemplateRequest) =>
  request<number>(http.post(courseTemplatePath(courseId), data))

/** 替换文件或修改作业标准状态、备注。 */
export const updateCourseHomeworkTemplate = (
  courseId: number,
  templateId: number,
  data: CourseHomeworkTemplateRequest,
) => request<void>(http.put(`${courseTemplatePath(courseId)}/${templateId}`, data))

/** 删除课程作业标准的数据库记录。 */
export const deleteCourseHomeworkTemplate = (courseId: number, templateId: number) =>
  request<void>(http.delete(`${courseTemplatePath(courseId)}/${templateId}`))

/** 申请 TOS PUT 预签名。 */
export const createUploadPresign = (objectKey: string, contentType?: string) =>
  request<UploadPresignResult>(http.post('/api/upload/presign-upload', { objectKey, contentType }))

/** 申请 TOS GET 预签名。 */
export const createDownloadPresign = (objectKey: string) =>
  request<DownloadPresignResult>(http.get('/api/upload/presign-download', { params: { objectKey } }))

/**
 * 文件直传 TOS。这里不能复用后台 axios 实例，否则会错误携带燕雀 Token 和请求签名。
 */
export async function uploadFileToTos(sign: UploadPresignResult, file: File) {
  try {
    const response = await fetch(sign.uploadUrl, {
      method: 'PUT',
      headers: sign.headers || {},
      body: file,
    })
    if (!response.ok) throw new Error(`TOS 上传失败（HTTP ${response.status}）`)
  } catch (error) {
    // fetch 无响应通常发生在预检阶段，给出可执行的 CORS 排查信息。
    if (error instanceof TypeError) {
      throw new Error('浏览器无法直连 TOS：请确认存储桶 CORS 已允许当前前端地址、PUT 方法和 Content-Type 请求头')
    }
    throw error
  }
}

/** 通过短时 GET 地址读取 Markdown/TXT 文本用于页面预览。 */
export async function previewTextFromTos(objectKey: string) {
  const sign = await createDownloadPresign(objectKey)
  const response = await fetch(sign.downloadUrl)
  if (!response.ok) throw new Error(`作业文件读取失败（HTTP ${response.status}）`)
  return response.text()
}

/** 分页查询已发布作业。 */
export const getHomeworks = (params: HomeworkQuery) =>
  request<PageResult<HomeworkRecord>>(http.get('/api/homeworks', { params }))

/** 查询可发布作业的班级，并携带课程、校区和课表范围。 */
export const getHomeworkClassOptions = () =>
  request<HomeworkClassOption[]>(http.get('/api/homeworks/options'))

/** 查询班级全部正常上课日，已发布课次会带回 published 标识。 */
export const getHomeworkLessons = (classId: number) =>
  request<HomeworkLesson[]>(http.get('/api/homeworks/available-lessons', { params: { classId } }))

/** 获取指定班级、上课日的发布预填信息。 */
export const prepareHomework = (classId: number, homeworkDate: string) =>
  request<HomeworkPrepare>(http.get('/api/homeworks/prepare', { params: { classId, homeworkDate } }))

/** 发布班级作业。 */
export const createHomework = (data: HomeworkCreateRequest) =>
  request<number>(http.post('/api/homeworks', data))

/** 发布或替换作业答案。 */
export const publishHomeworkAnswer = (id: number, data: HomeworkAnswerRequest) =>
  request<void>(http.put(`/api/homeworks/${id}/answer`, data))

/** 删除尚无学生提交记录的作业。 */
export const deleteHomework = (id: number) =>
  request<void>(http.delete(`/api/homeworks/${id}`))