<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { Building2, GraduationCap, Search, ShieldCheck, UserCheck, UserRoundSearch, UsersRound, X } from 'lucide-vue-next'
import { assignStudentClass, getAdminStudents, getStudentClassOptions, setStudentStatus } from '@/api/studentAdmin'
import { useToast } from '@/composables/toast'
import type { AdminStudent, StudentClassOption } from '@/types/studentAdmin'

const { show } = useToast()
const students = ref<AdminStudent[]>([]), classes = ref<StudentClassOption[]>([]), total = ref(0), loading = ref(false)
const keyword = ref(''), status = ref(''), assignmentStatus = ref('UNASSIGNED')
const selected = ref<AdminStudent | null>(null), selectedClassId = ref(''), modalLoading = ref(false)
const assignedCount = computed(() => students.value.filter(item => item.assignmentStatus === 'ASSIGNED').length)
const unassignedCount = computed(() => students.value.filter(item => item.assignmentStatus === 'UNASSIGNED').length)
const modeName = (value: string) => value === 'ONLINE' ? '线上' : '线下'
const formatDate = (value?: string) => value ? new Intl.DateTimeFormat('zh-CN', { dateStyle: 'medium' }).format(new Date(value)) : '尚未生成课表'
function errorMessage(error: unknown, fallback: string) { show(error instanceof Error ? error.message : fallback, 'error') }

/** 默认筛选待分班学生，也可切换查看全部或已分班。 */
async function refresh() {
  loading.value = true
  try {
    const page = await getAdminStudents({ pageNum: 1, pageSize: 100, keyword: keyword.value || undefined,
      status: status.value || undefined, assignmentStatus: assignmentStatus.value || undefined })
    students.value = page.list; total.value = page.total
  } catch (error) { errorMessage(error, '学生档案加载失败') } finally { loading.value = false }
}
async function openAssignment(student: AdminStudent) {
  selected.value = student; selectedClassId.value = student.classId ? String(student.classId) : ''; modalLoading.value = true
  try { classes.value = await getStudentClassOptions(student.id) }
  catch (error) { errorMessage(error, '可选班级加载失败') } finally { modalLoading.value = false }
}
async function saveAssignment() {
  if (!selected.value || !selectedClassId.value) return show('请选择目标班级', 'error')
  try { await assignStudentClass(selected.value.id, Number(selectedClassId.value)); show('学生班级已更新', 'success'); selected.value = null; await refresh() }
  catch (error) { errorMessage(error, '分班失败') }
}
async function removeAssignment(student: AdminStudent) {
  if (!confirm(`确认解除 ${student.studentName} 与 ${student.classPeriod} 的班级关系？`)) return
  try { await assignStudentClass(student.id, null); show('已调整为待分班', 'success'); await refresh() }
  catch (error) { errorMessage(error, '解除分班失败') }
}
async function toggleStatus(student: AdminStudent) {
  const next = student.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE'
  if (!confirm(`确认${next === 'ACTIVE' ? '启用' : '停用'}学生 ${student.studentName}？`)) return
  try { await setStudentStatus(student.id, next); show('学生账号状态已更新', 'success'); await refresh() }
  catch (error) { errorMessage(error, '账号状态更新失败') }
}
onMounted(refresh)
</script>

<template>
  <div class="student-page">
    <section class="hero">
      <div><p>STUDENT OPERATIONS</p><h1>学生档案与分班</h1><span>支付完成并完善资料后进入这里；班级关系写入 student.class_id。</span></div>
      <div class="hero-stats"><article><UsersRound/><b>{{ total }}</b><small>筛选结果</small></article><article><UserRoundSearch/><b>{{ unassignedCount }}</b><small>当前页待分班</small></article><article><UserCheck/><b>{{ assignedCount }}</b><small>当前页已分班</small></article></div>
    </section>
    <section class="filters">
      <label class="search"><Search :size="18"/><input v-model="keyword" placeholder="搜索学号、姓名或手机号" @keyup.enter="refresh"/></label>
      <select v-model="assignmentStatus" @change="refresh"><option value="">全部分班状态</option><option value="UNASSIGNED">待分班</option><option value="ASSIGNED">已分班</option></select>
      <select v-model="status" @change="refresh"><option value="">全部账号状态</option><option value="ACTIVE">正常启用</option><option value="INACTIVE">账号停用</option></select>
      <button class="query" @click="refresh">查询学生</button>
    </section>
    <section class="student-list">
      <header><div><h2>{{ assignmentStatus === 'UNASSIGNED' ? '待分班学生' : assignmentStatus === 'ASSIGNED' ? '已分班学生' : '全部正式学生' }}</h2><p>支付但尚未完善资料的人不会出现在此列表</p></div><span>{{ total }} RECORDS</span></header>
      <div v-if="loading" class="empty">正在读取学生档案…</div>
      <div v-else-if="!students.length" class="empty"><UserCheck :size="38"/><b>当前条件下没有学生</b><span>可以调整筛选条件后重新查询</span></div>
      <article v-for="student in students" v-else :key="student.id" class="student-row">
        <div class="avatar">{{ student.studentName.slice(0,1) }}</div>
        <div class="identity"><b>{{ student.studentName }}</b><span>{{ student.studentNo }} · {{ student.studentPhone }}</span></div>
        <div class="profile"><small>学习背景</small><b>{{ student.school }}</b><span>{{ student.gradeYear }}届 · {{ student.education }} · {{ student.major || '专业未填写' }}</span></div>
        <div class="class-info" :class="{pending:student.assignmentStatus==='UNASSIGNED'}"><small>{{ student.assignmentStatus==='UNASSIGNED'?'分班状态':'当前班级' }}</small><b>{{ student.classPeriod || '待分班' }}</b><span>{{ student.courseName ? `${student.courseName} · ${student.campusLocation || '校区未设置'}` : `${modeName(student.teachingMode)}授课` }}</span></div>
        <span class="account" :data-status="student.status"><ShieldCheck :size="15"/>{{ student.status==='ACTIVE'?'正常':'停用' }}</span>
        <div class="row-actions"><button class="assign" @click="openAssignment(student)"><GraduationCap :size="16"/>{{ student.classId?'调整班级':'分配班级' }}</button><button v-if="student.classId" @click="removeAssignment(student)">解除</button><button @click="toggleStatus(student)">{{ student.status==='ACTIVE'?'停用':'启用' }}</button></div>
      </article>
    </section>
    <div v-if="selected" class="overlay" @click.self="selected=null"><section class="drawer"><header><div class="drawer-icon"><GraduationCap/></div><div><small>CLASS ASSIGNMENT</small><h2>为 {{ selected.studentName }} 分配班级</h2><p>{{ modeName(selected.teachingMode) }}学生 · 只显示授课方式匹配的班级</p></div><button @click="selected=null"><X/></button></header>
      <div class="drawer-body"><label>选择目标班级<select v-model="selectedClassId"><option value="">请选择班级</option><option v-for="item in classes" :key="item.classId" :value="String(item.classId)">{{ item.classPeriod }} · {{ item.courseName }} · 当前 {{ item.currentStudentCount }} 人</option></select></label>
        <div v-if="modalLoading" class="empty">正在查询匹配班级…</div><div v-else class="class-cards"><article v-for="item in classes" :key="item.classId" :class="{selected:selectedClassId===String(item.classId)}" @click="selectedClassId=String(item.classId)"><Building2/><div><b>{{ item.classPeriod }}</b><span>{{ item.courseName }} · {{ item.campusLocation }}</span><small>{{ formatDate(item.firstScheduleDate) }}</small></div><strong>{{ item.currentStudentCount }}<small>人</small></strong></article><div v-if="!classes.length" class="empty">没有授课方式匹配的班级，请先在班级管理中创建班级</div></div>
      </div><footer><button @click="selected=null">取消</button><button class="primary" :disabled="!selectedClassId" @click="saveAssignment">确认分班</button></footer></section></div>
  </div>
</template>

<style scoped>
.student-page{min-height:100%;padding:34px;background:#f4f1e9;color:#173c36}.hero{min-height:220px;padding:38px 42px;border-radius:25px;background:linear-gradient(120deg,#103d35 0%,#176354 70%,#c96a39 140%);color:white;display:flex;align-items:center;justify-content:space-between;box-shadow:0 20px 50px #183f3428}.hero p{font:700 11px serif;letter-spacing:.2em;color:#7cd0be}.hero h1{font:600 38px serif;margin:10px 0}.hero>div>span{color:#c2d9d3}.hero-stats{display:flex;gap:12px}.hero-stats article{min-width:116px;background:#ffffff12;border:1px solid #ffffff22;border-radius:16px;padding:16px;display:grid;gap:5px}.hero-stats svg{color:#89d4c4}.hero-stats b{font:600 26px serif}.hero-stats small{color:#c1d6d1}.filters{margin:22px 0;background:#fffdf9;border:1px solid #dcdfd9;border-radius:17px;padding:18px;display:flex;gap:12px;box-shadow:0 10px 30px #243d3315}.search{flex:1;display:flex;align-items:center;gap:9px;border:1px solid #d5ddd8;border-radius:11px;padding:0 13px}.search input,.filters select{border:0;background:transparent;outline:0;padding:12px;font:inherit}.filters select{border:1px solid #d5ddd8;border-radius:11px;min-width:170px}.filters button,.row-actions button,.drawer button{border:1px solid #d4dbd7;background:#fff;border-radius:10px;padding:10px 14px;cursor:pointer;color:#34534e}.filters .query,.primary,.assign{background:#143f37!important;color:#fff!important;border-color:#143f37!important}.student-list{background:#fffdf9;border:1px solid #dcdfd9;border-radius:21px;overflow:hidden;box-shadow:0 14px 38px #263c331c}.student-list>header{padding:23px 26px;display:flex;justify-content:space-between;align-items:center;border-bottom:1px solid #e4e6e1}.student-list h2{margin:0;font:600 23px serif}.student-list p{margin:5px 0 0;color:#8a9591}.student-list>header>span{font-size:11px;letter-spacing:.15em;color:#168a76}.student-row{display:grid;grid-template-columns:52px 1.1fr 1.5fr 1.35fr auto auto;gap:17px;align-items:center;padding:18px 24px;border-top:1px solid #e8e9e5}.avatar{width:46px;height:46px;border-radius:50%;background:#e3f2ed;color:#087c69;display:grid;place-items:center;font:600 20px serif}.identity,.profile,.class-info{display:grid;gap:4px}.identity span,.profile span,.class-info span,.profile small,.class-info small{color:#89938f;font-size:12px}.class-info{border-left:2px solid #3ea38f;padding-left:14px}.class-info.pending{border-color:#d08a4c}.class-info.pending b{color:#b4612d}.account{display:flex;align-items:center;gap:6px;background:#e5f4ed;color:#08735f;border-radius:99px;padding:7px 10px;font-size:12px}.account[data-status=INACTIVE]{background:#f7e7e2;color:#a84a37}.row-actions{display:flex;gap:6px}.empty{min-height:180px;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:9px;color:#97a19d}.overlay{position:fixed;inset:0;background:#092f2988;backdrop-filter:blur(5px);display:flex;justify-content:flex-end;z-index:50}.drawer{width:min(640px,100vw);height:100%;background:#fbfaf5;display:flex;flex-direction:column;box-shadow:-25px 0 70px #092f2940}.drawer header{padding:25px;display:grid;grid-template-columns:auto 1fr auto;gap:15px;align-items:start;border-bottom:1px solid #dfe2dd}.drawer-icon{width:48px;height:48px;border-radius:14px;background:#178976;color:#fff;display:grid;place-items:center}.drawer h2{margin:4px 0;font:600 25px serif}.drawer header small{color:#178976;letter-spacing:.14em}.drawer header p{margin:0;color:#89938f}.drawer header button{padding:8px}.drawer-body{padding:24px;overflow:auto;flex:1}.drawer-body>label{display:grid;gap:8px}.drawer select{padding:13px;border:1px solid #ccd7d1;border-radius:11px;background:#fff}.class-cards{display:grid;gap:11px;margin-top:20px}.class-cards article{border:1px solid #d7ddd9;border-radius:14px;padding:16px;display:grid;grid-template-columns:auto 1fr auto;gap:13px;align-items:center;cursor:pointer;background:#fff}.class-cards article.selected{border-color:#178976;background:#edf7f3;box-shadow:0 0 0 2px #17897620}.class-cards article>svg{color:#178976}.class-cards div{display:grid;gap:4px}.class-cards span,.class-cards small{color:#89938f;font-size:12px}.class-cards strong{font:600 24px serif;color:#c76838}.drawer footer{padding:20px 25px;border-top:1px solid #dfe2dd;display:flex;justify-content:flex-end;gap:10px}@media(max-width:1000px){.student-page{padding:16px}.hero{padding:28px}.hero-stats{display:none}.filters{flex-wrap:wrap}.student-row{grid-template-columns:48px 1fr auto}.profile,.class-info{grid-column:2/-1}.row-actions{grid-column:2/-1}}
</style>
