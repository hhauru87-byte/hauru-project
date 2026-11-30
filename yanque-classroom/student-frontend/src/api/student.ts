import http from './http';
import type {
  ChangePasswordValues,
  AiChatMessage,
  AiChatReply,
  AiChatRun,
  AiChatSession,
  CompleteProfileResult,
  CompleteProfileValues,
  CreateOrderNoResult,
  CreatePaymentOrderResult,
  CreatePaymentOrderValues,
  PaymentReturnInfo,
  PageResult,
  StudentHomeworkDownloadUrl,
  StudentExamItem,
  StudentExamPaper,
  StudentExamStartResult,
  StudentExamSubmission,
  StudentExamSubmitResult,
  StudentExamSubmitValues,
  StudentHomeworkItem,
  StudentDashboard,
  StudentHomeworkSubmitResult,
  StudentHomeworkSubmitValues,
  StudentLearningCalendarItem,
  StudentLearningPlanCurrent,
  StudentLoginResult,
  StudentLoginValues,
  StudentOrderItem,
  StudentRefundApplication,
  StudentRefundApplyValues,
  UploadPresignResult,
  MockInterviewCapabilities,
  StudentResume,
  MockInterviewSession,
  MockInterviewVoiceAnswer,
  InterviewReviewSummary,
  InterviewReview,
} from '../types/student';

export const studentApi = {
  login(data: StudentLoginValues) {
    return http.post<never, StudentLoginResult>('/student/login', data);
  },
  dashboard() {
    return http.get<never, StudentDashboard>('/student/dashboard');
  },
  /** 修改学生密码；首次登录时用于替换手机号默认密码。 */
  changePassword(data: ChangePasswordValues) {
    return http.post<never, void>('/student/profile/change-password', data);
  },
  /** 查询当前学生已购订单及可退金额。 */
  orders() {
    return http.get<never, StudentOrderItem[]>('/student/orders');
  },
  /** 查询当前学生自己的退款申请记录。 */
  refundApplications() {
    return http.get<never, StudentRefundApplication[]>('/student/refund-applications');
  },
  /** 提交买家退款申请，后续由管理端审核。 */
  applyRefund(data: StudentRefundApplyValues) {
    return http.post<never, string>('/student/refund-applications', data);
  },
  createOrderNo() {
    return http.post<never, CreateOrderNoResult>('/student/pending/order/createOrderNo');
  },
  createPaymentOrder(data: CreatePaymentOrderValues) {
    return http.post<never, CreatePaymentOrderResult>('/student/pending/order/createPaymentOrder', data);
  },
  paymentReturnInfo(orderNo: string) {
    return http.get<never, PaymentReturnInfo>('/student/pending/order/paymentReturnInfo', { params: { orderNo } });
  },
  completeProfile(data: CompleteProfileValues) {
    return http.post<never, CompleteProfileResult>('/student/pending/profile/completeProfile', data);
  },
  homeworks(pageNum = 1, pageSize = 10) {
    return http.get<never, PageResult<StudentHomeworkItem>>('/student/homeworks', { params: { pageNum, pageSize } });
  },
  homeworkDownloadUrl(id: number, type: 'CONTENT' | 'ANSWER') {
    return http.get<never, StudentHomeworkDownloadUrl>(`/student/homeworks/${id}/download-url`, { params: { type } });
  },
  homeworkSubmit(id: number, data: StudentHomeworkSubmitValues) {
    return http.post<never, StudentHomeworkSubmitResult>(`/student/homeworks/${id}/submissions`, data);
  },
  homeworkSubmissionDownloadUrl(id: number) {
    return http.get<never, StudentHomeworkDownloadUrl>(`/student/homeworks/${id}/submissions/download-url`);
  },
  homeworkPreviewFile(id: number, type: 'CONTENT' | 'ANSWER' | 'SUBMISSION') {
    return http.get<never, Blob>(`/student/homeworks/${id}/preview`, {
      params: { type },
      responseType: 'blob',
    });
  },
  exams(pageNum = 1, pageSize = 10) {
    return http.get<never, PageResult<StudentExamItem>>('/student/exams', { params: { pageNum, pageSize } });
  },
  examStart(id: number) {
    return http.post<never, StudentExamStartResult>(`/student/exams/${id}/start`);
  },
  examPaper(recordId: number) {
    return http.get<never, StudentExamPaper>(`/student/exams/records/${recordId}/paper`);
  },
  examSubmit(recordId: number, data: StudentExamSubmitValues) {
    return http.post<never, StudentExamSubmitResult>(`/student/exams/records/${recordId}/submit`, data);
  },
  examSubmission(recordId: number) {
    return http.get<never, StudentExamSubmission>(`/student/exams/records/${recordId}/submission`);
  },
  presignUpload(objectKey: string, contentType?: string) {
    return http.post<never, UploadPresignResult>('/student/upload/presign-upload', { objectKey, contentType });
  },
  /** 查询文本/语音模拟面试能力；没有豆包凭据时语音为不可用。 */
  mockInterviewCapabilities() {
    return http.get<never, MockInterviewCapabilities>('/student/mock-interview/capabilities');
  },
  resume() {
    return http.get<never, StudentResume>('/student/resume');
  },
  saveResume(data: { objectKey: string; fileName: string; fileSize: number }) {
    return http.post<never, StudentResume>('/student/resume', data);
  },
  latestMockInterview() {
    return http.get<never, MockInterviewSession | { hasSession: false }>('/student/mock-interview/profile');
  },
  createMockInterview() {
    return http.post<never, MockInterviewSession>('/student/mock-interview/sessions');
  },
  startMockInterview(id: number) {
    return http.post<never, MockInterviewSession>(`/student/mock-interview/sessions/${id}/start`);
  },
  mockInterviewSession(id: number) {
    return http.get<never, MockInterviewSession>(`/student/mock-interview/sessions/${id}`);
  },
  answerMockInterview(id: number, content: string, requestId: string) {
    return http.post<never, MockInterviewSession>(`/student/mock-interview/sessions/${id}/answers`, { content, requestId });
  },
  submitMockInterviewVoiceAnswer(id: number, data: { requestId: string; objectKey: string; fileName: string; fileSize: number }) {
    return http.post<never, MockInterviewVoiceAnswer>(`/student/mock-interview/sessions/${id}/voice-answers`, data);
  },
  mockInterviewVoiceAnswer(id: number) {
    return http.get<never, MockInterviewVoiceAnswer>(`/student/mock-interview/voice-answers/${id}`);
  },
  /** 由后端安全调用豆包 TTS，浏览器只接收合成后的 MP3。 */
  mockInterviewTts(text: string) {
    return http.post<never, Blob>('/student/mock-interview/tts', { text }, { responseType: 'blob' });
  },
  finishMockInterview(id: number) {
    return http.post<never, InterviewReview>(`/student/mock-interview/sessions/${id}/finish`);
  },
  interviewReviews() {
    return http.get<never, InterviewReviewSummary[]>('/student/interview-reviews');
  },
  interviewReview(id: number) {
    return http.get<never, InterviewReview>(`/student/interview-reviews/${id}`);
  },
  createRecordingReview(data: { objectKey: string; fileName: string; fileSize: number; remark?: string }) {
    return http.post<never, InterviewReview>('/student/interview-reviews', data);
  },
  transcribeRecordingReview(id: number) {
    return http.post<never, InterviewReview>(`/student/interview-reviews/${id}/transcribe`);
  },
  generateRecordingReviewReport(id: number) {
    return http.post<never, InterviewReview>(`/student/interview-reviews/${id}/report`);
  },
  learningPlanCurrent() {
    return http.get<never, StudentLearningPlanCurrent>('/student/learning-plan/current');
  },
  learningPlanCalendar() {
    return http.get<never, StudentLearningCalendarItem[]>('/student/learning-plan/current/calendar');
  },
  /** 创建一个新的 AI 问答会话。 */
  aiChatCreateSession(title?: string) {
    return http.post<never, AiChatSession>('/student/ai-chat/sessions', { title });
  },
  /** 查询当前学生的 AI 问答会话。 */
  aiChatSessions() {
    return http.get<never, AiChatSession[]>('/student/ai-chat/sessions');
  },
  /** 查询指定 AI 会话中的全部消息。 */
  aiChatMessages(sessionId: number) {
    return http.get<never, AiChatMessage[]>(`/student/ai-chat/sessions/${sessionId}/messages`);
  },
  /** 查询问答运行，用来在刷新后恢复正在生成、失败和停止状态。 */
  aiChatRuns(sessionId: number) {
    return http.get<never, AiChatRun[]>(`/student/ai-chat/sessions/${sessionId}/runs`);
  },
  /** 非流式发送消息，用于接口调试和基础链路验证。 */
  aiChatSendMessage(sessionId: number, message: string) {
    return http.post<never, AiChatReply>(
      `/student/ai-chat/sessions/${sessionId}/messages`,
      { message },
    );
  },
  /** 主动停止指定的流式回答，防止其完成后再次写入聊天历史。 */
  aiChatStopStream(sessionId: number, requestId: string) {
    return http.delete<never, void>(
      `/student/ai-chat/sessions/${sessionId}/messages/stream/${requestId}`,
    );
  },
};
