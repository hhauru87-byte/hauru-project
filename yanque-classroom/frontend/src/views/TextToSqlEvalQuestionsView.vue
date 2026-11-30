<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { Beaker, Plus, RefreshCw, Save, Search, Trash2 } from 'lucide-vue-next'
import { createEvalQuestion, getEvalMetadata, getEvalQuestion, getEvalQuestions, updateEvalQuestion } from '@/api/textToSql'
import { useToast } from '@/composables/toast'
import type { EvalAssertion, EvalMetadata, EvalQuestion } from '@/types/textToSql'

const { show } = useToast()
const metadata = ref<EvalMetadata>({ evalTargets: [], sampleCategories: [], sourceTypes: [], statuses: [], operators: [], failureTypes: [] })
const rows = ref<EvalQuestion[]>([])
const total = ref(0)
const loading = ref(false)
const editingId = ref<number | null>(null)
const editorOpen = ref(false)
const filters = reactive({ keyword: '', status: '', evalTarget: '', pageNum: 1, pageSize: 10 })
const form = reactive({ question: '', businessId: '', businessName: '', evalTarget: 'END_TO_END', sampleCategory: 'NORMAL', sourceType: 'MANUAL', status: 'ACTIVE', judgeNote: '', remark: '', assertions: [] as EvalAssertion[] })
const sampleStatusLabels: Record<string, string> = {
  CANDIDATE: '候选草稿',
  ACTIVE: '已启用',
  DISABLED: '已停用',
}

/** CANDIDATE 对应参考文档中的 DRAFT：需要人工确认断言后才能启用。 */
function sampleStatusText(status?: string) {
  return status ? sampleStatusLabels[status] || status : '—'
}

const evalTargetLabels: Record<string, string> = {
  ROUTING: '业务路由', TABLE_SELECTION: '表选择', SQL_GENERATION: 'SQL 生成',
  EXECUTION: 'SQL 执行', ANALYSIS: '结果分析', END_TO_END: '端到端流程',
}
const sampleCategoryLabels: Record<string, string> = {
  NORMAL: '普通问题', EDGE: '边界问题', EDGE_CASE: '边界问题', REGRESSION: '回归问题',
}
const sourceTypeLabels: Record<string, string> = {
  MANUAL: '人工创建', RUN_HISTORY: '运行记录', FEEDBACK: '错误反馈',
}
const operatorLabels: Record<string, string> = {
  EQ: '等于', NE: '不等于', CONTAINS: '包含', NOT_CONTAINS: '不包含',
  IS_EMPTY: '为空', IS_NOT_EMPTY: '不为空', GT: '大于', GTE: '大于或等于',
  SEMANTIC_MATCH: '语义匹配',
}
const failureTypeLabels: Record<string, string> = {
  ROUTING_ERROR: '业务路由错误', TABLE_SELECTION_ERROR: '表选择错误',
  FIELD_SELECTION_ERROR: '字段选择错误', SQL_ACTION_ERROR: 'SQL 动作错误',
  SQL_GENERATION_ERROR: 'SQL 生成错误', EXECUTION_ERROR: 'SQL 执行错误', QUERY_ERROR: 'SQL 查询错误',
  ANALYSIS_ERROR: '结果分析错误', CLARIFICATION_REQUIRED: '需要补充澄清',
  CLARIFICATION_ERROR: '澄清判断错误', RUN_ERROR: '运行异常',
}

function labelOf(labels: Record<string, string>, value?: string) {
  return value ? labels[value] || value : '—'
}

/** 只有空值判断不需要期望内容，其余判断都必须有明确的评分标准。 */
function requiresExpectedValue(operator?: string) {
  return operator !== 'IS_EMPTY' && operator !== 'IS_NOT_EMPTY'
}

/** 读取配置字典和评测样本，字典由后端动态配置统一维护。 */
async function loadPage() {
  loading.value = true
  try {
    const [meta, page] = await Promise.all([getEvalMetadata(), getEvalQuestions(filters)])
    metadata.value = meta
    rows.value = page.list
    total.value = page.total
  } catch (error) { show(error instanceof Error ? error.message : '评测样本加载失败', 'error') }
  finally { loading.value = false }
}

function emptyAssertion(): EvalAssertion {
  return { actualKey: 'sql', operator: 'IS_NOT_EMPTY', expectedValue: '', required: true, weight: 1, failureType: 'SQL_GENERATION_ERROR', sortOrder: form.assertions.length + 1 }
}

/** 新建表单默认包含一条可编辑断言，避免保存无法判定的空样本。 */
function openCreate() {
  editingId.value = null
  Object.assign(form, { question: '', businessId: '', businessName: '', evalTarget: 'END_TO_END', sampleCategory: 'NORMAL', sourceType: 'MANUAL', status: 'ACTIVE', judgeNote: '', remark: '', assertions: [] })
  form.assertions.push(emptyAssertion())
  editorOpen.value = true
}

/** 从详情接口读取样本和断言，编辑时不依赖列表里的摘要字段。 */
async function openEdit(id: number) {
  try {
    const item = await getEvalQuestion(id)
    editingId.value = id
    Object.assign(form, {
      question: item.question, businessId: item.business_id, businessName: item.business_name,
      evalTarget: item.eval_target, sampleCategory: item.sample_category, sourceType: item.source_type,
      status: item.status, judgeNote: item.judge_note || '', remark: item.remark || '',
      assertions: (item.assertions || []).map((a, index) => ({
        ...a, actualKey: a.actualKey || a.actual_key || 'sql', expectedValue: a.expectedValue ?? a.expected_value ?? '',
        failureType: a.failureType || a.failure_type || 'OTHER', required: Boolean(a.required), weight: Number(a.weight || 1), sortOrder: Number(a.sortOrder || index + 1),
      })),
    })
    editorOpen.value = true
  } catch (error) { show(error instanceof Error ? error.message : '评测样本详情加载失败', 'error') }
}

/** 保存问题和断言集合；后端负责替换断言并校验枚举值。 */
async function save() {
  if (!form.question.trim()) return show('请输入评测问题', 'error')
  if (!form.businessId.trim() || !form.businessName.trim()) return show('请填写业务标识和业务名称', 'error')
  if (!form.assertions.length) return show('至少需要一条评测断言', 'error')
  const missingExpectedIndex = form.assertions.findIndex(item =>
    requiresExpectedValue(item.operator) && !item.expectedValue?.trim())
  if (missingExpectedIndex >= 0) return show(`第 ${missingExpectedIndex + 1} 条断言必须填写期望内容`, 'error')
  const payload = { ...form, assertions: form.assertions.map((item, index) => ({ ...item, sortOrder: index + 1 })) }
  try {
    if (editingId.value) await updateEvalQuestion(editingId.value, payload)
    else await createEvalQuestion(payload)
    show(editingId.value ? '评测样本已更新' : '评测样本已创建', 'success')
    editorOpen.value = false
    await loadPage()
  } catch (error) { show(error instanceof Error ? error.message : '评测样本保存失败', 'error') }
}

function addAssertion() { form.assertions.push(emptyAssertion()) }
function removeAssertion(index: number) { form.assertions.splice(index, 1) }
function resetFilters() { Object.assign(filters, { keyword: '', status: '', evalTarget: '', pageNum: 1 }); loadPage() }

onMounted(loadPage)
</script>

<template>
  <div class="eval-page page-enter">
    <section class="hero"><div><p>BEHAVIOR SPECIFICATION</p><h2>评测样本</h2><span>把真实问题整理成可重复执行的行为规格，用断言描述什么才算正确。</span></div><Beaker :size="57" /></section>
    <section class="toolbar"><label><Search :size="15" /><input v-model="filters.keyword" placeholder="问题 / 业务" @keyup.enter="loadPage" /></label><select v-model="filters.evalTarget"><option value="">全部目标</option><option v-for="v in metadata.evalTargets" :key="v" :value="v">{{ labelOf(evalTargetLabels, v) }}</option></select><select v-model="filters.status"><option value="">全部状态</option><option v-for="v in metadata.statuses" :key="v" :value="v">{{ sampleStatusText(v) }}</option></select><button @click="loadPage"><Search :size="15" />查询</button><button @click="resetFilters"><RefreshCw :size="15" />重置</button><button class="primary push" @click="openCreate"><Plus :size="15" />新增样本</button></section>
    <section class="table-card"><div v-if="loading" class="empty">正在加载评测样本…</div><div v-else-if="!rows.length" class="empty"><Beaker :size="28" />暂无评测样本</div><div v-else class="scroll"><table><thead><tr><th>ID</th><th>评测问题</th><th>业务</th><th>目标</th><th>分类</th><th>来源</th><th>断言</th><th>状态</th><th></th></tr></thead><tbody><tr v-for="row in rows" :key="row.id"><td>#{{ row.id }}</td><td class="question">{{ row.question }}</td><td>{{ row.business_name }}</td><td>{{ labelOf(evalTargetLabels, row.eval_target) }}</td><td>{{ labelOf(sampleCategoryLabels, row.sample_category) }}</td><td>{{ labelOf(sourceTypeLabels, row.source_type) }}</td><td>{{ row.assertion_count || 0 }}</td><td><span class="status" :class="row.status.toLowerCase()">{{ sampleStatusText(row.status) }}</span></td><td><button class="link" @click="openEdit(row.id)">编辑</button></td></tr></tbody></table></div><footer>共 {{ total }} 条评测样本</footer></section>

    <Teleport to="body">
    <Transition name="eval-drawer">
    <div v-if="editorOpen" class="mask" @click.self="editorOpen=false"><aside class="editor"><header><div><p>SAMPLE EDITOR</p><h3>{{ editingId ? `编辑样本 #${editingId}` : '新增评测样本' }}</h3></div><button @click="editorOpen=false">×</button></header><div class="body">
      <section><h4>问题定义</h4><label class="wide">自然语言问题<textarea v-model="form.question" placeholder="例如：最近30天每天支付成功金额是多少？"></textarea></label><div class="grid"><label>业务标识<input v-model="form.businessId" placeholder="order" /></label><label>业务名称<input v-model="form.businessName" placeholder="订单业务" /></label><label>评测目标<select v-model="form.evalTarget"><option v-for="v in metadata.evalTargets" :key="v" :value="v">{{ labelOf(evalTargetLabels, v) }}</option></select></label><label>样本分类<select v-model="form.sampleCategory"><option v-for="v in metadata.sampleCategories" :key="v" :value="v">{{ labelOf(sampleCategoryLabels, v) }}</option></select></label><label>来源<select v-model="form.sourceType"><option v-for="v in metadata.sourceTypes" :key="v" :value="v">{{ labelOf(sourceTypeLabels, v) }}</option></select></label><label>状态<select v-model="form.status"><option v-for="v in metadata.statuses" :key="v" :value="v">{{ sampleStatusText(v) }}</option></select></label></div></section>
      <section><div class="section-head"><h4>评测断言</h4><button @click="addAssertion"><Plus :size="14" />增加断言</button></div><p class="assertion-note">中文名称用于阅读，括号内是系统字段；“为空/不为空”无需填写期望内容。</p><article v-for="(assertion,index) in form.assertions" :key="index" class="assertion"><b>#{{ index+1 }}</b><label>校验字段<select v-model="assertion.actualKey"><option value="business_id">业务标识（business_id）</option><option value="business_name">业务名称（business_name）</option><option value="question_type">问题类型（question_type）</option><option value="action">执行动作（action）</option><option value="used_tables">使用表（used_tables）</option><option value="used_fields">使用字段（used_fields）</option><option value="sql">生成 SQL（sql）</option><option value="executed_sql">执行 SQL（executed_sql）</option><option value="final_answer">最终回答（final_answer）</option><option value="interrupted">等待澄清（interrupted）</option></select></label><label>判断方式<select v-model="assertion.operator" @change="!requiresExpectedValue(assertion.operator) && (assertion.expectedValue = '')"><option v-for="v in metadata.operators" :key="v" :value="v">{{ labelOf(operatorLabels, v) }}</option></select></label><label class="grow">期望内容<input v-model="assertion.expectedValue" :disabled="!requiresExpectedValue(assertion.operator)" :placeholder="requiresExpectedValue(assertion.operator) ? '请输入用于判定的内容' : '此判断无需填写'" /></label><label>未通过原因<select v-model="assertion.failureType"><option v-for="v in metadata.failureTypes" :key="v" :value="v">{{ labelOf(failureTypeLabels, v) }}</option></select></label><button class="danger" title="删除断言" @click="removeAssertion(index)"><Trash2 :size="15" /></button></article></section>
      <section><h4>备注</h4><div class="grid"><label>判定说明<textarea v-model="form.judgeNote"></textarea></label><label>维护备注<textarea v-model="form.remark"></textarea></label></div></section>
    </div><footer><button @click="editorOpen=false">取消</button><button class="primary" @click="save"><Save :size="15" />保存样本</button></footer></aside></div>
    </Transition>
    </Teleport>
  </div>
</template>

<style scoped>
.eval-page{display:grid;gap:18px;color:#173d35}.hero{min-height:130px;display:flex;align-items:center;justify-content:space-between;padding:24px 32px;border-radius:18px;background:linear-gradient(125deg,#153b34,#29352d);color:#f0faf7}.hero p,.editor header p{margin:0;color:#74bba8;font:700 9px Georgia;letter-spacing:.18em}.hero h2{margin:7px 0;font:600 28px "STSong",serif}.hero span{color:#aec8c1;font-size:11px}.hero svg{opacity:.4}.toolbar,.table-card{border:1px solid #dce5e1;border-radius:14px;background:#fff;box-shadow:0 8px 25px rgba(31,62,55,.05)}.toolbar{display:flex;flex-wrap:wrap;gap:8px;padding:14px}.toolbar label{min-width:240px;display:flex;align-items:center;gap:7px;border:1px solid #d5e0dc;border-radius:8px;padding:0 10px}.toolbar label input{border:0}.toolbar input,.toolbar select,.toolbar button,.editor input,.editor select,.editor textarea,.editor button{height:38px;padding:0 11px;border:1px solid #d5e0dc;border-radius:8px;background:#fff;color:#3f5e55;box-sizing:border-box}.toolbar button,.editor button{display:inline-flex;align-items:center;justify-content:center;gap:6px;font-weight:700}.push{margin-left:auto}.primary{border-color:#173d35!important;background:#173d35!important;color:#fff!important}.scroll{overflow:auto}table{width:100%;border-collapse:collapse}th,td{padding:13px 15px;border-bottom:1px solid #e7ecea;text-align:left;white-space:nowrap;font-size:10px}th{background:#f5f8f7;color:#71857f}.question{max-width:420px;overflow:hidden;text-overflow:ellipsis}.status{padding:4px 8px;border-radius:999px;background:#edf3f1;font-size:8px;font-weight:800}.status.active{background:#e6f5ef;color:#19745f}.status.disabled{background:#f0f1f0;color:#7e8985}.link{border:0;background:none;color:#167c68;font-weight:700}.empty{min-height:180px;display:grid;place-items:center;align-content:center;gap:8px;color:#8da099}.table-card>footer{padding:12px 15px;color:#84958f;font-size:10px}.mask{position:fixed;inset:0;z-index:80;display:flex;justify-content:flex-end;background:rgba(8,26,22,.46)}
.eval-drawer-enter-active,.eval-drawer-leave-active{transition:background-color .22s ease}
.eval-drawer-enter-active .editor,.eval-drawer-leave-active .editor{transition:transform .28s cubic-bezier(.22,.75,.2,1)}
.eval-drawer-enter-from,.eval-drawer-leave-to{background:rgba(8,26,22,0)}
.eval-drawer-enter-from .editor,.eval-drawer-leave-to .editor{transform:translateX(100%)}.editor{width:50vw;min-width:0;height:100%;overflow:auto;background:#f5f8f6;box-shadow:-24px 0 70px rgba(10,28,24,.28)}.editor>header{position:sticky;top:0;z-index:2;display:flex;align-items:center;justify-content:space-between;padding:20px 24px;background:#173d35;color:#fff}.editor h3{margin:4px 0 0}.editor>header button{border:0;background:transparent;color:#fff;font-size:24px}.body{display:grid;gap:14px;padding:18px}.body>section{padding:18px;border:1px solid #dce5e1;border-radius:12px;background:#fff}.body h4{margin:0 0 13px;font:600 15px "STSong",serif}.grid{display:grid;grid-template-columns:1fr 1fr;gap:10px}.body label{display:grid;gap:6px;color:#71837d;font-size:9px}.body label.wide{margin-bottom:12px}.body textarea{height:76px;padding:10px;resize:vertical}.body input:disabled{background:#eef2f0;color:#87958f;cursor:not-allowed}.section-head{display:flex;align-items:center;justify-content:space-between}.assertion-note{margin:8px 0 2px;color:#71837d;font-size:10px}.assertion{display:flex;align-items:end;gap:8px;margin-top:9px;padding:11px;border-radius:9px;background:#f5f8f7}.assertion b{align-self:center;color:#719087}.assertion .grow{flex:1}.danger{width:38px;padding:0!important;color:#b34d3e!important}.editor>footer{position:sticky;bottom:0;display:flex;justify-content:flex-end;gap:8px;padding:14px 20px;border-top:1px solid #dbe4e1;background:#fff}@media(max-width:1000px){.editor{width:100vw;min-width:0}}@media(max-width:760px){.toolbar>*{flex:1 1 100%}.push{margin:0}.grid{grid-template-columns:1fr}.assertion{align-items:stretch;flex-direction:column}.assertion .danger{align-self:flex-end}}

/* 半屏样本编辑器采用两列断言卡片，避免五个字段挤在同一横行。 */
.eval-page{min-width:0;max-width:100%}
.toolbar,.table-card,.scroll{min-width:0;max-width:100%}
.table-card{overflow:hidden}
.toolbar input,.toolbar select,.toolbar button{font-size:12px}
th,td{padding:14px 15px;font-size:12px}
th{font-size:11px;letter-spacing:.02em}
.status{font-size:10px}
.table-card>footer{font-size:11px}
.body label{font-size:11px}
.editor input,.editor select,.editor textarea,.editor button{font-size:12px}
.assertion-note{font-size:11px;line-height:1.7}
.assertion{display:grid;grid-template-columns:42px minmax(0,1fr) minmax(0,1fr) 40px;align-items:end;gap:10px;padding:14px}
.assertion b{grid-column:1;grid-row:1 / 3;align-self:start;padding-top:24px;font-size:14px}
.assertion label:nth-of-type(1){grid-column:2;grid-row:1}
.assertion label:nth-of-type(2){grid-column:3;grid-row:1}
.assertion .grow{grid-column:2;grid-row:2}
.assertion label:nth-of-type(4){grid-column:3;grid-row:2}
.assertion .danger{grid-column:4;grid-row:1 / 3;align-self:center}
@media(max-width:760px){.assertion{display:grid;grid-template-columns:1fr}.assertion b,.assertion label:nth-of-type(1),.assertion label:nth-of-type(2),.assertion .grow,.assertion label:nth-of-type(4),.assertion .danger{grid-column:1;grid-row:auto}.assertion b{padding-top:0}.assertion .danger{justify-self:end}}
</style>








