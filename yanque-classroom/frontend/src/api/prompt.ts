import http, { request } from './http'
import type { PageResult } from '@/types/api'
import type {
  PromptCreateRequest, PromptQuery, PromptTemplate, PromptUpdateRequest,
  PromptVersion, PromptVersionCreateRequest,
} from '@/types/prompt'

const PATH = '/api/promptTemplates'

/** 提示词模板、版本和发布状态统一走 RESTful 接口。 */
export const getPromptPage = (params: PromptQuery) =>
  request<PageResult<PromptTemplate>>(http.get(PATH, { params }))
export const getPromptById = (id: number) =>
  request<PromptTemplate>(http.get(`${PATH}/${id}`))
export const createPrompt = (data: PromptCreateRequest) =>
  request<number>(http.post(PATH, data))
export const updatePrompt = (id: number, data: PromptUpdateRequest) =>
  request<void>(http.put(`${PATH}/${id}`, data))
export const deletePrompt = (id: number) =>
  request<void>(http.delete(`${PATH}/${id}`))
export const getPromptVersions = (id: number) =>
  request<PromptVersion[]>(http.get(`${PATH}/${id}/versions`))
export const createPromptVersion = (id: number, data: PromptVersionCreateRequest) =>
  request<number>(http.post(`${PATH}/${id}/versions`, data))
/** 发布和回滚都是把模板的 activeVersionId 切换到指定历史版本。 */
export const publishPromptVersion = (id: number, versionId: number) =>
  request<void>(http.put(`${PATH}/${id}/activeVersion`, { versionId }))
