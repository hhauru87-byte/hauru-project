export interface TextToSqlAnalysis {
  summary: string
  findings: string[]
  basis: string[]
  warnings: string[]
}

export interface TextToSqlRunStep {
  id?: number
  stepIndex: number
  nodeName: string
  source: string
  langGraphStep?: number
  nextNodes: unknown
  stateSnapshot: unknown
  checkpointCreatedAt?: string
  savedAt?: string
}

export interface TextToSqlResult {
  conversationId: string
  questionType: string
  businessId: string
  businessName: string
  action: string
  finalAnswer: string
  sql: string
  executedSql: string
  usedTables: string[]
  usedFields: string[]
  columns: string[]
  rows: Record<string, unknown>[]
  rowCount: number
  analysis: TextToSqlAnalysis
  interrupted?: boolean
  stateHistory?: TextToSqlRunStep[]
}

export interface TextToSqlRun {
  id: number
  conversation_id: string
  source_type: 'USER' | 'EVAL'
  question_type?: string
  original_question: string
  final_question?: string
  business_id?: string
  business_name?: string
  status: 'RUNNING' | 'INTERRUPTED' | 'COMPLETED' | 'FAILED'
  interrupted?: boolean | number
  ever_clarified?: boolean | number
  eval_sample_id?: number
  sql_action?: string
  generated_sql?: string
  executed_sql?: string
  used_tables?: string[]
  used_fields?: string[]
  query_columns?: string[]
  query_rows_sample?: Record<string, unknown>[]
  query_row_count?: number
  final_answer?: string
  execution_error?: string
  feedback_result?: 'CORRECT' | 'INCORRECT'
  feedback_error_type?: string
  feedback_comment?: string
  created_at: string
  updated_at: string
  steps?: TextToSqlRunStep[]
  feedbacks?: Record<string, unknown>[]
}

export interface EvalAssertion {
  id?: number
  actualKey: string
  operator: string
  expectedValue?: string
  required: boolean
  weight: number
  failureType: string
  referenceAnswer?: string
  keyPoints?: string
  forbiddenPoints?: string
  minScore?: number
  sortOrder: number
  remark?: string
  actual_key?: string
  expected_value?: string
  failure_type?: string
  passed?: boolean | number
  actual_value_json?: string
  failure_reason?: string
}

export interface EvalQuestion {
  id: number
  question: string
  business_id: string
  business_name: string
  eval_target: string
  sample_category: string
  source_type: string
  source_run_id?: number
  status: string
  assertion_count?: number
  judge_note?: string
  remark?: string
  assertions?: EvalAssertion[]
  created_at: string
  updated_at: string
}

export interface EvalMetadata {
  evalTargets: string[]
  sampleCategories: string[]
  sourceTypes: string[]
  statuses: string[]
  operators: string[]
  failureTypes: string[]
}

export interface EvalRun {
  id: number
  name: string
  status: 'RUNNING' | 'WAITING_CLARIFICATION' | 'COMPLETED' | 'FAILED'
  sample_count: number
  pass_count: number
  fail_count: number
  pass_rate: number
  summary_json?: string
  error_message?: string
  started_at?: string
  finished_at?: string
  created_at: string
}

export interface EvalRunResult {
  id: number
  eval_run_id: number
  eval_question_id: number
  question: string
  conversation_id?: string
  passed: boolean | number
  failure_type?: string
  failure_reason?: string
  actual_sql?: string
  actual_answer?: string
  execution_error?: string
  duration_ms?: number
  assertions?: EvalAssertion[]
}

