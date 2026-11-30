import {
  BookOpen, BrainCircuit, Building2, CalendarDays, ClipboardCheck, CreditCard, Database, GraduationCap,
  FileCode2, FlaskConical, History, KeyRound, ListChecks, NotebookPen, ScanSearch, School, ScrollText, ShieldCheck, SlidersHorizontal, Trophy, UserRoundSearch, UsersRound,
} from 'lucide-vue-next'
import type { Component } from 'vue'

export interface AdminMenuItem { label: string; caption: string; path: string; permissionCode: string; icon: Component }
export interface AdminMenuGroup { key: string; label: string; caption: string; permissionCode: string; icon: Component; accent?: 'campus'; items: AdminMenuItem[] }

/** 权限编码到前端路由的唯一菜单映射。 */
export const adminMenuGroups: AdminMenuGroup[] = [
  {
    key: 'system', label: '系统管理', caption: 'SYSTEM', permissionCode: 'system', icon: ScrollText,
    items: [
      { label: '角色管理', caption: 'Roles', path: '/system/roles', permissionCode: 'system:role', icon: UsersRound },
      { label: '权限管理', caption: 'Permissions', path: '/system/permissions', permissionCode: 'system:permission', icon: KeyRound },
      { label: '用户管理', caption: 'Users', path: '/system/users', permissionCode: 'system:user', icon: ShieldCheck },
      { label: '动态配置', caption: 'Runtime Config', path: '/system/configs', permissionCode: 'system:config', icon: SlidersHorizontal },
    ],
  },
  {
    key: 'campus', label: '校区管理', caption: 'CAMPUS', permissionCode: 'campus', icon: School, accent: 'campus',
    items: [
      { label: '校区管理', caption: 'Campuses', path: '/campus/campuses', permissionCode: 'campus:campus', icon: Building2 },
      { label: '课程管理', caption: 'Courses', path: '/campus/courses', permissionCode: 'campus:course', icon: BookOpen },
      { label: '班级管理', caption: 'Classes', path: '/campus/classes', permissionCode: 'campus:class', icon: GraduationCap },
      { label: '课表管理', caption: 'Schedules', path: '/campus/schedules', permissionCode: 'campus:schedule', icon: CalendarDays },
      { label: '老师课表', caption: 'Teacher Plans', path: '/campus/teacher-schedules', permissionCode: 'campus:teacher-schedule', icon: School },
      { label: '值班管理', caption: 'Duty Roster', path: '/campus/duties', permissionCode: 'campus:duty', icon: ClipboardCheck },
      { label: '作业管理', caption: 'Homework', path: '/campus/homework', permissionCode: 'campus:homework', icon: NotebookPen },
    ],
  },
  { key: 'student', label: '学生管理', caption: 'STUDENTS', permissionCode: 'student', icon: UserRoundSearch, items: [{ label: '学生档案', caption: 'Student Records', path: '/student/management', permissionCode: 'student:management', icon: UserRoundSearch }] },
  { key: 'order', label: '订单管理', caption: 'PAYMENTS', permissionCode: 'order', icon: CreditCard, items: [{ label: '订单工作台', caption: 'Order Desk', path: '/order/management', permissionCode: 'order:management', icon: CreditCard }] },
  {
    key: 'knowledge', label: 'AI知识库', caption: 'KNOWLEDGE', permissionCode: 'knowledge', icon: BrainCircuit,
    items: [
      { label: '知识库管理', caption: 'Knowledge Bases', path: '/knowledge/management', permissionCode: 'knowledge:management', icon: BrainCircuit },
      { label: '知识库检索', caption: 'Retrieval Lab', path: '/knowledge/search', permissionCode: 'knowledge:search', icon: ScanSearch },
      { label: '提示词管理', caption: 'Prompt Ops', path: '/knowledge/prompts', permissionCode: 'knowledge:prompt', icon: FileCode2 },
    ],
  },
  {
    key: 'text-to-sql', label: 'Text-to-SQL', caption: 'DATA AI', permissionCode: 'text-to-sql', icon: Database,
    items: [
      { label: '数据分析', caption: 'Data Analytics', path: '/text-to-sql/analysis', permissionCode: 'text-to-sql:analysis', icon: Database },
      { label: '运行记录', caption: 'Run History', path: '/text-to-sql/runs', permissionCode: 'text-to-sql:runs', icon: History },
      { label: '评测样本', caption: 'Eval Samples', path: '/text-to-sql/eval-questions', permissionCode: 'text-to-sql:eval-questions', icon: ListChecks },
      { label: '评测任务', caption: 'Eval Runs', path: '/text-to-sql/eval-runs', permissionCode: 'text-to-sql:eval-runs', icon: FlaskConical },
    ],
  },
  { key: 'exam', label: '考试管理', caption: 'EXAM', permissionCode: 'exam', icon: Trophy, items: [{ label: '考试工作台', caption: 'Assessments', path: '/exam/management', permissionCode: 'exam:management', icon: ClipboardCheck }] },
]

