import { Button, Input, InputNumber, Modal, Spin, Tag, Typography, message } from 'antd';
import { useEffect, useMemo, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { studentApi } from '../api/student';
import type { StudentInfo, StudentOrderItem, StudentRefundApplication } from '../types/student';

const refundStatus: Record<string, { label: string; color: string }> = {
  REQUESTED: { label: '待教务审核', color: 'gold' },
  PROCESSING: { label: '退款处理中', color: 'processing' },
  SUCCESS: { label: '退款成功', color: 'success' },
  REJECTED: { label: '申请被驳回', color: 'error' },
  FAIL: { label: '退款失败', color: 'error' },
  CLOSED: { label: '退款关闭', color: 'default' },
};

const money = (value?: number) => `¥${Number(value || 0).toFixed(2)}`;
const time = (value?: string) => value ? new Date(value).toLocaleString('zh-CN', { hour12: false }) : '—';

/** 学生购买记录和买家退款申请页面。 */
export default function StudentOrdersPage() {
  const navigate = useNavigate();
  const student = JSON.parse(localStorage.getItem('yanque_student_info') || '{}') as StudentInfo;
  const [orders, setOrders] = useState<StudentOrderItem[]>([]);
  const [refunds, setRefunds] = useState<StudentRefundApplication[]>([]);
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [selected, setSelected] = useState<StudentOrderItem>();
  const [amount, setAmount] = useState<number>(0);
  const [reason, setReason] = useState('');

  const load = async () => {
    setLoading(true);
    try {
      const [orderRows, refundRows] = await Promise.all([studentApi.orders(), studentApi.refundApplications()]);
      setOrders(orderRows);
      setRefunds(refundRows);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => { void load(); }, []);
  const totalPaid = useMemo(() => orders.reduce((sum, item) => sum + Number(item.orderAmount), 0), [orders]);
  const totalRefunded = useMemo(() => orders.reduce((sum, item) => sum + Number(item.refundedAmount), 0), [orders]);

  const openRefund = (order: StudentOrderItem) => {
    setSelected(order);
    setAmount(Number(order.refundableAmount));
    setReason('');
  };

  const submitRefund = async () => {
    if (!selected) return;
    if (!amount || amount <= 0 || amount > Number(selected.refundableAmount)) {
      message.error('退款金额必须大于 0，且不能超过剩余可退金额');
      return;
    }
    if (!reason.trim()) {
      message.error('请填写退款原因，方便教务老师审核');
      return;
    }
    setSubmitting(true);
    try {
      const refundNo = await studentApi.applyRefund({ paymentOrderNo: selected.orderNo, refundAmount: amount, reason: reason.trim() });
      message.success(`退款申请已提交：${refundNo}`);
      setSelected(undefined);
      await load();
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <main className="orders-page">
      <header className="orders-topbar">
        <button className="orders-brand" onClick={() => navigate('/')}><span>YQ</span><strong>燕雀学生中心</strong></button>
        <div className="orders-top-actions"><span>{student.name || student.phone || '同学'}</span><Button onClick={() => navigate('/')}>返回首页</Button></div>
      </header>

      <section className="orders-hero">
        <div>
          <Typography.Text className="orders-kicker">PURCHASE & REFUND</Typography.Text>
          <Typography.Title level={1}>我的订单</Typography.Title>
          <Typography.Paragraph>购买记录、可退金额与审核进度统一保留，退款结果以支付宝实际处理状态为准。</Typography.Paragraph>
        </div>
        <div className="orders-ledger">
          <div><small>累计支付</small><strong>{money(totalPaid)}</strong></div>
          <div><small>已退款</small><strong>{money(totalRefunded)}</strong></div>
          <div><small>退款申请</small><strong>{refunds.length}</strong></div>
        </div>
      </section>

      {loading ? <div className="orders-loading"><Spin /><span>正在核对订单状态…</span></div> : <>
        <section className="orders-section">
          <div className="orders-section-heading"><div><span>01 / PURCHASES</span><h2>购买记录</h2></div><p>只有支付成功且仍有可退金额的订单可以申请退款</p></div>
          <div className="purchase-list">
            {orders.map((order) => <article className="purchase-card" key={order.orderNo}>
              <div className="purchase-index">课程订单</div>
              <div className="purchase-main">
                <div className="purchase-title-row"><div><small>{order.orderNo}</small><h3>{order.productContent}</h3></div><Tag color="success">支付成功</Tag></div>
                <div className="purchase-facts">
                  <div><span>支付金额</span><strong>{money(order.orderAmount)}</strong></div>
                  <div><span>已退款/处理中</span><strong>{money(order.refundedAmount)}</strong></div>
                  <div><span>剩余可申请</span><strong className="is-accent">{money(order.refundableAmount)}</strong></div>
                  <div><span>支付时间</span><strong>{time(order.paySuccessTime)}</strong></div>
                </div>
              </div>
              <div className="purchase-action">
                <Button type="primary" disabled={!order.canApplyRefund} onClick={() => openRefund(order)}>{Number(order.requestedAmount) > 0 ? '申请审核中' : Number(order.refundableAmount) <= 0 ? '已无可退金额' : '申请退款'}</Button>
                <small>{order.canApplyRefund ? '提交后由管理端审核' : '请查看下方退款记录'}</small>
              </div>
            </article>)}
            {!orders.length && <div className="orders-empty">暂无支付成功的购买订单</div>}
          </div>
        </section>

        <section className="orders-section refund-section">
          <div className="orders-section-heading"><div><span>02 / REFUND TRACKING</span><h2>退款进度</h2></div><Button onClick={() => void load()}>刷新状态</Button></div>
          <div className="refund-timeline">
            {refunds.map((refund) => {
              const meta = refundStatus[refund.status] || { label: refund.status, color: 'default' };
              return <article className="refund-row" key={refund.refundOrderNo}>
                <div className="refund-dot" data-status={refund.status} />
                <div className="refund-copy"><small>{refund.refundOrderNo}</small><h3>{refund.productContent}</h3><p>{refund.reason}</p>{(refund.reviewRemark || refund.failReason) && <blockquote>{refund.reviewRemark || refund.failReason}</blockquote>}</div>
                <div className="refund-amount"><small>申请金额</small><strong>{money(refund.refundAmount)}</strong></div>
                <div className="refund-state"><Tag color={meta.color}>{meta.label}</Tag><small>{time(refund.updatedAt)}</small></div>
              </article>;
            })}
            {!refunds.length && <div className="orders-empty">还没有提交过退款申请</div>}
          </div>
        </section>
      </>}

      <Modal title="提交退款申请" open={Boolean(selected)} onCancel={() => setSelected(undefined)} onOk={() => void submitRefund()} okText="确认提交" cancelText="取消" confirmLoading={submitting} destroyOnClose>
        <div className="refund-modal-summary"><span>{selected?.productContent}</span><strong>最多可退 {money(selected?.refundableAmount)}</strong></div>
        <label className="refund-field"><span>退款金额</span><InputNumber<number> min={0.01} max={Number(selected?.refundableAmount || 0)} precision={2} value={amount} onChange={(value) => setAmount(Number(value || 0))} prefix="¥" /></label>
        <label className="refund-field"><span>退款原因</span><Input.TextArea value={reason} onChange={(event) => setReason(event.target.value)} rows={4} maxLength={200} showCount placeholder="请说明退款原因，提交后等待教务老师审核" /></label>
        <p className="refund-notice">申请提交后不会立即退款；管理端审核通过后，系统才会向支付宝发起退款。</p>
      </Modal>
    </main>
  );
}