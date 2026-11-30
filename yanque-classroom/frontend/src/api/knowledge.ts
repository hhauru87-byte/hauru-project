import http, { request } from './http'
import type { PageResult } from '@/types/api'
import type {
  KnowledgeBase, KnowledgeBaseSave, KnowledgeChunkPage, KnowledgeDocument,
  KnowledgeSearchRequest, KnowledgeSearchResult,
} from '@/types/knowledge'

/** 分页查询知识库。 */
export const getKnowledgeBases = (params: Record<string, unknown>) =>
  request<PageResult<KnowledgeBase>>(http.get('/api/knowledgeBases', { params }))

/** 新增知识库。 */
export const createKnowledgeBase = (data: KnowledgeBaseSave) =>
  request<number>(http.post('/api/knowledgeBases', data))

/** 修改知识库资料和启停状态。 */
export const updateKnowledgeBase = (id: number, data: KnowledgeBaseSave) =>
  request<void>(http.put(`/api/knowledgeBases/${id}`, data))

/** 删除没有文档的知识库。 */
export const deleteKnowledgeBase = (id: number) =>
  request<void>(http.delete(`/api/knowledgeBases/${id}`))

/** 点击“文档”后查询当前知识库内容。 */
export const getKnowledgeDocuments = (knowledgeBaseId: number) =>
  request<KnowledgeDocument[]>(http.get(`/api/knowledgeBases/${knowledgeBaseId}/documents`))

/** TOS 上传成功后建档，并等待 Python 完成 LlamaIndex 入库。 */
export const indexKnowledgeDocument = (
  knowledgeBaseId: number,
  data: { documentName: string; objectKey: string; fileSize: number },
) => request<number>(http.post(
  `/api/knowledgeBases/${knowledgeBaseId}/documents/index`,
  data,
  { timeout: 180_000 },
))

/** 对失败或已有索引的文档重新切分并覆盖入库。 */
export const reindexKnowledgeDocument = (documentId: number) =>
  request<void>(http.post(`/api/knowledgeDocuments/${documentId}/reindex`, undefined, { timeout: 180_000 }))

/** 查看 LlamaIndex 生成的 Node。 */
export const getKnowledgeChunks = (documentId: number, pageNum = 1, pageSize = 20) =>
  request<KnowledgeChunkPage>(http.get(`/api/knowledgeDocuments/${documentId}/chunks`, {
    params: { pageNum, pageSize },
  }))

/** 获取短时 TOS 下载地址。 */
export const getKnowledgeDownloadUrl = (documentId: number) =>
  request<{ downloadUrl: string }>(http.get(`/api/knowledgeDocuments/${documentId}/download-url`))

/** 同时删除 Milvus 向量和 MySQL 文档记录。 */
export const deleteKnowledgeDocument = (documentId: number) =>
  request<void>(http.delete(`/api/knowledgeDocuments/${documentId}`))

/** 执行完整 RAG 调试链路，超时覆盖 Embedding、检索、重排和模型回答。 */
export const searchKnowledge = (data: KnowledgeSearchRequest) =>
  request<KnowledgeSearchResult>(http.post('/api/knowledgeSearch/search', data, { timeout: 180_000 }))
