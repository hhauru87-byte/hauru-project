<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { Activity, CheckCircle2, FlaskConical, LoaderCircle, MessageCircleQuestion, Play, RefreshCw, Search, XCircle } from 'lucide-vue-next'
import { clarifyEvalResult, createEvalRun, getEvalQuestions, getEvalRun, getEvalRunResults, getEvalRuns } from '@/api/textToSql'
import { useToast } from '@/composables/toast'
import type { EvalQuestion, EvalRun, EvalRunResult } from '@/types/textToSql'

const { show } = useToast()
const runs = ref<EvalRun[]>([])
const activeSamples = ref<EvalQuestion[]>([])
const results = ref<EvalRunResult[]>([])
const selected = ref<EvalRun | null>(null)
const loading = ref(false)
const creating = ref(false)
const createOpen = ref(false)
const detailOpen = ref(false)
const clarifyText = reactive<Record<number, string>>({})
const filters = reactive({ status: '', pageNum: 1, pageSize: 20 })
const form = reactive({ name: '', selectedIds: [] as number[] })
let pollTimer: number | undefined
const selectedCount = computed(() => form.selectedIds.length)
const evalRunStatusLabels: Record<string, string> = {
  RUNNING: '执行中',
  WAITING_CLARIFICATION: '等待澄清',
  COMPLETED: '已完成',
  FAILED: '任务异常',
}
const evalTargetLabels: Record<string, string> = {
  ROUTING: '业务路由', TABLE_SELECTION: '表选择', SQL_GENERATION: 'SQL 生成',
  EXECUTION: 'SQL 执行', ANALYSIS: '结果分析', END_TO_END: '端到端流程', ANSWER: '回答质量',
}
const failureTypeLabels: Record<string, string> = {
  CLARIFICATION_REQUIRED: '需要补充澄清', ROUTING_ERROR: '业务路由错误',
  SQL_ACTION_ERROR: 'SQL 动作错误', TABLE_SELECTION_ERROR: '表选择错误',
  FIELD_SELECTION_ERROR: '字段选择错误', SQL_GENERATION_ERROR: 'SQL 生成错误',
  EXECUTION_ERROR: 'SQL 执行错误', QUERY_ERROR: 'SQL 查询错误', ANALYSIS_ERROR: '结果分析错误',
  CLARIFICATION_ERROR: '澄清判断错误', CLARIFICATION_RUNNING: '正在继续澄清', RUN_ERROR: '运行异常',
}
const assertionKeyLabels: Record<string, string> = {
  business_id: '业务标识', business_name: '业务名称', question_type: '问题类型',
  action: '执行动作', sql_action: '执行动作', used_tables: '使用表', used_fields: '使用字段',
  sql: '生成 SQL', generated_sql: '生成 SQL', executed_sql: '执行 SQL',
  final_answer: '最终回答', interrupted: '等待澄清',
}
const assertionOperatorLabels: Record<string, string> = {
  EQ: '等于', NE: '不等于', CONTAINS: '包含', NOT_CONTAINS: '不包含',
  IS_EMPTY: '为空', IS_NOT_EMPTY: '不为空', GT: '大于', GTE: '大于或等于', SEMANTIC_MATCH: '语义匹配',
}

/** 任务失败表示任务级异常；样本未通过仍属于任务已完成。 */
function evalRunStatusText(status?: string) {
  return status ? evalRunStatusLabels[status] || status : '—'
}

function labelOf(labels: Record<string, string>, value?: string) {
  return value ? labels[value] || value : '—'
}

/** 读取评测任务列表；存在执行中或等待澄清的任务时保留轻量轮询。 */
async function loadRuns(quiet = false) {
  if (!quiet) loading.value = true
  try {
    const page = await getEvalRuns(filters)
    runs.value = page.list
    schedulePoll(page.list.some(item => item.status === 'RUNNING'))
  } catch (error) { if (!quiet) show(error instanceof Error ? error.message : '评测任务加载失败', 'error') }
  finally { loading.value = false }
}

function schedulePoll(enabled: boolean) {
  if (pollTimer) window.clearTimeout(pollTimer)
  pollTimer = enabled ? window.setTimeout(() => loadRuns(true), 3000) : undefined
}

/** 打开创建面板时只加载 ACTIVE 样本，后端还会再次校验选择范围。 */
async function openCreate() {
  try {
    const page = await getEvalQuestions({ status: 'ACTIVE', pageNum: 1, pageSize: 100 })
    activeSamples.value = page.list
    form.name = `Text-to-SQL评测-${new Date().toLocaleString('zh-CN', { month: '2-digit', day: '2-digit', hour: '2-digit', minute: '2-digit' })}`
    form.selectedIds = []
    createOpen.value = true
  } catch (error) { show(error instanceof Error ? error.message : '启用样本加载失败', 'error') }
}

/** 创建异步评测任务，接口返回后立即进入任务详情。 */
async function startRun() {
  if (!form.name.trim()) return show('请输入任务名称', 'error')
  if (!form.selectedIds.length) return show('至少选择一个启用的评测样本', 'error')
  creating.value = true
  try {
    const id = await createEvalRun(form.name.trim(), form.selectedIds)
    createOpen.value = false
    show('评测任务已开始', 'success')
    await loadRuns()
    await openDetail(id)
  } catch (error) { show(error instanceof Error ? error.message : '评测任务创建失败', 'error') }
  finally { creating.value = false }
}

/** 同时读取任务汇总和逐样本、逐断言结果。 */
async function openDetail(id: number) {
  try {
    const [task, items] = await Promise.all([getEvalRun(id), getEvalRunResults(id)])
    selected.value = task
    results.value = items
    detailOpen.value = true
  } catch (error) { show(error instanceof Error ? error.message : '评测结果加载失败', 'error') }
}

/** 为等待澄清的单条结果补充信息，沿用原会话继续执行并重新汇总任务。 */
async function continueResult(result: EvalRunResult) {
  const answer = (clarifyText[result.id] || '').trim()
  if (!answer) return show('请输入澄清内容', 'error')
  try {
    await clarifyEvalResult(result.id, answer)
    show('已继续执行该评测样本', 'success')
    clarifyText[result.id] = ''
    if (selected.value) await openDetail(selected.value.id)
    await loadRuns(true)
  } catch (error) { show(error instanceof Error ? error.message : '继续评测失败', 'error') }
}

function toggleSample(id: number) {
  const index = form.selectedIds.indexOf(id)
  if (index >= 0) form.selectedIds.splice(index, 1)
  else form.selectedIds.push(id)
}

onMounted(loadRuns)
onBeforeUnmount(() => { if (pollTimer) window.clearTimeout(pollTimer) })
</script>

<template>
  <div class="run-page page-enter">
    <section class="hero"><div><p>REGRESSION CONTROL</p><h2>评测任务</h2><span>批量执行启用样本，按通过率和失败环节观察 Text-to-SQL 行为变化。</span></div><FlaskConical :size="58" /></section>
    <section class="toolbar"><select v-model="filters.status"><option value="">全部状态</option><option value="RUNNING">执行中</option><option value="WAITING_CLARIFICATION">等待澄清</option><option value="COMPLETED">已完成</option><option value="FAILED">任务异常</option></select><button @click="loadRuns()"><Search :size="15" />查询</button><button @click="filters.status='';loadRuns()"><RefreshCw :size="15" />重置</button><button class="primary push" @click="openCreate"><Play :size="15" />发起评测</button></section>
    <section class="task-grid"><article v-for="run in runs" :key="run.id" @click="openDetail(run.id)"><header><span>#{{ run.id }}</span><b :class="run.status.toLowerCase()">{{ evalRunStatusText(run.status) }}</b></header><h3>{{ run.name }}</h3><div class="rate"><strong>{{ Number(run.pass_rate || 0).toFixed(1) }}%</strong><span>通过率</span></div><div class="bar"><i :style="{width:`${Number(run.pass_rate || 0)}%`}"></i></div><footer><span><CheckCircle2 :size="14" />{{ run.pass_count || 0 }} 通过</span><span><XCircle :size="14" />{{ run.fail_count || 0 }} 未通过</span><span>{{ run.sample_count || 0 }} 样本</span></footer></article><div v-if="loading" class="empty"><LoaderCircle class="spin" :size="26" />正在加载评测任务…</div><div v-else-if="!runs.length" class="empty"><Activity :size="28" />暂无评测任务</div></section>

    <Teleport to="body">
    <Transition name="eval-drawer">
    <div v-if="createOpen" class="mask" @click.self="createOpen=false"><aside class="panel narrow"><header><div><p>NEW EVALUATION</p><h3>发起评测任务</h3></div><button @click="createOpen=false">×</button></header><div class="body"><label>任务名称<input v-model="form.name" /></label><div class="sample-head"><b>选择启用样本</b><span>已选 {{ selectedCount }} / {{ activeSamples.length }}</span></div><button v-for="sample in activeSamples" :key="sample.id" class="sample" :class="{selected:form.selectedIds.includes(sample.id)}" @click="toggleSample(sample.id)"><i></i><span><strong>{{ sample.question }}</strong><small>{{ sample.business_name }} · {{ labelOf(evalTargetLabels, sample.eval_target) }} · {{ sample.assertion_count || 0 }} 条断言</small></span></button><div v-if="!activeSamples.length" class="empty">暂无已启用的评测样本，请先到“评测样本”中检查候选样本的断言并启用</div></div><footer><button @click="createOpen=false">取消</button><button class="primary" :disabled="creating" @click="startRun"><LoaderCircle v-if="creating" class="spin" :size="15" /><Play v-else :size="15" />开始执行</button></footer></aside></div>
    </Transition>
    </Teleport>

    <Teleport to="body">
    <Transition name="eval-drawer">
    <div v-if="detailOpen && selected" class="mask" @click.self="detailOpen=false"><aside class="panel"><header><div><p>EVALUATION REPORT</p><h3>{{ selected.name }}</h3></div><button @click="detailOpen=false">×</button></header><div class="body"><section class="overview"><div><strong>{{ Number(selected.pass_rate || 0).toFixed(1) }}%</strong><span>通过率</span></div><div><strong>{{ selected.pass_count || 0 }}</strong><span>通过</span></div><div><strong>{{ selected.fail_count || 0 }}</strong><span>未通过</span></div><div><strong>{{ selected.sample_count || 0 }}</strong><span>样本数</span></div></section><article v-for="result in results" :key="result.id" class="result"><header><span :class="{pass:Boolean(result.passed)}"><CheckCircle2 v-if="result.passed" :size="16" /><MessageCircleQuestion v-else-if="result.failure_type==='CLARIFICATION_REQUIRED'" :size="16" /><XCircle v-else :size="16" /></span><div><strong>{{ result.question }}</strong><small>{{ result.passed ? '通过' : labelOf(failureTypeLabels, result.failure_type) }} · {{ result.duration_ms || 0 }} ms</small></div></header><p v-if="result.failure_reason">{{ result.failure_reason }}</p><details><summary>查看 SQL、答案和断言明细</summary><pre>{{ result.actual_sql || '未生成 SQL' }}</pre><p class="answer">{{ result.actual_answer || result.execution_error || '未生成回答' }}</p><ul><li v-for="assertion in result.assertions" :key="assertion.id" :class="{ok:Boolean(assertion.passed)}"><b>{{ labelOf(assertionKeyLabels, assertion.actual_key) }}</b><span>{{ labelOf(assertionOperatorLabels, assertion.operator) }} {{ assertion.expected_value || '' }}</span><em>{{ assertion.passed ? '通过' : assertion.failure_reason }}</em></li></ul></details><div v-if="result.failure_type==='CLARIFICATION_REQUIRED'" class="clarify"><input v-model="clarifyText[result.id]" placeholder="补充模型需要的信息" /><button class="primary" @click="continueResult(result)">继续执行</button></div></article><div v-if="!results.length" class="empty">任务刚刚创建，正在等待第一条结果…</div></div></aside></div>
    </Transition>
    </Teleport>
  </div>
</template>

<style scoped>
.run-page{display:grid;gap:18px;color:#173d35}.hero{min-height:130px;display:flex;align-items:center;justify-content:space-between;padding:24px 32px;border-radius:18px;background:radial-gradient(circle at 92% 0,rgba(187,121,73,.26),transparent 35%),linear-gradient(125deg,#143b33,#25332e);color:#effaf7}.hero p,.panel>header p{margin:0;color:#73b8a6;font:700 9px Georgia;letter-spacing:.18em}.hero h2{margin:7px 0;font:600 28px "STSong",serif}.hero span{color:#aec9c1;font-size:11px}.hero svg{color:#d79b71;opacity:.55}.toolbar{display:flex;gap:8px;padding:14px;border:1px solid #dce5e1;border-radius:14px;background:#fff}.toolbar select,.toolbar button,.panel input,.panel button{height:38px;padding:0 12px;border:1px solid #d5e0dc;border-radius:8px;background:#fff;color:#3e5d54}.toolbar button,.panel button{display:inline-flex;align-items:center;justify-content:center;gap:6px;font-weight:700}.push{margin-left:auto}.primary{border-color:#173d35!important;background:#173d35!important;color:#fff!important}.task-grid{display:grid;grid-template-columns:repeat(3,minmax(260px,1fr));gap:14px}.task-grid>article{padding:18px;border:1px solid #dce5e1;border-radius:14px;background:#fff;box-shadow:0 8px 24px rgba(31,62,55,.05);cursor:pointer;transition:.18s}.task-grid>article:hover{transform:translateY(-2px);border-color:#9bc8bb}.task-grid article>header{display:flex;justify-content:space-between;color:#8a9a95;font-size:9px}.task-grid header b{padding:4px 7px;border-radius:999px;background:#eef3f1;color:#547067}.task-grid header b.completed{background:#e5f4ef;color:#18705c}.task-grid header b.failed{background:#fff0ed;color:#ac493a}.task-grid header b.waiting_clarification{background:#fff4e2;color:#a66725}.task-grid h3{min-height:42px;margin:14px 0;font:600 16px/1.45 "STSong",serif}.rate{display:flex;align-items:baseline;gap:8px}.rate strong{font:700 28px Georgia;color:#1b785f}.rate span{color:#8a9a95;font-size:9px}.bar{height:5px;margin:9px 0 15px;border-radius:9px;background:#e7eeeb;overflow:hidden}.bar i{display:block;height:100%;background:linear-gradient(90deg,#257f69,#7fb9a9)}.task-grid footer{display:flex;gap:13px;color:#758a83;font-size:9px}.task-grid footer span{display:flex;align-items:center;gap:4px}.empty{min-height:170px;display:grid;place-items:center;align-content:center;gap:8px;color:#8da099}.mask{position:fixed;inset:0;z-index:80;display:flex;justify-content:flex-end;background:rgba(8,26,22,.46)}
.eval-drawer-enter-active,.eval-drawer-leave-active{transition:background-color .22s ease}
.eval-drawer-enter-active .panel,.eval-drawer-leave-active .panel{transition:transform .28s cubic-bezier(.22,.75,.2,1)}
.eval-drawer-enter-from,.eval-drawer-leave-to{background:rgba(8,26,22,0)}
.eval-drawer-enter-from .panel,.eval-drawer-leave-to .panel{transform:translateX(100%)}.panel{width:50vw;min-width:0;height:100%;overflow:auto;background:#f5f8f6;box-shadow:-24px 0 70px rgba(10,28,24,.28)}.panel.narrow{width:50vw}.panel>header{position:sticky;top:0;z-index:2;display:flex;justify-content:space-between;align-items:center;padding:20px 24px;background:#173d35;color:#fff}.panel h3{margin:4px 0 0}.panel>header button{border:0;background:transparent;color:#fff;font-size:24px}.body{display:grid;gap:12px;padding:18px}.body>label{display:grid;gap:7px;color:#71847e;font-size:10px}.sample-head{display:flex;justify-content:space-between;margin-top:8px}.sample-head span{color:#81938d;font-size:9px}.sample{width:100%;height:auto!important;justify-content:flex-start!important;padding:12px!important;text-align:left!important}.sample i{width:15px;height:15px;border:1px solid #aebfba;border-radius:4px}.sample.selected{border-color:#25826b;background:#edf7f3}.sample.selected i{background:#25826b;box-shadow:inset 0 0 0 3px #edf7f3}.sample span{display:grid;gap:4px}.sample small{color:#80928c}.panel>footer{position:sticky;bottom:0;display:flex;justify-content:flex-end;gap:8px;padding:14px 20px;border-top:1px solid #dce5e1;background:#fff}.overview{display:grid;grid-template-columns:repeat(4,1fr);gap:9px}.overview div{display:grid;gap:4px;padding:16px;border:1px solid #dce5e1;border-radius:10px;background:#fff}.overview strong{font:700 24px Georgia;color:#1a765f}.overview span{color:#85958f;font-size:9px}.result{padding:16px;border:1px solid #dce5e1;border-radius:12px;background:#fff}.result>header{display:flex;gap:10px}.result>header>span{width:32px;height:32px;display:grid;place-items:center;border-radius:8px;background:#fff0ed;color:#b14e3f}.result>header>span.pass{background:#e7f5f0;color:#19715d}.result>header div{display:grid;gap:4px}.result small{color:#84958f}.result>p{color:#a95142;font-size:10px}.result details{margin-top:11px}.result summary{cursor:pointer;color:#2d7b68;font-size:10px}.result pre{overflow:auto;padding:12px;border-radius:8px;background:#122b26;color:#cce2dc;font:10px/1.6 Consolas}.answer{color:#45635b!important;line-height:1.7}.result ul{list-style:none;padding:0}.result li{display:grid;grid-template-columns:110px 1fr 1.5fr;gap:8px;padding:8px;border-bottom:1px solid #e8edeb;color:#a54f40;font-size:9px}.result li.ok{color:#24725f}.result li em{font-style:normal}.clarify{display:flex;gap:8px;margin-top:12px}.clarify input{flex:1}.spin{animation:spin 1s linear infinite}@keyframes spin{to{transform:rotate(360deg)}}@media(max-width:1000px){.task-grid{grid-template-columns:1fr 1fr}.panel,.panel.narrow{width:100vw;min-width:0}}@media(max-width:650px){.task-grid{grid-template-columns:1fr}.overview{grid-template-columns:1fr 1fr}.result li{grid-template-columns:1fr}.toolbar>*{flex:1}.push{margin:0}}

/* 评测报告保留半屏抽屉，同时提高结果、断言和状态信息的可读性。 */
.run-page{min-width:0;max-width:100%}
.toolbar,.task-grid{min-width:0;max-width:100%}
.toolbar select,.toolbar button,.panel input,.panel button{font-size:12px}
.task-grid article>header,.task-grid footer,.rate span{font-size:11px}
.task-grid header b{font-size:10px}
.panel .body>label,.sample-head span,.sample small{font-size:11px}
.overview span{font-size:10px}
.result small,.result>p,.result summary{font-size:11px;line-height:1.6}
.result pre{font-size:11px}
.answer{font-size:12px}
.result li{grid-template-columns:120px minmax(150px,1fr) minmax(0,1.5fr);font-size:11px;line-height:1.55}
@media(max-width:1180px){.task-grid{grid-template-columns:1fr 1fr}}
@media(max-width:700px){.result li{grid-template-columns:1fr}}
</style>




