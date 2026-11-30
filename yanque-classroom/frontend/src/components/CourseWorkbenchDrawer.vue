<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue'
import {
  ArrowDown, ArrowUp, BookOpenCheck, Building2, CirclePlus,
  Download, FileCheck2, GraduationCap, LoaderCircle, PencilLine, Phone, RefreshCw,
  Save, Trash2, TriangleAlert, UserRoundCheck, UsersRound, X,
} from 'lucide-vue-next'
import {
  createCourseDetail, deleteCourseDetail, exportCourseSchedule, getCourseClasses,
  getCourseDetails, getCourseTeachers, moveCourseDetail, saveCourseExport, updateCourseDetail,
} from '@/api/course'
import { useToast } from '@/composables/toast'
import CourseHomeworkTemplatePanel from '@/components/CourseHomeworkTemplatePanel.vue'
import type { Course, CourseClass, CourseDetail, CourseDetailRequest, CourseTeacher } from '@/types/course'

const props = defineProps<{ open: boolean; course?: Course | null; initialTab?: 'outline' | 'homework' }>()
const emit = defineEmits<{ close: []; changed: [] }>()
const { show } = useToast()

type WorkbenchTab = 'outline' | 'homework' | 'classes' | 'teachers'
const activeTab = ref<WorkbenchTab>('outline')
const details = ref<CourseDetail[]>([])
const classes = ref<CourseClass[]>([])
const teachers = ref<CourseTeacher[]>([])
const loading = ref(false)
const saving = ref(false)
const exporting = ref(false)
const editingId = ref<number | null>(null)
const form = reactive({ stageName: '', dayNumber: 1, classContent: '' })
const errors = reactive<Record<string, string>>({})
const isOffline = computed(() => props.course?.teachingMode === 'OFFLINE')
const maxPosition = computed(() => Math.max(1, details.value.length + (editingId.value ? 0 : 1)))

/** 打开工作台时并行读取大纲、班级与实际讲师三组关系数据。 */
watch(() => [props.open, props.course?.id] as const, async () => {
  if (!props.open || !props.course) return
  activeTab.value = props.initialTab || 'outline'
  resetForm()
  await loadWorkbench()
}, { immediate: true })

async function loadWorkbench() {
  if (!props.course) return
  loading.value = true
  try {
    const [detailList, classList, teacherList] = await Promise.all([
      getCourseDetails(props.course.id),
      getCourseClasses(props.course.id),
      getCourseTeachers(props.course.id),
    ])
    details.value = detailList
    classes.value = classList
    teachers.value = teacherList
    if (!editingId.value) form.dayNumber = detailList.length + 1
  } catch (error) {
    show(error instanceof Error ? error.message : '课程编排数据加载失败', 'error')
  } finally {
    loading.value = false
  }
}

/** 清空编辑态，新建线下详情时默认追加到末尾。 */
function resetForm() {
  editingId.value = null
  form.stageName = ''
  form.dayNumber = details.value.length + 1
  form.classContent = ''
  Object.keys(errors).forEach((key) => delete errors[key])
}

/** 将指定详情带入编排表单。 */
function editDetail(detail: CourseDetail) {
  editingId.value = detail.id
  form.stageName = detail.stageName
  form.dayNumber = detail.dayNumber || 1
  form.classContent = detail.classContent || ''
  Object.keys(errors).forEach((key) => delete errors[key])
}

/** 保存阶段和内容；dayNumber 由后端事务自动移动其它条目。 */
async function submitDetail() {
  if (!props.course) return
  Object.keys(errors).forEach((key) => delete errors[key])
  const stageName = form.stageName.trim()
  const classContent = form.classContent.trim()
  if (!stageName) errors.stageName = '请输入课程阶段'
  else if (stageName.length > 128) errors.stageName = '课程阶段不能超过 128 个字符'
  if (isOffline.value && (!Number.isInteger(Number(form.dayNumber)) || form.dayNumber < 1 || form.dayNumber > maxPosition.value)) {
    errors.dayNumber = `目标天数必须在 1–${maxPosition.value} 之间`
  }
  if (isOffline.value && !classContent) errors.classContent = '线下课程必须填写上课内容'
  else if (classContent.length > 1000) errors.classContent = '上课内容不能超过 1000 个字符'
  if (Object.keys(errors).length) return

  const payload: CourseDetailRequest = isOffline.value
    ? { stageName, dayNumber: Number(form.dayNumber), classContent }
    : { stageName }
  saving.value = true
  try {
    if (editingId.value) {
      await updateCourseDetail(props.course.id, editingId.value, payload)
      show('课程详情已更新，顺序已自动调整', 'success')
    } else {
      await createCourseDetail(props.course.id, payload)
      show(isOffline.value ? `已插入第 ${form.dayNumber} 天` : '课程阶段已添加', 'success')
    }
    resetForm()
    await loadWorkbench()
    emit('changed')
  } catch (error) {
    show(error instanceof Error ? error.message : '课程详情保存失败', 'error')
  } finally {
    saving.value = false
  }
}

/** 上移或下移一位，所有受影响天数由后端统一重排。 */
async function move(detail: CourseDetail, offset: number) {
  if (!props.course || detail.dayNumber == null) return
  const target = detail.dayNumber + offset
  if (target < 1 || target > details.value.length) return
  try {
    await moveCourseDetail(props.course.id, detail.id, target)
    await loadWorkbench()
    emit('changed')
  } catch (error) {
    show(error instanceof Error ? error.message : '课程顺序调整失败', 'error')
  }
}

/** 删除前由用户确认；进入实际课表的条目会被后端引用保护。 */
async function removeDetail(detail: CourseDetail) {
  if (!props.course || !window.confirm(`确认删除「${detail.stageName}」吗？后续课程日会自动前移。`)) return
  try {
    await deleteCourseDetail(props.course.id, detail.id)
    if (editingId.value === detail.id) resetForm()
    await loadWorkbench()
    emit('changed')
    show('课程详情已删除，后续顺序已补齐', 'success')
  } catch (error) {
    show(error instanceof Error ? error.message : '课程详情删除失败', 'error')
  }
}

/** 从工作台直接导出当前课程的 xlsx 文件。 */
async function handleExport() {
  if (!props.course) return
  exporting.value = true
  try {
    saveCourseExport(await exportCourseSchedule(props.course.id))
    show('课程课表已导出', 'success')
  } catch (error) {
    show(error instanceof Error ? error.message : '课程课表导出失败', 'error')
  } finally {
    exporting.value = false
  }
}

function formatDate(value: string | null) {
  if (!value) return '尚未排课'
  return new Intl.DateTimeFormat('zh-CN', { year: 'numeric', month: '2-digit', day: '2-digit' }).format(new Date(value))
}
</script>

<template>
  <Teleport to="body">
    <Transition name="drawer">
      <div v-if="open && course" class="drawer-mask" @mousedown.self="emit('close')">
        <aside class="course-workbench" role="dialog" aria-modal="true" :aria-label="`${course.courseName}课程编排`">
          <header class="course-workbench__header">
            <div class="course-workbench__identity">
              <span><GraduationCap :size="27" /></span>
              <div><p class="eyebrow">CURRICULUM WORKBENCH</p><h2>{{ course.courseName }}</h2><small>{{ isOffline ? '线下课程 · 按天动态编排' : '线上课程 · 按阶段编排' }}</small></div>
            </div>
            <div class="course-workbench__tools">
              <button class="button button--ghost" type="button" :disabled="exporting" @click="handleExport">
                <LoaderCircle v-if="exporting" class="spin" :size="16" /><Download v-else :size="16" />导出课表
              </button>
              <button class="icon-button" type="button" title="刷新" :disabled="loading" @click="loadWorkbench"><RefreshCw :class="{ spin: loading }" :size="18" /></button>
              <button class="icon-button" type="button" aria-label="关闭" @click="emit('close')"><X :size="20" /></button>
            </div>
          </header>

          <nav class="course-tabs" aria-label="课程资料分类">
            <button type="button" :class="{ 'is-active': activeTab === 'outline' }" @click="activeTab = 'outline'">
              <BookOpenCheck :size="17" />课程大纲 <b>{{ details.length }}</b>
            </button>
            <button type="button" :class="{ 'is-active': activeTab === 'homework' }" @click="activeTab = 'homework'">
              <FileCheck2 :size="17" />作业标准
            </button>
            <button type="button" :class="{ 'is-active': activeTab === 'classes' }" @click="activeTab = 'classes'">
              <Building2 :size="17" />关联班级 <b>{{ classes.length }}</b>
            </button>
            <button type="button" :class="{ 'is-active': activeTab === 'teachers' }" @click="activeTab = 'teachers'">
              <UsersRound :size="17" />授课讲师 <b>{{ teachers.length }}</b>
            </button>
          </nav>

          <main class="course-workbench__body">
            <div v-if="loading" class="course-workbench-loading"><LoaderCircle class="spin" :size="30" /><span>正在整理课程关系…</span></div>

            <template v-else-if="activeTab === 'outline'">
              <div class="course-snapshot-note"><TriangleAlert :size="18" /><p><strong>这里维护的是课程模板。</strong>调整顺序后，已生成的班级课表不会被静默改写；后续在“课表管理”重新生成时才采用新顺序。</p></div>
              <div class="course-outline-layout">
                <section class="course-timeline">
                  <header><div><p>CURRICULUM SEQUENCE</p><h3>{{ isOffline ? '课程日程轴' : '线上课程阶段' }}</h3></div><span>{{ details.length }} 个节点</span></header>
                  <div v-if="!details.length" class="course-workbench-empty"><BookOpenCheck :size="34" /><strong>还没有课程详情</strong><span>使用右侧表单添加第一个课程节点。</span></div>
                  <article v-for="(detail, index) in details" :key="detail.id" class="course-timeline-card" :class="{ 'is-editing': editingId === detail.id }">
                    <div class="course-day-marker"><strong>{{ isOffline ? String(detail.dayNumber).padStart(2, '0') : String(index + 1).padStart(2, '0') }}</strong><span>{{ isOffline ? 'DAY' : 'STAGE' }}</span></div>
                    <div class="course-timeline-card__content"><small>{{ detail.stageName }}</small><p>{{ detail.classContent || '线上阶段不设置按天课程内容' }}</p></div>
                    <div class="course-timeline-card__actions">
                      <button v-if="isOffline" type="button" title="提前一天" :disabled="index === 0" @click="move(detail, -1)"><ArrowUp :size="15" /></button>
                      <button v-if="isOffline" type="button" title="延后一天" :disabled="index === details.length - 1" @click="move(detail, 1)"><ArrowDown :size="15" /></button>
                      <button type="button" title="编辑详情" @click="editDetail(detail)"><PencilLine :size="15" /></button>
                      <button class="is-danger" type="button" title="删除详情" @click="removeDetail(detail)"><Trash2 :size="15" /></button>
                    </div>
                  </article>
                </section>

                <form class="course-composer" @submit.prevent="submitDetail">
                  <header><span><CirclePlus v-if="!editingId" :size="20" /><PencilLine v-else :size="20" /></span><div><p>{{ editingId ? 'EDIT NODE' : 'INSERT NODE' }}</p><h3>{{ editingId ? '修改课程详情' : isOffline ? '插入课程日' : '添加课程阶段' }}</h3></div></header>
                  <label class="field"><span>课程阶段 <b>*</b></span><input v-model="form.stageName" maxlength="128" placeholder="例如：Spring Boot 核心" /><small v-if="errors.stageName" class="field-error">{{ errors.stageName }}</small></label>
                  <label v-if="isOffline" class="field"><span>{{ editingId ? '移动到第几天' : '插入到第几天' }} <b>*</b></span><input v-model.number="form.dayNumber" type="number" min="1" :max="maxPosition" /><small v-if="errors.dayNumber" class="field-error">{{ errors.dayNumber }}</small><small v-else class="field-hint">范围 1–{{ maxPosition }}，后端会自动移动其它课程日。</small></label>
                  <label v-if="isOffline" class="field"><span>上课内容 <b>*</b></span><textarea v-model="form.classContent" maxlength="1000" rows="7" placeholder="填写当天教学主题、练习或项目内容"></textarea><small v-if="errors.classContent" class="field-error">{{ errors.classContent }}</small><small v-else class="field-hint">{{ form.classContent.length }}/1000</small></label>
                  <div class="course-composer__actions"><button v-if="editingId" class="button button--ghost" type="button" @click="resetForm">取消编辑</button><button class="button button--primary course-primary" type="submit" :disabled="saving"><LoaderCircle v-if="saving" class="spin" :size="16" /><Save v-else :size="16" />{{ editingId ? '保存并重排' : '插入课程详情' }}</button></div>
                </form>
              </div>
            </template>

            <section v-else-if="activeTab === 'classes'" class="course-relation-section">
              <header><div><p>CLASS CONNECTIONS</p><h3>使用本课程的班级</h3></div><span>关系来源：sys_class.course_id</span></header>
              <div v-if="!classes.length" class="course-workbench-empty"><Building2 :size="34" /><strong>暂无关联班级</strong><span>在班级管理选择该课程后，这里会自动出现。</span></div>
              <div v-else class="course-class-grid">
                <article v-for="item in classes" :key="item.id"><span class="course-relation-icon"><Building2 :size="22" /></span><div><p>CLASS · {{ String(item.id).padStart(3, '0') }}</p><h4>{{ item.classPeriod }}</h4><dl><div><dt>校区</dt><dd>{{ item.campusLocation || '未找到校区' }}</dd></div><div><dt>班主任</dt><dd>{{ item.headTeacherName || '未找到用户' }}</dd></div><div><dt>已排课</dt><dd>{{ item.scheduleCount }} 天</dd></div><div><dt>日期范围</dt><dd>{{ formatDate(item.firstScheduleDate) }} — {{ formatDate(item.lastScheduleDate) }}</dd></div></dl></div></article>
              </div>
            </section>

            <section v-else-if="activeTab === 'teachers'" class="course-relation-section">
              <header><div><p>TEACHING FACULTY</p><h3>实际授课讲师</h3></div><span>关系来源：sys_class_schedule.teacher_id</span></header>
              <div v-if="!teachers.length" class="course-workbench-empty"><UsersRound :size="34" /><strong>暂无已分配讲师</strong><span>讲师需要在班级实际课表中分配，不直接绑定到课程主表。</span></div>
              <div v-else class="course-teacher-list">
                <article v-for="teacher in teachers" :key="teacher.id"><span class="course-teacher-avatar">{{ teacher.teacherName.slice(0, 1) }}</span><div class="course-teacher-main"><p>LECTURER · {{ String(teacher.id).padStart(3, '0') }}</p><h4>{{ teacher.teacherName }}</h4><span v-if="teacher.phone"><Phone :size="13" />{{ teacher.phone }}</span></div><div><small>授课班级</small><p>{{ teacher.classPeriods || '—' }}</p></div><div><small>承担阶段</small><p>{{ teacher.stageNames || '—' }}</p></div><div class="course-lesson-count"><UserRoundCheck :size="17" /><strong>{{ teacher.lessonCount }}</strong><span>节课</span></div></article>
              </div>
            </section>

            <CourseHomeworkTemplatePanel v-else :course="course" :details="details" />
          </main>
        </aside>
      </div>
    </Transition>
  </Teleport>
</template>
