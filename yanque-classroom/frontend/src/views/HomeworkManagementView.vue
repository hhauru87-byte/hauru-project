<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import {
  ClipboardCheck, BookOpenCheck, CalendarDays, CheckCircle2, ChevronLeft, ChevronRight,
  Clock3, Download, FileCheck2, FilePlus2, GraduationCap, LoaderCircle, Plus,
  RotateCw, Search, Trash2, UploadCloud, UsersRound, X,
} from 'lucide-vue-next'
import {
  createDownloadPresign, createHomework, createUploadPresign, deleteHomework,
  getHomeworkClassOptions, getHomeworkLessons, getHomeworks, prepareHomework,
  publishHomeworkAnswer, uploadFileToTos,
} from '@/api/homework'
import { useToast } from '@/composables/toast'
import type {
  HomeworkClassOption, HomeworkLesson, HomeworkPrepare, HomeworkRecord,
} from '@/types/homework'

const { show } = useToast()
const allowedExtensions = new Set(['md', 'txt', 'pdf', 'doc', 'docx', 'xls', 'xlsx', 'ppt', 'pptx', 'zip', 'png', 'jpg', 'jpeg'])
const maxFileSize = 20 * 1024 * 1024

const loading = ref(false)
const saving = ref(false)
const records = ref<HomeworkRecord[]>([])
const classOptions = ref<HomeworkClassOption[]>([])
const total = ref(0)
const filters = reactive({ pageNum: 1, pageSize: 10, title: '', classId: '', homeworkDate: '' })

const publishOpen = ref(false)
const lessonsLoading = ref(false)
const lessons = ref<HomeworkLesson[]>([])
const selectedClassId = ref('')
const selectedLessonDate = ref('')
const prepared = ref<HomeworkPrepare | null>(null)
const contentFile = ref<File | null>(null)
const publishForm = reactive({ title: '', startTime: '', deadline: '', remark: '' })

const answerOpen = ref(false)
const answerTarget = ref<HomeworkRecord | null>(null)
const answerFile = ref<File | null>(null)
const answerVisible = ref(false)

const selectedClass = computed(() => classOptions.value.find(item => item.classId === Number(selectedClassId.value)) || null)
const pageCount = computed(() => Math.max(1, Math.ceil(total.value / filters.pageSize)))
const answerCount = computed(() => records.value.filter(item => item.answerObjectKey).length)
const visibleAnswerCount = computed(() => records.value.filter(item => item.answerStudentVisible).length)

/** 首屏同时读取班级选项与作业列表，避免发布抽屉二次等待。 */
onMounted(async () => {
  await Promise.all([loadRecords(), loadClassOptions()])
})

/** 查询列表；空筛选条件不发送，保持后端查询语义清晰。 */
async function loadRecords() {
  loading.value = true
  try {
    const result = await getHomeworks({
      pageNum: filters.pageNum,
      pageSize: filters.pageSize,
      title: filters.title.trim() || undefined,
      classId: filters.classId ? Number(filters.classId) : undefined,
      homeworkDate: filters.homeworkDate || undefined,
    })
    records.value = result.list
    total.value = result.total
  } catch (error) {
    show(errorMessage(error, '作业列表加载失败'), 'error')
  } finally {
    loading.value = false
  }
}

/** 班级选项中已经包含课程和校区，选择班级时可立即给用户反馈。 */
async function loadClassOptions() {
  try {
    classOptions.value = await getHomeworkClassOptions()
  } catch (error) {
    show(errorMessage(error, '班级课程信息加载失败'), 'error')
  }
}

function query() {
  filters.pageNum = 1
  void loadRecords()
}

function resetFilters() {
  Object.assign(filters, { pageNum: 1, pageSize: 10, title: '', classId: '', homeworkDate: '' })
  void loadRecords()
}

function changePage(next: number) {
  if (next < 1 || next > pageCount.value || next === filters.pageNum) return
  filters.pageNum = next
  void loadRecords()
}

/** 打开发布抽屉时清空上一次选择，避免跨班级误发。 */
function openPublish() {
  selectedClassId.value = ''
  selectedLessonDate.value = ''
  lessons.value = []
  prepared.value = null
  contentFile.value = null
  Object.assign(publishForm, { title: '', startTime: '', deadline: '', remark: '' })
  publishOpen.value = true
}

/** 切换班级后只加载其正常上课日，已发布日期仍展示但不可再次选择。 */
async function handleClassChange() {
  selectedLessonDate.value = ''
  prepared.value = null
  contentFile.value = null
  lessons.value = []
  if (!selectedClassId.value) return
  lessonsLoading.value = true
  try {
    lessons.value = await getHomeworkLessons(Number(selectedClassId.value))
  } catch (error) {
    show(errorMessage(error, '可发布上课日加载失败'), 'error')
  } finally {
    lessonsLoading.value = false
  }
}

/** 日期选中后再向后端确认，课程内容与时间均不采用前端拼装值。 */
async function selectLesson(lesson: HomeworkLesson) {
  if (lesson.alreadyPublished) return
  selectedLessonDate.value = lesson.scheduleDate
  try {
    prepared.value = await prepareHomework(Number(selectedClassId.value), lesson.scheduleDate)
    publishForm.title = prepared.value.defaultTitle
    publishForm.startTime = toDateTimeInput(prepared.value.startTime)
    publishForm.deadline = toDateTimeInput(prepared.value.deadline)
  } catch (error) {
    prepared.value = null
    show(errorMessage(error, '课次校验失败'), 'error')
  }
}

function chooseContentFile(event: Event) {
  const file = (event.target as HTMLInputElement).files?.[0] || null
  if (file && validateFile(file)) contentFile.value = file
  ;(event.target as HTMLInputElement).value = ''
}

function chooseAnswerFile(event: Event) {
  const file = (event.target as HTMLInputElement).files?.[0] || null
  if (file && validateFile(file)) answerFile.value = file
  ;(event.target as HTMLInputElement).value = ''
}

/** 文件大小和扩展名在上传前校验，后端还会再次验证对象 Key。 */
function validateFile(file: File) {
  if (file.size > maxFileSize) {
    show('文件不能超过 20MB', 'error')
    return false
  }
  if (!allowedExtensions.has(extensionOf(file.name))) {
    show('仅支持常用文档、Office、ZIP 和图片文件', 'error')
    return false
  }
  return true
}

/** 先直传 TOS，再把稳定对象 Key 保存到数据库。 */
async function submitHomework() {
  if (!prepared.value || !contentFile.value || !publishForm.title.trim()) {
    show('请选择班级、上课日和作业文件，并填写标题', 'error')
    return
  }
  if (!publishForm.startTime || !publishForm.deadline || publishForm.deadline <= publishForm.startTime) {
    show('截止时间必须晚于开始时间', 'error')
    return
  }
  saving.value = true
  try {
    const objectKey = `homework/content/${prepared.value.classId}/${prepared.value.homeworkDate.replace(/-/g, '')}/${uniqueName(contentFile.value.name)}`
    const sign = await createUploadPresign(objectKey, contentFile.value.type || undefined)
    await uploadFileToTos(sign, contentFile.value)
    await createHomework({
      title: publishForm.title.trim(),
      contentObjectKey: objectKey,
      contentFileName: contentFile.value.name,
      classId: prepared.value.classId,
      homeworkDate: prepared.value.homeworkDate,
      startTime: fromDateTimeInput(publishForm.startTime),
      deadline: fromDateTimeInput(publishForm.deadline),
      remark: publishForm.remark.trim() || undefined,
    })
    show('作业已发布', 'success')
    publishOpen.value = false
    await loadRecords()
  } catch (error) {
    show(errorMessage(error, '作业发布失败'), 'error')
  } finally {
    saving.value = false
  }
}

function openAnswer(record: HomeworkRecord) {
  answerTarget.value = record
  answerFile.value = null
  answerVisible.value = record.answerStudentVisible
  answerOpen.value = true
}

/** 答案使用作业 ID 隔离目录，可见开关随答案一起持久化。 */
async function submitAnswer() {
  if (!answerTarget.value || !answerFile.value) {
    show('请选择答案文件', 'error')
    return
  }
  saving.value = true
  try {
    const target = answerTarget.value
    const objectKey = `homework/answer/${target.id}/${target.homeworkDate.replace(/-/g, '')}/${uniqueName(answerFile.value.name)}`
    const sign = await createUploadPresign(objectKey, answerFile.value.type || undefined)
    await uploadFileToTos(sign, answerFile.value)
    await publishHomeworkAnswer(target.id, {
      answerObjectKey: objectKey,
      answerFileName: answerFile.value.name,
      answerStudentVisible: answerVisible.value,
    })
    show(target.answerObjectKey ? '答案已替换' : '答案已发布', 'success')
    answerOpen.value = false
    await loadRecords()
  } catch (error) {
    show(errorMessage(error, '答案发布失败'), 'error')
  } finally {
    saving.value = false
  }
}

/** 下载地址短时有效，点击时现签，页面不保存临时 URL。 */
async function downloadObject(objectKey: string | null) {
  if (!objectKey) return
  try {
    const sign = await createDownloadPresign(objectKey)
    window.open(sign.downloadUrl, '_blank', 'noopener,noreferrer')
  } catch (error) {
    show(errorMessage(error, '文件地址生成失败'), 'error')
  }
}

async function removeHomework(record: HomeworkRecord) {
  if (!window.confirm(`确认删除「${record.title}」吗？已有学生提交时后端会拒绝删除。`)) return
  try {
    await deleteHomework(record.id)
    show('作业已删除', 'success')
    await loadRecords()
  } catch (error) {
    show(errorMessage(error, '作业删除失败'), 'error')
  }
}

function uniqueName(fileName: string) {
  const extension = extensionOf(fileName)
  const uuid = typeof crypto.randomUUID === 'function'
    ? crypto.randomUUID().replace(/-/g, '')
    : `${Date.now()}${Math.random().toString(16).slice(2)}`
  return `${uuid}.${extension}`
}

function extensionOf(fileName: string) {
  return fileName.split('.').pop()?.toLowerCase() || ''
}

function toDateTimeInput(value: string) {
  return value ? value.slice(0, 16) : ''
}

function fromDateTimeInput(value: string) {
  return value.length === 16 ? `${value}:00` : value
}

function dateLabel(value: string) {
  const date = new Date(`${value}T00:00:00`)
  return `${date.getMonth() + 1}月${date.getDate()}日 周${'日一二三四五六'[date.getDay()]}`
}

function formatDateTime(value: string) {
  return value ? value.replace('T', ' ').slice(0, 16) : '—'
}

function errorMessage(error: unknown, fallback: string) {
  return error instanceof Error ? error.message : fallback
}
</script>

<template>
  <div class="homework-page homework-admin-page page-enter">
    <section class="homework-hero homework-admin-hero">
      <div>
        <p>ASSIGNMENT CONTROL / DAY04</p>
        <h2>班级作业发布台</h2>
        <span>班级决定课程，课表决定可发布日期。作业正文和答案通过预签名直传 TOS，后台只保存稳定对象 Key。</span>
      </div>
      <div class="homework-hero__flow">
        <span><UsersRound :size="18" />选择班级</span><i></i><span><CalendarDays :size="18" />确认上课日</span><i></i><span><UploadCloud :size="18" />直传 TOS</span>
      </div>
    </section>

    <section class="assignment-overview">
      <article><span><BookOpenCheck :size="20" /></span><div><small>已发布作业</small><b>{{ total }}</b></div></article>
      <article><span><ClipboardCheck :size="20" /></span><div><small>本页已有答案</small><b>{{ answerCount }}</b></div></article>
      <article><span><CheckCircle2 :size="20" /></span><div><small>本页学生可见</small><b>{{ visibleAnswerCount }}</b></div></article>
      <button class="assignment-primary" @click="openPublish"><Plus :size="18" />发布作业</button>
    </section>

    <section class="assignment-filter">
      <label><span>作业标题</span><div><Search :size="16" /><input v-model="filters.title" placeholder="按标题搜索" @keyup.enter="query" /></div></label>
      <label><span>班级 / 课程</span><select v-model="filters.classId"><option value="">全部班级</option><option v-for="item in classOptions" :key="item.classId" :value="String(item.classId)">{{ item.classPeriod }} · {{ item.courseName }}</option></select></label>
      <label><span>上课日期</span><input v-model="filters.homeworkDate" type="date" /></label>
      <div class="assignment-filter__actions"><button @click="resetFilters"><RotateCw :size="15" />重置</button><button class="dark" @click="query"><Search :size="15" />查询作业</button></div>
    </section>

    <section class="assignment-board">
      <header><div><p>HOMEWORK REGISTER</p><h3>发布记录</h3><span>课程内容来自班级实际课表，非正常上课日无法创建记录。</span></div><button class="icon-button" :disabled="loading" @click="loadRecords"><RotateCw :size="17" :class="{ spinning: loading }" /></button></header>
      <div v-if="loading" class="assignment-empty"><LoaderCircle :size="30" class="spinning" /><span>正在整理作业档案…</span></div>
      <div v-else-if="!records.length" class="assignment-empty"><FileCheck2 :size="36" /><strong>还没有符合条件的作业</strong><span>选择一个有课的班级日期，发布第一份作业。</span></div>
      <div v-else class="assignment-table-wrap">
        <table class="assignment-table">
          <thead><tr><th>作业 / 课程内容</th><th>班级与课程</th><th>开放周期</th><th>作业文件</th><th>答案状态</th><th>提交情况</th><th>操作</th></tr></thead>
          <tbody>
            <tr v-for="record in records" :key="record.id">
              <td><strong>{{ record.title }}</strong><small>{{ record.homeworkDate }} · {{ record.classContent }}</small></td>
              <td><strong>{{ record.classPeriod }}</strong><small>{{ record.courseName }} · {{ record.campusLocation }}</small></td>
              <td><span>{{ formatDateTime(record.startTime) }}</span><small>截止 {{ formatDateTime(record.deadline) }}</small></td>
              <td><button class="assignment-file-link" @click="downloadObject(record.contentObjectKey)"><Download :size="15" /><span>{{ record.contentFileName }}</span></button></td>
              <td><button v-if="record.answerObjectKey" class="answer-chip" :class="{ visible: record.answerStudentVisible }" @click="downloadObject(record.answerObjectKey)">{{ record.answerStudentVisible ? '学生可见' : '暂不公开' }}<small>{{ record.answerFileName }}</small></button><span v-else class="answer-missing">未发布答案</span></td>
              <td><strong>{{ record.submissionCount }} 份</strong><small>已批改 {{ record.gradedCount }} 份</small></td>
              <td><div class="assignment-actions"><button title="发布答案" @click="openAnswer(record)"><ClipboardCheck :size="16" /></button><button title="下载作业" @click="downloadObject(record.contentObjectKey)"><Download :size="16" /></button><button class="danger" title="删除" @click="removeHomework(record)"><Trash2 :size="16" /></button></div></td>
            </tr>
          </tbody>
        </table>
      </div>
      <footer class="assignment-pagination"><span>共 {{ total }} 条 · 第 {{ filters.pageNum }} / {{ pageCount }} 页</span><div><button :disabled="filters.pageNum <= 1" @click="changePage(filters.pageNum - 1)"><ChevronLeft :size="16" /></button><b>{{ filters.pageNum }}</b><button :disabled="filters.pageNum >= pageCount" @click="changePage(filters.pageNum + 1)"><ChevronRight :size="16" /></button></div></footer>
    </section>

    <div v-if="publishOpen" class="homework-modal-mask assignment-drawer-mask" @click.self="publishOpen = false">
      <section class="assignment-drawer">
        <header><div><p>NEW ASSIGNMENT</p><h3>发布班级作业</h3><span>只有课表中的正常上课日可选</span></div><button @click="publishOpen = false"><X :size="19" /></button></header>
        <div class="assignment-drawer__body">
          <section class="assignment-step"><div class="assignment-step__title"><b>01</b><div><strong>选择班级</strong><small>自动带出课程与校区</small></div></div><select v-model="selectedClassId" @change="handleClassChange"><option value="">请选择班级</option><option v-for="item in classOptions" :key="item.classId" :value="String(item.classId)">{{ item.classPeriod }} · {{ item.courseName }}</option></select><article v-if="selectedClass" class="assignment-course-card"><span><GraduationCap :size="20" /></span><div><strong>{{ selectedClass.courseName }}</strong><small>{{ selectedClass.classPeriod }} · {{ selectedClass.campusLocation }} · {{ selectedClass.lessonCount }} 个上课日</small></div></article></section>
          <section class="assignment-step"><div class="assignment-step__title"><b>02</b><div><strong>选择上课日</strong><small>自习、休息和节假日已由后端过滤</small></div></div><div v-if="lessonsLoading" class="lesson-loading"><LoaderCircle :size="20" class="spinning" />读取课表中…</div><div v-else-if="selectedClassId && !lessons.length" class="lesson-loading">该班级还没有正常上课日，请先生成课表</div><div v-else class="assignment-lessons"><button v-for="lesson in lessons" :key="lesson.scheduleId" :disabled="lesson.alreadyPublished" :class="{ active: selectedLessonDate === lesson.scheduleDate, published: lesson.alreadyPublished }" @click="selectLesson(lesson)"><b>{{ dateLabel(lesson.scheduleDate) }}</b><span>{{ lesson.courseContent || lesson.stageName || '正常上课' }}</span><small>{{ lesson.alreadyPublished ? '已发布' : (lesson.teacherName || '讲师待分配') }}</small></button></div></section>
          <section v-if="prepared" class="assignment-step"><div class="assignment-step__title"><b>03</b><div><strong>填写作业信息</strong><small>{{ prepared.courseName }} · {{ prepared.stageName || '课程阶段' }}</small></div></div><div class="assignment-form-grid"><label class="wide"><span>作业标题 *</span><input v-model="publishForm.title" maxlength="100" /></label><label><span>开始时间 *</span><input v-model="publishForm.startTime" type="datetime-local" /></label><label><span>截止时间 *</span><input v-model="publishForm.deadline" type="datetime-local" /></label><label class="wide"><span>当天课程内容</span><div class="locked-content">{{ prepared.classContent }}<small>{{ prepared.teacherName || '讲师待分配' }}</small></div></label><label class="wide"><span>作业文件 *</span><div class="assignment-file-picker"><UploadCloud :size="22" /><div><strong>{{ contentFile?.name || '选择作业正文文件' }}</strong><small>文档、PDF、Office、ZIP 或图片，最大 20MB</small></div><input type="file" accept=".md,.txt,.pdf,.doc,.docx,.xls,.xlsx,.ppt,.pptx,.zip,.png,.jpg,.jpeg" @change="chooseContentFile" /></div></label><label class="wide"><span>备注</span><textarea v-model="publishForm.remark" maxlength="500" rows="3" placeholder="补充完成要求、注意事项或提交说明" /></label></div></section>
        </div>
        <footer><button @click="publishOpen = false">取消</button><button class="assignment-primary" :disabled="saving || !prepared" @click="submitHomework"><LoaderCircle v-if="saving" :size="16" class="spinning" /><FilePlus2 v-else :size="16" />确认发布</button></footer>
      </section>
    </div>

    <div v-if="answerOpen && answerTarget" class="homework-modal-mask" @click.self="answerOpen = false">
      <section class="homework-modal assignment-answer-modal">
        <header><div><p>ANSWER RELEASE</p><h3>{{ answerTarget.answerObjectKey ? '替换作业答案' : '发布作业答案' }}</h3></div><button @click="answerOpen = false"><X :size="18" /></button></header>
        <div class="homework-modal__body"><div class="answer-context"><Clock3 :size="18" /><div><strong>{{ answerTarget.title }}</strong><small>{{ answerTarget.classPeriod }} · {{ answerTarget.homeworkDate }} · {{ answerTarget.classContent }}</small></div></div><label><span>答案文件 *</span><div class="assignment-file-picker"><UploadCloud :size="21" /><div><strong>{{ answerFile?.name || '选择答案文件' }}</strong><small>支持文档、Office、压缩包和图片，最大 20MB</small></div><input type="file" accept=".md,.txt,.pdf,.doc,.docx,.xls,.xlsx,.ppt,.pptx,.zip,.png,.jpg,.jpeg" @change="chooseAnswerFile" /></div></label><label class="answer-visible-switch"><input v-model="answerVisible" type="checkbox" /><span><strong>发布后学生可见</strong><small>关闭时答案已保存，但学生端暂时不可查看</small></span></label></div>
        <footer><button @click="answerOpen = false">取消</button><button class="assignment-primary" :disabled="saving" @click="submitAnswer"><LoaderCircle v-if="saving" :size="16" class="spinning" /><ClipboardCheck v-else :size="16" />保存答案</button></footer>
      </section>
    </div>
  </div>
</template>