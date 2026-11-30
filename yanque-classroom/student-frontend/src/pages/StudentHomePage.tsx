import { Button, Form, Input, Modal, Progress, Space, Tag, Typography, message } from 'antd';
import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { studentApi } from '../api/student';
import type { StudentDashboard, StudentInfo } from '../types/student';

interface PasswordFormValues {
  oldPassword: string;
  newPassword: string;
  confirmPassword: string;
}

export default function StudentHomePage() {
  const navigate = useNavigate();
  const student = JSON.parse(localStorage.getItem('yanque_student_info') || '{}') as StudentInfo;
  const [dashboard, setDashboard] = useState<StudentDashboard>();
  const [passwordForm] = Form.useForm<PasswordFormValues>();
  const [passwordOpen, setPasswordOpen] = useState(Boolean(student.mustChangePassword));
  const [passwordSubmitting, setPasswordSubmitting] = useState(false);
  const mustChangePassword = Boolean(student.mustChangePassword);

  useEffect(() => {
    void studentApi.dashboard().then(setDashboard);
  }, []);

  const logout = () => {
    localStorage.removeItem('yanque_student_token');
    localStorage.removeItem('yanque_student_sign_secret');
    localStorage.removeItem('yanque_student_info');
    navigate('/login', { replace: true });
  };

  /** 保存新密码并同步本地首次改密状态，避免刷新页面后重复弹窗。 */
  const submitPassword = async () => {
    const values = await passwordForm.validateFields();
    if (values.newPassword !== values.confirmPassword) {
      message.error('两次输入的新密码不一致');
      return;
    }
    setPasswordSubmitting(true);
    try {
      await studentApi.changePassword(values);
      const updatedStudent = { ...student, mustChangePassword: false };
      localStorage.setItem('yanque_student_info', JSON.stringify(updatedStudent));
      student.mustChangePassword = false;
      setPasswordOpen(false);
      passwordForm.resetFields();
      message.success('密码修改成功');
    } finally {
      setPasswordSubmitting(false);
    }
  };
  const displayName = student.name || student.phone || '同学';
  const today = new Intl.DateTimeFormat('zh-CN', {
    month: 'long',
    day: 'numeric',
    weekday: 'long',
  }).format(new Date());

  return (
    <main className="student-home">
      <header className="home-topbar">
        <div className="home-topbar-left">
          <div className="brand-lockup home-brand">
            <span className="brand-mark">YQ</span>
            <span>YanQue Student</span>
          </div>
          <Button type="text" className="home-nav-link" onClick={() => { window.location.href = '/orders'; }}>
            <span className="home-nav-badge is-order">单</span>
            <span>我的订单</span>
          </Button>
          <Button type="text" className="home-nav-link" onClick={() => { window.location.href = '/homeworks'; }}>
            <span className="home-nav-badge">作</span>
            <span>我的作业</span>
          </Button>
          <Button type="text" className="home-nav-link" onClick={() => { window.location.href = '/learning-plan'; }}>
            <span className="home-nav-badge is-plan">学</span>
            <span>学习计划</span>
          </Button>
          <Button type="text" className="home-nav-link" onClick={() => { window.location.href = '/exams'; }}>
            <span className="home-nav-badge is-exam">考</span>
            <span>我的考试</span>
          </Button>
          <Button type="text" className="home-nav-link" onClick={() => { window.location.href = '/ai-chat'; }}>
            <span className="home-nav-badge is-ai">AI</span>
            <span>AI问答</span>
          </Button>
          <Button type="text" className="home-nav-link" onClick={() => { window.location.href = '/mock-interview'; }}>
            <span className="home-nav-badge is-interview">面</span>
            <span>模拟面试</span>
          </Button>
          <Button type="text" className="home-nav-link" onClick={() => { window.location.href = '/interview-review'; }}>
            <span className="home-nav-badge is-review">复</span>
            <span>面试复盘</span>
          </Button>
        </div>
        <Space size={12} className="home-topbar-actions">
          <Button onClick={logout}>退出登录</Button>
        </Space>
      </header>

      <section className="home-hero">
        <div className="home-hero-copy">
          <Typography.Text className="home-kicker">{today}</Typography.Text>
          <Typography.Title level={1}>{displayName}，欢迎回来</Typography.Title>
          <Typography.Paragraph>课程、班级、作业与考试会和管理端实时同步，重要学习事项集中展示在这里。</Typography.Paragraph>
          <Space size={12} wrap>
            <Button size="large" onClick={() => setPasswordOpen(true)}>修改密码</Button>
          </Space>
        </div>
        <div className="home-hero-panel">
          <Typography.Text type="secondary">当前状态</Typography.Text>
          <div className="home-status">已注册</div>
          <Tag color="green">资料完整</Tag>
        </div>
      </section>

      <section className="home-metrics">
        <div className="metric-item">
          <Typography.Text type="secondary">已购课程</Typography.Text>
          <strong>{dashboard?.courseId ? 1 : 0}</strong>
        </div>
        <div className="metric-item">
          <Typography.Text type="secondary">学习进度</Typography.Text>
          <strong>{dashboard?.learningProgress ?? 0}%</strong>
        </div>
        <div className="metric-item">
          <Typography.Text type="secondary">待办事项</Typography.Text>
          <strong>{(dashboard?.pendingHomeworks ?? 0) + (dashboard?.upcomingExams ?? 0)}</strong>
        </div>
        <div className="metric-item">
          <Typography.Text type="secondary">班主任通知</Typography.Text>
          <strong>{dashboard?.upcomingExams ?? 0}</strong>
        </div>
      </section>

      <div className="home-grid">
        <section className="home-section course-section">
          <div className="section-heading">
            <div>
              <Typography.Title level={4}>我的课程</Typography.Title>
              <Typography.Text type="secondary">课程开通后，会在这里同步学习内容和上课安排。</Typography.Text>
            </div>
            <Tag color="blue">进行中</Tag>
          </div>

          <div className="course-card">
            <div>
              <Typography.Title level={3}>{dashboard?.courseName || '待分配课程'}</Typography.Title>
              <Typography.Text type="secondary">{dashboard?.classId ? '课程与管理端班级信息已同步。' : '基础资料已提交，等待教务老师分班。'}</Typography.Text>
            </div>
            <Progress percent={dashboard?.learningProgress ?? 0} showInfo={false} strokeColor="#1677ff" />
            <div className="course-meta">
              <span>上课方式：{dashboard?.teachingMode || '待分配'}</span>
              <span>班级：{dashboard?.classPeriod || '待分班'}</span>
              <span>学习阶段：{dashboard?.learningPlan?.todayStageName || '入学准备'}</span>
            </div>
          </div>
        </section>

        <aside className="home-section profile-card">
          <Typography.Title level={4}>个人资料</Typography.Title>
          <div className="profile-line">
            <span>姓名</span>
            <strong>{dashboard?.studentName || student.name || '-'}</strong>
          </div>
          <div className="profile-line">
            <span>手机号</span>
            <strong>{dashboard?.studentPhone || student.phone || '-'}</strong>
          </div>
          <div className="profile-line">
            <span>账号状态</span>
            <Tag color="green">正常</Tag>
          </div>
        </aside>

        <section className="home-section timeline-section">
          <Typography.Title level={4}>入学流程</Typography.Title>
          <div className="step-list">
            <div className="step-item done">
              <span />
              <div>
                <strong>完成支付</strong>
                <Typography.Text type="secondary">订单支付已提交并完成资料登记。</Typography.Text>
              </div>
            </div>
            <div className="step-item active">
              <span />
              <div>
                <strong>教务分班</strong>
                <Typography.Text type="secondary">老师确认后，会同步班级和上课安排。</Typography.Text>
              </div>
            </div>
            <div className="step-item">
              <span />
              <div>
                <strong>开始学习</strong>
                <Typography.Text type="secondary">进入课程后可查看课表、作业和学习记录。</Typography.Text>
              </div>
            </div>
          </div>
        </section>

        <section className="home-section actions-section">
          <Typography.Title level={4}>快捷入口</Typography.Title>
          <div className="action-list">
            <Button block onClick={() => { window.location.href = '/learning-plan'; }}>学习计划</Button>
            <Button block onClick={() => { window.location.href = '/homeworks'; }}>我的作业</Button>
            <Button block type="primary" onClick={() => { window.location.href = '/exams'; }}>我的考试</Button>
            <Button block onClick={() => { window.location.href = '/orders'; }}>我的订单 / 退款</Button>
            <Button block onClick={() => { window.location.href = '/ai-chat'; }}>AI 学习助手</Button>
            <Button block type="primary" onClick={() => { window.location.href = '/mock-interview'; }}>模拟面试</Button>
            <Button block onClick={() => { window.location.href = '/interview-review'; }}>面试复盘</Button>
          </div>
        </section>
      </div>
      <Modal
        title={mustChangePassword ? '首次登录，请修改默认密码' : '修改登录密码'}
        open={passwordOpen}
        confirmLoading={passwordSubmitting}
        okText="保存新密码"
        cancelText="取消"
        closable={!mustChangePassword}
        maskClosable={!mustChangePassword}
        keyboard={!mustChangePassword}
        cancelButtonProps={mustChangePassword ? { style: { display: 'none' } } : undefined}
        onCancel={() => setPasswordOpen(false)}
        onOk={() => void submitPassword()}
      >
        {mustChangePassword && (
          <Typography.Paragraph type="warning">
            当前默认密码是报名手机号。为了账号安全，修改完成后才能继续正常使用学生中心。
          </Typography.Paragraph>
        )}
        <Form form={passwordForm} layout="vertical" requiredMark={false}>
          <Form.Item name="oldPassword" label="原密码" rules={[{ required: true, message: '请输入原密码' }]}>
            <Input.Password autoComplete="current-password" placeholder="首次登录请输入报名手机号" />
          </Form.Item>
          <Form.Item
            name="newPassword"
            label="新密码"
            rules={[{ required: true, message: '请输入新密码' }, { min: 6, max: 32, message: '密码长度必须为6到32位' }]}
          >
            <Input.Password autoComplete="new-password" placeholder="不能继续使用手机号" />
          </Form.Item>
          <Form.Item name="confirmPassword" label="确认新密码" rules={[{ required: true, message: '请再次输入新密码' }]}>
            <Input.Password autoComplete="new-password" placeholder="请再次输入新密码" />
          </Form.Item>
        </Form>
      </Modal>    </main>
  );
}
