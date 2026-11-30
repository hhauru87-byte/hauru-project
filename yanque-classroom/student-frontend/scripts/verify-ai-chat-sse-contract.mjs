import { readFileSync } from 'node:fs';

// 项目没有额外引入测试框架；该轻量检查确保实际解析器持续处理后端约定的全部事件。
const source = readFileSync(new URL('../src/api/aiChatStream.ts', import.meta.url), 'utf8');
const requiredEvents = [
  'message_start',
  'heartbeat',
  'route',
  'reference',
  'chunk',
  'done',
  'error',
];

const missing = requiredEvents.filter((eventName) =>
  !source.includes(`event.name === '${eventName}'`),
);
if (missing.length > 0) {
  throw new Error(`学生端缺少 SSE 事件处理：${missing.join(', ')}`);
}
console.log(`SSE contract OK: ${requiredEvents.join(' -> ')}`);
