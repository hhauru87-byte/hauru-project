import { Button, Empty, Input, Spin, Typography, message as antMessage } from 'antd';
import { useEffect, useRef, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { streamAiChatMessage } from '../api/aiChatStream';
import { studentApi } from '../api/student';
import type { AiChatMessage, AiChatRun, AiChatSession } from '../types/student';

/** 学生端 AI 问答页面：左侧显示会话记录，右侧进行流式对话。 */
export default function StudentAiChatPage() {
  const navigate = useNavigate();
  const [sessions, setSessions] = useState<AiChatSession[]>([]);
  const [activeSessionId, setActiveSessionId] = useState<number>();
  const [messages, setMessages] = useState<AiChatMessage[]>([]);
  const [question, setQuestion] = useState('');
  const [pageLoading, setPageLoading] = useState(true);
  const [messageLoading, setMessageLoading] = useState(false);
  const [sending, setSending] = useState(false);
  const messageEndRef = useRef<HTMLDivElement>(null);
  const streamAbortControllerRef = useRef<AbortController>();
  const activeStreamRef = useRef<{ sessionId: number; requestId: string }>();

  useEffect(() => {
    void loadInitialSessions();
    return () => {
      const activeStream = activeStreamRef.current;
      if (activeStream) {
        // 页面切换或关闭时先通知后端结束运行，避免只中断浏览器连接却继续占用会话。
        void studentApi.aiChatStopStream(activeStream.sessionId, activeStream.requestId)
          .catch(() => undefined);
      }
      streamAbortControllerRef.current?.abort();
    };
  }, []);

  useEffect(() => {
    messageEndRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [messages]);

  /** 页面打开时读取左侧会话，并默认展示最近一次对话。 */
  const loadInitialSessions = async () => {
    setPageLoading(true);
    try {
      const list = await studentApi.aiChatSessions();
      setSessions(list);
      if (list.length > 0) {
        setActiveSessionId(list[0].id);
        await loadMessages(list[0].id);
      }
    } finally {
      setPageLoading(false);
    }
  };

  /** 刷新左侧会话列表，不改变当前选中的会话。 */
  const refreshSessions = async () => {
    setSessions(await studentApi.aiChatSessions());
  };

  /** 选择历史会话并读取消息。 */
  const selectSession = async (sessionId: number) => {
    if (sending || sessionId === activeSessionId) return;
    setActiveSessionId(sessionId);
    await loadMessages(sessionId);
  };

  /** 查询一个会话的完整消息列表。 */
  const loadMessages = async (sessionId: number) => {
    setMessageLoading(true);
    try {
      const [history, runs] = await Promise.all([
        studentApi.aiChatMessages(sessionId),
        studentApi.aiChatRuns(sessionId),
      ]);
      setMessages(mergeMessagesWithRuns(history, runs));
    } finally {
      setMessageLoading(false);
    }
  };

  /** 新建一个空白对话窗口。 */
  const createSession = async () => {
    if (sending) return undefined;
    const session = await studentApi.aiChatCreateSession();
    setSessions((current) => [session, ...current]);
    setActiveSessionId(session.id);
    setMessages([]);
    return session;
  };

  /** 发送问题，并把每个 SSE chunk 追加到当前 AI 气泡。 */
  const sendMessage = async () => {
    const content = question.trim();
    if (!content || sending) return;

    let sessionId = activeSessionId;
    if (!sessionId) {
      const session = await createSession();
      sessionId = session?.id;
    }
    if (!sessionId) return;

    const now = new Date().toISOString();
    const userMessageId = -Date.now();
    const assistantMessageId = userMessageId - 1;
    setMessages((current) => [
      ...current,
      { id: userMessageId, sessionId, role: 'user', content, createdAt: now },
      {
        id: assistantMessageId,
        sessionId,
        role: 'assistant',
        content: '',
        requestId: '',
        runStatus: 'PROCESSING',
        createdAt: now,
      },
    ]);
    setQuestion('');
    setSending(true);
    const abortController = new AbortController();
    streamAbortControllerRef.current = abortController;
    const requestId = createStreamRequestId();
    activeStreamRef.current = { sessionId, requestId };
    let streamCompleted = false;

    try {
      await streamAiChatMessage(sessionId, content, requestId, {
        onStart: (data) => {
          setMessages((current) => current.map((item) => (
            item.id === assistantMessageId
              ? { ...item, requestId: data.requestId, traceId: data.traceId, runStatus: 'PROCESSING' }
              : item
          )));
        },
        onChunk: (chunk) => {
          setMessages((current) => current.map((item) => (
            item.id === assistantMessageId
              ? { ...item, content: item.content + chunk }
              : item
          )));
        },
        onRoute: (mode) => {
          setMessages((current) => current.map((item) => (
            item.id === assistantMessageId ? { ...item, routeMode: mode } : item
          )));
        },
        onReference: (reference) => {
          setMessages((current) => current.map((item) => (
            item.id === assistantMessageId
              ? { ...item, references: mergeReference(item.references, reference) }
              : item
          )));
        },
        onDone: (data) => {
          streamCompleted = true;
          setMessages((current) => current.map((item) => (
            item.id === assistantMessageId
              ? { ...item, runStatus: 'SUCCEEDED', routeMode: data.mode || item.routeMode }
              : item
          )));
          void loadMessages(sessionId!);
          void refreshSessions();
        },
        onError: (errorMessage) => {
          setMessages((current) => current.map((item) => (
            item.id === assistantMessageId
              ? {
                ...item,
                runStatus: 'FAILED',
                content: appendFailedState(item.content, errorMessage),
              }
              : item
          )));
          antMessage.error(errorMessage);
        },
      }, abortController.signal);
    } catch (error) {
      if (isAbortError(error)) {
        if (!streamCompleted) {
          setMessages((current) => current.map((item) => (
            item.id === assistantMessageId
              ? { ...item, runStatus: 'STOPPED', content: appendStoppedState(item.content) }
              : item
          )));
        }
        return;
      }
      const errorMessage = error instanceof Error ? error.message : 'AI请求失败，请稍后重试';
      setMessages((current) => current.map((item) => (
        item.id === assistantMessageId
          ? {
            ...item,
            runStatus: 'FAILED',
            content: appendFailedState(item.content, errorMessage),
          }
          : item
      )));
      antMessage.error(errorMessage);
    } finally {
      if (streamAbortControllerRef.current === abortController) {
        streamAbortControllerRef.current = undefined;
      }
      if (activeStreamRef.current?.requestId === requestId) {
        activeStreamRef.current = undefined;
      }
      setSending(false);
    }
  };

  /** 主动中断当前流式回答；输入框中的下一条问题会被保留。 */
  const stopAnswer = () => {
    const activeStream = activeStreamRef.current;
    if (activeStream) {
      void studentApi.aiChatStopStream(activeStream.sessionId, activeStream.requestId)
        .catch(() => undefined);
    }
    streamAbortControllerRef.current?.abort();
  };

  const activeSession = sessions.find((item) => item.id === activeSessionId);

  return (
    <main className="ai-chat-page">
      <aside className="ai-session-panel">
        <div className="ai-session-header">
          <button className="ai-back-button" onClick={() => navigate('/')}>
            <span>YQ</span>
            <strong>燕雀学生中心</strong>
          </button>
          <Button type="primary" block onClick={() => void createSession()} disabled={sending}>
            ＋ 新建对话
          </Button>
        </div>

        <div className="ai-session-title">
          <span>CHAT HISTORY</span>
          <strong>问答记录</strong>
        </div>
        <div className="ai-session-list">
          {pageLoading && <Spin />}
          {!pageLoading && sessions.length === 0 && (
            <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="还没有问答记录" />
          )}
          {sessions.map((session) => (
            <button
              key={session.id}
              className={session.id === activeSessionId ? 'ai-session-item is-active' : 'ai-session-item'}
              onClick={() => void selectSession(session.id)}
            >
              <strong>{session.title || '新对话'}</strong>
              <span>{formatTime(session.updatedAt)}</span>
            </button>
          ))}
        </div>
      </aside>

      <section className="ai-chat-main">
        <header className="ai-chat-header">
          <div>
            <Typography.Text>YANQUE STUDENT · AI</Typography.Text>
            <Typography.Title level={3}>{activeSession?.title || '课程学习助手'}</Typography.Title>
          </div>
          <span className="ai-online-state"><i /> 全知识库增强</span>
        </header>

        <div className="ai-message-list">
          {messageLoading && <div className="ai-message-loading"><Spin /></div>}
          {!messageLoading && messages.length === 0 && (
            <div className="ai-welcome">
              <span>AI</span>
              <Typography.Title level={2}>今天想了解什么？</Typography.Title>
              <Typography.Paragraph>
                课程问题会优先检索全部可用知识库；普通问题仍由 AI 正常回答。
              </Typography.Paragraph>
            </div>
          )}
          {messages.map((item) => (
            <article key={item.id} className={item.role === 'user' ? 'ai-message is-user' : 'ai-message is-assistant'}>
              <div className="ai-message-avatar">{item.role === 'user' ? '我' : 'AI'}</div>
              <div className="ai-message-body">
                <div className="ai-message-meta">
                  <strong>{item.role === 'user' ? '我' : '燕雀 AI'}</strong>
                  <span>{formatTime(item.createdAt)}</span>
                  {item.role === 'assistant' && item.runStatus && (
                    <span>{runStatusText(item.runStatus)}</span>
                  )}
                  {item.role === 'assistant' && item.routeMode && (
                    <span className="ai-route-badge">{routeModeText(item.routeMode)}</span>
                  )}
                </div>
                {item.role === 'assistant' && Boolean(item.references?.length) && (
                  <details className="ai-reference-panel">
                    <summary>查看知识依据（{item.references?.length}）</summary>
                    <div className="ai-reference-list">
                      {item.references?.map((reference) => (
                        <section key={`${reference.nodeId}-${reference.rankNo}`}>
                          <strong>[资料{reference.rankNo}] {reference.documentName}</strong>
                          <span>
                            chunk {reference.chunkIndex}
                            {reference.headerPath ? ` · ${reference.headerPath}` : ''}
                            {formatReferenceScore(reference.rerankScore ?? reference.vectorScore)}
                          </span>
                          <p>{reference.displayText}</p>
                        </section>
                      ))}
                    </div>
                  </details>
                )}
                <div className={item.content ? 'ai-message-content' : 'ai-message-content is-typing'}>
                  {item.content || (
                    <div className="ai-thinking" role="status" aria-live="polite">
                      <span className="ai-thinking-dots" aria-hidden="true">
                        <i />
                        <i />
                        <i />
                      </span>
                      <span className="ai-thinking-copy">
                        <strong>正在思考</strong>
                        <small>正在检索知识库并判断最合适的回答方式</small>
                      </span>
                    </div>
                  )}
                </div>
              </div>
            </article>
          ))}
          <div ref={messageEndRef} />
        </div>

        <footer className="ai-composer">
          <Input.TextArea
            value={question}
            autoSize={{ minRows: 2, maxRows: 6 }}
            maxLength={2000}
            placeholder="输入你的问题，Enter 发送，Shift + Enter 换行"
            onChange={(event) => setQuestion(event.target.value)}
            onPressEnter={(event) => {
              if (!event.shiftKey) {
                event.preventDefault();
                if (sending) {
                  stopAnswer();
                } else {
                  void sendMessage();
                }
              }
            }}
          />
          <div className="ai-composer-actions">
            <span>{sending ? '可继续输入下一条问题，停止后即可发送' : 'AI 生成内容仅供学习参考'}</span>
            <Button
              type="primary"
              danger={sending}
              className={sending ? 'ai-send-button is-stop' : 'ai-send-button'}
              disabled={!sending && !question.trim()}
              onClick={sending ? stopAnswer : () => void sendMessage()}
            >
              {sending ? '■ 停止回答' : '发送'}
            </Button>
          </div>
        </footer>
      </section>
    </main>
  );
}

/** 将接口时间转换为适合会话列表展示的简短格式。 */
function formatTime(value?: string) {
  if (!value) return '';
  return new Intl.DateTimeFormat('zh-CN', {
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
  }).format(new Date(value));
}

/** fetch 被 AbortController 中断时会抛出名为 AbortError 的异常。 */
function isAbortError(error: unknown) {
  return error instanceof Error && error.name === 'AbortError';
}

/** 保留已经生成的部分内容，并明确标识本次回答由用户主动停止。 */
function appendStoppedState(content: string) {
  return content ? `${content}\n\n—— 回答已停止` : '回答已停止';
}

/** 保留失败前已经展示的内容，同时明确说明本次回答并未成功完成。 */
function appendFailedState(content: string, errorMessage: string) {
  return content
    ? `${content}\n\n—— 回答失败：${errorMessage}`
    : `回答失败：${errorMessage}`;
}

/** 将持久化运行状态转换成学生容易理解的文字。 */
function runStatusText(status: NonNullable<AiChatMessage['runStatus']>) {
  return {
    PROCESSING: '正在生成',
    SUCCEEDED: '生成成功',
    FAILED: '生成失败',
    STOPPED: '已停止',
  }[status];
}

/** 将内部路由名称翻译成学生能理解的回答来源。 */
function routeModeText(mode: NonNullable<AiChatMessage['routeMode']>) {
  return {
    DIRECT: '通用回答',
    RAG: '知识库回答',
    TOOL: '实时数据',
    RAG_TOOL: '知识库 + 实时数据',
  }[mode];
}

/** 相同引用事件重放时去重，防止页面重复展示同一 chunk。 */
function mergeReference(
  references: NonNullable<AiChatMessage['references']> | undefined,
  incoming: NonNullable<AiChatMessage['references']>[number],
) {
  const current = references || [];
  return current.some((item) => item.nodeId === incoming.nodeId && item.rankNo === incoming.rankNo)
    ? current
    : [...current, incoming];
}

function formatReferenceScore(score?: number) {
  return typeof score === 'number' ? ` · 相关度 ${(score * 100).toFixed(1)}%` : '';
}

/**
 * 把没有完整 assistant 消息的运行恢复为状态气泡。
 * 成功运行关联正式消息；失败、停止和处理中运行只生成展示项，不会进入后端上下文。
 */
function mergeMessagesWithRuns(history: AiChatMessage[], runs: AiChatRun[]) {
  const runByUserMessage = new Map(runs.map((run) => [run.userMessageId, run]));
  const runByAssistantMessage = new Map(
    runs.filter((run) => run.assistantMessageId)
      .map((run) => [run.assistantMessageId as number, run]),
  );
  const merged: AiChatMessage[] = [];
  history.forEach((item) => {
    const completedRun = runByAssistantMessage.get(item.id);
    merged.push(completedRun
      ? {
        ...item,
        requestId: completedRun.requestId,
        traceId: completedRun.traceId,
        runStatus: completedRun.status,
        routeMode: completedRun.routeMode,
        references: completedRun.references || [],
      }
      : item);

    const run = item.role === 'user' ? runByUserMessage.get(item.id) : undefined;
    if (!run || run.assistantMessageId) return;
    const content = run.status === 'STOPPED'
      ? appendStoppedState(run.partialContent || '')
      : run.status === 'FAILED'
        ? appendFailedState(run.partialContent || '', run.errorMessage || 'AI服务暂时不可用')
        : '';
    merged.push({
      id: -(9_000_000_000 + run.id),
      sessionId: run.sessionId,
      role: 'assistant',
      content,
      model: run.model,
      tokens: run.outputTokens,
      requestId: run.requestId,
      traceId: run.traceId,
      runStatus: run.status,
      routeMode: run.routeMode,
      references: run.references || [],
      createdAt: run.finishedAt || run.startedAt,
    });
  });
  return merged;
}

/** 生成只在本次浏览器会话中使用的流式请求编号。 */
function createStreamRequestId() {
  return typeof crypto.randomUUID === 'function'
    ? crypto.randomUUID()
    : `${Date.now()}-${Math.random().toString(16).slice(2)}`;
}
