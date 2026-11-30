export interface StudentLoginValues {
  phone: string;
  password?: string;
}

export interface StudentInfo {
  id?: number;
  name?: string;
  phone?: string;
  /** 支付后生成的手机号默认密码是否仍未修改。 */
  mustChangePassword?: boolean;
}

export interface ChangePasswordValues {
  oldPassword: string;
  newPassword: string;
  confirmPassword: string;
}

export interface StudentDashboard {
  studentName?: string;
  studentPhone?: string;
  classId?: number;
  classPeriod?: string;
  courseId?: number;
  courseName?: string;
  campusLocation?: string;
  teachingMode?: string;
  headTeacherName?: string;
  homeworkTotal: number;
  pendingHomeworks: number;
  upcomingExams: number;
  learningProgress: number;
  learningPlan: StudentLearningPlanCurrent;
}
export interface StudentPendingPayOrder {
  id: number;
  orderNo: string;
  studentName: string;
  studentPhone: string;
  productId: number;
  productContent?: string;
  productAmount: number;
  discountAmount: number;
  payableAmount: number;
  orderStatus: string;
}

export interface CreateOrderNoResult {
  orderNo: string;
}

export interface CreatePaymentOrderValues {
  orderNo: string;
  studentPhone: string;
  studentName: string;
  productId: string;
  orderAmount: number;
  prepayOrderNo: string;
}

export interface CreatePaymentOrderResult {
  orderNo: string;
  /** 支付宝网页支付返回的自动提交表单。 */
  payForm: string;
}

export interface PaymentReturnInfo {
  orderNo: string;
  studentName: string;
  studentPhone: string;
  productId: string;
  productContent?: string;
  orderAmount: number;
  status: string;
  paid?: boolean;
}

export interface CompleteProfileValues {
  orderNo: string;
  password: string;
  confirmPassword: string;
  education: string;
  gradeYear: number;
  school: string;
  major?: string;
}

export interface CompleteProfileResult {
  studentId: number;
  completed: boolean;
  token?: string;
  signSecret?: string;
  student?: StudentInfo;
}

export interface StudentLoginResult {
  needPay: boolean;
  needCompleteProfile?: boolean;
  /** 兼容历史已支付订单：后台刚补建账号，需要用手机号默认密码重新登录。 */
  needLoginWithDefaultPassword?: boolean;
  paymentOrderNo?: string;
  token?: string;
  signSecret?: string;
  pendingPayToken?: string;
  pendingPaySignSecret?: string;
  student?: StudentInfo;
  pendingOrder?: StudentPendingPayOrder;
}

export interface PageResult<T> {
  total: number;
  pageNum: number;
  pageSize: number;
  records: T[];
}

export interface StudentHomeworkItem {
  id: number;
  title: string;
  homeworkDate: string;
  classContent: string;
  deadline: string;
  contentFileName: string;
  contentObjectKey: string;
  answerVisible: boolean;
  answerFileName?: string;
  answerObjectKey?: string;
  submitted: boolean;
  submissionFileName?: string;
  submitTime?: string;
  lateSubmitted?: boolean;
  score?: number;
  teacherRemark?: string;
}

export interface StudentHomeworkDownloadUrl {
  fileName: string;
  downloadUrl: string;
  expires: number;
}

export interface StudentHomeworkSubmitValues {
  objectKey: string;
  fileName: string;
}

export interface StudentHomeworkSubmitResult {
  id: number;
  homeworkId: number;
  contentFileName: string;
  submitTime: string;
  lateSubmitted: boolean;
}

export interface StudentExamItem {
  id: number;
  paperId: number;
  paperName?: string;
  classId: number;
  classPeriod?: string;
  courseId?: number;
  stageName?: string;
  startTime: string;
  endTime: string;
  durationMinutes: number;
  invigilatorUserId?: number;
  invigilatorName?: string;
  totalScore?: number;
  recordId?: number;
  recordStatus?: string;
  gradingStatus?: 'PENDING' | 'GRADING' | 'COMPLETED';
  recordStartTime?: string;
  deadlineTime?: string;
  submitTime?: string;
  score?: number;
  examStatus: 'NOT_STARTED' | 'AVAILABLE' | 'IN_PROGRESS' | 'SUBMITTED' | 'TIMEOUT' | 'ENDED';
  examStatusText: string;
  canStart: boolean;
}

export interface StudentExamStartResult {
  recordId: number;
  examId: number;
  paperId: number;
  startTime: string;
  deadlineTime: string;
  status: string;
}

export interface StudentExamPaperOption {
  id: number;
  questionId: number;
  optionKey: string;
  optionContent: string;
}

export interface StudentExamPaperQuestion {
  id: number;
  questionId: number;
  questionContent: string;
  questionType: string;
  difficulty: string;
  questionScore: number;
  options: StudentExamPaperOption[];
}

export interface StudentExamPaper {
  recordId: number;
  examId: number;
  paperId: number;
  paperName: string;
  classId: number;
  classPeriod?: string;
  courseId?: number;
  stageName?: string;
  totalScore: number;
  startTime: string;
  deadlineTime: string;
  recordStatus: string;
  gradingStatus?: 'PENDING' | 'GRADING' | 'COMPLETED';
  questions: StudentExamPaperQuestion[];
}

export interface StudentExamAnswerValues {
  questionId: number;
  answerContent?: string;
}

export interface StudentExamSubmitValues {
  answers: StudentExamAnswerValues[];
}

export interface StudentExamSubmitResult {
  recordId: number;
  examId: number;
  status: string;
  gradingStatus: 'PENDING' | 'GRADING' | 'COMPLETED';
  submitTime: string;
  score?: number;
}

export interface StudentExamSubmissionQuestion {
  id: number;
  questionId: number;
  questionContent: string;
  questionType: string;
  questionScore: number;
  answerContent?: string;
  correctAnswer?: string;
  analysisContent?: string;
  correct?: boolean;
  score?: number;
  options: StudentExamPaperOption[];
}

export interface StudentExamSubmission {
  recordId: number;
  examId: number;
  paperId: number;
  paperName: string;
  classPeriod?: string;
  stageName?: string;
  totalScore: number;
  score?: number;
  recordStatus: string;
  gradingStatus?: 'PENDING' | 'GRADING' | 'COMPLETED';
  answerVisible?: boolean;
  submitTime?: string;
  questions: StudentExamSubmissionQuestion[];
}

export interface UploadPresignResult {
  uploadUrl: string;
  objectKey: string;
  expires: number;
  headers?: Record<string, string>;
}

/** 当前部署可以使用的模拟面试方式。 */
export interface MockInterviewCapabilities {
  textInterviewEnabled: boolean;
  voiceInterviewEnabled: boolean;
  voiceAnswerMode?: 'PUSH_TO_TALK' | 'DISABLED';
  questionPlaybackMode?: 'DOUBAO_TTS' | 'BROWSER_TTS' | 'TEXT_ONLY';
  voiceUnavailableReason?: string;
}

export interface MockInterviewVoiceAnswer {
  id: number;
  sessionId: number;
  requestId: string;
  status: 'PENDING' | 'PROCESSING' | 'TRANSCRIBED' | 'ANSWER_PROCESSING' | 'SUCCESS' | 'FAILED';
  transcript?: string;
  errorMessage?: string;
}

/** 当前学生简历及解析状态。 */
export interface StudentResume {
  objectKey?: string;
  fileName?: string;
  fileSize?: number;
  uploadedAt?: string;
  parseStatus?: 'PARSE_PROCESSING' | 'PARSE_SUCCESS' | 'PARSE_FAILED';
  parseErrorMessage?: string;
  parsedAt?: string;
}

export interface MockInterviewMessage {
  id: number;
  role: 'STUDENT' | 'ASSISTANT';
  content: string;
  createdAt?: string;
}

export interface CandidateProfile {
  targetPosition: string;
  level: string;
  suggestedInterviewType: string;
  skills: string[];
  projects: Array<Record<string, unknown>>;
  questionTags: string[];
  riskPoints: string[];
}

/** 一场模拟面试，保存创建时的简历和画像快照。 */
export interface MockInterviewSession {
  hasSession?: boolean;
  id: number;
  resumeFileName?: string;
  profileStatus: 'PROFILE_PROCESSING' | 'PROFILE_SUCCESS' | 'PROFILE_FAILED';
  profileErrorMessage?: string;
  profile?: CandidateProfile;
  status: 'PROFILE_READY' | 'IN_PROGRESS' | 'FINISHED';
  currentQuestion?: string;
  startedAt?: string;
  finishedAt?: string;
  messages: MockInterviewMessage[];
}

export interface InterviewReviewSummary {
  id: number;
  mockInterviewSessionId?: number;
  sourceType: 'MOCK_INTERVIEW' | 'RECORDING';
  audioFileName?: string;
  audioFileSize?: number;
  remark?: string;
  transcriptStatus?: 'PENDING' | 'PROCESSING' | 'POLISH_PENDING' | 'POLISH_PROCESSING' | 'SUCCESS' | 'FAILED';
  transcriptErrorMessage?: string;
  reportStatus: 'PENDING' | 'PROCESSING' | 'SUCCESS' | 'FAILED';
  reportErrorMessage?: string;
  reportGeneratedAt?: string;
  createdAt?: string;
}

export interface InterviewReview extends InterviewReviewSummary {
  dialogue: MockInterviewMessage[];
  report?: Record<string, unknown>;
}

export interface StudentLearningPlanCurrent {
  hasPlan: boolean;
  id?: number;
  courseName?: string;
  startDate?: string;
  endDate?: string;
  totalDays: number;
  currentDayIndex?: number;
  todayStageName?: string;
  status: string;
}

export interface StudentLearningCalendarItem {
  studyDate: string;
  stageName: string;
  dayIndex: number;
  status: string;
}

/** 学生端已支付订单，剩余可退金额由后端统一计算。 */
export interface StudentOrderItem {
  orderNo: string;
  prepayOrderNo: string;
  productContent: string;
  teachingMode: string;
  orderAmount: number;
  refundedAmount: number;
  requestedAmount: number;
  refundableAmount: number;
  status: string;
  paySuccessTime?: string;
  canApplyRefund: boolean;
}

/** 买家退款申请及管理端审核结果。 */
export interface StudentRefundApplication {
  refundOrderNo: string;
  paymentOrderNo: string;
  productContent: string;
  paymentAmount: number;
  refundAmount: number;
  status: 'REQUESTED' | 'PROCESSING' | 'SUCCESS' | 'REJECTED' | 'FAIL' | 'CLOSED';
  reason: string;
  reviewRemark?: string;
  failReason?: string;
  refundSuccessTime?: string;
  createdAt?: string;
  updatedAt?: string;
}

export interface StudentRefundApplyValues {
  paymentOrderNo: string;
  refundAmount: number;
  reason: string;
}

/** 学生的一条 AI 问答会话。 */
export interface AiChatSession {
  id: number;
  title?: string;
  status: 'ACTIVE' | 'DELETED';
  createdAt: string;
  updatedAt: string;
}

/** AI 会话中的一条用户或助手消息。 */
export interface AiChatMessage {
  id: number;
  sessionId: number;
  role: 'user' | 'assistant';
  content: string;
  model?: string;
  tokens?: number;
  requestId?: string;
  traceId?: string;
  runStatus?: AiChatRunStatus;
  routeMode?: AiChatRouteMode;
  references?: AiChatReference[];
  createdAt: string;
}

/** 一次问答运行的四种稳定状态。 */
export type AiChatRunStatus = 'PROCESSING' | 'SUCCEEDED' | 'FAILED' | 'STOPPED';

/** 企业级问答最终采用的四种路径。 */
export type AiChatRouteMode = 'DIRECT' | 'RAG' | 'TOOL' | 'RAG_TOOL';

/** 回答生成时保存的知识依据；原文后续更新不会改变这份展示快照。 */
export interface AiChatReference {
  id?: number;
  runId?: number;
  knowledgeBaseId: number;
  documentId: number;
  documentName: string;
  nodeId: string;
  chunkIndex: number;
  rankNo: number;
  vectorScore?: number;
  rerankScore?: number;
  headerPath?: string;
  displayText: string;
}

/** 刷新会话时用于恢复未完成或异常回答的运行记录。 */
export interface AiChatRun {
  id: number;
  requestId: string;
  traceId: string;
  sessionId: number;
  userMessageId: number;
  assistantMessageId?: number;
  status: AiChatRunStatus;
  partialContent?: string;
  model?: string;
  routeMode?: AiChatRouteMode;
  references?: AiChatReference[];
  outputTokens?: number;
  errorCode?: string;
  errorMessage?: string;
  startedAt: string;
  finishedAt?: string;
}

/** 非流式 AI 问答返回结果。 */
export interface AiChatReply {
  requestId: string;
  traceId: string;
  status: AiChatRunStatus;
  answer: string;
  model?: string;
  tokens?: number;
  mode?: AiChatRouteMode;
  references?: AiChatReference[];
}
