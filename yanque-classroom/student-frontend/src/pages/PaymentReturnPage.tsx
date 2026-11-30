import { Button, Descriptions, Result, Spin, Typography } from 'antd';
import { useEffect, useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { studentApi } from '../api/student';
import type { PaymentReturnInfo } from '../types/student';

const formatMoney = (value?: number) => `¥${Number(value || 0).toFixed(2)}`;

export default function PaymentReturnPage() {
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const [info, setInfo] = useState<PaymentReturnInfo>();
  const [loading, setLoading] = useState(false);
  const orderNo = searchParams.get('orderNo') || localStorage.getItem('yanque_student_payment_order_no') || '';

  useEffect(() => {
    if (!orderNo) return;
    let stopped = false;
    let timer: number | undefined;
    const load = async () => {
      setLoading(true);
      try {
        const data = await studentApi.paymentReturnInfo(orderNo);
        if (stopped) return;
        setInfo(data);
        // 浏览器返回页不是支付成功依据；回调尚未到达时，每两秒由后端主动核对支付宝状态。
        if (!data.paid) timer = window.setTimeout(load, 2000);
      } finally {
        if (!stopped) setLoading(false);
      }
    };
    void load();
    return () => {
      stopped = true;
      if (timer) window.clearTimeout(timer);
    };
  }, [orderNo]);

  /** 清理支付阶段临时凭证，正式学生账号需要重新登录。 */
  const goLogin = () => {
    localStorage.removeItem('yanque_student_pending_order');
    localStorage.removeItem('yanque_student_payment_order_no');
    localStorage.removeItem('yanque_pending_pay_token');
    localStorage.removeItem('yanque_pending_pay_sign_secret');
    navigate('/login', { replace: true });
  };

  if (!orderNo) {
    return (
      <main className="return-page">
        <Result
          status="warning"
          title="未找到支付订单"
          subTitle="请重新登录后查看待支付订单。"
          extra={<Button type="primary" onClick={goLogin}>返回登录</Button>}
        />
      </main>
    );
  }

  return (
    <main className="return-page">
      <section className="return-shell">
        <div className="return-hero">
          <div>
            <Typography.Text className="success-kicker">{info?.paid ? 'PAYMENT CONFIRMED' : 'VERIFYING PAYMENT'}</Typography.Text>
            <Typography.Title level={2}>{info?.paid ? '支付成功，学生账号已开通' : '正在核对支付宝订单'}</Typography.Title>
            <Typography.Text type="secondary">
              {info?.paid ? '系统已自动创建学生档案，请使用下方默认账号登录。' : '页面会自动查询支付结果，请不要重复支付。'}
            </Typography.Text>
          </div>
          <Button onClick={goLogin}>返回登录</Button>
        </div>

        <div className="return-layout">
          <section className="return-summary">
            <Typography.Title level={4}>支付信息</Typography.Title>
            <Spin spinning={loading}>
              <Descriptions column={1} bordered size="middle">
                <Descriptions.Item label="支付订单号">{info?.orderNo || orderNo}</Descriptions.Item>
                <Descriptions.Item label="学生姓名">{info?.studentName || '-'}</Descriptions.Item>
                <Descriptions.Item label="手机号">{info?.studentPhone || '-'}</Descriptions.Item>
                <Descriptions.Item label="产品内容">{info?.productContent || (info ? `产品ID ${info.productId}` : '-')}</Descriptions.Item>
                <Descriptions.Item label="支付金额">{formatMoney(info?.orderAmount)}</Descriptions.Item>
              </Descriptions>
            </Spin>
          </section>

          <section className="profile-panel account-panel">
            {info?.paid ? (
              <>
                <Typography.Text className="success-kicker">STUDENT ACCOUNT</Typography.Text>
                <Typography.Title level={3}>登录学生中心</Typography.Title>
                <div className="account-credential">
                  <span>登录账号</span>
                  <strong>{info.studentPhone}</strong>
                </div>
                <div className="account-credential">
                  <span>默认密码</span>
                  <strong>{info.studentPhone}</strong>
                </div>
                <div className="password-warning">
                  默认密码仅用于首次登录。进入学生中心后必须设置新密码，且新密码不能继续使用手机号。
                </div>
                <Button type="primary" size="large" block onClick={goLogin}>使用默认密码登录</Button>
              </>
            ) : (
              <Spin spinning tip="等待支付宝确认">
                <div className="payment-pending-panel">
                  <Typography.Title level={3}>订单确认中</Typography.Title>
                  <Typography.Paragraph type="secondary">通常只需要几秒钟。确认成功后，系统会自动创建学生账号。</Typography.Paragraph>
                </div>
              </Spin>
            )}
          </section>
        </div>
      </section>
    </main>
  );
}