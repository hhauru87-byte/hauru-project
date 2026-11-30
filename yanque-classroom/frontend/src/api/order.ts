import http, { request } from './http'
import type { OrderProduct, PageResult, PaymentOrder, PrepayOrder, RefundOrder } from '@/types/order'

/** Day05 订单资源接口，金额和状态校验均由后端完成。 */
export const getProducts = () => request<OrderProduct[]>(http.get('/api/products'))
export const createProduct = (data: Omit<OrderProduct, 'id'>) => request<number>(http.post('/api/products', data))
export const updateProduct = (id: number, data: Omit<OrderProduct, 'id'>) => request<void>(http.put(`/api/products/${id}`, data))
export const deleteProduct = (id: number) => request<void>(http.delete(`/api/products/${id}`))
export const getPrepayOrders = (params: Record<string, unknown>) => request<PageResult<PrepayOrder>>(http.get('/api/prepayOrders', { params }))
export const createPrepayOrder = (data: Record<string, unknown>) => request<number>(http.post('/api/prepayOrders', data))
export const updatePrepayOrder = (id: number, data: Record<string, unknown>) => request<void>(http.put(`/api/prepayOrders/${id}`, data))
export const deletePrepayOrder = (id: number) => request<void>(http.delete(`/api/prepayOrders/${id}`))
export const getPaymentOrders = (params: Record<string, unknown>) => request<PageResult<PaymentOrder>>(http.get('/api/orders', { params }))
export const getRefundOrders = (params: Record<string, unknown>) => request<PageResult<RefundOrder>>(http.get('/api/refundOrders', { params }))
export const createRefund = (data: { paymentOrderNo: string; refundAmount: number; reason: string }) => request<string>(http.post('/api/refundOrders/create', data))

/** 审核通过买家申请后调用支付宝退款。 */
export const approveRefund = (refundOrderNo: string) => request<string>(http.post(`/api/refundOrders/${refundOrderNo}/approve`))
/** 驳回买家申请，仅记录审核意见。 */
export const rejectRefund = (refundOrderNo: string, reviewRemark: string) => request<void>(http.post(`/api/refundOrders/${refundOrderNo}/reject`, { reviewRemark }))
