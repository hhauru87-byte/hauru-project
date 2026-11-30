<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue'
import {
  BookOpenCheck, CalendarDays, CalendarPlus, CheckCircle2, CircleAlert, Clock3,
  GraduationCap, LoaderCircle, RefreshCw, Save, ShieldCheck, Sparkles, Trash2,
  UserCog, UsersRound, X,
} from 'lucide-vue-next'
import {
  adjustClassSchedule, assignClassStageTeacher, assignClassStageTeachers, clearClassSchedules, createClassDuty, deleteClassDuty,
  generateClassSchedules, getClassDuties, getClassLecturers, getClassSchedules,
  getClassStages, updateClassDuty,
} from '@/api/class'
import { useToast } from '@/composables/toast'
import type {
  ClassDuty, ClassDutyRequest, ClassDutyType, ClassLecturer, ClassOptions,
  ClassRecord, ClassSchedule, ClassScheduleType, ClassStage,
} from '@/types/class'

const props = defineProps<{ open: boolean; record: ClassRecord | null; options: ClassOptions }>()
const emit = defineEmits<{ close: []; changed: [] }>()
const { show } = useToast()

type TabName = 'team' | 'schedule' | 'duty'
const activeTab = ref<TabName>('team')
const loading = ref(false)
const actionLoading = ref(false)
const lecturers = ref<ClassLecturer[]>([])
const stages = ref<ClassStage[]>([])
const schedules = ref<ClassSchedule[]>([])
const duties = ref<ClassDuty[]>([])
const stageTeachers = reactive<Record<string, number>>({})
const scheduleTypes = reactive<Record<string, ClassScheduleType>>({})
const firstClassDate = ref('')
const editingDutyId = ref<number | null>(null)
const dutyForm = reactive<ClassDutyRequest>({ teacherId: 0, dutyDate: '', dutyType: 'EVENING_STUDY_CLASS', remark: '' })

const assignedLessons = computed(() => schedules.value.filter((item) => item.classType === 'CLASS' && item.teacherId).length)
const classLessons = computed(() => schedules.value.filter((item) => item.classType === 'CLASS').length)
const dutyTime = computed(() => dutyForm.dutyType === 'SELF_STUDY_CLASS' ? '09:00–18:00' : '19:00–21:00')
/** 周四自习和周日休息是整期硬规则，班级工作台也不提供修改入口。 */
function fixedScheduleRule(value: string) {
  const weekday = new Date(`${value}T00:00:00`).getDay()
  if (weekday === 4) return '周四固定自习'
  if (weekday === 0) return '周日固定休息'
  return ''
}

/** 当前规则中周四为自习、周日为休息；节假日继续交由后端配置校验。 */
const firstDateProblem = computed(() => {
  if (!firstClassDate.value) return ''
  const weekday = new Date(`${firstClassDate.value}T00:00:00`).getDay()
  if (weekday === 4) return '周四是自习日，不能作为第一天上课日期'
  if (weekday === 0) return '周日是休息日，不能作为第一天上课日期'
  return ''
})

/** 打开班级工作台时一次加载三类关系，切换页签不再重复请求。 */
watch(() => [props.open, props.record?.id] as const, async () => {
  if (!props.open || !props.record) return
  activeTab.value = 'team'
  resetDutyForm()
  await loadAll()
}, { immediate: true })

async function loadAll() {
  if (!props.record) return
  loading.value = true
  try {
    const [lecturerData, stageData, scheduleData, dutyData] = await Promise.all([
      getClassLecturers(props.record.id), getClassStages(props.record.id),
      getClassSchedules(props.record.id), getClassDuties(props.record.id),
    ])
    lecturers.value = lecturerData
    stages.value = stageData
    schedules.value = scheduleData
    Object.keys(scheduleTypes).forEach((key) => delete scheduleTypes[key])
    scheduleData.forEach((item) => { scheduleTypes[item.scheduleDate] = item.classType })
    duties.value = dutyData
    Object.keys(stageTeachers).forEach((key) => delete stageTeachers[key])
    stageData.forEach((stage) => { stageTeachers[stage.stageName] = stage.teacherId || 0 })
  } catch (error) {
    show(error instanceof Error ? error.message : '班级工作台数据加载失败', 'error')
  } finally {
    loading.value = false
  }
}

/** 给一个阶段统一分配讲师，后端会检查与其它班级的同日冲突。 */
async function saveStageTeacher(stage: ClassStage) {
  if (!props.record) return
  const teacherId = Number(stageTeachers[stage.stageName] || 0)
  if (!teacherId) return show('请先选择讲师', 'error')
  actionLoading.value = true
  try {
    await assignClassStageTeacher(props.record.id, stage.stageName, teacherId)
    show(`「${stage.stageName}」讲师已分配`, 'success')
    await loadAll()
    emit('changed')
  } catch (error) {
    show(error instanceof Error ? error.message : '讲师分配失败', 'error')
  } finally {
    actionLoading.value = false
  }
}

/** 一次提交全部阶段讲师；后端会先完整校验，再在同一事务中统一保存。 */
async function saveAllStageTeachers() {
  if (!props.record || !stages.value.length) return
  const missing = stages.value.filter((stage) => !Number(stageTeachers[stage.stageName] || 0))
  if (missing.length) return show(`请先为以下阶段选择讲师：${missing.map((stage) => stage.stageName).join('、')}`, 'error')
  if (!window.confirm(`确认一次保存 ${stages.value.length} 个课程阶段的讲师分配吗？`)) return
  const assignments = stages.value.map((stage) => ({
    stageName: stage.stageName,
    teacherId: Number(stageTeachers[stage.stageName]),
  }))
  actionLoading.value = true
  try {
    await assignClassStageTeachers(props.record.id, assignments)
    show(`${assignments.length} 个阶段讲师已全部保存`, 'success')
    await loadAll()
    emit('changed')
  } catch (error) {
    show(error instanceof Error ? error.message : '阶段讲师全部保存失败', 'error')
  } finally {
    actionLoading.value = false
  }
}

/** 根据课程大纲生成课表；已有课表时先由用户明确确认覆盖。 */
async function handleGenerate() {
  if (!props.record || !firstClassDate.value) return show('请选择第一天上课日期', 'error')
  if (firstDateProblem.value) return show(firstDateProblem.value, 'error')
  let overwrite = false
  if (schedules.value.length) {
    overwrite = window.confirm('该班级已有课表。覆盖会清除现有讲师分配，确认继续吗？')
    if (!overwrite) return
  }
  actionLoading.value = true
  try {
    const summary = await generateClassSchedules(props.record.id, firstClassDate.value, overwrite)
    show(`课表已生成：${summary.totalCount} 天，${summary.classCount} 个上课日`, 'success')
    await loadAll()
    emit('changed')
  } catch (error) {
    show(error instanceof Error ? error.message : '课表生成失败', 'error')
  } finally {
    actionLoading.value = false
  }
}

/** 修改一天的类型后重新加载完整课表，展示新的结课日期和内容顺序。 */
async function saveScheduleType(item: ClassSchedule) {
  if (!props.record) return
  const fixedRule = fixedScheduleRule(item.scheduleDate)
  if (fixedRule) {
    scheduleTypes[item.scheduleDate] = item.classType
    return show(`${fixedRule}，整期课表不可调整`, 'error')
  }
  const nextType = scheduleTypes[item.scheduleDate]
  if (!nextType || nextType === item.classType) return
  const direction = item.classType === 'CLASS' ? '后移' : nextType === 'CLASS' ? '前移' : '重新整理'
  if (!window.confirm(`确认把 ${item.scheduleDate} 改为“${scheduleLabel(nextType)}”吗？后续课程将自动${direction}。`)) {
    scheduleTypes[item.scheduleDate] = item.classType
    return
  }
  actionLoading.value = true
  try {
    await adjustClassSchedule(props.record.id, item.scheduleDate, nextType)
    show(`课表已调整，后续课程已自动${direction}`, 'success')
    await loadAll()
    emit('changed')
  } catch (error) {
    scheduleTypes[item.scheduleDate] = item.classType
    show(error instanceof Error ? error.message : '课表动态调整失败', 'error')
  } finally {
    actionLoading.value = false
  }
}
async function handleClearSchedules() {
  if (!props.record || !schedules.value.length) return
  if (!window.confirm('确认清空该班级课表吗？阶段讲师分配也会一并清除。')) return
  actionLoading.value = true
  try {
    await clearClassSchedules(props.record.id)
    show('班级课表已清空', 'success')
    await loadAll()
    emit('changed')
  } catch (error) {
    show(error instanceof Error ? error.message : '课表清空失败', 'error')
  } finally {
    actionLoading.value = false
  }
}

function resetDutyForm() {
  editingDutyId.value = null
  Object.assign(dutyForm, { teacherId: 0, dutyDate: '', dutyType: 'EVENING_STUDY_CLASS', remark: '' })
}

function editDuty(item: ClassDuty) {
  editingDutyId.value = item.id
  Object.assign(dutyForm, {
    teacherId: item.teacherId, dutyDate: item.dutyDate,
    dutyType: item.dutyType, remark: item.remark || '',
  })
}

/** 值班时间由类型决定，前端不允许手动输入，防止出现不统一的时间段。 */
async function saveDuty() {
  if (!props.record) return
  if (!dutyForm.teacherId || !dutyForm.dutyDate) return show('请完整选择值班讲师和日期', 'error')
  actionLoading.value = true
  try {
    const payload: ClassDutyRequest = { ...dutyForm, remark: dutyForm.remark?.trim() || undefined }
    if (editingDutyId.value) await updateClassDuty(props.record.id, editingDutyId.value, payload)
    else await createClassDuty(props.record.id, payload)
    show(editingDutyId.value ? '值班安排已修改' : '值班安排已创建', 'success')
    resetDutyForm()
    duties.value = await getClassDuties(props.record.id)
    emit('changed')
  } catch (error) {
    show(error instanceof Error ? error.message : '值班保存失败', 'error')
  } finally {
    actionLoading.value = false
  }
}

async function removeDuty(item: ClassDuty) {
  if (!props.record || !window.confirm(`确认删除 ${item.dutyDate} 的值班安排吗？`)) return
  actionLoading.value = true
  try {
    await deleteClassDuty(props.record.id, item.id)
    duties.value = await getClassDuties(props.record.id)
    if (editingDutyId.value === item.id) resetDutyForm()
    show('值班安排已删除', 'success')
    emit('changed')
  } catch (error) {
    show(error instanceof Error ? error.message : '值班删除失败', 'error')
  } finally {
    actionLoading.value = false
  }
}

function dutyLabel(type: ClassDutyType) {
  return type === 'SELF_STUDY_CLASS' ? '自习日值班' : '班级晚自习'
}

function scheduleLabel(type: ClassSchedule['classType']) {
  return { CLASS: '上课', SELF_STUDY: '自习', REST: '休息', HOLIDAY: '节假日' }[type]
}

function formatDate(value: string | null) {
  if (!value) return '—'
  return new Intl.DateTimeFormat('zh-CN', { month: '2-digit', day: '2-digit', weekday: 'short' }).format(new Date(`${value}T00:00:00`))
}
</script>

<template>
  <Teleport to="body">
    <Transition name="drawer">
      <div v-if="open && record" class="drawer-mask" @mousedown.self="emit('close')">
        <aside class="class-workbench" role="dialog" aria-modal="true" aria-label="班级工作台">
          <header class="class-workbench__header">
            <div class="class-workbench__identity"><span><GraduationCap :size="25" /></span><div><p class="eyebrow">CLASS OPERATIONS</p><h2>{{ record.classPeriod }}</h2><small>{{ record.campusLocation || '未关联校区' }} · {{ record.courseName || '未关联课程' }}</small></div></div>
            <div class="class-workbench__tools"><button class="button button--ghost" type="button" :disabled="loading" @click="loadAll"><RefreshCw :class="{ spin: loading }" :size="16" />刷新</button><button class="icon-button" type="button" aria-label="关闭" @click="emit('close')"><X :size="20" /></button></div>
          </header>

          <nav class="class-tabs">
            <button type="button" :class="{ 'is-active': activeTab === 'team' }" @click="activeTab = 'team'"><UsersRound :size="17" />教学团队<b>{{ stages.length }}</b></button>
            <button type="button" :class="{ 'is-active': activeTab === 'schedule' }" @click="activeTab = 'schedule'"><CalendarDays :size="17" />课表生成<b>{{ schedules.length }}</b></button>
            <button type="button" :class="{ 'is-active': activeTab === 'duty' }" @click="activeTab = 'duty'"><ShieldCheck :size="17" />班级值班<b>{{ duties.length }}</b></button>
          </nav>

          <main class="class-workbench__body">
            <div v-if="loading" class="class-loading"><LoaderCircle class="spin" :size="28" /><span>正在整理班级档案…</span></div>

            <template v-else-if="activeTab === 'team'">
              <section class="class-team-hero">
                <div><p>HEAD TEACHER</p><strong>{{ record.headTeacherName || '未设置班主任' }}</strong><span>班级日常管理责任人</span></div>
                <div><p>LECTURERS</p><strong>{{ lecturers.length }}</strong><span>来自实际课表的授课讲师</span></div>
                <div><p>ASSIGNMENT</p><strong>{{ assignedLessons }} / {{ classLessons }}</strong><span>已分配讲师的上课日</span></div>
              </section>

              <div v-if="!schedules.length" class="class-empty"><CalendarPlus :size="35" /><strong>先生成课表，再分配阶段讲师</strong><span>讲师关系来自实际课表，不额外维护容易失真的班级讲师表。</span><button class="button class-primary" type="button" @click="activeTab = 'schedule'">去生成课表</button></div>
              <section v-else class="class-stage-section">
                <header><div><p>STAGE ASSIGNMENT</p><h3>按课程阶段分配讲师</h3></div><div class="class-stage-header-actions"><span>系统会先检查全部阶段的讲师日期冲突</span><button type="button" :disabled="actionLoading || !stages.length" @click="saveAllStageTeachers"><LoaderCircle v-if="actionLoading" class="spin" :size="15"/><Save v-else :size="15"/>全部保存</button></div></header>
                <div class="class-stage-list">
                  <article v-for="stage in stages" :key="stage.stageName">
                    <div class="class-stage-index">{{ String(stages.indexOf(stage) + 1).padStart(2, '0') }}</div>
                    <div><small>课程阶段</small><strong>{{ stage.stageName }}</strong><span>{{ formatDate(stage.firstScheduleDate) }} — {{ formatDate(stage.lastScheduleDate) }} · {{ stage.lessonCount }} 课时</span></div>
                    <div class="class-stage-status" :class="{ 'is-ready': !stage.mixedAssignment }"><CheckCircle2 v-if="!stage.mixedAssignment" :size="16" /><CircleAlert v-else :size="16" />{{ stage.mixedAssignment ? '待统一分配' : stage.teacherName }}</div>
                    <div class="class-stage-control"><select v-model.number="stageTeachers[stage.stageName]"><option :value="0">选择讲师</option><option v-for="teacher in options.teachers" :key="teacher.id" :value="teacher.id">{{ teacher.name }}{{ teacher.extra ? ` · ${teacher.extra}` : '' }}</option></select><button type="button" :disabled="actionLoading" @click="saveStageTeacher(stage)"><Save :size="15" />保存</button></div>
                  </article>
                </div>
              </section>

              <section v-if="lecturers.length" class="class-lecturer-section"><header><p>ACTUAL TEAM</p><h3>实际授课讲师</h3></header><div><article v-for="teacher in lecturers" :key="teacher.id"><span>{{ teacher.teacherName.slice(0, 1) }}</span><div><strong>{{ teacher.teacherName }}</strong><small>{{ teacher.phone || '未填写手机号' }}</small></div><p>{{ teacher.stageNames || '未识别课程阶段' }}</p><b>{{ teacher.lessonCount }}<i>课时</i></b></article></div></section>
            </template>

            <template v-else-if="activeTab === 'schedule'">
              <section class="class-schedule-builder">
                <div class="class-builder-copy"><span><Sparkles :size="22" /></span><div><p>SCHEDULE ENGINE</p><h3>从课程大纲生成班级课表</h3><small>按 teaching.schedule.rule 自动插入上课、自习、休息和配置节假日；生成的是可供课表管理继续编辑的快照。</small></div></div>
                <label><span>第一天上课日期</span><input v-model="firstClassDate" type="date" /><small v-if="firstDateProblem" class="class-date-error">{{ firstDateProblem }}</small><small v-else>周四自习、周日休息及配置节假日不可作为首日</small></label>
                <button class="button class-primary" type="button" :disabled="actionLoading" @click="handleGenerate"><LoaderCircle v-if="actionLoading" class="spin" :size="16" /><CalendarPlus v-else :size="16" />{{ schedules.length ? '重新生成' : '生成课表' }}</button>
              </section>

              <section v-if="schedules.length" class="class-schedule-summary"><div><small>总日程</small><strong>{{ schedules.length }}</strong></div><div><small>上课日</small><strong>{{ classLessons }}</strong></div><div><small>讲师已分配</small><strong>{{ assignedLessons }}</strong></div><div><small>日期范围</small><strong>{{ formatDate(schedules[0]?.scheduleDate || null) }} — {{ formatDate(schedules[schedules.length - 1]?.scheduleDate || null) }}</strong></div><button type="button" :disabled="actionLoading" @click="handleClearSchedules"><Trash2 :size="15" />清空课表</button></section>

              <div v-if="!schedules.length" class="class-empty"><BookOpenCheck :size="36" /><strong>这个班级还没有课表</strong><span>选择符合上课规则的第一天，系统会动态跳过休息日并依次消耗课程大纲。</span></div>
              <section v-else class="class-schedule-grid"><article v-for="(item, index) in schedules" :key="item.id" :class="`is-${item.classType.toLowerCase()}`"><header><span>{{ formatDate(item.scheduleDate) }}</span><b>{{ scheduleLabel(item.classType) }}</b></header><div><small>DAY {{ String(index + 1).padStart(2, '0') }}</small><strong>{{ item.courseContent }}</strong><p v-if="item.stageName">{{ item.stageName }}</p></div><footer class="class-schedule-card__footer"><span v-if="item.classType === 'CLASS'"><UserCog :size="14" />{{ item.teacherName || '阶段讲师待分配' }}</span><span v-else>修改为上课会自动前移后续内容</span><div v-if="fixedScheduleRule(item.scheduleDate)" class="class-fixed-rule"><ShieldCheck :size="14"/><span>{{ fixedScheduleRule(item.scheduleDate) }} · 不可调整</span></div><div v-else class="class-schedule-adjust"><select v-model="scheduleTypes[item.scheduleDate]" aria-label="调整课表类型"><option value="CLASS">上课</option><option value="SELF_STUDY">自习</option><option value="REST">休息</option><option value="HOLIDAY">节假日</option></select><button type="button" :disabled="actionLoading || scheduleTypes[item.scheduleDate] === item.classType" @click="saveScheduleType(item)"><Save :size="13" />应用</button></div></footer></article></section>
            </template>

            <template v-else>
              <div class="class-duty-layout">
                <section class="class-duty-list"><header><div><p>DUTY ROSTER</p><h3>班级值班安排</h3></div><span>{{ duties.length }} 条记录</span></header><div v-if="!duties.length" class="class-empty class-empty--compact"><ShieldCheck :size="32" /><strong>暂无班级值班</strong><span>右侧可创建晚自习或自习日值班。</span></div><div v-else class="class-duty-cards"><article v-for="item in duties" :key="item.id"><div class="class-duty-date"><strong>{{ item.dutyDate.slice(8) }}</strong><span>{{ item.dutyDate.slice(0, 7) }}</span></div><div><small>{{ dutyLabel(item.dutyType) }} · {{ item.startTime }}–{{ item.endTime }}</small><strong>{{ item.teacherName || `讲师 #${item.teacherId}` }}</strong><p>{{ item.remark || '无补充备注' }}</p></div><div><button type="button" @click="editDuty(item)"><UserCog :size="15" /></button><button class="is-danger" type="button" @click="removeDuty(item)"><Trash2 :size="15" /></button></div></article></div></section>

                <section class="class-duty-composer"><header><span><Clock3 :size="19" /></span><div><p>DUTY EDITOR</p><h3>{{ editingDutyId ? '修改值班' : '创建值班' }}</h3></div></header><label><span>值班类型</span><select v-model="dutyForm.dutyType"><option value="EVENING_STUDY_CLASS">班级晚自习</option><option value="SELF_STUDY_CLASS">自习日值班</option></select><small>固定时间：{{ dutyTime }}</small></label><label><span>值班日期</span><input v-model="dutyForm.dutyDate" type="date" /></label><label><span>值班讲师</span><select v-model.number="dutyForm.teacherId"><option :value="0">请选择讲师</option><option v-for="teacher in options.teachers" :key="teacher.id" :value="teacher.id">{{ teacher.name }}{{ teacher.extra ? ` · ${teacher.extra}` : '' }}</option></select></label><label><span>备注</span><textarea v-model="dutyForm.remark" maxlength="255" rows="4" placeholder="交接事项、巡查范围等"></textarea></label><p v-if="dutyForm.dutyType === 'SELF_STUDY_CLASS'" class="class-duty-tip"><CircleAlert :size="15" />自习日值班只能安排在课表类型为“自习”的日期。</p><footer><button v-if="editingDutyId" class="button button--ghost" type="button" @click="resetDutyForm">取消编辑</button><button class="button class-primary" type="button" :disabled="actionLoading" @click="saveDuty"><LoaderCircle v-if="actionLoading" class="spin" :size="16" /><Save v-else :size="16" />{{ editingDutyId ? '保存修改' : '创建值班' }}</button></footer></section>
              </div>
            </template>
          </main>
        </aside>
      </div>
    </Transition>
  </Teleport>
</template>
