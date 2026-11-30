import { Alert, Button, Card, Empty, Space, Spin, Tag, Typography, message } from 'antd';
import { useEffect, useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { studentApi } from '../api/student';
import type { InterviewReview, InterviewReviewSummary, StudentInfo } from '../types/student';

function recordingObjectKey(studentId: number, fileName: string) {
  const extension = fileName.split('.').pop()?.toLowerCase() || 'mp3';
  const date = new Date().toISOString().slice(0, 10).replace(/-/g, '');
  const uuid = crypto.randomUUID?.() || `${Date.now()}-${Math.random().toString(16).slice(2)}`;
  return `student/interview-recording/${studentId}/${date}/${uuid}.${extension}`;
}

function recordingContentType(fileName: string) {
  const extension = fileName.split('.').pop()?.toLowerCase();
  return ({ mp3: 'audio/mpeg', wav: 'audio/wav', ogg: 'audio/ogg', m4a: 'audio/mp4', aac: 'audio/aac', mp4: 'video/mp4' } as Record<string, string>)[extension || ''] || 'application/octet-stream';
}

const statusText: Record<string, string> = {
  PENDING: '待处理', PROCESSING: '生成中', POLISH_PENDING: '待整理',
  POLISH_PROCESSING: '对话整理中', SUCCESS: '已完成', FAILED: '处理失败',
};

const reportLabels: Record<string, string> = {
  summary: '总体评价', strengths: '做得好的地方', problems: '需要改进的地方',
  riskExpressions: '表达风险', resumeConsistency: '简历一致性',
  questionAnalyses: '逐题分析', trainingPlan: '训练计划',
};

const reportFieldLabels: Record<string, string> = {
  level: '一致性结论', details: '说明', suspiciousPoints: '待核实内容',
  analysis: '分析', question: '面试问题', suggestion: '改进建议',
  candidateAnswer: '我的回答', topic: '训练主题', actions: '行动建议',
};

function reportLines(value: unknown): string[] {
  if (value == null || value === '') return [];
  if (Array.isArray(value)) {
    if (value.every((item) => ['string', 'number', 'boolean'].includes(typeof item))) {
      return [value.map(String).join('；')];
    }
    return value.flatMap(reportLines);
  }
  if (typeof value === 'object') {
    return Object.entries(value as Record<string, unknown>).map(([key, item]) => {
      const content = reportLines(item).join('；');
      return `${reportFieldLabels[key] || key}：${content || '未提供'}`;
    });
  }
  return [String(value)];
}

function StudentReviewReport({ report }: { report: Record<string, unknown> }) {
  return <section className="student-review-report">
    <header>
      <div><small>AI COACHING REPORT</small><h3>我的面试训练报告</h3></div>
      {report.overallScore != null && <strong><b>{String(report.overallScore)}</b><span>综合得分</span></strong>}
    </header>
    {Object.entries(reportLabels).map(([key, label]) => {
      const lines = reportLines(report[key]);
      if (!lines.length) return null;
      return <article key={key} className={`report-section report-${key}`}>
        <h4>{label}</h4>
        {lines.map((line, index) => <p key={`${key}-${index}`}>{line}</p>)}
      </article>;
    })}
  </section>;
}

export default function StudentInterviewReviewPage() {
  const navigate = useNavigate();
  const [params] = useSearchParams();
  const student = JSON.parse(localStorage.getItem('yanque_student_info') || '{}') as StudentInfo;
  const [reviews, setReviews] = useState<InterviewReviewSummary[]>([]);
  const [selectedReview, setSelectedReview] = useState<InterviewReview>();
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);

  const load = async (silent = false) => {
    if (!silent) setLoading(true);
    try {
      const list = await studentApi.interviewReviews();
      setReviews(list);
      const requestedId = Number(params.get('reviewId'));
      const targetId = selectedReview?.id || (Number.isFinite(requestedId) && requestedId > 0 ? requestedId : list[0]?.id);
      if (targetId) setSelectedReview(await studentApi.interviewReview(targetId));
    } finally {
      if (!silent) setLoading(false);
    }
  };

  useEffect(() => { void load(); }, []);

  useEffect(() => {
    const processing = reviews.some((item) => item.transcriptStatus && !['SUCCESS', 'FAILED'].includes(item.transcriptStatus))
      || reviews.some((item) => ['PENDING', 'PROCESSING'].includes(item.reportStatus));
    if (!processing) return;
    const timer = window.setInterval(() => void load(true), 5000);
    return () => window.clearInterval(timer);
  }, [reviews, selectedReview?.id]);

  const openReview = async (id: number) => setSelectedReview(await studentApi.interviewReview(id));

  const uploadRecording = async (file?: File) => {
    if (!file) return;
    if (!student.id) return void message.error('学生信息失效，请重新登录');
    if (!/\.(mp3|wav|ogg|m4a|aac|mp4)$/i.test(file.name)) return void message.warning('仅支持 MP3、WAV、OGG、M4A、AAC、MP4');
    if (file.size > 512 * 1024 * 1024) return void message.warning('录音文件不能超过512MB');
    setBusy(true);
    try {
      const sign = await studentApi.presignUpload(recordingObjectKey(student.id, file.name), recordingContentType(file.name));
      const response = await fetch(sign.uploadUrl, { method: 'PUT', headers: sign.headers || {}, body: file });
      if (!response.ok) throw new Error('录音上传失败');
      const review = await studentApi.createRecordingReview({ objectKey: sign.objectKey, fileName: file.name, fileSize: file.size });
      setSelectedReview(await studentApi.transcribeRecordingReview(review.id));
      setReviews(await studentApi.interviewReviews());
      message.success('录音上传成功，已开始转写');
    } finally { setBusy(false); }
  };

  if (loading) return <main className="mock-interview-page"><Spin size="large" /></main>;

  return <main className="mock-interview-page interview-review-page">
    <header className="mock-interview-header">
      <div><Button onClick={() => navigate('/')}>返回学生中心</Button></div>
      <div><Typography.Text className="mock-kicker">PERSONAL REVIEW LAB</Typography.Text><Typography.Title level={2}>面试复盘</Typography.Title></div>
      <Tag color="green">仅本人可见</Tag>
    </header>

    <section className="review-center-grid">
      <div className="review-center-side">
        <Card title="上传真实面试录音">
          <Typography.Paragraph type="secondary">录音会直传 TOS，由豆包录音文件识别 2.0 异步转写，再生成只属于你的训练复盘。</Typography.Paragraph>
          <label className="mock-file-button">{busy ? '上传处理中…' : '选择面试录音'}<input type="file" accept=".mp3,.wav,.ogg,.m4a,.aac,.mp4" disabled={busy} onChange={(event) => void uploadRecording(event.target.files?.[0])} /></label>
        </Card>
        <Card title="我的历史复盘">
          {!reviews.length ? <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="完成模拟面试或上传录音后会生成报告" /> : reviews.map((item) => <button className={`review-list-item ${selectedReview?.id === item.id ? 'selected' : ''}`} key={item.id} onClick={() => void openReview(item.id)}>
            <span>{item.sourceType === 'RECORDING' ? item.audioFileName || `录音复盘 #${item.id}` : `模拟面试复盘 #${item.id}`}</span>
            <Space size={4}>{item.transcriptStatus && <Tag>{statusText[item.transcriptStatus]}</Tag>}<Tag color={item.reportStatus === 'SUCCESS' ? 'green' : item.reportStatus === 'FAILED' ? 'red' : 'processing'}>{statusText[item.reportStatus]}</Tag></Space>
          </button>)}
        </Card>
      </div>
      <Card className="student-report-card" title={selectedReview ? `复盘报告 #${selectedReview.id}` : '我的训练报告'}>
        {!selectedReview ? <Empty description="还没有复盘记录，完成模拟面试或上传录音后再来查看" /> : <>
          {selectedReview.transcriptStatus && <Alert type={selectedReview.transcriptStatus === 'FAILED' ? 'error' : 'info'} message={`录音转写：${statusText[selectedReview.transcriptStatus]}`} description={selectedReview.transcriptErrorMessage} />}
          {selectedReview.report ? <StudentReviewReport report={selectedReview.report} /> : <Alert type={selectedReview.reportStatus === 'FAILED' ? 'error' : 'warning'} message={selectedReview.reportErrorMessage || '报告仍在生成，请稍后刷新'} />}
          {selectedReview.dialogue?.length > 0 && <details className="review-dialogue-details"><summary>查看本次完整对话（{selectedReview.dialogue.length} 条）</summary><div className="mock-message-list">{selectedReview.dialogue.map((item, index) => <article key={item.id || index} className={`mock-message ${item.role === 'STUDENT' ? 'is-student' : 'is-interviewer'}`}><small>{item.role === 'STUDENT' ? '我的回答' : '面试官'}</small><p>{item.content}</p></article>)}</div></details>}
        </>}
      </Card>
    </section>
  </main>;
}
