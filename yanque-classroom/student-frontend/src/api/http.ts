import axios from 'axios';
import { message } from 'antd';
import { createRequestSignature, serializeQueryParams } from './signature';

interface ApiResponse<T> {
  code: number;
  message: string;
  data: T;
}

const http = axios.create({
  baseURL: '/yq-admin',
  timeout: 15000,
  paramsSerializer: { serialize: serializeQueryParams },
  headers: { 'Content-Type': 'application/json' },
});

const isStudentSignedUrl = (url?: string) => {
  if (!url) return false;
  const path = new URL(url, window.location.origin).pathname;
  return path.startsWith('/student/') && path !== '/student/login';
};

const isPendingPaymentUrl = (url?: string) => {
  if (!url) return false;
  return new URL(url, window.location.origin).pathname.startsWith('/student/pending/');
};

http.interceptors.request.use(async (config) => {
  // 待支付访客和正式学生使用不同凭证，短期缴费 Token 不能访问学习中心。
  const pending = isPendingPaymentUrl(config.url);
  const token = localStorage.getItem(pending ? 'yanque_pending_pay_token' : 'yanque_student_token');
  const secret = localStorage.getItem(pending ? 'yanque_pending_pay_sign_secret' : 'yanque_student_sign_secret');
  if (token) config.headers.set('Authorization', `Bearer ${token}`);

  if (isStudentSignedUrl(config.url) && token && secret) {
    const signed = await createRequestSignature({
      method: config.method,
      url: config.url,
      params: config.params,
      data: config.data,
    }, secret);
    config.headers.set('X-Timestamp', signed.timestamp);
    config.headers.set('X-Nonce', signed.nonce);
    config.headers.set('X-Sign', signed.sign);
    // JSON 请求必须发送参与签名的同一串文本，不能由 Axios 再次序列化。
    if (config.data !== undefined && config.data !== null && typeof config.data !== 'string') {
      config.data = signed.body;
    }
  }
  return config;
});

http.interceptors.response.use(
  (response) => {
    const body = response.data as ApiResponse<unknown>;
    if (body && typeof body.code === 'number' && body.code !== 200) {
      message.error(body.message || '请求失败');
      return Promise.reject(new Error(body.message || '请求失败'));
    }
    // 后端通用分页字段是 list，学生页面统一使用 records。
    if (body?.data && typeof body.data === 'object' && 'list' in body.data && !('records' in body.data)) {
      (body.data as Record<string, unknown>).records = (body.data as Record<string, unknown>).list;
    }
    return body?.data ?? response.data;
  },
  (error) => {
    const code = error?.response?.data?.code;
    if ([401, 11001, 11002, 11003, 12005].includes(code)) {
      localStorage.removeItem('yanque_student_token');
      localStorage.removeItem('yanque_student_sign_secret');
      if (window.location.pathname !== '/login') window.location.assign('/login');
    }
    message.error(error?.response?.data?.message || error.message || '网络异常');
    return Promise.reject(error);
  },
);

export default http;