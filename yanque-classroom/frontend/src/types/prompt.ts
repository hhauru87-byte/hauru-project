/** 提示词模板启停状态；停用后运行端不能读取当前发布版本。 */
export type PromptStatus = 'ENABLED' | 'DISABLED'

/** 模板保存稳定身份，实际正文全部存放在不可变版本表中。 */
export interface PromptTemplate {
  id: number
  code: string
  name: string
  agentCode: string
  description: string | null
  status: PromptStatus
  activeVersionId: number | null
  activeVersionNo: number | null
  versionCount: number
  createBy: number | null
  createTime: string
  updateBy: number | null
  updateTime: string
}

/** 一次保存生成一个新版本，历史正文不允许覆盖。 */
export interface PromptVersion {
  id: number
  templateId: number
  versionNo: number
  content: string
  variables: string
  changeNote: string | null
  active: boolean
  createBy: number | null
  createTime: string
  updateTime: string
}

export interface PromptQuery {
  pageNum: number
  pageSize: number
  keyword?: string
  agentCode?: string
  status?: PromptStatus | ''
}

export interface PromptCreateRequest {
  code: string
  name: string
  agentCode: string
  description?: string
  status: PromptStatus
  content: string
  variables?: string
  changeNote?: string
  publishNow: boolean
}

export interface PromptUpdateRequest {
  name: string
  agentCode: string
  description?: string
  status: PromptStatus
}

export interface PromptVersionCreateRequest {
  content: string
  variables?: string
  changeNote?: string
}
