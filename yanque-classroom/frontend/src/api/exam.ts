import http, { request } from './http'
import type {
  ExamOptions, ExamPaper, ExamQuestion, ExamSaveRequest, ExamSchedule, PaperSaveRequest,
  QuestionSaveRequest, Submission, SubmissionDetail,
} from '@/types/exam'

/** 考试模块所有接口与 Day05 REST 资源一一对应。 */
export const getExamOptions = (courseId?: number) => request<ExamOptions>(http.get('/api/exam-options', { params: { courseId } }))
export const getQuestions = (params: Record<string, unknown> = {}) => request<ExamQuestion[]>(http.get('/api/examQuestions', { params }))
export const getQuestion = (id: number) => request<ExamQuestion>(http.get(`/api/examQuestions/${id}`))
export const createQuestion = (data: QuestionSaveRequest) => request<number>(http.post('/api/examQuestions', data))
export const updateQuestion = (id: number, data: QuestionSaveRequest) => request<void>(http.put(`/api/examQuestions/${id}`, data))
export const setQuestionStatus = (id: number, status: string) => request<void>(http.put(`/api/examQuestions/${id}/status`, { status }))
export const deleteQuestion = (id: number) => request<void>(http.delete(`/api/examQuestions/${id}`))

export const getPapers = (params: Record<string, unknown> = {}) => request<ExamPaper[]>(http.get('/api/examPapers', { params }))
export const getPaper = (id: number) => request<ExamPaper>(http.get(`/api/examPapers/${id}`))
export const createPaper = (data: PaperSaveRequest) => request<number>(http.post('/api/examPapers', data))
export const updatePaper = (id: number, data: PaperSaveRequest) => request<void>(http.put(`/api/examPapers/${id}`, data))
export const deletePaper = (id: number) => request<void>(http.delete(`/api/examPapers/${id}`))

export const getExams = (params: Record<string, unknown> = {}) => request<ExamSchedule[]>(http.get('/api/exams', { params }))
export const getExam = (id: number) => request<ExamSchedule>(http.get(`/api/exams/${id}`))
export const createExam = (data: ExamSaveRequest) => request<number>(http.post('/api/exams', data))
export const updateExam = (id: number, data: ExamSaveRequest) => request<void>(http.put(`/api/exams/${id}`, data))
export const setAnswerVisible = (id: number, answerVisible: boolean) => request<void>(http.put(`/api/exams/${id}/answer-visible`, { answerVisible }))
export const deleteExam = (id: number) => request<void>(http.delete(`/api/exams/${id}`))
export const getSubmissions = (examId: number) => request<Submission[]>(http.get(`/api/exams/${examId}/submissions`))
export const getSubmission = (recordId: number) => request<SubmissionDetail>(http.get(`/api/exams/submissions/${recordId}`))
export const gradeSubmission = (recordId: number, answers: { answerId: number; score: number }[]) => request<void>(http.put(`/api/exams/submissions/${recordId}/grade`, { answers }))
