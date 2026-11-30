import { createRequestSignature } from './signature';
import type { AiChatReference, AiChatRouteMode } from '../types/student';

interface StreamEventData {
  requestId?: string;
  traceId?: string;
  messageId?: number;
  status?: 'PROCESSING' | 'SUCCEEDED' | 'FAILED' | 'STOPPED';
  content?: string;
  message?: string;
  model?: string;
  tokens?: number;
  mode?: AiChatRouteMode;
  referenceCount?: number;
}

/** 页面接收 Java SSE 事件时执行的回调。 */
export interface AiChatStreamHandlers {
  onStart?: (data: StreamEventData) => void;
  onRoute?: (mode: AiChatRouteMode) => void;
  onReference?: (reference: AiChatReference) => void;
  onHeartbeat?: () => void;
  onChunk: (content: string) => void;
  onDone: (data: StreamEventData) => void;
  onError: (message: string, data?: StreamEventData) => void;
}

/**
 * 使用现有学生 Token 和 signSecret 发起 POST SSE 请求。
 * EventSource 不能添加自定义鉴权头，因此这里使用 fetch 手动解析事件流。
 */
export async function streamAiChatMessage(
  sessionId: number,
  message: string,
  requestId: string,
  handlers: AiChatStreamHandlers,
  signal?: AbortSignal,
) {
  const token = localStorage.getItem('yanque_student_token');
  const secret = localStorage.getItem('yanque_student_sign_secret');
  if (!token || !secret) throw new Error('登录状态已失效，请重新登录');

  const path = `/student/ai-chat/sessions/${sessionId}/messages/stream`;
  const signed = await createRequestSignature(
    { method: 'POST', url: path, data: { message, requestId } },
    secret,
  );
  const response = await fetch(`/yq-admin${path}`, {
    method: 'POST',
    signal,
    headers: {
      Authorization: `Bearer ${token}`,
      'Content-Type': 'application/json',
      Accept: 'text/event-stream',
      'X-Timestamp': signed.timestamp,
      'X-Nonce': signed.nonce,
      'X-Sign': signed.sign,
    },
    body: signed.body,
  });

  if (!response.ok || !response.body) {
    throw new Error(await readErrorMessage(response));
  }

  const reader = response.body.getReader();
  const decoder = new TextDecoder('utf-8');
  let buffer = '';
  let finished = false;
  while (true) {
    const { value, done } = await reader.read();
    if (done) break;
    buffer += decoder.decode(value, { stream: true });
    const blocks = buffer.split(/\r?\n\r?\n/);
    buffer = blocks.pop() || '';
    blocks.forEach((block) => {
      const event = parseEvent(block);
      if (!event) return;
      if (event.name === 'message_start') handlers.onStart?.(event.data);
      if (event.name === 'route' && event.data.mode) handlers.onRoute?.(event.data.mode);
      if (event.name === 'reference') {
        handlers.onReference?.(event.data as unknown as AiChatReference);
      }
      if (event.name === 'heartbeat') handlers.onHeartbeat?.();
      if (event.name === 'chunk' && event.data.content) handlers.onChunk(event.data.content);
      if (event.name === 'done') {
        finished = true;
        handlers.onDone(event.data);
      }
      if (event.name === 'error') {
        finished = true;
        handlers.onError(event.data.message || 'AI回答失败，请稍后重试', event.data);
      }
    });
  }
  if (!finished && signal?.aborted) {
    const abortError = new Error('用户已停止当前回答');
    abortError.name = 'AbortError';
    throw abortError;
  }
  if (!finished) handlers.onError('AI连接已中断，请重新发送');
}

/** 把一段 SSE 文本解析为事件名称和 JSON 数据。 */
function parseEvent(block: string) {
  let name = '';
  const dataLines: string[] = [];
  block.split(/\r?\n/).forEach((line) => {
    if (line.startsWith('event:')) name = line.slice(6).trim();
    if (line.startsWith('data:')) dataLines.push(line.slice(5).trim());
  });
  if (!name || dataLines.length === 0) return undefined;
  try {
    return { name, data: JSON.parse(dataLines.join('\n')) as StreamEventData };
  } catch {
    return undefined;
  }
}

/** 尝试读取 Java 统一异常响应中的提示信息。 */
async function readErrorMessage(response: Response) {
  try {
    const body = await response.json() as { message?: string };
    return body.message || 'AI请求失败，请稍后重试';
  } catch {
    return 'AI请求失败，请稍后重试';
  }
}
