import axios, { AxiosError } from 'axios'
import type { ApiResponse } from '@/types/api'
import { createRequestSignature, serializeQueryParams } from './signature'

export class ApiError extends Error {
  constructor(message: string, public readonly code?: number) {
    super(message)
    this.name = 'ApiError'
  }
}

const http = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '/yq-admin',
  timeout: 15_000,
  paramsSerializer: { serialize: serializeQueryParams },
  headers: { 'Content-Type': 'application/json' },
})

http.interceptors.request.use(async (config) => {
  const token = localStorage.getItem('yq_token')
  const signSecret = localStorage.getItem('yq_sign_secret')
  const isLoginRequest = config.url?.endsWith('/login')

  if (!token || isLoginRequest) return config

  if (!signSecret) {
    localStorage.removeItem('yq_token')
    localStorage.removeItem('yq_sign_secret')
    if (window.location.pathname !== '/login') window.location.assign('/login')
    throw new ApiError('请求签名密钥缺失，请重新登录', 12005)
  }

  const signedRequest = createRequestSignature({
    method: config.method,
    url: config.url,
    params: config.params,
    data: config.data,
  }, signSecret)

  config.headers.Authorization = `Bearer ${token}`
  config.headers['X-Timestamp'] = signedRequest.timestamp
  config.headers['X-Nonce'] = signedRequest.nonce
  config.headers['X-Sign'] = signedRequest.sign

  if (config.data !== undefined && config.data !== null && typeof config.data !== 'string') {
    config.data = signedRequest.body
  }

  return config
})

http.interceptors.response.use(
  (response) => response,
  (error: AxiosError<ApiResponse<unknown>>) => {
    const message = error.response?.data?.message
      || (error.code === 'ECONNABORTED' ? '请求超时，请稍后重试' : '网络连接失败，请检查后端服务')
    return Promise.reject(new ApiError(message, error.response?.data?.code))
  },
)

export async function request<T>(promise: Promise<{ data: ApiResponse<T> }>): Promise<T> {
  const response = await promise
  const result = response.data

  if (result.code !== 200) {
    if ([401, 11001, 11002, 11003, 12005].includes(result.code)) {
      localStorage.removeItem('yq_token')
      localStorage.removeItem('yq_sign_secret')
      if (window.location.pathname !== '/login') window.location.assign('/login')
    }
    throw new ApiError(result.message || '请求处理失败', result.code)
  }

  return result.data
}

export default http
