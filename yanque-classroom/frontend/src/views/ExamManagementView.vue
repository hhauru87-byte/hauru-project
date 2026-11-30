<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { BookOpenCheck, CalendarClock, CheckCircle2, ClipboardList, FileQuestion, Plus, RefreshCw, Search, Send, ShieldCheck, Trash2, X } from 'lucide-vue-next'
import {
  createExam, createPaper, createQuestion, deleteExam, deletePaper, deleteQuestion, getExam, getExamOptions,
  getExams, getPaper, getPapers, getQuestion, getQuestions, getSubmission, getSubmissions, gradeSubmission,
  setAnswerVisible, setQuestionStatus, updateExam, updatePaper, updateQuestion,
} from '@/api/exam'
import { useToast } from '@/composables/toast'
import type { ExamOptions, ExamPaper, ExamQuestion, ExamSchedule, QuestionOption, Submission, SubmissionDetail } from '@/types/exam'

type Tab = 'questions' | 'papers' | 'schedules' | 'grading'
const { show } = useToast()
const tab = ref<Tab>('questions')
const loading = ref(false)
const options = ref<ExamOptions>({ courses: [], classes: [], invigilators: [], stages: [] })
const questions = ref<ExamQuestion[]>([])
const papers = ref<ExamPaper[]>([])
const exams = ref<ExamSchedule[]>([])
const submissions = ref<Submission[]>([])
const submissionDetail = ref<SubmissionDetail | null>(null)
const modal = ref<'' | 'question' | 'paper' | 'exam' | 'grade'>('')
const editingId = ref<number | null>(null)
const selectedExamId = ref<number | null>(null)

const filters = reactive({ keyword: '', courseId: '', type: '', difficulty: '', status: '' })
const questionForm = reactive({
  questionType: 'SINGLE', questionContent: '', answerContent: '', analysisContent: '',
  difficulty: 'NORMAL', status: 'ENABLED', courseId: '', stageName: '',
  options: [{ optionKey: 'A', optionContent: '' }, { optionKey: 'B', optionContent: '' }] as QuestionOption[],
})
const paperForm = reactive({ paperName: '', courseId: '', stageName: '', totalScore: 100, scores: {} as Record<number, number | undefined> })
const examForm = reactive({ paperId: '', classId: '', startTime: '', endTime: '', durationMinutes: 120, invigilatorUserId: '' })
const gradingScores = reactive<Record<number, number | undefined>>({})

const selectedPaperQuestions = computed(() => questions.value.filter(q => paperForm.scores[q.id] !== undefined))
const paperScoreSum = computed(() => selectedPaperQuestions.value.reduce((sum, q) => sum + Number(paperForm.scores[q.id] || 0), 0))
const isChoice = computed(() => ['SINGLE', 'MULTIPLE'].includes(questionForm.questionType))
const paperQuestionLoading = ref(false)
const paperScoreDifference = computed(() => Number(paperForm.totalScore || 0) - paperScoreSum.value)
const paperScoresAreWhole = computed(() => Number.isInteger(Number(paperForm.totalScore))
  && selectedPaperQuestions.value.every(q => Number.isInteger(Number(paperForm.scores[q.id])) && Number(paperForm.scores[q.id]) >= 1))
const paperCanSave = computed(() => Boolean(paperForm.courseId && selectedPaperQuestions.value.length
  && paperScoresAreWhole.value && paperScoreDifference.value === 0))

function message(error: unknown, fallback: string) { show(error instanceof Error ? error.message : fallback, 'error') }
function datetimeLocal(value?: string) { return value ? value.slice(0, 16) : '' }
function formatScore(value?: number | string) {
  const score = Number(value ?? 0)
  return Number.isFinite(score) ? score.toFixed(1) : '0.0'
}
function formatTime(value?: string) { return value ? new Intl.DateTimeFormat('zh-CN', { dateStyle: 'medium', timeStyle: 'short' }).format(new Date(value)) : '—' }
function typeName(type: string) { return ({ SINGLE: '单选', MULTIPLE: '多选', JUDGE: '判断', FILL: '填空', SHORT: '简答', PROGRAMMING: '编程' } as Record<string,string>)[type] || type }
function difficultyName(value: string) { return ({ VERY_EASY: '很容易', EASY: '容易', NORMAL: '普通', HARD: '困难', VERY_HARD: '很困难' } as Record<string,string>)[value] || value }

/** 页面刷新只请求当前页签数据，减少无关查询。 */
async function refresh() {
  loading.value = true
  try {
    if (tab.value === 'questions') questions.value = await getQuestions({ keyword: filters.keyword || undefined, courseId: filters.courseId || undefined, type: filters.type || undefined, difficulty: filters.difficulty || undefined, status: filters.status || undefined })
    if (tab.value === 'papers') papers.value = await getPapers({ keyword: filters.keyword || undefined, courseId: filters.courseId || undefined })
    if (tab.value === 'schedules' || tab.value === 'grading') {
      exams.value = await getExams({ keyword: filters.keyword || undefined, classId: filters.courseId || undefined })
      if (tab.value === 'grading') {
        const target = exams.value.find(item => item.id === selectedExamId.value) || exams.value[0]
        if (target) await loadSubmissions(target.id)
        else { selectedExamId.value = null; submissions.value = [] }
      }
    }
  } catch (error) { message(error, '考试数据加载失败') } finally { loading.value = false }
}

async function switchTab(next: Tab) { tab.value = next; filters.keyword = ''; filters.courseId = ''; if (next !== 'grading') { selectedExamId.value = null; submissions.value = [] }; await refresh() }

function resetQuestion() {
  editingId.value = null
  Object.assign(questionForm, { questionType: 'SINGLE', questionContent: '', answerContent: '', analysisContent: '', difficulty: 'NORMAL', status: 'ENABLED', courseId: '', stageName: '', options: [{ optionKey: 'A', optionContent: '' }, { optionKey: 'B', optionContent: '' }] })
}
async function openQuestion(item?: ExamQuestion) {
  resetQuestion()
  if (item) {
    const detail = await getQuestion(item.id); editingId.value = item.id
    Object.assign(questionForm, detail, { courseId: detail.courseStages?.[0]?.courseId || '', stageName: detail.courseStages?.[0]?.stageName || '', options: detail.options?.length ? detail.options : [] })
    if (questionForm.courseId) options.value = await getExamOptions(Number(questionForm.courseId))
  }
  modal.value = 'question'
}
function addOption() { questionForm.options.push({ optionKey: String.fromCharCode(65 + questionForm.options.length), optionContent: '' }) }
async function saveQuestion() {
  try {
    const payload = {
      questionType: questionForm.questionType as ExamQuestion['questionType'], questionContent: questionForm.questionContent,
      answerContent: questionForm.answerContent, analysisContent: questionForm.analysisContent,
      difficulty: questionForm.difficulty as ExamQuestion['difficulty'], status: questionForm.status as 'ENABLED' | 'DISABLED',
      options: isChoice.value ? questionForm.options : [],
      courseStages: questionForm.courseId && questionForm.stageName ? [{ courseId: Number(questionForm.courseId), stageName: questionForm.stageName }] : [],
    }
    editingId.value ? await updateQuestion(editingId.value, payload) : await createQuestion(payload)
    show(editingId.value ? '题目已更新' : '题目已加入题库', 'success'); modal.value = ''; await refresh()
  } catch (error) { message(error, '题目保存失败') }
}
async function toggleQuestion(item: ExamQuestion) { try { await setQuestionStatus(item.id, item.status === 'ENABLED' ? 'DISABLED' : 'ENABLED'); await refresh() } catch (error) { message(error, '状态更新失败') } }
async function removeQuestion(item: ExamQuestion) { if (!confirm(`确认删除题目 #${item.id}？`)) return; try { await deleteQuestion(item.id); await refresh() } catch (error) { message(error, '题目删除失败') } }

async function loadStages(courseId: string) { options.value = await getExamOptions(courseId ? Number(courseId) : undefined) }
function resetPaper() {
  editingId.value = null
  questions.value = []
  Object.assign(paperForm, { paperName: '', courseId: '', stageName: '', totalScore: 100, scores: {} })
}

/** 课程和阶段确定后再向后端加载可用题目，避免先选题再发现课程不匹配。 */
async function loadPaperQuestions(clearSelection = true) {
  if (!paperForm.courseId) {
    questions.value = []
    if (clearSelection) paperForm.scores = {}
    return
  }
  paperQuestionLoading.value = true
  try {
    if (clearSelection) paperForm.scores = {}
    questions.value = await getQuestions({
      status: 'ENABLED',
      courseId: Number(paperForm.courseId),
      stageName: paperForm.stageName || undefined,
    })
  } catch (error) {
    questions.value = []
    message(error, '可用题目加载失败')
  } finally {
    paperQuestionLoading.value = false
  }
}

async function changePaperCourse() {
  paperForm.stageName = ''
  paperForm.scores = {}
  await loadStages(paperForm.courseId)
  await loadPaperQuestions(false)
}

async function openPaper(item?: ExamPaper) {
  resetPaper()
  if (item) {
    const detail = await getPaper(item.id)
    editingId.value = item.id
    Object.assign(paperForm, {
      paperName: detail.paperName,
      courseId: String(detail.courseId),
      stageName: detail.stageName || '',
      totalScore: Number(detail.totalScore),
      scores: Object.fromEntries((detail.questions || []).map(q => [q.questionId, Number(q.questionScore)])),
    })
    await loadStages(String(detail.courseId))
    await loadPaperQuestions(false)
  }
  modal.value = 'paper'
}
function togglePaperQuestion(question: ExamQuestion, checked: boolean) {
  paperForm.scores[question.id] = checked ? 1 : undefined
}
async function savePaper() {
  try {
    if (!paperScoresAreWhole.value) throw new Error('试卷总分和每道题分值必须是整数，例如 5.0、10.0')
    if (!paperCanSave.value) throw new Error(`题目分值合计必须等于试卷总分 ${paperForm.totalScore} 分`)
    const payload = { paperName: paperForm.paperName, courseId: Number(paperForm.courseId), stageName: paperForm.stageName || undefined, totalScore: Number(paperForm.totalScore), questions: selectedPaperQuestions.value.map(q => ({ questionId: q.id, questionScore: Number(paperForm.scores[q.id]) })) }
    editingId.value ? await updatePaper(editingId.value, payload) : await createPaper(payload)
    show(editingId.value ? '试卷已更新' : '试卷已创建', 'success'); modal.value = ''; await refresh()
  } catch (error) { message(error, '试卷保存失败') }
}
async function removePaper(item: ExamPaper) { if (!confirm(`确认删除试卷「${item.paperName}」？`)) return; try { await deletePaper(item.id); await refresh() } catch (error) { message(error, '试卷删除失败') } }

function resetExam() { editingId.value = null; Object.assign(examForm, { paperId: '', classId: '', startTime: '', endTime: '', durationMinutes: 120, invigilatorUserId: '' }) }
/** 从试卷卡片直接进入发布流程，考试场次保存后学生端立即可见。 */
function openPublishPaper(item: ExamPaper) {
  resetExam()
  examForm.paperId = String(item.id)
  const matchingClasses = options.value.classes.filter(clazz => clazz.courseId === item.courseId)
  if (matchingClasses.length === 1) examForm.classId = String(matchingClasses[0].id)
  modal.value = 'exam'
}
async function openExam(item?: ExamSchedule) { resetExam(); if (!papers.value.length) papers.value = await getPapers(); if (item) { const detail = await getExam(item.id); editingId.value = item.id; Object.assign(examForm, { ...detail, paperId: String(detail.paperId), classId: String(detail.classId), invigilatorUserId: String(detail.invigilatorUserId), startTime: datetimeLocal(detail.startTime), endTime: datetimeLocal(detail.endTime) }) } modal.value = 'exam' }
async function saveExam() {
  try {
    const payload = { paperId: Number(examForm.paperId), classId: Number(examForm.classId), startTime: examForm.startTime, endTime: examForm.endTime, durationMinutes: Number(examForm.durationMinutes), invigilatorUserId: Number(examForm.invigilatorUserId) }
    editingId.value ? await updateExam(editingId.value, payload) : await createExam(payload)
    show(editingId.value ? '考试发布信息已更新' : '考试已发布给班级学生', 'success'); modal.value = ''; await refresh()
  } catch (error) { message(error, '考试安排保存失败') }
}
async function toggleAnswer(item: ExamSchedule) { try { await setAnswerVisible(item.id, !item.answerVisible); show(!item.answerVisible ? '答案与成绩已发布' : '答案与成绩已隐藏', 'success'); await refresh() } catch (error) { message(error, '发布状态更新失败') } }
async function removeExam(item: ExamSchedule) { if (!confirm(`确认删除「${item.paperName}」考试安排？`)) return; try { await deleteExam(item.id); await refresh() } catch (error) { message(error, '考试安排删除失败') } }

async function loadSubmissions(examId: number) { selectedExamId.value = examId; try { submissions.value = await getSubmissions(examId) } catch (error) { message(error, '提交记录加载失败') } }
async function openGrade(item: Submission) { try { const detail = await getSubmission(item.recordId); submissionDetail.value = detail; Object.keys(gradingScores).forEach(k => delete gradingScores[Number(k)]); detail.answers.filter(a => !['SINGLE','MULTIPLE','JUDGE'].includes(a.questionType)).forEach(a => gradingScores[a.answerId] = a.score); modal.value = 'grade' } catch (error) { message(error, '答卷加载失败') } }
async function saveGrade() { if (!submissionDetail.value) return; try { const answers = submissionDetail.value.answers.filter(a => !['SINGLE','MULTIPLE','JUDGE'].includes(a.questionType) && gradingScores[a.answerId] !== undefined).map(a => ({ answerId: a.answerId, score: Number(gradingScores[a.answerId]) })); if (answers.some(item => !Number.isInteger(item.score))) throw new Error('人工评分必须是整数，例如 0.0、5.0'); await gradeSubmission(submissionDetail.value.recordId, answers); show('阅卷结果已保存', 'success'); modal.value = ''; if (selectedExamId.value) await loadSubmissions(selectedExamId.value) } catch (error) { message(error, '阅卷保存失败') } }

onMounted(async () => { try { options.value = await getExamOptions(); await refresh() } catch (error) { message(error, '考试管理初始化失败') } })
</script>

<template>
  <div class="exam-page page-enter">
    <section class="exam-hero">
      <div><p class="eyebrow">ASSESSMENT CONTROL ROOM</p><h2>考试控制台</h2><p>从题目资产到组卷、排考与阅卷，一条链路完成教学成果检验。</p></div>
      <div class="exam-hero__metric"><FileQuestion/><span>题库</span><strong>{{ questions.length }}</strong></div>
      <div class="exam-hero__metric"><BookOpenCheck/><span>试卷</span><strong>{{ papers.length }}</strong></div>
      <div class="exam-hero__metric"><CalendarClock/><span>场次</span><strong>{{ exams.length }}</strong></div>
    </section>

    <nav class="exam-tabs">
      <button :class="{ active: tab === 'questions' }" @click="switchTab('questions')"><FileQuestion/>题库管理</button>
      <button :class="{ active: tab === 'papers' }" @click="switchTab('papers')"><BookOpenCheck/>试卷管理</button>
      <button :class="{ active: tab === 'schedules' }" @click="switchTab('schedules')"><CalendarClock/>考试发布</button>
      <button :class="{ active: tab === 'grading' }" @click="switchTab('grading')"><ClipboardList/>阅卷管理</button>
    </nav>

    <section class="exam-toolbar">
      <div class="exam-search"><Search :size="17"/><input v-model="filters.keyword" :placeholder="tab === 'questions' ? '搜索题干' : '搜索试卷或班级'" @keyup.enter="refresh"/></div>
      <select v-if="tab === 'questions' || tab === 'papers'" v-model="filters.courseId"><option value="">全部课程</option><option v-for="item in options.courses" :key="item.id" :value="item.id">{{ item.courseName }}</option></select>
      <select v-if="tab === 'questions'" v-model="filters.type"><option value="">全部题型</option><option v-for="item in ['SINGLE','MULTIPLE','JUDGE','FILL','SHORT','PROGRAMMING']" :key="item" :value="item">{{ typeName(item) }}</option></select>
      <button class="button button--dark" @click="refresh"><RefreshCw :class="{spin: loading}" :size="17"/>查询</button>
      <button v-if="tab !== 'grading'" class="button exam-create" @click="tab === 'questions' ? openQuestion() : tab === 'papers' ? openPaper() : openExam()"><Plus :size="17"/>{{ tab === 'questions' ? '新增题目' : tab === 'papers' ? '创建试卷' : '发布考试' }}</button>
    </section>

    <section class="exam-board">
      <div v-if="loading" class="exam-empty">正在整理考试数据…</div>
      <template v-else-if="tab === 'questions'">
        <article v-for="item in questions" :key="item.id" class="question-card">
          <header><span class="exam-index">Q{{ String(item.id).padStart(3,'0') }}</span><span class="exam-pill">{{ typeName(item.questionType) }}</span><span class="exam-pill exam-pill--warm">{{ difficultyName(item.difficulty) }}</span><i :class="item.status === 'ENABLED' ? 'is-online' : ''">{{ item.status === 'ENABLED' ? '启用' : '停用' }}</i></header>
          <h3>{{ item.questionContent }}</h3><p>{{ item.courseNames || '未关联课程' }} · {{ item.stageNames || '未关联阶段' }}</p>
          <footer><span>答案：{{ item.answerContent }}</span><div><button @click="toggleQuestion(item)">{{ item.status === 'ENABLED' ? '停用' : '启用' }}</button><button @click="openQuestion(item)">编辑</button><button class="danger" @click="removeQuestion(item)"><Trash2 :size="15"/></button></div></footer>
        </article>
        <div v-if="!questions.length" class="exam-empty">题库暂时为空，可以先创建第一道题。</div>
      </template>

      <div v-else-if="tab === 'papers'" class="exam-grid">
        <article v-for="item in papers" :key="item.id" class="paper-card"><div class="paper-card__mark"><BookOpenCheck/></div><p>EXAM PAPER · {{ item.id }}</p><h3>{{ item.paperName }}</h3><span>{{ item.courseName }} · {{ item.stageName || '全课程' }}</span><div><strong>{{ formatScore(item.totalScore) }}</strong><small>总分</small><strong>{{ item.questionCount }}</strong><small>题目</small><strong>{{ item.examUseCount }}</strong><small>场次</small></div><footer><button class="publish-button" @click="openPublishPaper(item)"><Send :size="15"/>发布给学生</button><button @click="openPaper(item)">编辑试卷</button><button class="danger" @click="removePaper(item)">删除</button></footer></article>
        <div v-if="!papers.length" class="exam-empty">还没有试卷，请从已启用题目中创建。</div>
      </div>

      <div v-else-if="tab === 'schedules'" class="schedule-list">
        <div class="exam-workflow-note"><Send/><div><strong>这里就是考试发布管理</strong><span>选择试卷、班级和开放时间并保存后，学生会立即在学生端“我的考试”中看到；未到开考时间不能进入答题。</span></div></div>
        <article v-for="item in exams" :key="item.id"><div class="schedule-date"><b>{{ new Date(item.startTime).getDate() }}</b><span>{{ new Date(item.startTime).toLocaleString('zh-CN',{month:'short'}) }}</span></div><div class="schedule-main"><p>{{ item.courseName }} · {{ item.classPeriod }}</p><h3>{{ item.paperName }}</h3><span>{{ formatTime(item.startTime) }} — {{ formatTime(item.endTime) }} · {{ item.durationMinutes }} 分钟</span><em>已发布 · 学生端可见</em></div><div class="schedule-person"><ShieldCheck/><span>监考</span><strong>{{ item.invigilatorName || '未识别' }}</strong></div><div class="schedule-actions"><button @click="toggleAnswer(item)">{{ item.answerVisible ? '隐藏答案' : '发布答案' }}</button><button @click="openExam(item)">编辑发布</button><button class="danger" @click="removeExam(item)">撤销发布</button></div></article>
        <div v-if="!exams.length" class="exam-empty">还没有发布考试，可从试卷卡片直接发布给学生。</div>
      </div>

      <div v-else class="grading-section">
        <div class="grading-rule-banner"><CheckCircle2/><div><strong>判分规则</strong><span>单选题、多选题、判断题在学生交卷后由系统自动判分；填空题、简答题、编程题进入人工阅卷。</span></div></div>
        <div class="grading-layout">
          <aside><h3>全部已发布考试</h3><p>进入本页默认展示全部场次，并自动打开最近一场。</p><button v-for="item in exams" :key="item.id" :class="{active:selectedExamId===item.id}" @click="loadSubmissions(item.id)"><strong>{{ item.paperName }}</strong><span>{{ item.classPeriod }} · {{ formatTime(item.startTime) }}</span><small>{{ item.gradedCount || 0 }}/{{ item.submissionCount || 0 }} 已完成</small></button></aside>
          <div class="grading-table"><table><thead><tr><th>学生</th><th>交卷状态</th><th>阅卷状态</th><th>成绩</th><th></th></tr></thead><tbody><tr v-for="item in submissions" :key="item.recordId"><td><strong>{{ item.studentName }}</strong><small>{{ item.studentNo }}</small></td><td>{{ item.status }}</td><td><span class="exam-pill">{{ item.gradingStatus }}</span></td><td>{{ item.score == null ? '—' : formatScore(item.score) }}</td><td><button @click="openGrade(item)">{{ item.gradingStatus === 'COMPLETED' ? '查看结果' : '人工阅卷' }}</button></td></tr></tbody></table><div v-if="!exams.length" class="exam-empty">暂无已发布考试，请先发布考试。</div><div v-else-if="!submissions.length" class="exam-empty">该场次还没有学生交卷。</div></div>
        </div>
      </div>
    </section>

    <div v-if="modal" class="exam-modal" @mousedown.self="modal = ''"><section>
      <header><div><p class="eyebrow">EXAM WORKFLOW</p><h2>{{ modal === 'question' ? (editingId ? '编辑题目' : '新增题目') : modal === 'paper' ? (editingId ? '编辑试卷' : '创建试卷') : modal === 'exam' ? (editingId ? '编辑考试发布' : '发布考试') : '答卷详情与阅卷' }}</h2></div><button @click="modal = ''"><X/></button></header>

      <form v-if="modal === 'question'" class="exam-form" @submit.prevent="saveQuestion"><label>题型<select v-model="questionForm.questionType"><option v-for="item in ['SINGLE','MULTIPLE','JUDGE','FILL','SHORT','PROGRAMMING']" :value="item">{{ typeName(item) }}</option></select></label><label>难度<select v-model="questionForm.difficulty"><option v-for="item in ['VERY_EASY','EASY','NORMAL','HARD','VERY_HARD']" :value="item">{{ difficultyName(item) }}</option></select></label><label class="wide">题目内容<textarea v-model="questionForm.questionContent" required/></label><template v-if="isChoice"><div v-for="(item,index) in questionForm.options" :key="index" class="option-row"><input v-model="item.optionKey" maxlength="2"/><input v-model="item.optionContent" required placeholder="选项内容"/><button v-if="questionForm.options.length>2" type="button" @click="questionForm.options.splice(index,1)"><X/></button></div><button type="button" class="link-button" @click="addOption">+ 增加选项</button></template><label class="wide">正确答案<input v-model="questionForm.answerContent" required placeholder="多选题使用英文逗号，如 A,C"/></label><label>关联课程<select v-model="questionForm.courseId" @change="loadStages(questionForm.courseId)"><option value="">不关联</option><option v-for="item in options.courses" :value="item.id">{{item.courseName}}</option></select></label><label>课程阶段<select v-model="questionForm.stageName"><option value="">请选择</option><option v-for="item in options.stages" :value="item">{{item}}</option></select></label><label class="wide">答案解析<textarea v-model="questionForm.analysisContent"/></label><footer><button type="button" @click="modal=''">取消</button><button class="primary">保存题目</button></footer></form>

      <form v-else-if="modal === 'paper'" class="exam-form" @submit.prevent="savePaper">
        <div class="wide paper-step"><b>01</b><div><strong>先确定试卷范围</strong><span>课程和阶段决定下面能够选择哪些题目</span></div></div>
        <label>课程
          <select v-model="paperForm.courseId" required @change="changePaperCourse">
            <option value="">请先选择课程</option>
            <option v-for="item in options.courses" :key="item.id" :value="item.id">{{ item.courseName }}</option>
          </select>
        </label>
        <label>阶段
          <select v-model="paperForm.stageName" :disabled="!paperForm.courseId" @change="loadPaperQuestions(true)">
            <option value="">全课程</option>
            <option v-for="item in options.stages" :key="item" :value="item">{{ item }}</option>
          </select>
          <small v-if="!paperForm.courseId">选择课程后才能选择阶段</small>
        </label>

        <div class="wide paper-step"><b>02</b><div><strong>填写试卷资料</strong><span>试卷总分默认 100 分，也可以按实际考试修改</span></div></div>
        <label>试卷名称<input v-model="paperForm.paperName" required placeholder="例如：Java 基础阶段测试" /></label>
        <label>试卷总分<input v-model.number="paperForm.totalScore" type="number" min="1" step="1" required /></label>

        <div class="wide paper-step"><b>03</b><div><strong>选择题目并分配分值</strong><span>每道题都要填写分值，合计必须等于试卷总分</span></div></div>
        <div class="wide paper-score-notice" :class="{ complete: paperCanSave, invalid: paperScoreDifference < 0 }">
          <div><strong>{{ formatScore(paperScoreSum) }}</strong><span>/ {{ formatScore(paperForm.totalScore) }} 分</span></div>
          <p v-if="!paperScoresAreWhole">分值只能填写整数，例如 5.0、10.0。</p>
          <p v-else-if="paperCanSave">分值已配平，可以保存试卷。</p>
          <p v-else-if="paperScoreDifference > 0">题目合计还差 {{ paperScoreDifference }} 分，请继续选择题目或调整每题分值。</p>
          <p v-else>题目合计超出 {{ Math.abs(paperScoreDifference) }} 分，请降低部分题目分值。</p>
        </div>
        <div class="wide paper-picker">
          <header><strong>当前范围内的可用题目</strong><span>已选 {{ selectedPaperQuestions.length }} 题</span></header>
          <div v-if="!paperForm.courseId" class="paper-picker__empty">请先选择课程，系统再加载该课程已关联且已启用的题目。</div>
          <div v-else-if="paperQuestionLoading" class="paper-picker__empty">正在加载可用题目…</div>
          <div v-else-if="!questions.length" class="paper-picker__empty">
            当前课程{{ paperForm.stageName ? `的「${paperForm.stageName}」阶段` : '' }}没有可用题目，请先到题库关联课程和阶段，并启用题目。
          </div>
          <label v-for="item in questions" v-else :key="item.id">
            <input type="checkbox" :checked="paperForm.scores[item.id] !== undefined" @change="togglePaperQuestion(item, ($event.target as HTMLInputElement).checked)" />
            <span><b>{{ typeName(item.questionType) }}</b>{{ item.questionContent }}</span>
            <input v-if="paperForm.scores[item.id] !== undefined" v-model.number="paperForm.scores[item.id]" type="number" min="1" step="1" placeholder="整数分值" />
          </label>
        </div>
        <footer class="paper-form-footer">
          <span v-if="!paperCanSave">保存条件：分值必须为整数，且题目合计等于 {{ formatScore(paperForm.totalScore) }} 分。</span>
          <span v-else>题目与总分校验通过。</span>
          <button type="button" @click="modal = ''">取消</button>
          <button class="primary" :disabled="!paperCanSave" :title="paperCanSave ? '保存试卷' : `题目合计必须等于 ${paperForm.totalScore} 分`">保存试卷</button>
        </footer>
      </form>
      <form v-else-if="modal === 'exam'" class="exam-form" @submit.prevent="saveExam"><div class="wide publish-hint"><Send/><div><strong>{{ editingId ? '修改考试发布信息' : '将试卷发布给指定班级' }}</strong><span>保存后学生端立即可见，同一张试卷可以按不同班级和时间发布多场考试。</span></div></div><label>发布试卷<select v-model="examForm.paperId" required><option value="">请选择试卷</option><option v-for="item in papers" :value="item.id">{{item.paperName}} · {{item.courseName}}</option></select></label><label>接收班级<select v-model="examForm.classId" required><option value="">请选择班级</option><option v-for="item in options.classes" :value="item.id">{{item.classPeriod}} · {{item.courseName}}</option></select></label><label>开放答题时间<input v-model="examForm.startTime" type="datetime-local" required/></label><label>场次截止时间<input v-model="examForm.endTime" type="datetime-local" required/></label><label>学生答题时长（分钟）<input v-model.number="examForm.durationMinutes" type="number" min="1" required/></label><label>监考人员<select v-model="examForm.invigilatorUserId" required><option value="">请选择监考人员</option><option v-for="item in options.invigilators" :value="item.id">{{item.userName}} · {{item.phone || '无手机号'}}</option></select></label><p class="wide form-hint">学生只能在开放时间内进入考试；个人截止时间取“进入考试时间 + 答题时长”和“场次截止时间”中的较早值。</p><footer><button type="button" @click="modal=''">取消</button><button class="primary"><Send :size="16"/>{{ editingId ? '保存修改' : '确认发布' }}</button></footer></form>

      <div v-else-if="submissionDetail" class="grade-sheet"><div class="grading-rule-banner grading-rule-banner--sheet"><CheckCircle2/><div><strong>本卷判分方式</strong><span>选择题与判断题已经自动判分；填空、简答和编程题需要教师人工评分。</span></div></div><div class="grade-student"><strong>{{submissionDetail.studentName}}</strong><span>{{submissionDetail.studentNo}} · {{submissionDetail.paperName}}</span></div><article v-for="(answer,index) in submissionDetail.answers" :key="answer.answerId"><header><b>{{index+1}}. {{answer.questionContent}}</b><span>{{typeName(answer.questionType)}} · {{formatScore(answer.questionScore)}}分</span></header><p>学生答案：{{answer.answerContent || '未作答'}}</p><small>标准答案：{{answer.correctAnswer}}</small><label v-if="!['SINGLE','MULTIPLE','JUDGE'].includes(answer.questionType)">人工评分<input v-model.number="gradingScores[answer.answerId]" type="number" min="0" :max="answer.questionScore" step="1"/></label><strong v-else>系统判分：{{formatScore(answer.score ?? 0)}} 分</strong></article><footer><button @click="modal=''">关闭</button><button class="primary" @click="saveGrade"><CheckCircle2/>保存阅卷</button></footer></div>
    </section></div>
  </div>
</template>

<style src="@/styles/exam.css"></style>
