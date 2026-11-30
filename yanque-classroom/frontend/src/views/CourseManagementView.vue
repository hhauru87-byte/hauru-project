<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import {
  BookCopy, BookOpenCheck, CalendarRange, ChevronLeft, ChevronRight, ChevronsLeft,
  ChevronsRight, CirclePlus, Cloud, Download, ExternalLink, FileCheck2, GraduationCap,
  Layers3, LoaderCircle, MapPin, PencilLine, RefreshCw, Search, Trash2,
  UsersRound, X,
} from 'lucide-vue-next'
import {
  createCourse, deleteCourse, exportCourseSchedule, getCourseById, getCoursePage,
  saveCourseExport, updateCourse,
} from '@/api/course'
import { useToast } from '@/composables/toast'
import CourseFormDrawer from '@/components/CourseFormDrawer.vue'
import CourseWorkbenchDrawer from '@/components/CourseWorkbenchDrawer.vue'
import ConfirmDialog from '@/components/ConfirmDialog.vue'
import type { Course, CourseCreateRequest, CourseQuery, CourseUpdateRequest } from '@/types/course'

const { show } = useToast()
const courses = ref<Course[]>([])
const total = ref(0)
const loading = ref(false)
const submitLoading = ref(false)
const deleteLoading = ref(false)
const exportingId = ref<number | null>(null)
const formOpen = ref(false)
const formMode = ref<'create' | 'edit'>('create')
const currentCourse = ref<Course | null>(null)
const workbenchCourse = ref<Course | null>(null)
const workbenchTab = ref<'outline' | 'homework'>('outline')
const deleteTarget = ref<Course | null>(null)

const filters = reactive({ keyword: '', teachingMode: '' as '' | 'ONLINE' | 'OFFLINE' })
const query = reactive<CourseQuery>({ pageNum: 1, pageSize: 10 })
const pageCount = computed(() => Math.max(1, Math.ceil(total.value / query.pageSize)))
const pageStart = computed(() => total.value ? (query.pageNum - 1) * query.pageSize + 1 : 0)
const pageEnd = computed(() => Math.min(query.pageNum * query.pageSize, total.value))
const outlineNodes = computed(() => courses.value.reduce((sum, item) => sum + Number(item.detailCount || 0), 0))
const relatedClasses = computed(() => courses.value.reduce((sum, item) => sum + Number(item.classCount || 0), 0))
const lecturers = computed(() => courses.value.reduce((sum, item) => sum + Number(item.teacherCount || 0), 0))

/** 获取课程分页列表，筛选参数为空时不发送无意义的空字符串。 */
async function fetchCourses() {
  loading.value = true
  try {
    const result = await getCoursePage(query)
    courses.value = result.list
    total.value = result.total
    if (query.pageNum > pageCount.value) {
      query.pageNum = pageCount.value
      await fetchCourses()
    }
  } catch (error) {
    show(error instanceof Error ? error.message : '课程列表加载失败', 'error')
  } finally {
    loading.value = false
  }
}

function searchCourses() {
  query.pageNum = 1
  query.keyword = filters.keyword.trim() || undefined
  query.teachingMode = filters.teachingMode || undefined
  fetchCourses()
}

function resetFilters() {
  filters.keyword = ''
  filters.teachingMode = ''
  Object.assign(query, { pageNum: 1, keyword: undefined, teachingMode: undefined })
  fetchCourses()
}

function openCreate() {
  currentCourse.value = null
  formMode.value = 'create'
  formOpen.value = true
}

/** 编辑和编排前都重新查询主表详情，保证统计及模式为数据库最新值。 */
async function readLatest(course: Course) {
  try {
    return await getCourseById(course.id)
  } catch (error) {
    show(error instanceof Error ? error.message : '课程详情加载失败', 'error')
    return null
  }
}

async function openEdit(course: Course) {
  const latest = await readLatest(course)
  if (!latest) return
  currentCourse.value = latest
  formMode.value = 'edit'
  formOpen.value = true
}

async function openWorkbench(course: Course, tab: 'outline' | 'homework' = 'outline') {
  workbenchTab.value = tab
  const latest = await readLatest(course)
  if (latest) workbenchCourse.value = latest
}

/** 根据抽屉模式调用课程新增或修改接口。 */
async function handleSubmit(payload: CourseCreateRequest | CourseUpdateRequest) {
  submitLoading.value = true
  try {
    if (formMode.value === 'create') {
      await createCourse(payload as CourseCreateRequest)
      query.pageNum = 1
      show('课程创建成功，可以继续编排课程详情', 'success')
    } else if (currentCourse.value) {
      await updateCourse(currentCourse.value.id, payload as CourseUpdateRequest)
      show('课程资料已更新', 'success')
    }
    formOpen.value = false
    await fetchCourses()
  } catch (error) {
    show(error instanceof Error ? error.message : '课程保存失败', 'error')
  } finally {
    submitLoading.value = false
  }
}

/** 删除受班级和实际课表引用保护，成功后处理分页回退。 */
async function handleDelete() {
  if (!deleteTarget.value) return
  deleteLoading.value = true
  try {
    await deleteCourse(deleteTarget.value.id)
    show(`课程「${deleteTarget.value.courseName}」已删除`, 'success')
    deleteTarget.value = null
    if (courses.value.length === 1 && query.pageNum > 1) query.pageNum--
    await fetchCourses()
  } catch (error) {
    show(error instanceof Error ? error.message : '课程删除失败', 'error')
  } finally {
    deleteLoading.value = false
  }
}

/** 请求后端生成完整 xlsx，并使用响应文件名保存到浏览器下载目录。 */
async function handleExport(course: Course) {
  exportingId.value = course.id
  try {
    saveCourseExport(await exportCourseSchedule(course.id))
    show(`「${course.courseName}」课表已导出`, 'success')
  } catch (error) {
    show(error instanceof Error ? error.message : '课表导出失败', 'error')
  } finally {
    exportingId.value = null
  }
}

async function refreshAfterOutlineChanged() {
  await fetchCourses()
  if (workbenchCourse.value) {
    const latest = await readLatest(workbenchCourse.value)
    if (latest) workbenchCourse.value = latest
  }
}

function goToPage(page: number) {
  if (page < 1 || page > pageCount.value || page === query.pageNum) return
  query.pageNum = page
  fetchCourses()
}

function changePageSize(event: Event) {
  query.pageSize = Number((event.target as HTMLSelectElement).value)
  query.pageNum = 1
  fetchCourses()
}

function isWebUrl(value: string) {
  return /^https?:\/\//i.test(value)
}

function formatDate(value: string | null) {
  if (!value) return '—'
  return new Intl.DateTimeFormat('zh-CN', { year: 'numeric', month: '2-digit', day: '2-digit' }).format(new Date(value))
}

onMounted(fetchCourses)
</script>

<template>
  <div class="user-page course-page page-enter">
    <section class="course-overview">
      <div class="course-overview__intro">
        <p class="eyebrow">CURRICULUM / COURSE LIBRARY</p>
        <h2>课程中枢</h2>
        <p>从课程模板出发，动态编排每一天的教学内容，并追踪采用该课程的班级与实际讲师。</p>
      </div>
      <div class="course-metric course-metric--primary"><BookCopy :size="27" /><div><span>课程总数</span><strong>{{ total }}</strong></div></div>
      <div class="course-metric"><Layers3 :size="25" /><div><span>本页大纲节点</span><strong>{{ outlineNodes }}</strong></div></div>
      <div class="course-metric"><UsersRound :size="25" /><div><span>班级 / 讲师</span><strong>{{ relatedClasses }} <i>/</i> {{ lecturers }}</strong></div></div>
    </section>

    <section class="filter-panel course-filter">
      <div class="filter-fields">
        <label><span>课程关键词</span><div><Search :size="16" /><input v-model="filters.keyword" placeholder="搜索课程名称或资料路径" @keyup.enter="searchCourses" /></div></label>
        <label><span>授课方式</span><div><select v-model="filters.teachingMode"><option value="">全部方式</option><option value="OFFLINE">线下课程</option><option value="ONLINE">线上课程</option></select></div></label>
      </div>
      <div class="filter-actions"><button class="button button--ghost" type="button" @click="resetFilters"><X :size="16" />重置</button><button class="button button--dark" type="button" @click="searchCourses"><Search :size="16" />查询课程</button></div>
    </section>

    <section class="data-panel course-data-panel">
      <header class="data-panel__header">
        <div><h3>课程列表</h3><span>课程主资料与实际使用情况</span></div>
        <div class="data-panel__actions"><button class="icon-button" type="button" title="刷新" :disabled="loading" @click="fetchCourses"><RefreshCw :class="{ spin: loading }" :size="18" /></button><button class="button button--primary course-primary" type="button" @click="openCreate"><CirclePlus :size="17" />新增课程</button></div>
      </header>

      <div class="table-scroll">
        <table class="system-table course-table">
          <thead><tr><th>课程</th><th>授课方式</th><th>计划周期</th><th>课程大纲</th><th>使用关系</th><th>资料路径</th><th>更新时间</th><th class="align-right">操作</th></tr></thead>
          <tbody>
            <tr v-if="loading" v-for="index in 5" :key="`course-skeleton-${index}`" class="skeleton-row"><td colspan="8"><span></span></td></tr>
            <tr v-else-if="!courses.length"><td colspan="8"><div class="empty-state course-empty"><GraduationCap :size="36" /><strong>没有找到课程</strong><span>调整筛选条件，或新增第一套课程模板。</span></div></td></tr>
            <tr v-for="course in loading ? [] : courses" :key="course.id">
              <td><button class="course-name-cell" type="button" @click="openWorkbench(course)"><span><GraduationCap :size="20" /></span><div><strong>{{ course.courseName }}</strong><small>COURSE · {{ String(course.id).padStart(3, '0') }}</small></div></button></td>
              <td><span class="course-mode" :class="`course-mode--${course.teachingMode.toLowerCase()}`"><Cloud v-if="course.teachingMode === 'ONLINE'" :size="14" /><MapPin v-else :size="14" />{{ course.teachingMode === 'ONLINE' ? '线上' : '线下' }}</span></td>
              <td><div class="course-days"><strong>{{ course.courseDays }}</strong><span>天计划</span></div></td>
              <td><button class="course-count-link" type="button" @click="openWorkbench(course)"><BookOpenCheck :size="16" /><strong>{{ course.detailCount }}</strong><span>个节点</span></button></td>
              <td><div class="course-relations"><span><b>{{ course.classCount }}</b> 班级</span><i></i><span><b>{{ course.teacherCount }}</b> 讲师</span></div></td>
              <td><a v-if="isWebUrl(course.materialPath)" class="course-material" :href="course.materialPath" target="_blank" rel="noreferrer" :title="course.materialPath">{{ course.materialPath }}<ExternalLink :size="13" /></a><span v-else class="course-material" :title="course.materialPath">{{ course.materialPath }}</span></td>
              <td><span class="date-cell">{{ formatDate(course.updatedAt) }}</span></td>
              <td class="align-right"><div class="row-actions course-row-actions"><button type="button" title="编排课程详情" @click="openWorkbench(course)"><CalendarRange :size="16" /></button><button type="button" title="作业标准" @click="openWorkbench(course, 'homework')"><FileCheck2 :size="16" /></button><button type="button" title="导出课表" :disabled="exportingId === course.id" @click="handleExport(course)"><LoaderCircle v-if="exportingId === course.id" class="spin" :size="16" /><Download v-else :size="16" /></button><button type="button" title="编辑课程" @click="openEdit(course)"><PencilLine :size="16" /></button><button class="is-danger" type="button" title="删除课程" @click="deleteTarget = course"><Trash2 :size="16" /></button></div></td>
            </tr>
          </tbody>
        </table>
      </div>

      <footer class="pagination"><div><span>显示 {{ pageStart }}–{{ pageEnd }}，共 {{ total }} 条</span><select :value="query.pageSize" @change="changePageSize"><option :value="10">10 条/页</option><option :value="20">20 条/页</option><option :value="50">50 条/页</option></select></div><nav aria-label="分页"><button type="button" :disabled="query.pageNum === 1" @click="goToPage(1)"><ChevronsLeft :size="17" /></button><button type="button" :disabled="query.pageNum === 1" @click="goToPage(query.pageNum - 1)"><ChevronLeft :size="17" /></button><span><b>{{ query.pageNum }}</b> / {{ pageCount }}</span><button type="button" :disabled="query.pageNum >= pageCount" @click="goToPage(query.pageNum + 1)"><ChevronRight :size="17" /></button><button type="button" :disabled="query.pageNum >= pageCount" @click="goToPage(pageCount)"><ChevronsRight :size="17" /></button></nav></footer>
    </section>

    <CourseFormDrawer :open="formOpen" :mode="formMode" :course="currentCourse" :loading="submitLoading" @close="formOpen = false" @submit="handleSubmit" />
    <CourseWorkbenchDrawer :open="Boolean(workbenchCourse)" :course="workbenchCourse" :initial-tab="workbenchTab" @close="workbenchCourse = null" @changed="refreshAfterOutlineChanged" />
    <ConfirmDialog :open="Boolean(deleteTarget)" title="确认删除该课程？" :description="deleteTarget ? `课程「${deleteTarget.courseName}」及其未使用的大纲将被永久删除。若已有班级或实际课表引用，系统会拒绝本次操作。` : ''" :loading="deleteLoading" @cancel="deleteTarget = null" @confirm="handleDelete" />
  </div>
</template>
