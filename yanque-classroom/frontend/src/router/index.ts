import { createRouter, createWebHistory } from 'vue-router'
import AdminLayout from '@/layouts/AdminLayout.vue'
import LoginView from '@/views/LoginView.vue'
import UserManagementView from '@/views/UserManagementView.vue'
import RoleManagementView from '@/views/RoleManagementView.vue'
import PermissionManagementView from '@/views/PermissionManagementView.vue'
import ConfigManagementView from '@/views/ConfigManagementView.vue'
import PromptManagementView from '@/views/PromptManagementView.vue'
import CampusManagementView from '@/views/CampusManagementView.vue'
import CourseManagementView from '@/views/CourseManagementView.vue'
import ClassManagementView from '@/views/ClassManagementView.vue'
import TeacherScheduleView from '@/views/TeacherScheduleView.vue'
import DutyManagementView from '@/views/DutyManagementView.vue'
import HomeworkManagementView from '@/views/HomeworkManagementView.vue'
import ExamManagementView from '@/views/ExamManagementView.vue'
import OrderManagementView from '@/views/OrderManagementView.vue'
import StudentManagementView from '@/views/StudentManagementView.vue'
import KnowledgeManagementView from '@/views/KnowledgeManagementView.vue'
import KnowledgeSearchView from '@/views/KnowledgeSearchView.vue'
import TextToSqlAnalysisView from '@/views/TextToSqlAnalysisView.vue'
import TextToSqlRunsView from '@/views/TextToSqlRunsView.vue'
import TextToSqlEvalQuestionsView from '@/views/TextToSqlEvalQuestionsView.vue'
import TextToSqlEvalRunsView from '@/views/TextToSqlEvalRunsView.vue'
import NoAccessView from '@/views/NoAccessView.vue'
import { useAccessControl } from '@/composables/access'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/login', name: 'login', component: LoginView, meta: { public: true } },
    {
      path: '/',
      component: AdminLayout,
      redirect: '/system/users',
      children: [
        // 每个页面声明对应 MENU 权限，路由守卫与左侧目录使用同一套编码。
        { path: 'system/roles', name: 'roles', component: RoleManagementView, meta: { title: '角色管理', caption: 'ROLE MANAGEMENT', permissionCode: 'system:role' } },
        { path: 'system/permissions', name: 'permissions', component: PermissionManagementView, meta: { title: '权限管理', caption: 'PERMISSION MANAGEMENT', permissionCode: 'system:permission' } },
        { path: 'system/users', name: 'users', component: UserManagementView, meta: { title: '用户管理', caption: 'USER MANAGEMENT', permissionCode: 'system:user' } },
        { path: 'system/configs', name: 'configs', component: ConfigManagementView, meta: { title: '动态配置', caption: 'RUNTIME CONFIGURATION', permissionCode: 'system:config', description: '维护系统运行参数，保存后立即生效。' } },
        { path: 'campus/campuses', name: 'campus-management', component: CampusManagementView, meta: { title: '校区管理', caption: 'CAMPUS MANAGEMENT', permissionCode: 'campus:campus' } },
        { path: 'campus/courses', name: 'course-management', component: CourseManagementView, meta: { title: '课程管理', caption: 'COURSE MANAGEMENT', permissionCode: 'campus:course' } },
        { path: 'campus/classes', name: 'class-management', component: ClassManagementView, meta: { title: '班级管理', caption: 'CLASS MANAGEMENT', permissionCode: 'campus:class' } },
        { path: 'campus/schedules', name: 'schedule-management', component: () => import('@/views/ScheduleManagementView.vue'), meta: { title: '课表管理', caption: 'SCHEDULE MANAGEMENT', permissionCode: 'campus:schedule', description: '生成班级课表、查看日历、分配老师并支持临时加课。' } },
        { path: 'campus/teacher-schedules', name: 'teacher-schedule', component: TeacherScheduleView, meta: { title: '老师课表', caption: 'TEACHER SCHEDULE', permissionCode: 'campus:teacher-schedule', description: '按时间范围查看老师的上课安排与占用情况。' } },
        { path: 'campus/duties', name: 'duty-management', component: DutyManagementView, meta: { title: '值班管理', caption: 'DUTY MANAGEMENT', permissionCode: 'campus:duty', description: '按日期安排班级值班和校区统一值班。' } },
        { path: 'campus/homework', name: 'homework-management', component: HomeworkManagementView, meta: { title: '作业管理', caption: 'HOMEWORK MANAGEMENT', permissionCode: 'campus:homework', description: '按班级正常上课日发布作业和答案，并通过预签名直传 TOS。' } },
        { path: 'student/management', name: 'student-management', component: StudentManagementView, meta: { title: '学生管理', caption: 'STUDENT OPERATIONS', permissionCode: 'student:management', description: '查看正式学生，按 student.class_id 完成人工分班与账号启停。' } },
        { path: 'order/management', name: 'order-management', component: OrderManagementView, meta: { title: '订单管理', caption: 'PAYMENT OPERATIONS', permissionCode: 'order:management', description: '维护产品、预支付订单、支付宝支付流水与退款。' } },
        { path: 'exam/management', name: 'exam-management', component: ExamManagementView, meta: { title: '考试管理', caption: 'EXAM MANAGEMENT', permissionCode: 'exam:management', description: '维护题库、组卷、安排考试并完成主观题阅卷。' } },
        { path: 'knowledge/management', name: 'knowledge-management', component: KnowledgeManagementView, meta: { title: 'AI知识库', caption: 'KNOWLEDGE MANAGEMENT', permissionCode: 'knowledge:management', description: '管理知识库、上传Markdown并通过LlamaIndex完成向量入库。' } },
        { path: 'knowledge/search', name: 'knowledge-search', component: KnowledgeSearchView, meta: { title: '知识库检索', caption: 'RAG RETRIEVAL LAB', permissionCode: 'knowledge:search', description: '验证向量召回、文档过滤、Rerank 和大模型回答效果。' } },
        { path: 'knowledge/prompts', name: 'prompts', component: PromptManagementView, meta: { title: '提示词管理', caption: 'PROMPT OPERATIONS', permissionCode: 'knowledge:prompt', description: '维护提示词模板、不可变版本以及发布和回滚状态。' } },
        { path: 'text-to-sql/analysis', name: 'text-to-sql-analysis', component: TextToSqlAnalysisView, meta: { title: 'Text-to-SQL 数据分析', caption: 'NATURAL LANGUAGE ANALYTICS', permissionCode: 'text-to-sql:analysis', description: '用自然语言查询订单数据，并查看安全校验后的SQL和分析结果。' } },
        { path: 'text-to-sql/runs', name: 'text-to-sql-runs', component: TextToSqlRunsView, meta: { title: 'Text-to-SQL 运行记录', caption: 'RUN OBSERVABILITY', permissionCode: 'text-to-sql:runs', description: '查看每次数据分析运行、LangGraph步骤和人工反馈。' } },
        { path: 'text-to-sql/eval-questions', name: 'text-to-sql-eval-questions', component: TextToSqlEvalQuestionsView, meta: { title: 'Text-to-SQL 评测样本', caption: 'EVALUATION SAMPLES', permissionCode: 'text-to-sql:eval-questions', description: '维护可重复执行的问题与评测断言。' } },
        { path: 'text-to-sql/eval-runs', name: 'text-to-sql-eval-runs', component: TextToSqlEvalRunsView, meta: { title: 'Text-to-SQL 评测任务', caption: 'EVALUATION RUNS', permissionCode: 'text-to-sql:eval-runs', description: '批量运行评测样本并查看通过率和失败明细。' } },
        { path: 'no-access', name: 'no-access', component: NoAccessView, meta: { title: '暂未授权', caption: 'ACCESS NOT ASSIGNED', skipAccessCheck: true } },
      ],
    },
    { path: '/:pathMatch(.*)*', redirect: '/system/users' },
  ],
})

router.beforeEach(async (to) => {
  const hasToken = Boolean(localStorage.getItem('yq_token'))
  const { ensureAccess, firstAccessiblePath, hasPermission } = useAccessControl()

  if (!to.meta.public && !hasToken) return { name: 'login', query: { redirect: to.fullPath } }
  if (to.name === 'login' && hasToken) {
    try {
      await ensureAccess()
      return firstAccessiblePath() || { name: 'no-access' }
    } catch {
      return { name: 'no-access', query: { reason: 'access-load-failed' } }
    }
  }
  if (to.meta.public || to.meta.skipAccessCheck) return true
  try {
    await ensureAccess()
  } catch {
    return { name: 'no-access', query: { reason: 'access-load-failed' } }
  }
  const permissionCode = String(to.meta.permissionCode || '')
  if (permissionCode && !hasPermission(permissionCode)) return firstAccessiblePath() || { name: 'no-access' }
  return true
})

export default router

