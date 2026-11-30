import { sha256 } from 'js-sha256'

interface SignableRequest {
  method?: string
  url?: string
  params?: unknown
  data?: unknown
}

export interface SignedRequest {
  timestamp: string
  nonce: string
  sign: string
  body: string
}

type QueryPair = [string, string]

/**
 * 生成与后端完全一致的签名原文：
 * METHOD、PATH、QUERY、BODY_SHA256、TIMESTAMP、NONCE。
 */
export function createRequestSignature(
  request: SignableRequest,
  secret: string,
): SignedRequest {
  const timestamp = Date.now().toString()
  const nonce = createNonce()
  const body = serializeRequestBody(request.data)
  const canonicalText = [
    (request.method || 'GET').toUpperCase(),
    normalizePath(request.url),
    canonicalizeRequestQuery(request.url, request.params),
    sha256(body),
    timestamp,
    nonce,
  ].join('\n')

  return {
    timestamp,
    nonce,
    sign: sha256.hmac(secret, canonicalText),
    body,
  }
}

/**
 * Axios 使用同一套规则序列化查询参数，避免“发送内容”和“签名内容”不一致。
 */
export function serializeQueryParams(params: unknown): string {
  const pairs: QueryPair[] = []
  appendParams(pairs, params)
  return canonicalizePairs(pairs)
}

function canonicalizeRequestQuery(url: string | undefined, params: unknown): string {
  const parsedUrl = new URL(url || '/', 'http://request-sign.local')
  const pairs: QueryPair[] = Array.from(parsedUrl.searchParams.entries())
  appendParams(pairs, params)
  return canonicalizePairs(pairs)
}

function appendParams(pairs: QueryPair[], params: unknown) {
  if (!params) return

  if (params instanceof URLSearchParams) {
    params.forEach((value, key) => pairs.push([key, value]))
    return
  }

  if (typeof params !== 'object') return

  Object.entries(params as Record<string, unknown>).forEach(([key, value]) => {
    if (value === undefined) return
    if (Array.isArray(value)) {
      value.forEach((item) => pairs.push([key, stringifyQueryValue(item)]))
      return
    }
    pairs.push([key, stringifyQueryValue(value)])
  })
}

function canonicalizePairs(pairs: QueryPair[]): string {
  return pairs
    .map(([key, value]) => `${rfc3986Encode(key)}=${rfc3986Encode(value)}`)
    .sort()
    .join('&')
}

function stringifyQueryValue(value: unknown): string {
  if (value === null) return ''
  if (value instanceof Date) return value.toISOString()
  if (typeof value === 'object') return JSON.stringify(value)
  return String(value)
}

function serializeRequestBody(data: unknown): string {
  if (data === undefined || data === null) return ''
  if (typeof data === 'string') return data
  return JSON.stringify(data) ?? ''
}

function normalizePath(url: string | undefined): string {
  return new URL(url || '/', 'http://request-sign.local').pathname || '/'
}

function rfc3986Encode(value: string): string {
  return encodeURIComponent(value).replace(
    /[!'()*]/g,
    (character) => `%${character.charCodeAt(0).toString(16).toUpperCase()}`,
  )
}

function createNonce(): string {
  const bytes = new Uint8Array(16)
  crypto.getRandomValues(bytes)
  return Array.from(bytes, (value) => value.toString(16).padStart(2, '0')).join('')
}
