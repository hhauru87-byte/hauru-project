<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import {
  CalendarRange, CircleAlert, LoaderCircle, Save, Search,
  UserRoundCheck, UsersRound,
} from 'lucide-vue-next'
import { assignClassScheduleTeacher, getClassOptions } from '@/api/class'
import { getTeacherScheduleSlots, getTeacherSchedules } from '@/api/teaching'
import type { ClassOption } from '@/types/class'
import type { TeacherSchedule, TeacherScheduleDetail, TeacherScheduleSlot } from '@/types/teaching'
import { useToast } from '@/composables/toast'
import '@/styles/teaching.css'

const { show } = useToast()
const rows = ref<TeacherSchedule[]>([])
const slots = ref<TeacherScheduleSlot[]>([])
const allTeachers = ref<ClassOption[]>([])
const loading = ref(false)
const savingKey = ref('')
const keyword = ref('')
const slotKeyword = ref('')
const assignments = reactive<Record<string, number>>({})
const now = new Date()

/** 默认展示本月，用户可调整，但任意查询窗口最多为 45 个自然日。 */
const range = reactive({
  startDate: localDate(new Date(now.getFullYear(), now.getMonth(), 1)),
  endDate: localDate(new Date(now.getFullYear(), now.getMonth() + 1, 0)),
})

const days = computed(() => {
  const result: string[] = []
  const cursor = new Date(`${range.startDate}T00:00:00`)
  const end = new Date(`${range.endDate}T00:00:00`)
  while (cursor <= end && result.length < 45) {
    result.push(localDate(cursor))
    cursor.setDate(cursor.getDate() + 1)
  }
  return result
})
const busyIds = computed(() => new Set(rows.value.map((item) => item.teacherId)))
const idleTeachers = computed(() => allTeachers.value.filter((item) => !busyIds.value.has(item.id)))
const unassignedCount = computed(() => slots.value.filter((item) => !item.teacherId).length)
const filteredRows = computed(() => {
  const term = keyword.value.trim().toLowerCase()
  return rows.value.filter((item) => !term
    || item.teacherName.toLowerCase().includes(term)
    || item.teacherDetailList.some((detail) => detail.classPeriod.toLowerCase().includes(term)))
})
const filteredSlots = computed(() => {
  const term = slotKeyword.value.trim().toLowerCase()
  return slots.value.filter((item) => !term || [
    item.classPeriod, item.campusLocation, item.courseContent,
    item.stageName || '', item.teacherName || '未分配', item.scheduleDate,
  ].some((value) => value.toLowerCase().includes(term)))
})

interface Segment { key: string; start: number; length: number; detail: TeacherScheduleDetail }

/** 把同一老师连续教授同一班级的日期合并成时间轴课程条。 */
function segments(row: TeacherSchedule): Segment[] {
  const sorted = [...row.teacherDetailList].sort((a, b) => a.teachingDate.localeCompare(b.teachingDate))
  const result: Segment[] = []
  for (const item of sorted) {
    const index = days.value.indexOf(item.teachingDate)
    if (index < 0) continue
    const previous = result[result.length - 1]
    if (previous && previous.detail.classId === item.classId && previous.start + previous.length === index) {
      previous.length++
    } else {
      result.push({ key: `${item.classId}-${item.teachingDate}`, start: index, length: 1, detail: item })
    }
  }
  return result
}

/** 同时刷新上方老师时间轴和下方课程分配槽位，确保保存后立即回显。 */
async function load() {
  if (!validRange()) return
  loading.value = true
  try {
    ;[rows.value, slots.value] = await Promise.all([
      getTeacherSchedules(range.startDate, range.endDate),
      getTeacherScheduleSlots(range.startDate, range.endDate),
    ])
    Object.keys(assignments).forEach((key) => delete assignments[key])
    slots.value.forEach((item) => { assignments[slotKey(item)] = item.teacherId || 0 })
  } catch (error) {
    show(error instanceof Error ? error.message : '老师课表加载失败', 'error')
  } finally {
    loading.value = false
  }
}

/** 给一节确定日期的班级课程分配或改派讲师。 */
async function saveAssignment(slot: TeacherScheduleSlot) {
  const key = slotKey(slot)
  const teacherId = Number(assignments[key] || 0)
  if (!teacherId) return show('请先选择讲师', 'error')
  if (teacherId === slot.teacherId) return
  const teacher = allTeachers.value.find((item) => item.id === teacherId)
  const action = slot.teacherId ? '改派' : '分配'
  if (!window.confirm(`确认将 ${slot.scheduleDate}「${slot.classPeriod}」${action}给${teacher?.name || '所选讲师'}吗？`)) {
    assignments[key] = slot.teacherId || 0
    return
  }
  savingKey.value = key
  try {
    await assignClassScheduleTeacher(slot.classId, slot.scheduleDate, teacherId)
    show(`讲师已${action}，上方本月课表已刷新`, 'success')
    await load()
  } catch (error) {
    assignments[key] = slot.teacherId || 0
    show(error instanceof Error ? error.message : '讲师分配失败', 'error')
  } finally {
    savingKey.value = ''
  }
}

function validRange() {
  const span = (new Date(`${range.endDate}T00:00:00`).getTime()
    - new Date(`${range.startDate}T00:00:00`).getTime()) / 86400000 + 1
  if (span < 1 || span > 45) {
    show('查询范围必须为 1–45 天', 'error')
    return false
  }
  return true
}
function slotKey(slot: TeacherScheduleSlot) { return `${slot.classId}-${slot.scheduleDate}` }
function localDate(date: Date) { const y=date.getFullYear(),m=String(date.getMonth()+1).padStart(2,'0'),d=String(date.getDate()).padStart(2,'0');return `${y}-${m}-${d}` }
function dayLabel(value: string) { return new Intl.DateTimeFormat('zh-CN',{month:'2-digit',day:'2-digit',weekday:'short'}).format(new Date(`${value}T00:00:00`)) }
function compactDate(value: string) { return new Intl.DateTimeFormat('zh-CN',{month:'short',day:'2-digit',weekday:'short'}).format(new Date(`${value}T00:00:00`)) }

onMounted(async () => {
  try {
    allTeachers.value = (await getClassOptions()).teachers
    await load()
  } catch (error) { show(error instanceof Error ? error.message : '教师数据加载失败', 'error') }
})
</script>

<template>
  <div class="teaching-page page-enter">
    <section class="teaching-hero teacher-hero">
      <div><p class="eyebrow">FACULTY OCCUPANCY / 45 DAYS</p><h2>老师课表</h2><p>上方查看本月讲师占用，下方把班级课程分配到具体讲师；保存后时间轴立即回显。</p></div>
      <div class="teacher-stat"><span><UserRoundCheck :size="22"/>有课讲师</span><strong>{{ rows.length }}</strong></div>
      <div class="teacher-stat is-idle"><span><UsersRound :size="22"/>待分配课程</span><strong>{{ unassignedCount }}</strong></div>
    </section>

    <section class="teaching-toolbar">
      <label><span>开始日期</span><input v-model="range.startDate" type="date" /></label>
      <label><span>结束日期</span><input v-model="range.endDate" type="date" /></label>
      <label class="toolbar-search"><span>讲师 / 班级</span><div><Search :size="16"/><input v-model="keyword" placeholder="筛选上方时间轴" /></div></label>
      <button class="button teaching-primary" :disabled="loading" @click="load"><CalendarRange :size="17"/>查询并刷新</button>
    </section>

    <section class="teacher-timeline-card">
      <header><div><p>TEACHING TIMELINE</p><h3>本月讲师占用</h3></div><span>{{ range.startDate }} — {{ range.endDate }} · 最多 45 天</span></header>
      <div v-if="loading" class="teaching-loading"><LoaderCircle class="spin"/>正在聚合老师课表…</div>
      <div v-else-if="!filteredRows.length" class="teaching-empty">当前日期范围没有已分配讲师的课程</div>
      <div v-else class="timeline-scroll"><div class="timeline-board" :style="{minWidth:`${190+days.length*54}px`}">
        <div class="timeline-head" :style="{gridTemplateColumns:`190px repeat(${days.length},54px)`}"><strong>讲师</strong><span v-for="day in days" :key="day">{{ dayLabel(day) }}</span></div>
        <div v-for="teacher in filteredRows" :key="teacher.teacherId" class="timeline-row" :style="{gridTemplateColumns:`190px repeat(${days.length},54px)`}">
          <div class="timeline-teacher"><span>{{ teacher.teacherName.slice(0,1) }}</span><div><strong>{{ teacher.teacherName }}</strong><small>{{ teacher.teacherDetailList.length }} 天有课</small></div></div>
          <i v-for="day in days" :key="day"></i>
          <button v-for="segment in segments(teacher)" :key="segment.key" class="course-segment" :style="{gridColumn:`${segment.start+2} / span ${segment.length}`}" :title="segment.detail.courseContent"><strong>{{ segment.detail.classPeriod }}</strong><small>{{ segment.length }} 天</small></button>
        </div>
      </div></div>
    </section>

    <section class="teacher-assignment-card">
      <header>
        <div><p>COURSE ASSIGNMENT DESK</p><h3>课程讲师分配</h3><span>只展示当前 45 天范围内已生成的“上课”日程；未分配课程优先排列。</span></div>
        <label><Search :size="15"/><input v-model="slotKeyword" placeholder="搜索日期、班级、课程或讲师" /></label>
      </header>
      <div v-if="loading" class="teaching-loading"><LoaderCircle class="spin"/>正在读取可分配课程…</div>
      <div v-else-if="!filteredSlots.length" class="teaching-empty">当前范围没有可分配的上课日程，请先在课表管理生成班级课表</div>
      <div v-else class="teacher-assignment-list">
        <article v-for="slot in filteredSlots" :key="slotKey(slot)" :class="{ 'is-unassigned': !slot.teacherId }">
          <div class="assignment-date"><strong>{{ compactDate(slot.scheduleDate) }}</strong><small>{{ slot.scheduleDate }}</small></div>
          <div class="assignment-course"><small>{{ slot.campusLocation }} · {{ slot.stageName || '临时课程' }}</small><strong>{{ slot.classPeriod }}</strong><p>{{ slot.courseContent }}</p></div>
          <div class="assignment-current"><small>当前讲师</small><strong>{{ slot.teacherName || '尚未分配' }}</strong><span v-if="!slot.teacherId"><CircleAlert :size="13"/>待处理</span></div>
          <div class="assignment-action"><select v-model.number="assignments[slotKey(slot)]" :aria-label="`${slot.scheduleDate} ${slot.classPeriod} 讲师`"><option :value="0">选择讲师</option><option v-for="teacher in allTeachers" :key="teacher.id" :value="teacher.id">{{ teacher.name }}{{ teacher.extra ? ` · ${teacher.extra}` : '' }}</option></select><button :disabled="savingKey === slotKey(slot) || !assignments[slotKey(slot)] || assignments[slotKey(slot)] === slot.teacherId" @click="saveAssignment(slot)"><LoaderCircle v-if="savingKey === slotKey(slot)" class="spin" :size="15"/><Save v-else :size="15"/>{{ slot.teacherId ? '保存改派' : '确认分配' }}</button></div>
        </article>
      </div>
    </section>

    <section class="idle-faculty"><header><div><p>AVAILABLE FACULTY</p><h3>当前范围无课讲师</h3></div><span>由全部讲师减去有课讲师得出</span></header><div><article v-for="teacher in idleTeachers" :key="teacher.id"><span>{{ teacher.name.slice(0,1) }}</span><div><strong>{{ teacher.name }}</strong><small>{{ teacher.extra || '未填写联系方式' }}</small></div><b>AVAILABLE</b></article><p v-if="!idleTeachers.length">暂无空闲讲师</p></div></section>
  </div>
</template>