import http, { request } from './http'
import type { PageResult } from '@/types/api'
import type {
  EvalMetadata, EvalQuestion, EvalRun, EvalRunResult, TextToSqlResult, TextToSqlRun,
} from '@/types/textToSql'

/** 提交自然语言问题，等待 Python 完成SQL生成、查询和结果分析。 */
export const analyzeOrderData = (userQuestion: string, conversationId?: string) =>
  request<TextToSqlResult>(http.post(
    '/api/textToSql/route',
    { userQuestion, conversationId },
    { timeout: 180_000 },
  ))

export const continueTextToSql = (conversationId: string, userAnswer: string) =>
  request<TextToSqlResult>(http.post('/api/textToSql/continue', { conversationId, userAnswer }, { timeout: 180_000 }))

export const submitTextToSqlFeedback = (
  conversationId: string, feedbackResult: string, errorType?: string, comment?: string,
) => request<number>(http.post('/api/textToSql/feedback', { conversationId, feedbackResult, errorType, comment }))

export const getTextToSqlRuns = (params: Record<string, unknown>) =>
  request<PageResult<TextToSqlRun>>(http.get('/api/textToSql/runs', { params }))
export const getTextToSqlRun = (id: number) =>
  request<TextToSqlRun>(http.get(`/api/textToSql/runs/${id}`))

export const getEvalMetadata = () => request<EvalMetadata>(http.get('/api/textToSql/evalQuestions/metadata'))
export const getEvalQuestions = (params: Record<string, unknown>) =>
  request<PageResult<EvalQuestion>>(http.get('/api/textToSql/evalQuestions', { params }))
export const getEvalQuestion = (id: number) => request<EvalQuestion>(http.get(`/api/textToSql/evalQuestions/${id}`))
export const createEvalQuestion = (payload: Record<string, unknown>) =>
  request<number>(http.post('/api/textToSql/evalQuestions', payload))
export const updateEvalQuestion = (id: number, payload: Record<string, unknown>) =>
  request<void>(http.put(`/api/textToSql/evalQuestions/${id}`, payload))
export const createEvalQuestionFromRun = (runId: number) =>
  request<number>(http.post(`/api/textToSql/evalQuestions/fromRun/${runId}`))

export const getEvalRuns = (params: Record<string, unknown>) =>
  request<PageResult<EvalRun>>(http.get('/api/textToSql/evalRuns', { params }))
export const createEvalRun = (name: string, evalQuestionIds: number[]) =>
  request<number>(http.post('/api/textToSql/evalRuns', { name, evalQuestionIds }))
export const getEvalRun = (id: number) => request<EvalRun>(http.get(`/api/textToSql/evalRuns/${id}`))
export const getEvalRunResults = (id: number) =>
  request<EvalRunResult[]>(http.get(`/api/textToSql/evalRuns/${id}/results`))
export const clarifyEvalResult = (resultId: number, userAnswer: string) =>
  request<void>(http.post(`/api/textToSql/evalRuns/results/${resultId}/clarify`, { userAnswer }, { timeout: 180_000 }))
