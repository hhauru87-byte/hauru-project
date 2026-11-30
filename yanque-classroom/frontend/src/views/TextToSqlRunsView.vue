<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { BookmarkPlus, Check, CheckCircle2, ChevronLeft, ChevronRight, Clock3, Database, MessageSquareWarning, RefreshCw, Search, XCircle } from 'lucide-vue-next'
import { createEvalQuestionFromRun, getTextToSqlRun, getTextToSqlRuns, submitTextToSqlFeedback } from '@/api/textToSql'
import { useToast } from '@/composables/toast'
import type { TextToSqlRun } from '@/types/textToSql'

const { show } = useToast()
const loading = ref(false)
const detailLoading = ref(false)
const addingSampleIds = ref<number[]>([])
const rows = ref<TextToSqlRun[]>([])
const total = ref(0)
const selected = ref<TextToSqlRun | null>(null)
const advancedOpen = ref(false)
const feedback = reactive({ result: 'CORRECT', errorType: '', comment: '' })
const filters = reactive({ keyword: '', conversationId: '', sourceType: 'USER', businessId: '', questionType: '', status: '', sqlAction: '', clarified: '', feedbackResult: '', pageNum: 1, pageSize: 10 })
const runStatusLabels: Record<string, string> = {
  RUNNING: '运行中',
  INTERRUPTED: '等待澄清',
  COMPLETED: '已完成',
  FAILED: '失败',
}
const questionTypeLabels: Record<string, string> = {
  query: '数据查询', chat: '业务问答', update: '数据变更', unclear: '待识别',
}
const sqlActionLabels: Record<string, string> = {
  generate_sql: '生成 SQL', need_metric: '补充统计口径', need_clarification: '需要澄清',
  need_schema: '补充表结构', out_of_scope: '超出范围', unsupported: '暂不支持',
}
const feedbackErrorTypeLabels: Record<string, string> = {
  ROUTING_ERROR: '业务路由错误', SQL_GENERATION_ERROR: 'SQL 生成错误',
  QUERY_ERROR: 'SQL 查询错误', ANALYSIS_ERROR: '结果分析错误', OTHER: '其他问题',
}

/** 将后端运行状态转换为管理员能直接理解的中文，未知状态仍保留原值便于排查。 */
function runStatusText(status?: string) {
  return status ? runStatusLabels[status] || status : '—'
}

function enumText(labels: Record<string, string>, value?: string) {
  return value ? labels[value] || value : '—'
}

/** 按当前筛选条件读取用户触发的数据分析运行，不混入评测任务产生的运行。 */
async function loadRuns() {
  loading.value = true
  try {
    const data = await getTextToSqlRuns(filters)
    rows.value = data.list
    total.value = data.total
  } catch (error) { show(error instanceof Error ? error.message : '运行记录加载失败', 'error') }
  finally { loading.value = false }
}

/** 打开一次运行的完整审计详情，包括 LangGraph 节点状态快照与历史反馈。 */
async function openDetail(id: number) {
  detailLoading.value = true
  try {
    selected.value = await getTextToSqlRun(id)
    feedback.result = selected.value.feedback_result || 'CORRECT'
    feedback.errorType = selected.value.feedback_error_type || ''
    feedback.comment = selected.value.feedback_comment || ''
  } catch (error) { show(error instanceof Error ? error.message : '运行详情加载失败', 'error') }
  finally { detailLoading.value = false }
}

/** 保存人工判断；错误反馈必须同时说明错误发生在哪个环节。 */
async function saveFeedback() {
  if (!selected.value) return
  if (feedback.result === 'INCORRECT' && !feedback.errorType) return show('错误反馈必须选择错误类型', 'error')
  try {
    await submitTextToSqlFeedback(selected.value.conversation_id, feedback.result, feedback.errorType || undefined, feedback.comment || undefined)
    show('反馈已保存', 'success')
    await openDetail(selected.value.id)
    await loadRuns()
  } catch (error) { show(error instanceof Error ? error.message : '反馈保存失败', 'error') }
}

/** 将任意真实运行从表格直接沉淀成评测样本，并立即回写“已加入”状态。 */
async function addRunToSamples(row: TextToSqlRun) {
  if (row.eval_sample_id || addingSampleIds.value.includes(row.id)) return
  addingSampleIds.value.push(row.id)
  try {
    row.eval_sample_id = await createEvalQuestionFromRun(row.id)
    if (selected.value?.id === row.id) selected.value.eval_sample_id = row.eval_sample_id
    show('已加入候选样本，请检查断言并启用后再发起评测', 'success')
  } catch (error) { show(error instanceof Error ? error.message : '加入评测样本失败', 'error') }
  finally { addingSampleIds.value = addingSampleIds.value.filter(id => id !== row.id) }
}

/** 详情抽屉与行内入口调用同一方法，避免产生重复样本。 */
async function saveAsSample() {
  if (selected.value) await addRunToSamples(selected.value)
}

function resetFilters() {
  advancedOpen.value = false
  Object.assign(filters, { keyword: '', conversationId: '', sourceType: 'USER', businessId: '', questionType: '', status: '', sqlAction: '', clarified: '', feedbackResult: '', pageNum: 1, pageSize: 10 })
  loadRuns()
}

function changePage(delta: number) {
  const next = filters.pageNum + delta
  if (next < 1 || (delta > 0 && next > Math.ceil(total.value / filters.pageSize))) return
  filters.pageNum = next
  loadRuns()
}

function display(value: unknown) {
  if (value === null || value === undefined || value === '') return '—'
  return typeof value === 'object' ? JSON.stringify(value, null, 2) : String(value)
}

onMounted(loadRuns)
</script>

<template>
  <div class="ops-page page-enter">
    <section class="ops-hero"><div><p>TEXT-TO-SQL OBSERVABILITY</p><h2>运行记录</h2><span>复盘一次问题如何选表、生成 SQL、执行查询并形成答案。</span></div><Clock3 :size="58" /></section>
    <section class="toolbar">
      <label><Search :size="15" /><input v-model="filters.keyword" placeholder="问题 / 回答关键词" @keyup.enter="filters.pageNum=1;loadRuns()" /></label>
      <input v-show="advancedOpen" v-model="filters.conversationId" class="advanced-filter" placeholder="会话 ID" />
      <select v-model="filters.sourceType"><option value="USER">用户运行</option><option value="EVAL">评测运行</option></select>
      <select v-model="filters.businessId"><option value="">全部业务</option><option value="order">订单支付</option><option value="student">学生管理</option><option value="teaching">教学教务</option><option value="learning">学习计划</option><option value="homework">作业</option><option value="exam">考试</option><option value="ai">AI能力</option></select>
      <select v-show="advancedOpen" v-model="filters.questionType" class="advanced-filter"><option value="">全部问题类型</option><option value="query">数据查询</option><option value="chat">业务问答</option><option value="update">数据变更</option><option value="unclear">待识别</option></select>
      <select v-model="filters.status"><option value="">全部状态</option><option value="RUNNING">运行中</option><option value="INTERRUPTED">等待澄清</option><option value="COMPLETED">已完成</option><option value="FAILED">失败</option></select>
      <select v-show="advancedOpen" v-model="filters.sqlAction" class="advanced-filter"><option value="">全部执行动作</option><option value="generate_sql">生成 SQL</option><option value="need_metric">补充统计口径</option><option value="need_clarification">需要澄清</option><option value="need_schema">补充表结构</option><option value="out_of_scope">超出范围</option><option value="unsupported">暂不支持</option></select>
      <select v-show="advancedOpen" v-model="filters.clarified" class="advanced-filter"><option value="">是否曾澄清</option><option :value="true">是</option><option :value="false">否</option></select>
      <select v-show="advancedOpen" v-model="filters.feedbackResult" class="advanced-filter"><option value="">全部反馈</option><option value="CORRECT">正确</option><option value="INCORRECT">错误</option></select>
      <button class="filter-toggle" @click="advancedOpen=!advancedOpen">{{ advancedOpen ? '收起筛选' : '更多筛选' }}</button><button class="primary" @click="filters.pageNum=1;loadRuns()"><Search :size="15" />查询</button><button @click="resetFilters"><RefreshCw :size="15" />重置</button>
    </section>
    <section class="table-card">
      <div v-if="loading" class="empty">正在加载运行记录…</div>
      <div v-else-if="!rows.length" class="empty"><Database :size="28" />暂无运行记录</div>
      <div v-else class="scroll"><table><thead><tr><th>ID</th><th>用户问题</th><th>业务</th><th>来源</th><th>类型</th><th>状态</th><th>动作</th><th>行数</th><th>曾澄清</th><th>反馈</th><th>创建时间</th><th>操作</th></tr></thead><tbody>
        <tr v-for="row in rows" :key="row.id">
          <td>#{{ row.id }}</td><td class="question" :title="row.original_question">{{ row.original_question }}</td><td>{{ row.business_name || row.business_id || '—' }}</td>
          <td><span class="source-tag">{{ row.source_type === 'EVAL' ? '评测' : '用户' }}</span></td><td>{{ enumText(questionTypeLabels, row.question_type) }}</td>
          <td><span class="badge" :class="row.status.toLowerCase()">{{ runStatusText(row.status) }}</span></td><td>{{ enumText(sqlActionLabels, row.sql_action) }}</td><td>{{ row.query_row_count ?? '—' }}</td>
          <td><span class="boolean-tag" :class="{yes:Boolean(row.ever_clarified)}">{{ row.ever_clarified ? '是' : '否' }}</span></td>
          <td><span v-if="row.feedback_result" class="feedback-tag" :class="row.feedback_result.toLowerCase()">{{ row.feedback_result === 'CORRECT' ? '正确' : '错误' }}</span><span v-else>—</span></td>
          <td>{{ row.created_at }}</td><td><div class="row-actions"><button class="link" @click="openDetail(row.id)">详情</button><button v-if="!row.eval_sample_id" class="sample-link" :disabled="addingSampleIds.includes(row.id)" @click="addRunToSamples(row)"><BookmarkPlus :size="13" />{{ addingSampleIds.includes(row.id) ? '加入中' : '加入样本' }}</button><span v-else class="joined"><Check :size="13" />已加入</span></div></td>
        </tr>
      </tbody></table></div>
      <footer><span>共 {{ total }} 条</span><div><button @click="changePage(-1)"><ChevronLeft :size="15" /></button><b>{{ filters.pageNum }}</b><button @click="changePage(1)"><ChevronRight :size="15" /></button></div></footer>
    </section>

    <Teleport to="body">
    <Transition name="audit-drawer">
    <div v-if="selected || detailLoading" class="drawer-mask" @click.self="selected=null"><aside class="drawer" role="dialog" aria-modal="true" aria-label="运行审计详情">
      <header><div><p>RUN AUDIT</p><h3>运行 #{{ selected?.id }}</h3></div><button @click="selected=null">×</button></header>
      <div v-if="detailLoading" class="empty">正在读取审计详情…</div>
      <template v-else-if="selected"><div class="drawer-body">
        <main class="audit-main">
          <section class="summary"><span class="section-kicker">ORIGINAL QUESTION</span><strong>{{ selected.original_question }}</strong></section>
          <section><div class="section-heading"><span>分析回答</span><small>ANSWER</small></div><p class="answer">{{ selected.final_answer || selected.execution_error || '尚未生成最终回答' }}</p></section>
          <section class="sql"><div class="section-heading"><span>实际执行 SQL</span><small>EXECUTED SQL</small></div><pre>{{ selected.executed_sql || selected.generated_sql || '—' }}</pre></section>
        </main>
        <aside class="audit-side">
          <section class="run-facts"><div class="section-heading"><span>运行摘要</span><small>SUMMARY</small></div><dl><div><dt>业务</dt><dd>{{ selected.business_name || selected.business_id || '待识别' }}</dd></div><div><dt>状态</dt><dd><span class="badge" :class="selected.status.toLowerCase()">{{ runStatusText(selected.status) }}</span></dd></div><div><dt>查询行数</dt><dd>{{ selected.query_row_count ?? 0 }} 行</dd></div><div><dt>执行动作</dt><dd>{{ enumText(sqlActionLabels, selected.sql_action) }}</dd></div><div><dt>曾澄清</dt><dd>{{ selected.ever_clarified ? '是' : '否' }}</dd></div><div><dt>创建时间</dt><dd>{{ selected.created_at || '—' }}</dd></div></dl></section>
          <section class="feedback-panel"><div class="section-heading"><span>人工反馈</span><small>REVIEW</small></div><div class="feedback-choice"><button :class="{active:feedback.result==='CORRECT'}" @click="feedback.result='CORRECT'"><CheckCircle2 :size="16" />正确</button><button :class="{active:feedback.result==='INCORRECT'}" @click="feedback.result='INCORRECT'"><XCircle :size="16" />错误</button></div><select v-if="feedback.result==='INCORRECT'" v-model="feedback.errorType"><option value="">选择错误类型</option><option v-for="(label, value) in feedbackErrorTypeLabels" :key="value" :value="value">{{ label }}</option></select><textarea v-model="feedback.comment" placeholder="补充说明（可选）"></textarea><div class="actions"><button :disabled="Boolean(selected.eval_sample_id)" @click="saveAsSample"><MessageSquareWarning :size="15" />{{ selected.eval_sample_id ? '已加入样本' : '加入评测样本' }}</button><button class="primary" @click="saveFeedback">保存反馈</button></div></section>
        </aside>
        <section class="steps-panel"><div class="section-heading"><span>LangGraph 运行步骤</span><small>{{ selected.steps?.length || 0 }} STEPS</small></div><ol class="timeline"><li v-for="step in selected.steps" :key="step.id || step.stepIndex"><i></i><div><b>{{ step.stepIndex }} · {{ step.nodeName }}</b><small>{{ step.source }} / graph step {{ step.langGraphStep ?? '—' }}</small><details><summary>查看状态快照</summary><pre>{{ display(step.stateSnapshot) }}</pre></details></div></li></ol></section>
      </div></template>
    </aside></div>
    </Transition>
    </Teleport>
  </div>
</template>

<style scoped>
.ops-page{display:grid;gap:18px;color:#173d35}.ops-hero{min-height:130px;display:flex;align-items:center;justify-content:space-between;padding:24px 32px;border-radius:18px;background:linear-gradient(125deg,#113b33,#18302b);color:#effaf6}.ops-hero p,.drawer header p{margin:0;color:#69b7a3;font:700 9px Georgia;letter-spacing:.18em}.ops-hero h2{margin:7px 0;font:600 28px "STSong",serif}.ops-hero span{color:#abc8c0;font-size:11px}.ops-hero svg{color:#70b7a4;opacity:.45}.toolbar,.table-card{border:1px solid #dce5e1;border-radius:14px;background:#fff;box-shadow:0 8px 25px rgba(31,62,55,.05)}.toolbar{display:flex;flex-wrap:wrap;gap:9px;padding:14px}.toolbar label{display:flex;align-items:center;gap:7px;min-width:230px}.toolbar input,.toolbar select,.drawer select,.drawer textarea{height:38px;padding:0 11px;border:1px solid #d5e0dc;border-radius:8px;background:#fff;color:#37554d;outline:0}.toolbar label input{flex:1;border:0;padding:0}.toolbar label{border:1px solid #d5e0dc;border-radius:8px;padding:0 10px}.toolbar button,.table-card footer button,.drawer button{height:38px;display:inline-flex;align-items:center;justify-content:center;gap:6px;padding:0 13px;border:1px solid #d5e0dc;border-radius:8px;background:#fff;color:#47635b;font-weight:700}.primary{border-color:#173d35!important;background:#173d35!important;color:#fff!important}.scroll{overflow:auto}table{width:100%;border-collapse:collapse}th,td{padding:13px 15px;border-bottom:1px solid #e7ecea;text-align:left;white-space:nowrap;font-size:10px}th{background:#f5f8f7;color:#71857f}.question{max-width:360px;overflow:hidden;text-overflow:ellipsis}.badge{padding:4px 7px;border-radius:999px;background:#edf3f1;font-size:8px;font-weight:800}.badge.completed{color:#18735f;background:#e7f5f0}.badge.failed{color:#b24d3b;background:#fff0ed}.badge.interrupted{color:#a66a26;background:#fff5e5}.link{border:0!important;color:#16806a!important}.source-tag,.boolean-tag,.feedback-tag{display:inline-flex;padding:4px 7px;border:1px solid #d6e0dd;border-radius:5px;background:#f6f9f8;color:#607871;font-size:8px}.source-tag{border-color:#b8d8ef;background:#edf7ff;color:#2672a1}.boolean-tag.yes{border-color:#f0d1a2;background:#fff5e5;color:#a76720}.feedback-tag.correct{border-color:#b9dfc8;background:#ecf8f0;color:#297747}.feedback-tag.incorrect{border-color:#efc0b8;background:#fff0ed;color:#ab4b3b}.row-actions{display:flex;align-items:center;gap:7px}.row-actions button{white-space:nowrap}.sample-link{height:28px!important;padding:0 5px!important;border:0!important;background:transparent!important;color:#2878bc!important}.joined{display:inline-flex;align-items:center;gap:3px;color:#94a29e;font-size:9px}.empty{min-height:180px;display:grid;place-items:center;align-content:center;gap:8px;color:#8da099}.table-card footer{display:flex;justify-content:space-between;align-items:center;padding:12px 15px;color:#7a8d87;font-size:10px}.table-card footer div{display:flex;align-items:center;gap:8px}.table-card footer button{width:34px;height:32px;padding:0}.drawer-mask{position:fixed;inset:0;z-index:80;background:rgba(8,26,22,.46);display:flex;justify-content:flex-end}.drawer{width:min(720px,94vw);height:100%;overflow:auto;background:#f6f8f7;box-shadow:-18px 0 45px rgba(10,28,24,.2)}.drawer>header{position:sticky;top:0;z-index:2;display:flex;justify-content:space-between;align-items:center;padding:20px 24px;background:#173d35;color:#fff}.drawer h3{margin:4px 0 0}.drawer>header button{border:0;background:transparent;color:#fff;font-size:24px}.drawer-body{display:grid;gap:14px;padding:20px}.drawer-body>section{padding:18px;border:1px solid #dce5e1;border-radius:12px;background:#fff}.drawer h4{margin:0 0 12px;font:600 15px "STSong",serif}.summary{display:grid;gap:7px}.summary span{color:#758a83;font-size:10px}.answer{white-space:pre-wrap;color:#405f56;line-height:1.8}.sql pre,.timeline pre{overflow:auto;padding:13px;border-radius:8px;background:#112b26;color:#cbe2dc;font:10px/1.65 Consolas}.timeline{list-style:none;margin:0;padding:0}.timeline li{display:flex;gap:12px;padding:0 0 18px}.timeline i{width:9px;height:9px;margin-top:5px;border:3px solid #bfe0d7;border-radius:50%;background:#1b806a}.timeline li>div{display:grid;gap:4px;flex:1}.timeline small{color:#8a9a95}.timeline summary{cursor:pointer;color:#34806e;font-size:10px}.feedback-choice{display:flex;gap:8px;margin-bottom:10px}.feedback-choice button.active{border-color:#2c8d75;background:#edf8f4;color:#1b765f}.drawer select,.drawer textarea{width:100%;box-sizing:border-box;margin-bottom:9px}.drawer textarea{height:80px;padding:10px;resize:vertical}.actions{display:flex;justify-content:flex-end;gap:8px}@media(max-width:720px){.toolbar>*{flex:1 1 100%}.drawer-body{padding:12px}}

/* 半屏运行审计抽屉：保留运行记录上下文，并让详情从右侧推入。 */
.drawer-mask{background:rgba(8,26,22,.46);backdrop-filter:blur(2px)}
.audit-drawer-enter-active,.audit-drawer-leave-active{transition:background-color .22s ease}
.audit-drawer-enter-active .drawer,.audit-drawer-leave-active .drawer{transition:transform .28s cubic-bezier(.22,.75,.2,1)}
.audit-drawer-enter-from,.audit-drawer-leave-to{background:rgba(8,26,22,0)}
.audit-drawer-enter-from .drawer,.audit-drawer-leave-to .drawer{transform:translateX(100%)}
.drawer{width:50vw;min-width:0;max-width:none;overflow-x:hidden;background:#f3f6f4;box-shadow:-24px 0 70px rgba(10,28,24,.28)}
.drawer>header{padding:18px 26px;border-bottom:1px solid rgba(255,255,255,.09)}
.drawer h3{font:600 20px "STSong",serif}
.drawer>header button{width:38px;padding:0;background:rgba(255,255,255,.08)}
.drawer-body{grid-template-columns:minmax(0,1fr);gap:16px;width:100%;max-width:none;margin:0;padding:20px 22px 40px;box-sizing:border-box;align-items:start}
.audit-main,.audit-side{min-width:0;display:grid;gap:16px}
.drawer-body section{min-width:0;padding:19px;border:1px solid #dce5e1;border-radius:13px;background:#fff;box-shadow:0 8px 22px rgba(31,62,55,.035)}
.section-kicker,.section-heading small{color:#6e9d90;font:700 8px Georgia,serif;letter-spacing:.16em}
.section-heading{display:flex;align-items:center;justify-content:space-between;gap:12px;margin-bottom:13px}
.section-heading>span{font:600 15px "STSong",serif}
.summary{display:grid;gap:10px;border-left:4px solid #278a72!important}
.summary strong{font:600 17px/1.65 "STSong",serif;color:#173d35;overflow-wrap:anywhere}
.summary .section-kicker{color:#6e9d90;font-size:8px}
.answer{margin:0;overflow-wrap:anywhere;line-height:1.85}
.sql pre,.timeline pre{max-width:100%;box-sizing:border-box;margin:0;white-space:pre-wrap;overflow-wrap:anywhere}
.run-facts dl{display:grid;grid-template-columns:1fr 1fr;margin:0;border:1px solid #e3eae7;border-radius:10px;overflow:hidden}
.run-facts dl>div{min-width:0;padding:12px;border-right:1px solid #e8eeeb;border-bottom:1px solid #e8eeeb}
.run-facts dl>div:nth-child(2n){border-right:0}
.run-facts dl>div:nth-last-child(-n+2){border-bottom:0}
.run-facts dt{margin-bottom:5px;color:#8a9b96;font-size:9px}
.run-facts dd{margin:0;color:#294b42;font-size:11px;font-weight:700;overflow-wrap:anywhere}
.steps-panel{grid-column:auto}
.timeline{display:grid;grid-template-columns:minmax(0,1fr);gap:0;padding-top:2px}
.timeline li,.timeline li>div,.timeline details{min-width:0}
.timeline details pre{margin-top:9px;max-height:360px}
.feedback-choice{display:grid;grid-template-columns:1fr 1fr}
.drawer textarea{height:94px}
.actions{flex-wrap:wrap}
.actions button{flex:1 1 auto}
@media(max-width:1180px){.drawer-body{padding-inline:20px}}
@media(max-width:1000px){.drawer{width:100vw;min-width:0}.drawer-body{padding:12px}.drawer>header{padding:16px}.run-facts dl{grid-template-columns:1fr}.run-facts dl>div{border-right:0}.run-facts dl>div:nth-last-child(2){border-bottom:1px solid #e8eeeb}}

/* 平衡型操作台：保证表格在内容区内部滚动，并提高高频信息的可读性。 */
.ops-page{min-width:0;max-width:100%}
.toolbar,.table-card,.scroll{min-width:0;max-width:100%}
.table-card{overflow:hidden}
.scroll th:last-child,.scroll td:last-child{position:sticky;right:0;z-index:1;background:#fff;box-shadow:-10px 0 18px rgba(31,62,55,.06)}
.scroll th:last-child{z-index:2;background:#f5f8f7}
.toolbar input,.toolbar select,.toolbar button{font-size:12px}
th,td{padding:14px 15px;font-size:12px}
th{font-size:11px;letter-spacing:.02em}
.badge,.source-tag,.boolean-tag,.feedback-tag{font-size:10px}
.joined,.table-card footer{font-size:11px}
.filter-toggle{color:#267664!important;background:#f2f8f5!important}
.drawer .answer,.drawer select,.drawer textarea{font-size:13px}
.run-facts dt{font-size:10px}
.run-facts dd{font-size:12px}
.timeline small,.timeline summary{font-size:11px}
.section-kicker,.section-heading small,.summary .section-kicker{font-size:9px}
@media(max-width:1180px){th,td{padding-inline:12px}.question{max-width:300px}}
</style>











