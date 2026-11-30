interface SignableRequest {
  method?: string;
  url?: string;
  params?: unknown;
  data?: unknown;
}

type QueryPair = [string, string];

/** 生成与后端一致的 METHOD/PATH/QUERY/BODY_HASH/TIMESTAMP/NONCE 六段签名。 */
export async function createRequestSignature(request: SignableRequest, secret: string) {
  const timestamp = String(Date.now());
  const nonce = createNonce();
  const body = serializeBody(request.data);
  const source = [
    (request.method || 'GET').toUpperCase(),
    normalizePath(request.url),
    canonicalizeRequestQuery(request.url, request.params),
    await sha256Hex(body),
    timestamp,
    nonce,
  ].join('\n');
  return { timestamp, nonce, body, sign: await hmacSha256Hex(source, secret) };
}

/** Axios 也使用规范化后的同一查询字符串，避免签名内容与实际发送内容不同。 */
export function serializeQueryParams(params: unknown) {
  const pairs: QueryPair[] = [];
  appendParams(pairs, params);
  return canonicalizePairs(pairs);
}

function canonicalizeRequestQuery(url: string | undefined, params: unknown) {
  const parsed = new URL(url || '/', 'http://student-sign.local');
  const pairs: QueryPair[] = Array.from(parsed.searchParams.entries());
  appendParams(pairs, params);
  return canonicalizePairs(pairs);
}

function appendParams(pairs: QueryPair[], params: unknown) {
  if (!params || typeof params !== 'object') return;
  Object.entries(params as Record<string, unknown>).forEach(([key, value]) => {
    if (value === undefined) return;
    if (Array.isArray(value)) value.forEach((item) => pairs.push([key, stringifyValue(item)]));
    else pairs.push([key, stringifyValue(value)]);
  });
}

function canonicalizePairs(pairs: QueryPair[]) {
  return pairs.map(([key, value]) => `${encode(key)}=${encode(value)}`).sort().join('&');
}

function stringifyValue(value: unknown) {
  if (value === null) return '';
  if (value instanceof Date) return value.toISOString();
  if (typeof value === 'object') return JSON.stringify(value);
  return String(value);
}

function serializeBody(data: unknown) {
  if (data === undefined || data === null) return '';
  return typeof data === 'string' ? data : JSON.stringify(data) ?? '';
}

function normalizePath(url?: string) {
  // 只签业务路径；Vite/Spring 的 /yq-admin 上下文前缀不参与签名。
  return new URL(url || '/', 'http://student-sign.local').pathname || '/';
}

function encode(value: string) {
  return encodeURIComponent(value).replace(/[!'()*]/g, (char) => `%${char.charCodeAt(0).toString(16).toUpperCase()}`);
}

function createNonce() {
  const bytes = new Uint8Array(16);
  crypto.getRandomValues(bytes);
  return Array.from(bytes, (value) => value.toString(16).padStart(2, '0')).join('');
}

async function sha256Hex(value: string) {
  const digest = await crypto.subtle.digest('SHA-256', new TextEncoder().encode(value));
  return hex(digest);
}

async function hmacSha256Hex(value: string, secret: string) {
  const encoder = new TextEncoder();
  const key = await crypto.subtle.importKey('raw', encoder.encode(secret), { name: 'HMAC', hash: 'SHA-256' }, false, ['sign']);
  return hex(await crypto.subtle.sign('HMAC', key, encoder.encode(value)));
}

function hex(value: ArrayBuffer) {
  return Array.from(new Uint8Array(value), (byte) => byte.toString(16).padStart(2, '0')).join('');
}
