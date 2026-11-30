<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { Solar } from 'lunar-javascript'
import { BookOpenCheck, CalendarDays, CalendarPlus, ChevronLeft, ChevronRight, Clock3, Coffee, LoaderCircle, LockKeyhole, MoonStar, Save, Sparkles, UserCog } from 'lucide-vue-next'
import { addTemporaryLesson } from '@/api/teaching'
import { adjustClassSchedule, assignClassStageTeacher, assignClassStageTeachers, generateClassSchedules, getClassOptions, getClassPage, getClassSchedules, getClassStages } from '@/api/class'
import type { ClassOptions, ClassSchedule, ClassScheduleType, ClassStage } from '@/types/class'
import { useToast } from '@/composables/toast'
import '@/styles/teaching.css'

const { show } = useToast()
const options = ref<ClassOptions>({ campuses: [], courses: [], headTeachers: [], teachers: [] })
const classOptions = ref<{ id: number; classPeriod: string }[]>([])
const selectedClassId = ref(0)
const schedules = ref<ClassSchedule[]>([])
const stages = ref<ClassStage[]>([])
const loading = ref(false)
const actionLoading = ref(false)
const monthCursor = ref(new Date(new Date().getFullYear(), new Date().getMonth(), 1))
const selectedDate = ref('')
const generateDate = ref('')
const stageTeachers = reactive<Record<string, number>>({})
const temporary = reactive({ courseContent: '', teacherId: 0 })

/** 仅展示常用节日，避免把纪念日全部塞进课表格造成视觉噪音。 */
const majorFestivals = new Set([
  '元旦节', '元旦', '春节', '元宵节', '清明节', '劳动节',
  '端午节', '中秋节', '国庆节', '重阳节', '除夕',
])

const monthTitle = computed(() => new Intl.DateTimeFormat('zh-CN', { year: 'numeric', month: 'long' }).format(monthCursor.value))
const scheduleMap = computed(() => new Map(schedules.value.map((item) => [item.scheduleDate, item])))
const selectedSchedule = computed(() => scheduleMap.value.get(selectedDate.value))
const selectedFixedRule = computed(() => fixedScheduleRule(selectedDate.value))
const calendarDays = computed(() => {
  const year = monthCursor.value.getFullYear(), month = monthCursor.value.getMonth()
  const firstOffset = (new Date(year, month, 1).getDay() + 6) % 7
  return Array.from({ length: 42 }, (_, index) => {
    const date = new Date(year, month, index - firstOffset + 1)
    const key = localDate(date)
    return { key, day: date.getDate(), current: date.getMonth() === month, festival: festivalName(date), item: scheduleMap.value.get(key) }
  })
})

/** 初始化课表页的班级、讲师选项以及当前班级课表。 */
async function loadBootstrap() {
  try {
    options.value = await getClassOptions()
    const page = await getClassPage({ pageNum: 1, pageSize: 100 })
    classOptions.value = page.list.map(({ id, classPeriod }) => ({ id, classPeriod }))
    if (!selectedClassId.value && classOptions.value.length) selectedClassId.value = classOptions.value[0].id
    await loadSchedule()
  } catch (error) { show(error instanceof Error ? error.message : '课表初始化失败', 'error') }
}

/** 重新读取所选班级的课表和阶段讲师信息。 */
async function loadSchedule() {
  if (!selectedClassId.value) { schedules.value = []; stages.value = []; return }
  loading.value = true
  try {
    ;[schedules.value, stages.value] = await Promise.all([
      getClassSchedules(selectedClassId.value), getClassStages(selectedClassId.value),
    ])
    stages.value.forEach((item) => { stageTeachers[item.stageName] = item.teacherId || 0 })
  } catch (error) { show(error instanceof Error ? error.message : '课表加载失败', 'error') }
  finally { loading.value = false }
}

/** 根据第一天上课日期生成课表；已有课表时必须明确确认覆盖。 */
async function generate() {
  if (!selectedClassId.value || !generateDate.value) return show('请选择班级和第一天上课日期', 'error')
  const overwrite = schedules.value.length ? window.confirm('该班已有课表，确认覆盖吗？') : false
  if (schedules.value.length && !overwrite) return
  actionLoading.value = true
  try { await generateClassSchedules(selectedClassId.value, generateDate.value, overwrite); show('课表已生成', 'success'); await loadSchedule() }
  catch (error) { show(error instanceof Error ? error.message : '课表生成失败', 'error') }
  finally { actionLoading.value = false }
}

/** 为课程阶段统一保存讲师。 */
async function saveStage(stage: ClassStage) {
  const teacherId = Number(stageTeachers[stage.stageName] || 0)
  if (!teacherId) return show('请选择讲师', 'error')
  actionLoading.value = true
  try { await assignClassStageTeacher(selectedClassId.value, stage.stageName, teacherId); show('阶段讲师已保存', 'success'); await loadSchedule() }
  catch (error) { show(error instanceof Error ? error.message : '讲师分配失败', 'error') }
  finally { actionLoading.value = false }
}

/** 一次保存当前班级所有阶段讲师，任何阶段冲突时整批都不会写入。 */
async function saveAllStages() {
  if (!selectedClassId.value || !stages.value.length) return
  const missing = stages.value.filter((stage) => !Number(stageTeachers[stage.stageName] || 0))
  if (missing.length) return show(`请先为以下阶段选择讲师：${missing.map((stage) => stage.stageName).join('、')}`, 'error')
  if (!window.confirm(`确认一次保存 ${stages.value.length} 个课程阶段的讲师分配吗？`)) return
  const assignments = stages.value.map((stage) => ({
    stageName: stage.stageName,
    teacherId: Number(stageTeachers[stage.stageName]),
  }))
  actionLoading.value = true
  try {
    await assignClassStageTeachers(selectedClassId.value, assignments)
    show(`${assignments.length} 个阶段讲师已全部保存`, 'success')
    await loadSchedule()
  } catch (error) { show(error instanceof Error ? error.message : '阶段讲师全部保存失败', 'error') }
  finally { actionLoading.value = false }
}

/** 插入额外课程并顺延原课程；固定自习日和固定休息日不能通过此入口绕过。 */
async function addLesson() {
  if (selectedFixedRule.value) return show(`${selectedFixedRule.value}，整期课表不可调整`, 'error')
  if (!selectedDate.value || !temporary.courseContent.trim() || !temporary.teacherId) return show('请完整填写临时加课信息', 'error')
  if (!window.confirm(`确认在 ${selectedDate.value} 临时加课并顺延原课程吗？`)) return
  actionLoading.value = true
  try { await addTemporaryLesson(selectedClassId.value, selectedDate.value, temporary.courseContent.trim(), temporary.teacherId); temporary.courseContent=''; show('临时课程已插入，后续课程已顺延', 'success'); await loadSchedule() }
  catch (error) { show(error instanceof Error ? error.message : '临时加课失败', 'error') }
  finally { actionLoading.value = false }
}

/**
 * 修改当天状态并由后端动态重排：改为上课会前移，改为自习/休息会后移。
 * 临时加课仍走独立接口，避免把“移动原课程”和“新增课程”混为一谈。
 */
async function changeScheduleType(nextType: ClassScheduleType) {
  const current = selectedSchedule.value
  if (!current || current.classType === nextType) return
  if (selectedFixedRule.value) return show(`${selectedFixedRule.value}，整期课表不可调整`, 'error')

  const nextLabel = typeLabel(nextType)
  let impact = '只修改当天状态，后续课程顺序保持不变'
  if (current.classType === 'CLASS' && nextType !== 'CLASS') {
    impact = '当天原课程及后续课程会整体后移，结课日期相应延后'
  } else if (current.classType !== 'CLASS' && nextType === 'CLASS') {
    impact = '下一节原课程会前移到当天，课程总量不增加，结课日期相应提前'
  }
  if (!window.confirm(`确认把 ${selectedDate.value} 设置为“${nextLabel}”吗？${impact}。`)) return

  actionLoading.value = true
  try {
    const summary = await adjustClassSchedule(selectedClassId.value, selectedDate.value, nextType)
    show(`当天已设为${nextLabel}，当前结课日期：${summary.lastScheduleDate || '请查看课表尾部'}`, 'success')
    await loadSchedule()
  } catch (error) { show(error instanceof Error ? error.message : '当天状态调整失败', 'error') }
  finally { actionLoading.value = false }
}

/** 当前业务硬规则：周四固定自习，周日固定休息，整期都不可人工修改。 */
function fixedScheduleRule(value: string) {
  if (!value) return ''
  const weekday = new Date(`${value}T00:00:00`).getDay()
  if (weekday === 4) return '周四固定自习日'
  if (weekday === 0) return '周日固定休息日'
  return ''
}

/** 同时读取公历、农历节日；清明作为二十四节气单独补充。 */
function festivalName(date: Date) {
  const solar = Solar.fromYmd(date.getFullYear(), date.getMonth() + 1, date.getDate())
  const lunar = solar.getLunar()
  const festival = [...solar.getFestivals(), ...lunar.getFestivals()]
    .find((name) => majorFestivals.has(name))
  if (festival) return festival === '元旦节' ? '元旦' : festival
  return lunar.getJieQi() === '清明' ? '清明节' : ''
}

function shiftMonth(delta: number) { monthCursor.value = new Date(monthCursor.value.getFullYear(), monthCursor.value.getMonth() + delta, 1) }
function localDate(date: Date) { const y=date.getFullYear(),m=String(date.getMonth()+1).padStart(2,'0'),d=String(date.getDate()).padStart(2,'0'); return `${y}-${m}-${d}` }
function typeLabel(type?: ClassSchedule['classType']) { return { CLASS:'上课',SELF_STUDY:'自习',REST:'休息',HOLIDAY:'节假日' }[type || 'REST'] }
onMounted(loadBootstrap)
</script>

<template>
  <div class="teaching-page page-enter">
    <section class="teaching-hero schedule-hero"><div><p class="eyebrow">ACADEMIC CALENDAR / LIVE PLAN</p><h2>课表调度台</h2><p>以班级为坐标查看完整日历，阶段分配讲师，并在任意已有日程上插入临时课程。</p></div><div class="teaching-hero__metric"><CalendarDays :size="28"/><span>当前日程</span><strong>{{ schedules.length }}</strong><small>calendar entries</small></div></section>
    <section class="teaching-toolbar"><label><span>选择班级</span><select v-model.number="selectedClassId" @change="loadSchedule"><option :value="0">请选择班级</option><option v-for="item in classOptions" :key="item.id" :value="item.id">{{ item.classPeriod }}</option></select></label><label><span>第一天上课</span><input v-model="generateDate" type="date" /></label><button class="button teaching-primary" :disabled="actionLoading" @click="generate"><CalendarPlus :size="17"/>{{ schedules.length ? '重新生成课表' : '生成课表' }}</button></section>
    <div class="schedule-layout">
      <section class="calendar-panel"><header><div><p>MONTH OVERVIEW</p><h3>{{ monthTitle }}</h3></div><nav><button @click="shiftMonth(-1)"><ChevronLeft :size="18"/></button><button @click="monthCursor=new Date(new Date().getFullYear(),new Date().getMonth(),1)">本月</button><button @click="shiftMonth(1)"><ChevronRight :size="18"/></button></nav></header><div class="calendar-week"><span v-for="day in ['一','二','三','四','五','六','日']" :key="day">周{{ day }}</span></div><div v-if="loading" class="teaching-loading"><LoaderCircle class="spin"/>正在读取课表…</div><div v-else class="calendar-grid"><button v-for="day in calendarDays" :key="day.key" :data-date="day.key" :class="[{muted:!day.current,active:selectedDate===day.key},day.item?`is-${day.item.classType.toLowerCase()}`:'']" @click="selectedDate=day.key"><div class="calendar-date-head"><b>{{ day.day }}</b><em v-if="day.festival">{{ day.festival }}</em></div><template v-if="day.item"><span>{{ typeLabel(day.item.classType) }}</span><strong>{{ day.item.courseContent }}</strong><small>{{ day.item.teacherName || '讲师待分配' }}</small></template></button></div></section>
      <aside class="schedule-inspector">
        <header><span><Clock3 :size="20"/></span><div><p>DATE INSPECTOR</p><h3>{{ selectedDate || '选择一个日期' }}</h3></div></header>
        <template v-if="selectedSchedule">
          <div class="schedule-detail"><small>{{ typeLabel(selectedSchedule.classType) }} · {{ selectedSchedule.stageName || '临时/非课程阶段' }}</small><strong>{{ selectedSchedule.courseContent }}</strong><p><UserCog :size="15"/>{{ selectedSchedule.teacherName || '尚未分配讲师' }}</p></div>
          <div v-if="selectedFixedRule" class="schedule-rule-lock"><LockKeyhole :size="18"/><div><strong>{{ selectedFixedRule }}</strong><small>这是整期固定规则，不能改为上课，也不能临时加课。</small></div></div>
          <template v-else>
            <div class="day-type-card">
              <p><Clock3 :size="15"/>调整当天状态</p>
              <div class="day-type-options">
                <button :class="{ active: selectedSchedule.classType === 'CLASS' }" :disabled="actionLoading || selectedSchedule.classType === 'CLASS'" @click="changeScheduleType('CLASS')"><BookOpenCheck :size="15"/>上课</button>
                <button :class="{ active: selectedSchedule.classType === 'SELF_STUDY' }" :disabled="actionLoading || selectedSchedule.classType === 'SELF_STUDY'" @click="changeScheduleType('SELF_STUDY')"><Coffee :size="15"/>自习</button>
                <button :class="{ active: selectedSchedule.classType === 'REST' }" :disabled="actionLoading || selectedSchedule.classType === 'REST'" @click="changeScheduleType('REST')"><MoonStar :size="15"/>休息</button>
              </div>
              <small v-if="selectedSchedule.classType === 'CLASS'">改为自习或休息后，当天课程及后续内容会整体后移。</small>
              <small v-else>改为上课会消费下一节原课程并前移；改为自习或休息只改变当天状态。</small>
            </div>
            <div class="temporary-form"><p><Sparkles :size="15"/>额外临时加课</p><textarea v-model="temporary.courseContent" rows="4" maxlength="1000" placeholder="输入额外课程内容"></textarea><select v-model.number="temporary.teacherId"><option :value="0">选择讲师</option><option v-for="teacher in options.teachers" :key="teacher.id" :value="teacher.id">{{ teacher.name }}</option></select><button :disabled="actionLoading" @click="addLesson"><CalendarPlus :size="16"/>插入额外课程并顺延</button><small>这是新增的一节课，原课程总量不减少，所选日期及后续内容会整体顺延。</small></div>
          </template>
        </template>
        <div v-else class="teaching-empty">从左侧日历选择已有课表日期</div>
      </aside>
    </div>
    <section class="stage-board"><header><div><p>STAGE FACULTY</p><h3>阶段讲师分配</h3></div><div class="stage-board__actions"><span>{{ stages.length }} 个教学阶段</span><button :disabled="actionLoading || !stages.length" @click="saveAllStages"><LoaderCircle v-if="actionLoading" class="spin" :size="15"/><Save v-else :size="15"/>全部保存</button></div></header><div class="stage-board__grid"><article v-for="stage in stages" :key="stage.stageName"><span>{{ String(stages.indexOf(stage)+1).padStart(2,'0') }}</span><div><strong>{{ stage.stageName }}</strong><small>{{ stage.firstScheduleDate }} — {{ stage.lastScheduleDate }} · {{ stage.lessonCount }} 课时</small></div><select v-model.number="stageTeachers[stage.stageName]"><option :value="0">选择讲师</option><option v-for="teacher in options.teachers" :key="teacher.id" :value="teacher.id">{{ teacher.name }}</option></select><button :disabled="actionLoading" @click="saveStage(stage)"><Save :size="15"/>保存</button></article></div></section>
  </div>
</template>
