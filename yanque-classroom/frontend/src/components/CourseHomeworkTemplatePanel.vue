<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue'
import {
  CirclePlus, Eye, FileCheck2, FileText, LoaderCircle,
  PencilLine, Save, ShieldCheck, Trash2, UploadCloud, X,
} from 'lucide-vue-next'
import {
  createCourseHomeworkTemplate, createDownloadPresign, createUploadPresign,
  deleteCourseHomeworkTemplate, getCourseHomeworkTemplates,
  previewTextFromTos, updateCourseHomeworkTemplate, uploadFileToTos,
} from '@/api/homework'
import { useToast } from '@/composables/toast'
import type { Course, CourseDetail } from '@/types/course'
import type { CourseHomeworkTemplate, CourseHomeworkTemplateRequest } from '@/types/homework'

const props = defineProps<{ course: Course; details: CourseDetail[] }>()
const { show } = useToast()

const ACCEPT = '.md,.txt,.pdf,.doc,.docx,.xls,.xlsx,.ppt,.pptx,.zip,.png,.jpg,.jpeg'
const MAX_FILE_SIZE = 20 * 1024 * 1024
const TEXT_EXTENSIONS = new Set(['md', 'txt'])
const OPEN_EXTENSIONS = new Set(['pdf', 'png', 'jpg', 'jpeg'])

const templates = ref<CourseHomeworkTemplate[]>([])
const loading = ref(false)
const saving = ref(false)
const deletingId = ref<number | null>(null)
const formOpen = ref(false)
const editing = ref<CourseHomeworkTemplate | null>(null)
const selectedFile = ref<File | null>(null)
const previewing = ref<CourseHomeworkTemplate | null>(null)
const previewText = ref('')
const previewLoading = ref(false)
const form = reactive({ dimension: '', status: 'ACTIVE' as 'ACTIVE' | 'INACTIVE', remark: '' })

/** 线上课程按阶段、线下课程按教学日生成可配置节点。 */
const slots = computed(() => {
  const source = props.course.teachingMode === 'ONLINE'
    ? props.details.filter((item, index, all) => all.findIndex((other) => other.stageName === item.stageName) === index)
    : props.details
  return source.map((detail) => ({
    key: props.course.teachingMode === 'ONLINE' ? `stage:${detail.stageName}` : `day:${detail.dayNumber}`,
    label: props.course.teachingMode === 'ONLINE' ? detail.stageName : `第 ${detail.dayNumber} 天`,
    detail,
  }))
})

const rows = computed(() => slots.value.map((slot) => ({
  ...slot,
  template: templates.value.find((item) => props.course.teachingMode === 'ONLINE'
    ? item.stageName === slot.detail.stageName : item.dayNumber === slot.detail.dayNumber) || null,
})))

const availableSlots = computed(() => rows.value.filter((row) => !row.template))
const activeCount = computed(() => templates.value.filter((item) => item.status === 'ACTIVE').length)

watch(() => props.course.id, loadTemplates)
onMounted(loadTemplates)

/** 读取当前课程的作业标准，不与侧栏“作业管理”混用。 */
async function loadTemplates() {
  loading.value = true
  try {
    templates.value = await getCourseHomeworkTemplates(props.course.id)
  } catch (error) {
    show(error instanceof Error ? error.message : '作业标准加载失败', 'error')
  } finally {
    loading.value = false
  }
}

function openCreate(dimension?: string) {
  if (!availableSlots.value.length) {
    show('当前每一个课程节点都已经配置了作业标准', 'info')
    return
  }
  editing.value = null
  form.dimension = dimension || availableSlots.value[0].key
  form.status = 'ACTIVE'
  form.remark = ''
  selectedFile.value = null
  formOpen.value = true
}

function openEdit(item: CourseHomeworkTemplate) {
  editing.value = item
  form.dimension = props.course.teachingMode === 'ONLINE' ? `stage:${item.stageName}` : `day:${item.dayNumber}`
  form.status = item.status
  form.remark = item.remark || ''
  selectedFile.value = null
  formOpen.value = true
}

function extensionOf(fileName: string) {
  return fileName.split('.').pop()?.toLowerCase() || ''
}

/** 只允许业务文档、压缩包与图片，拒绝脚本和可执行文件。 */
function validateFile(file: File) {
  const allowed = ACCEPT.split(',').map((item) => item.slice(1))
  if (!allowed.includes(extensionOf(file.name))) throw new Error('支持 md、txt、PDF、Office、ZIP 和常见图片文件')
  if (file.size > MAX_FILE_SIZE) throw new Error('单个标准文件不能超过 20MB')
}

function selectFile(event: Event) {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0] || null
  input.value = ''
  if (!file) return
  try {
    validateFile(file)
    selectedFile.value = file
  } catch (error) {
    show(error instanceof Error ? error.message : '文件不符合要求', 'error')
  }
}

function buildObjectKey(file: File) {
  const extension = extensionOf(file.name)
  const date = new Date().toISOString().slice(0, 10).replace(/-/g, '')
  const id = window.crypto?.randomUUID?.() || `${Date.now()}-${Math.random().toString(16).slice(2)}`
  return `course/homework-template/${props.course.id}/${date}/${id}.${extension}`
}

/** 先预签名直传 TOS，成功后再保存稳定 objectKey，避免数据库产生无效记录。 */
async function submit() {
  const slot = slots.value.find((item) => item.key === form.dimension)
  if (!slot) return show('请选择课程日或课程阶段', 'error')
  if (!editing.value && !selectedFile.value) return show('请选择作业标准文件', 'error')

  saving.value = true
  try {
    let objectKey = editing.value?.contentObjectKey || ''
    let fileName = editing.value?.contentFileName || ''
    if (selectedFile.value) {
      const file = selectedFile.value
      const sign = await createUploadPresign(buildObjectKey(file), file.type || undefined)
      await uploadFileToTos(sign, file)
      objectKey = sign.objectKey
      fileName = file.name
    }
    const payload: CourseHomeworkTemplateRequest = {
      stageName: props.course.teachingMode === 'ONLINE' ? slot.detail.stageName : undefined,
      dayNumber: props.course.teachingMode === 'OFFLINE' ? slot.detail.dayNumber || undefined : undefined,
      contentObjectKey: objectKey,
      contentFileName: fileName,
      status: form.status,
      remark: form.remark.trim() || undefined,
    }
    if (editing.value) await updateCourseHomeworkTemplate(props.course.id, editing.value.id, payload)
    else await createCourseHomeworkTemplate(props.course.id, payload)
    formOpen.value = false
    show(editing.value ? '作业标准已更新' : '作业标准已新增', 'success')
    await loadTemplates()
  } catch (error) {
    show(error instanceof Error ? error.message : '作业标准保存失败', 'error')
  } finally {
    saving.value = false
  }
}

/** 文本在站内预览，PDF/图片打开短时地址，Office 与压缩包使用浏览器下载。 */
async function viewFile(item: CourseHomeworkTemplate) {
  const extension = extensionOf(item.contentFileName)
  try {
    if (TEXT_EXTENSIONS.has(extension)) {
      previewing.value = item
      previewText.value = ''
      previewLoading.value = true
      previewText.value = await previewTextFromTos(item.contentObjectKey)
      return
    }
    const sign = await createDownloadPresign(item.contentObjectKey)
    window.open(sign.downloadUrl, '_blank', 'noopener,noreferrer')
    if (!OPEN_EXTENSIONS.has(extension)) show('已打开短时下载地址', 'success')
  } catch (error) {
    previewing.value = null
    show(error instanceof Error ? error.message : '文件打开失败', 'error')
  } finally {
    previewLoading.value = false
  }
}

async function remove(item: CourseHomeworkTemplate) {
  if (!window.confirm(`确认删除「${item.contentFileName}」的作业标准关联吗？`)) return
  deletingId.value = item.id
  try {
    await deleteCourseHomeworkTemplate(props.course.id, item.id)
    show('作业标准已删除', 'success')
    await loadTemplates()
  } catch (error) {
    show(error instanceof Error ? error.message : '作业标准删除失败', 'error')
  } finally {
    deletingId.value = null
  }
}
</script>

<template>
  <section class="homework-course-panel">
    <header class="homework-course-panel__header">
      <div><p>ASSIGNMENT STANDARD</p><h3>课程作业标准</h3><span>每个课程日配置一份标准文件，文件通过预签名地址直接上传至 TOS。</span></div>
      <div class="homework-course-panel__summary">
        <span><b>{{ rows.length }}</b>课程节点</span><span><b>{{ activeCount }}</b>生效标准</span>
        <button class="button button--primary course-primary" type="button" @click="() => openCreate()"><CirclePlus :size="16" />新增标准</button>
      </div>
    </header>

    <div v-if="loading" class="course-workbench-loading"><LoaderCircle class="spin" :size="27" /><span>正在加载作业标准…</span></div>
    <div v-else-if="!rows.length" class="course-workbench-empty"><FileCheck2 :size="34" /><strong>还没有可配置的课程节点</strong><span>请先到“课程大纲”新增教学日或阶段。</span></div>
    <div v-else class="homework-standard-table-wrap">
      <table class="homework-standard-table">
        <thead><tr><th>课程节点</th><th>当天课程内容</th><th>标准文件</th><th>状态</th><th>备注</th><th>创建时间</th><th class="align-right">操作</th></tr></thead>
        <tbody>
          <tr v-for="row in rows" :key="row.key">
            <td><strong>{{ row.label }}</strong><small>{{ row.detail.stageName }}</small></td>
            <td><span class="homework-course-content">{{ row.detail.classContent || row.detail.stageName }}</span></td>
            <template v-if="row.template">
              <td><button class="homework-file-link" type="button" @click="viewFile(row.template)"><FileText :size="16" /><span>{{ row.template.contentFileName }}</span></button></td>
              <td><span class="homework-status" :class="row.template.status.toLowerCase()"><ShieldCheck :size="13" />{{ row.template.status === 'ACTIVE' ? '生效' : '停用' }}</span></td>
              <td>{{ row.template.remark || '—' }}</td><td>{{ row.template.createdAt?.slice(0, 10) || '—' }}</td>
              <td class="align-right"><div class="row-actions"><button type="button" title="查看或下载" @click="viewFile(row.template)"><Eye :size="15" /></button><button type="button" title="编辑标准" @click="openEdit(row.template)"><PencilLine :size="15" /></button><button class="is-danger" type="button" title="删除标准" :disabled="deletingId === row.template.id" @click="remove(row.template)"><LoaderCircle v-if="deletingId === row.template.id" class="spin" :size="15" /><Trash2 v-else :size="15" /></button></div></td>
            </template>
            <template v-else><td><span class="homework-not-set">尚未新增</span></td><td>—</td><td>—</td><td>—</td><td class="align-right"><button class="homework-inline-create" type="button" @click="openCreate(row.key)"><CirclePlus :size="14" />新增标准</button></td></template>
          </tr>
        </tbody>
      </table>
    </div>
  </section>

  <Teleport to="body">
    <div v-if="formOpen" class="homework-modal-mask" @mousedown.self="formOpen = false">
      <form class="homework-modal homework-standard-form" @submit.prevent="submit">
        <header><div><p>{{ editing ? 'EDIT STANDARD' : 'NEW STANDARD' }}</p><h3>{{ editing ? '编辑作业标准' : '新增作业标准' }}</h3></div><button type="button" aria-label="关闭" @click="formOpen = false"><X :size="18" /></button></header>
        <div class="homework-modal__body">
          <label><span>课程节点 <b>*</b></span><select v-model="form.dimension" :disabled="Boolean(editing)"><option v-for="slot in (editing ? slots.filter(item => item.key === form.dimension) : availableSlots)" :key="slot.key" :value="slot.key">{{ slot.label }} · {{ slot.detail.classContent || slot.detail.stageName }}</option></select></label>
          <label><span>{{ editing ? '替换标准文件' : '作业标准文件' }} <b v-if="!editing">*</b></span><span class="homework-file-picker"><UploadCloud :size="20" /><span><strong>{{ selectedFile?.name || editing?.contentFileName || '选择文件' }}</strong><small>支持文档、PDF、Office、ZIP 和图片，最大 20MB</small></span><input type="file" :accept="ACCEPT" @change="selectFile" /></span></label>
          <label><span>状态 <b>*</b></span><select v-model="form.status"><option value="ACTIVE">生效</option><option value="INACTIVE">停用</option></select></label>
          <label><span>备注</span><textarea v-model="form.remark" maxlength="500" rows="4" placeholder="说明训练目标、批改标准或使用提示"></textarea></label>
        </div>
        <footer><button class="button button--ghost" type="button" @click="formOpen = false">取消</button><button class="button button--primary course-primary" type="submit" :disabled="saving"><LoaderCircle v-if="saving" class="spin" :size="16" /><Save v-else :size="16" />{{ editing ? '保存修改' : '创建标准' }}</button></footer>
      </form>
    </div>
    <div v-if="previewing" class="homework-modal-mask" @mousedown.self="previewing = null">
      <section class="homework-modal homework-preview"><header><div><p>TEXT PREVIEW</p><h3>{{ previewing.contentFileName }}</h3></div><button type="button" @click="previewing = null"><X :size="18" /></button></header><div v-if="previewLoading" class="homework-loading"><LoaderCircle class="spin" :size="25" />正在从 TOS 读取文件…</div><pre v-else>{{ previewText }}</pre></section>
    </div>
  </Teleport>
</template>
