import { Button, Card, Empty, Input, Space, Spin, Tag, Typography, message } from 'antd';
import { useEffect, useMemo, useRef, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { studentApi } from '../api/student';
import type {
  MockInterviewCapabilities,
  MockInterviewSession,
  MockInterviewVoiceAnswer,
  StudentInfo,
  StudentResume,
} from '../types/student';

const { TextArea } = Input;

function resumeObjectKey(studentId: number, fileName: string) {
  const extension = fileName.split('.').pop()?.toLowerCase() || 'docx';
  const date = new Date().toISOString().slice(0, 10).replace(/-/g, '');
  const uuid = crypto.randomUUID?.() || `${Date.now()}-${Math.random().toString(16).slice(2)}`;
  return `student/resume/${studentId}/${date}/${uuid}.${extension}`;
}

/** 单轮语音回答使用独立对象目录，不与完整面试录音复盘混放。 */
function interviewAnswerObjectKey(studentId: number, fileName: string) {
  const date = new Date().toISOString().slice(0, 10).replace(/-/g, '');
  return `student/interview-answer/${studentId}/${date}/${fileName}`;
}

type BrowserRecorder = {
  context: AudioContext;
  source: MediaStreamAudioSourceNode;
  processor: ScriptProcessorNode;
  stream: MediaStream;
  chunks: Float32Array[];
  sampleRate: number;
};

function encodeWav(chunks: Float32Array[], sampleRate: number) {
  const sampleCount = chunks.reduce((sum, chunk) => sum + chunk.length, 0);
  const buffer = new ArrayBuffer(44 + sampleCount * 2);
  const view = new DataView(buffer);
  const write = (offset: number, text: string) => [...text].forEach((char, index) => view.setUint8(offset + index, char.charCodeAt(0)));
  write(0, 'RIFF'); view.setUint32(4, 36 + sampleCount * 2, true); write(8, 'WAVE'); write(12, 'fmt ');
  view.setUint32(16, 16, true); view.setUint16(20, 1, true); view.setUint16(22, 1, true);
  view.setUint32(24, sampleRate, true); view.setUint32(28, sampleRate * 2, true);
  view.setUint16(32, 2, true); view.setUint16(34, 16, true); write(36, 'data');
  view.setUint32(40, sampleCount * 2, true);
  let offset = 44;
  chunks.forEach((chunk) => chunk.forEach((sample) => {
    const value = Math.max(-1, Math.min(1, sample));
    view.setInt16(offset, value < 0 ? value * 0x8000 : value * 0x7fff, true);
    offset += 2;
  }));
  return new Blob([buffer], { type: 'audio/wav' });
}

const statusText: Record<string, string> = {
  PARSE_PROCESSING: '解析中', PARSE_SUCCESS: '解析成功', PARSE_FAILED: '解析失败',
  PROFILE_READY: '画像已就绪', IN_PROGRESS: '面试进行中', FINISHED: '已结束',
  PROCESSING: '生成中', SUCCESS: '已完成', FAILED: '生成失败',
  PENDING: '待处理', POLISH_PENDING: '待整理', POLISH_PROCESSING: '对话整理中',
  TRANSCRIBED: '识别完成', ANSWER_PROCESSING: '正在生成下一问',
};

export default function StudentMockInterviewPage() {
  const navigate = useNavigate();
  const student = JSON.parse(localStorage.getItem('yanque_student_info') || '{}') as StudentInfo;
  const [capabilities, setCapabilities] = useState<MockInterviewCapabilities>();
  const [resume, setResume] = useState<StudentResume>();
  const [session, setSession] = useState<MockInterviewSession>();
  const [answer, setAnswer] = useState('');
  const [busy, setBusy] = useState(false);
  const [speaking, setSpeaking] = useState(false);
  const [loading, setLoading] = useState(true);
  const [recording, setRecording] = useState(false);
  const [voiceAnswer, setVoiceAnswer] = useState<MockInterviewVoiceAnswer>();
  const recorder = useRef<BrowserRecorder>();
  const questionAudio = useRef<{ audio: HTMLAudioElement; url: string }>();

  const load = async (silent = false) => {
    if (!silent) setLoading(true);
    try {
      const [ability, currentResume, currentSession] = await Promise.all([
        studentApi.mockInterviewCapabilities(), studentApi.resume(),
        studentApi.latestMockInterview(),
      ]);
      setCapabilities(ability);
      setResume(currentResume);
      setSession('id' in currentSession ? currentSession : undefined);
    } finally {
      if (!silent) setLoading(false);
    }
  };

  useEffect(() => { void load(); }, []);

  const canCreate = resume?.parseStatus === 'PARSE_SUCCESS' && session?.status !== 'IN_PROGRESS';
  const latestQuestion = useMemo(
    () => [...(session?.messages || [])].reverse().find((item) => item.role === 'ASSISTANT')?.content,
    [session],
  );

  const uploadResume = async (file?: File) => {
    if (!file) return;
    if (!student.id) return void message.error('学生信息失效，请重新登录');
    if (!file.name.toLowerCase().endsWith('.docx')) {
      return void message.warning('当前环境仅支持 DOCX 简历，PDF/DOC 解析依赖尚未安装');
    }
    if (file.size > 10 * 1024 * 1024) return void message.warning('简历不能超过10MB');
    setBusy(true);
    try {
      const sign = await studentApi.presignUpload(resumeObjectKey(student.id, file.name), file.type);
      const response = await fetch(sign.uploadUrl, { method: 'PUT', headers: sign.headers || {}, body: file });
      if (!response.ok) throw new Error('简历上传失败');
      setResume(await studentApi.saveResume({ objectKey: sign.objectKey, fileName: file.name, fileSize: file.size }));
      setSession(undefined);
      message.success('简历上传并解析成功');
    } finally {
      setBusy(false);
    }
  };

  const createSession = async () => {
    setBusy(true);
    try { setSession(await studentApi.createMockInterview()); }
    finally { setBusy(false); }
  };

  const startSession = async () => {
    if (!session) return;
    setBusy(true);
    try { setSession(await studentApi.startMockInterview(session.id)); }
    finally { setBusy(false); }
  };

  const submitAnswer = async () => {
    if (!session || !answer.trim()) return;
    setBusy(true);
    try {
      setSession(await studentApi.answerMockInterview(session.id, answer.trim(), crypto.randomUUID()));
      setAnswer('');
    } finally { setBusy(false); }
  };

  const speakWithBrowser = (text: string) => {
    if (!('speechSynthesis' in window)) return;
    window.speechSynthesis.cancel();
    const utterance = new SpeechSynthesisUtterance(text);
    utterance.lang = 'zh-CN';
    window.speechSynthesis.speak(utterance);
  };

  const speakQuestion = async (text?: string) => {
    if (!text || capabilities?.questionPlaybackMode === 'TEXT_ONLY') return;
    if (capabilities?.questionPlaybackMode !== 'DOUBAO_TTS') return speakWithBrowser(text);
    setSpeaking(true);
    try {
      if (questionAudio.current) {
        questionAudio.current.audio.pause();
        URL.revokeObjectURL(questionAudio.current.url);
      }
      const blob = await studentApi.mockInterviewTts(text);
      const url = URL.createObjectURL(blob);
      const audio = new Audio(url);
      questionAudio.current = { audio, url };
      audio.onended = () => {
        URL.revokeObjectURL(url);
        if (questionAudio.current?.url === url) questionAudio.current = undefined;
      };
      await audio.play();
    } catch {
      speakWithBrowser(text);
      message.warning('豆包语音暂不可用，已使用浏览器朗读');
    } finally { setSpeaking(false); }
  };

  useEffect(() => () => {
    window.speechSynthesis?.cancel();
    if (questionAudio.current) {
      questionAudio.current.audio.pause();
      URL.revokeObjectURL(questionAudio.current.url);
    }
  }, []);

  const startVoiceAnswer = async () => {
    if (!session || !capabilities?.voiceInterviewEnabled) return;
    try {
      const stream = await navigator.mediaDevices.getUserMedia({ audio: { channelCount: 1, echoCancellation: true, noiseSuppression: true } });
      const context = new AudioContext();
      const source = context.createMediaStreamSource(stream);
      const processor = context.createScriptProcessor(4096, 1, 1);
      const chunks: Float32Array[] = [];
      processor.onaudioprocess = (event) => chunks.push(new Float32Array(event.inputBuffer.getChannelData(0)));
      source.connect(processor); processor.connect(context.destination);
      recorder.current = { context, source, processor, stream, chunks, sampleRate: context.sampleRate };
      setRecording(true);
    } catch {
      message.error('无法使用麦克风，请在浏览器地址栏允许麦克风权限后重试');
    }
  };

  const finishVoiceAnswer = async () => {
    const active = recorder.current;
    if (!active || !session || !student.id) return;
    setRecording(false); setBusy(true); recorder.current = undefined;
    active.processor.disconnect(); active.source.disconnect(); active.stream.getTracks().forEach((track) => track.stop());
    await active.context.close();
    try {
      const blob = encodeWav(active.chunks, active.sampleRate);
      if (blob.size <= 44) throw new Error('没有录到有效声音');
      const requestId = crypto.randomUUID();
      const fileName = `${requestId}.wav`;
      const sign = await studentApi.presignUpload(interviewAnswerObjectKey(student.id, fileName), 'audio/wav');
      const response = await fetch(sign.uploadUrl, { method: 'PUT', headers: sign.headers || {}, body: blob });
      if (!response.ok) throw new Error('语音回答上传失败');
      setVoiceAnswer(await studentApi.submitMockInterviewVoiceAnswer(session.id, {
        requestId, objectKey: sign.objectKey, fileName, fileSize: blob.size,
      }));
      message.success('录音已提交，正在识别并生成下一问');
    } finally { setBusy(false); }
  };

  useEffect(() => {
    if (!voiceAnswer || ['SUCCESS', 'FAILED'].includes(voiceAnswer.status)) return;
    const timer = window.setInterval(async () => {
      const current = await studentApi.mockInterviewVoiceAnswer(voiceAnswer.id);
      setVoiceAnswer(current);
      if (current.status === 'SUCCESS' && session) {
        const refreshed = await studentApi.mockInterviewSession(session.id);
        setSession(refreshed);
        void speakQuestion(refreshed.currentQuestion);
        message.success(`识别结果：${current.transcript || '已提交'}`);
      } else if (current.status === 'FAILED') {
        message.error(current.errorMessage || '语音回答处理失败');
      }
    }, 3000);
    return () => window.clearInterval(timer);
  }, [voiceAnswer?.id, voiceAnswer?.status, session?.id]);

  const finishSession = async () => {
    if (!session) return;
    setBusy(true);
    try {
      const review = await studentApi.finishMockInterview(session.id);
      setSession({ ...session, status: 'FINISHED' });
      message.success(review.reportStatus === 'SUCCESS' ? '面试已结束，复盘已生成' : '面试已结束，复盘生成失败可稍后重试');
      navigate(`/interview-review?reviewId=${review.id}`);
    } finally { setBusy(false); }
  };

  if (loading) return <main className="mock-interview-page"><Spin size="large" /></main>;

  return (
    <main className="mock-interview-page">
      <header className="mock-interview-header">
        <div><Button onClick={() => navigate('/')}>返回学生中心</Button></div>
        <div><Typography.Text className="mock-kicker">AI INTERVIEW LAB</Typography.Text><Typography.Title level={2}>模拟面试</Typography.Title></div>
        <Tag color="green">{capabilities?.voiceInterviewEnabled ? '语音面试可用' : '文本面试可用'}</Tag>
      </header>

      <section className="interview-progress" aria-label="模拟面试进度">
          <span className={resume?.parseStatus === 'PARSE_SUCCESS' ? 'done' : 'active'}>1 <b>准备简历</b></span>
          <span className={session?.profile ? 'done' : resume?.parseStatus === 'PARSE_SUCCESS' ? 'active' : ''}>2 <b>生成画像</b></span>
          <span className={session?.status === 'FINISHED' ? 'done' : session?.status === 'IN_PROGRESS' ? 'active' : ''}>3 <b>进行面试</b></span>
          <span className={session?.status === 'FINISHED' ? 'done' : ''}>4 <b>生成复盘</b></span>
      </section>
        <div className={`voice-capability-strip ${capabilities?.voiceInterviewEnabled ? 'enabled' : ''}`}>
          <b>{capabilities?.voiceInterviewEnabled ? '语音回答与问题朗读已启用' : '当前使用文字回答'}</b>
          <span>{capabilities?.voiceInterviewEnabled ? `问题朗读：${capabilities.questionPlaybackMode === 'DOUBAO_TTS' ? '豆包语音合成 2.0' : '浏览器语音'}` : capabilities?.voiceUnavailableReason}</span>
        </div>

        <section className="mock-preparation-grid">
          <Card title="1. 准备简历" extra={<Tag color={resume?.parseStatus === 'PARSE_SUCCESS' ? 'green' : 'default'}>{statusText[resume?.parseStatus || ''] || '未上传'}</Tag>}>
            <Typography.Paragraph type="secondary">上传 DOCX 简历，后续每场面试都会保存当时的简历快照。</Typography.Paragraph>
            {resume?.fileName && <Typography.Paragraph><strong>{resume.fileName}</strong>{resume.parseErrorMessage ? ` · ${resume.parseErrorMessage}` : ''}</Typography.Paragraph>}
            <label className="mock-file-button">{resume?.fileName ? '替换 DOCX 简历' : '选择 DOCX 简历'}<input type="file" accept=".docx" disabled={busy} onChange={(event) => void uploadResume(event.target.files?.[0])} /></label>
          </Card>
          <Card title="2. 候选人画像" extra={session && <Tag>{statusText[session.status]}</Tag>}>
            {!session?.profile ? <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="简历解析后生成本场面试画像" /> : <div className="candidate-profile">
              <Typography.Title level={4}>{session.profile.targetPosition} · {session.profile.level}</Typography.Title>
              <Typography.Paragraph>{session.profile.suggestedInterviewType}</Typography.Paragraph>
              <Space wrap>{session.profile.skills.map((item) => <Tag color="blue" key={item}>{item}</Tag>)}</Space>
              {session.profile.riskPoints.length > 0 && <Typography.Paragraph type="secondary">本场关注：{session.profile.riskPoints.join('；')}</Typography.Paragraph>}
            </div>}
            <Space wrap>
              <Button type="primary" disabled={!canCreate} loading={busy} onClick={() => void createSession()}>生成本场面试画像</Button>
              {session?.status === 'PROFILE_READY' && <Button loading={busy} onClick={() => void startSession()}>开始模拟面试</Button>}
            </Space>
          </Card>
        </section>

        <section className="mock-interview-workspace">
          <Card className="mock-conversation-card" title="3. 当前面试" extra={session?.status && <Tag color={session.status === 'IN_PROGRESS' ? 'processing' : 'default'}>{statusText[session.status]}</Tag>}>
            {!session?.messages?.length ? <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="完成画像后点击“开始模拟面试”" /> : <div className="mock-message-list">
              {session.messages.map((item) => <article key={item.id} className={`mock-message ${item.role === 'STUDENT' ? 'is-student' : 'is-interviewer'}`}><small>{item.role === 'STUDENT' ? '我的回答' : 'AI 面试官'}</small><p>{item.content}</p></article>)}
            </div>}
            {session?.status === 'IN_PROGRESS' && <div className="mock-answer-box">
              <Typography.Text strong>{latestQuestion || '请回答当前问题'}</Typography.Text>
              <TextArea value={answer} onChange={(event) => setAnswer(event.target.value)} rows={5} maxLength={10000} showCount placeholder="像真实面试一样完整作答，提交后 AI 会继续追问。" />
              <Space wrap>
                <Button type="primary" loading={busy} disabled={!answer.trim() || recording} onClick={() => void submitAnswer()}>提交文字回答</Button>
                {capabilities?.voiceInterviewEnabled && !recording && <Button disabled={busy || !!voiceAnswer && !['SUCCESS', 'FAILED'].includes(voiceAnswer.status)} onClick={() => void startVoiceAnswer()}>开始语音回答</Button>}
                {recording && <Button danger onClick={() => void finishVoiceAnswer()}>说完了并提交</Button>}
                <Button loading={speaking} disabled={speaking} onClick={() => void speakQuestion(latestQuestion)}>朗读当前问题</Button>
                <Button danger disabled={busy || recording} onClick={() => void finishSession()}>结束并生成复盘</Button>
              </Space>
              {voiceAnswer && <Typography.Text type="secondary">语音处理状态：{statusText[voiceAnswer.status] || voiceAnswer.status}{voiceAnswer.transcript ? ` · ${voiceAnswer.transcript}` : ''}</Typography.Text>}
            </div>}
          </Card>
          <aside className="interview-side-guide"><h3>本场提示</h3><p>回答时尽量使用“背景—行动—结果”结构，并给出具体数据。</p><b>当前目标</b><span>{session?.profile?.targetPosition || '等待生成候选人画像'}</span><Button onClick={() => navigate('/interview-review')}>前往面试复盘模块</Button></aside>
        </section>
    </main>
  );
}
