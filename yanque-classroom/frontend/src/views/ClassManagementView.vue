<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import {
  BookOpen, CalendarCheck2, ChevronLeft, ChevronRight, ChevronsLeft, ChevronsRight,
  CirclePlus, GraduationCap, MapPinned, PencilLine, RefreshCw, Search, ShieldCheck,
  Trash2, UserRoundCheck, UsersRound, X,
} from 'lucide-vue-next'
import { createClass, deleteClass, getClassById, getClassOptions, getClassPage, updateClass } from '@/api/class'
import ClassFormDrawer from '@/components/ClassFormDrawer.vue'
import ClassWorkbenchDrawer from '@/components/ClassWorkbenchDrawer.vue'
import ConfirmDialog from '@/components/ConfirmDialog.vue'
import { useToast } from '@/composables/toast'
import type { ClassOptions, ClassQuery, ClassRecord, ClassSaveRequest } from '@/types/class'

const { show } = useToast()
const records = ref<ClassRecord[]>([])
const total = ref(0)
const loading = ref(false)
const submitLoading = ref(false)
const deleteLoading = ref(false)
const options = ref<ClassOptions>({ campuses: [], courses: [], headTeachers: [], teachers: [] })
const formOpen = ref(false)
const formMode = ref<'create' | 'edit'>('create')
const currentRecord = ref<ClassRecord | null>(null)
const workbenchRecord = ref<ClassRecord | null>(null)
const deleteTarget = ref<ClassRecord | null>(null)

const filters = reactive({ keyword: '', campusId: 0, courseId: 0, headTeacherId: 0 })
const query = reactive<ClassQuery>({ pageNum: 1, pageSize: 10 })
const pageCount = computed(() => Math.max(1, Math.ceil(total.value / query.pageSize)))
const pageStart = computed(() => total.value ? (query.pageNum - 1) * query.pageSize + 1 : 0)
const pageEnd = computed(() => Math.min(query.pageNum * query.pageSize, total.value))
const scheduledClasses = computed(() => records.value.filter((item) => item.scheduleCount > 0).length)
const pageLecturers = computed(() => records.value.reduce((sum, item) => sum + Number(item.lecturerCount || 0), 0))
const pageDuties = computed(() => records.value.reduce((sum, item) => sum + Number(item.dutyCount || 0), 0))

async function fetchClasses() {
  loading.value = true
  try {
    const result = await getClassPage(query)
    records.value = result.list
    total.value = result.total
    if (query.pageNum > pageCount.value) {
      query.pageNum = pageCount.value
      await fetchClasses()
    }
  } catch (error) {
    show(error instanceof Error ? error.message : '班级列表加载失败', 'error')
  } finally {
    loading.value = false
  }
}

async function loadOptions() {
  try {
    options.value = await getClassOptions()
  } catch (error) {
    show(error instanceof Error ? error.message : '班级关联选项加载失败', 'error')
  }
}

function searchClasses() {
  Object.assign(query, {
    pageNum: 1,
    keyword: filters.keyword.trim() || undefined,
    campusId: filters.campusId || undefined,
    courseId: filters.courseId || undefined,
    headTeacherId: filters.headTeacherId || undefined,
  })
  fetchClasses()
}

function resetFilters() {
  Object.assign(filters, { keyword: '', campusId: 0, courseId: 0, headTeacherId: 0 })
  Object.assign(query, { pageNum: 1, keyword: undefined, campusId: undefined, courseId: undefined, headTeacherId: undefined })
  fetchClasses()
}

function openCreate() {
  currentRecord.value = null
  formMode.value = 'create'
  formOpen.value = true
}

/** 编辑和工作台均重新查询详情，避免使用分页列表中的旧统计。 */
async function readLatest(record: ClassRecord) {
  try {
    return await getClassById(record.id)
  } catch (error) {
    show(error instanceof Error ? error.message : '班级详情加载失败', 'error')
    return null
  }
}

async function openEdit(record: ClassRecord) {
  const latest = await readLatest(record)
  if (!latest) return
  currentRecord.value = latest
  formMode.value = 'edit'
  formOpen.value = true
}

async function openWorkbench(record: ClassRecord) {
  const latest = await readLatest(record)
  if (latest) workbenchRecord.value = latest
}

async function handleSubmit(payload: ClassSaveRequest) {
  submitLoading.value = true
  try {
    if (formMode.value === 'create') {
      await createClass(payload)
      query.pageNum = 1
      show('班级已创建，可以继续生成课表和分配讲师', 'success')
    } else if (currentRecord.value) {
      await updateClass(currentRecord.value.id, payload)
      show('班级档案已更新', 'success')
    }
    formOpen.value = false
    await fetchClasses()
  } catch (error) {
    show(error instanceof Error ? error.message : '班级保存失败', 'error')
  } finally {
    submitLoading.value = false
  }
}

/** 后端会再次检查课表和值班引用，防止删除仍在使用的班级。 */
async function handleDelete() {
  if (!deleteTarget.value) return
  deleteLoading.value = true
  try {
    await deleteClass(deleteTarget.value.id)
    show(`班级「${deleteTarget.value.classPeriod}」已删除`, 'success')
    deleteTarget.value = null
    if (records.value.length === 1 && query.pageNum > 1) query.pageNum--
    await fetchClasses()
  } catch (error) {
    show(error instanceof Error ? error.message : '班级删除失败', 'error')
  } finally {
    deleteLoading.value = false
  }
}

/** 子资源变化后同步刷新分页统计和工作台头部详情。 */
async function refreshAfterWorkbenchChanged() {
  await fetchClasses()
  if (workbenchRecord.value) {
    const latest = await readLatest(workbenchRecord.value)
    if (latest) workbenchRecord.value = latest
  }
}

function goToPage(page: number) {
  if (page < 1 || page > pageCount.value || page === query.pageNum) return
  query.pageNum = page
  fetchClasses()
}

function changePageSize(event: Event) {
  query.pageSize = Number((event.target as HTMLSelectElement).value)
  query.pageNum = 1
  fetchClasses()
}

function formatDate(value: string | null) {
  if (!value) return '尚未生成'
  return new Intl.DateTimeFormat('zh-CN', { year: 'numeric', month: '2-digit', day: '2-digit' }).format(new Date(value))
}

onMounted(async () => { await Promise.all([loadOptions(), fetchClasses()]) })
</script>

<template>
  <div class="user-page class-page page-enter">
    <section class="class-overview">
      <div class="class-overview__intro"><p class="eyebrow">COHORT / CLASS OPERATIONS</p><h2>班级航图</h2><p>把校区、课程、班主任和阶段讲师汇入同一份班级档案，并提前生成课表底稿。</p><div><span><ShieldCheck :size="14" />关联保护</span><span><CalendarCheck2 :size="14" />动态排课</span></div></div>
      <div class="class-metric class-metric--primary"><GraduationCap :size="27" /><div><span>班级总数</span><strong>{{ total }}</strong></div></div>
      <div class="class-metric"><CalendarCheck2 :size="25" /><div><span>本页已排课</span><strong>{{ scheduledClasses }}<i>/ {{ records.length }}</i></strong></div></div>
      <div class="class-metric"><UsersRound :size="25" /><div><span>讲师 / 值班</span><strong>{{ pageLecturers }}<i>/ {{ pageDuties }}</i></strong></div></div>
    </section>

    <section class="filter-panel class-filter">
      <div class="filter-fields">
        <label><span>班级关键词</span><div><Search :size="16" /><input v-model="filters.keyword" placeholder="搜索班级期数" @keyup.enter="searchClasses" /></div></label>
        <label><span>所属校区</span><div><select v-model.number="filters.campusId"><option :value="0">全部校区</option><option v-for="item in options.campuses" :key="item.id" :value="item.id">{{ item.name }}</option></select></div></label>
        <label><span>采用课程</span><div><select v-model.number="filters.courseId"><option :value="0">全部课程</option><option v-for="item in options.courses" :key="item.id" :value="item.id">{{ item.name }}</option></select></div></label>
        <label><span>班主任</span><div><select v-model.number="filters.headTeacherId"><option :value="0">全部班主任</option><option v-for="item in options.headTeachers" :key="item.id" :value="item.id">{{ item.name }}</option></select></div></label>
      </div>
      <div class="filter-actions"><button class="button button--ghost" type="button" @click="resetFilters"><X :size="16" />重置</button><button class="button button--dark" type="button" @click="searchClasses"><Search :size="16" />查询班级</button></div>
    </section>

    <section class="data-panel class-data-panel">
      <header class="data-panel__header"><div><h3>班级档案</h3><span>主关系、实际教学团队、课表和值班状态</span></div><div class="data-panel__actions"><button class="icon-button" type="button" title="刷新" :disabled="loading" @click="fetchClasses"><RefreshCw :class="{ spin: loading }" :size="18" /></button><button class="button class-primary" type="button" @click="openCreate"><CirclePlus :size="17" />新增班级</button></div></header>
      <div class="table-scroll"><table class="system-table class-table"><thead><tr><th>班级</th><th>校区 / 课程</th><th>班主任</th><th>教学团队</th><th>课表状态</th><th>班级值班</th><th>更新时间</th><th class="align-right">操作</th></tr></thead><tbody>
        <tr v-if="loading" v-for="index in 5" :key="`class-skeleton-${index}`" class="skeleton-row"><td colspan="8"><span></span></td></tr>
        <tr v-else-if="!records.length"><td colspan="8"><div class="empty-state class-empty-table"><GraduationCap :size="36" /><strong>没有找到班级</strong><span>调整筛选条件，或建立第一个班级档案。</span></div></td></tr>
        <tr v-for="record in loading ? [] : records" :key="record.id">
          <td><button class="class-name-cell" type="button" @click="openWorkbench(record)"><span><GraduationCap :size="20" /></span><div><strong>{{ record.classPeriod }}</strong><small>CLASS · {{ String(record.id).padStart(3, '0') }}</small></div></button></td>
          <td><div class="class-relation-cell"><span><MapPinned :size="14" />{{ record.campusLocation || '未关联校区' }}</span><strong><BookOpen :size="14" />{{ record.courseName || '未关联课程' }}</strong></div></td>
          <td><div class="class-head-cell"><span>{{ (record.headTeacherName || '?').slice(0, 1) }}</span><div><strong>{{ record.headTeacherName || '未知班主任' }}</strong><small>HEAD TEACHER</small></div></div></td>
          <td><button class="class-count-link" type="button" @click="openWorkbench(record)"><UsersRound :size="16" /><strong>{{ record.lecturerCount }}</strong><span>名实际讲师</span></button></td>
          <td><button class="class-schedule-state" :class="{ 'is-ready': record.scheduleCount > 0 }" type="button" @click="openWorkbench(record)"><CalendarCheck2 :size="17" /><span><strong>{{ record.scheduleCount ? `${record.scheduleCount} 天日程` : '尚未生成' }}</strong><small>{{ record.scheduleCount ? `${formatDate(record.firstScheduleDate)} 起` : '点击创建课表' }}</small></span></button></td>
          <td><span class="class-duty-count"><ShieldCheck :size="15" /><b>{{ record.dutyCount }}</b> 条</span></td>
          <td><span class="date-cell">{{ formatDate(record.updatedAt) }}</span></td>
          <td class="align-right"><div class="row-actions class-row-actions"><button type="button" title="班级工作台" @click="openWorkbench(record)"><UserRoundCheck :size="16" /></button><button type="button" title="编辑班级" @click="openEdit(record)"><PencilLine :size="16" /></button><button class="is-danger" type="button" title="删除班级" @click="deleteTarget = record"><Trash2 :size="16" /></button></div></td>
        </tr>
      </tbody></table></div>
      <footer class="pagination"><div><span>显示 {{ pageStart }}–{{ pageEnd }}，共 {{ total }} 条</span><select :value="query.pageSize" @change="changePageSize"><option :value="10">10 条/页</option><option :value="20">20 条/页</option><option :value="50">50 条/页</option></select></div><nav aria-label="分页"><button type="button" :disabled="query.pageNum === 1" @click="goToPage(1)"><ChevronsLeft :size="17" /></button><button type="button" :disabled="query.pageNum === 1" @click="goToPage(query.pageNum - 1)"><ChevronLeft :size="17" /></button><span><b>{{ query.pageNum }}</b> / {{ pageCount }}</span><button type="button" :disabled="query.pageNum >= pageCount" @click="goToPage(query.pageNum + 1)"><ChevronRight :size="17" /></button><button type="button" :disabled="query.pageNum >= pageCount" @click="goToPage(pageCount)"><ChevronsRight :size="17" /></button></nav></footer>
    </section>

    <ClassFormDrawer :open="formOpen" :mode="formMode" :record="currentRecord" :options="options" :loading="submitLoading" @close="formOpen = false" @submit="handleSubmit" />
    <ClassWorkbenchDrawer :open="Boolean(workbenchRecord)" :record="workbenchRecord" :options="options" @close="workbenchRecord = null" @changed="refreshAfterWorkbenchChanged" />
    <ConfirmDialog :open="Boolean(deleteTarget)" title="确认删除该班级？" :description="deleteTarget ? `班级「${deleteTarget.classPeriod}」将被永久删除；已有课表或值班时系统会拒绝操作。` : ''" :loading="deleteLoading" @cancel="deleteTarget = null" @confirm="handleDelete" />
  </div>
</template>
