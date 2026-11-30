/** AI 知识库列表项。 */
export interface KnowledgeBase {
  id: number
  knowledgeBaseName: string
  description?: string
  status: 'ACTIVE' | 'INACTIVE'
  documentCount: number
  indexedDocumentCount: number
  createdAt: string
  updatedAt: string
}

export interface KnowledgeBaseSave {
  knowledgeBaseName: string
  description?: string
  status: 'ACTIVE' | 'INACTIVE'
}

export interface KnowledgeDocument {
  id: number
  knowledgeBaseId: number
  documentName: string
  objectKey: string
  fileSize: number
  version: number
  indexStatus: 'PENDING' | 'INDEXING' | 'INDEXED' | 'FAILED'
  chunkCount: number
  vectorDim?: number
  errorMessage?: string
  indexedAt?: string
  createdAt: string
  updatedAt: string
}

export interface KnowledgeChunk {
  nodeId: string
  chunkIndex: number
  content: string
  headerPath?: string
  documentName: string
  version: number
}

export interface KnowledgeChunkPage {
  pageNum: number
  pageSize: number
  total: number
  list: KnowledgeChunk[]
}

/** 知识库检索调试条件；documentId 为空时搜索整个知识库。 */
export interface KnowledgeSearchRequest {
  knowledgeBaseId: number
  documentId?: number
  question: string
  limit: number
}

/** Rerank 后的证据片段，保留向量分和重排分便于比较。 */
export interface KnowledgeSearchHit {
  documentId: number
  documentName: string
  nodeId: string
  chunkIndex: number
  content: string
  headerPath?: string
  score: number
  vectorScore?: number
  rerankScore?: number
}

export interface KnowledgeSearchResult {
  knowledgeBaseId: number
  answer: string
  prompt: string
  rerankDegraded: boolean
  hits: KnowledgeSearchHit[]
}
