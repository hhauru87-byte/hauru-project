<script setup lang="ts">
import { computed, ref } from 'vue'
import {
  AlertTriangle, BarChart3, Braces, CheckCircle2, Copy, Database,
  LoaderCircle, MessageSquareWarning, Play, RotateCcw, Sparkles, Table2,
} from 'lucide-vue-next'
import { analyzeOrderData, continueTextToSql } from '@/api/textToSql'
import { useToast } from '@/composables/toast'
import type { TextToSqlResult } from '@/types/textToSql'

const { show } = useToast()
const question = ref('')
const loading = ref(false)
const clarification = ref('')
const result = ref<TextToSqlResult | null>(null)

const examples = [
  '统计支付成功的订单金额',
  '最近30天每天支付成功金额是多少？',
  '统计每个班级的学生数量',
  '统计各场考试的参考人数',
]

const hasRows = computed(() => Boolean(result.value?.rows.length))

/** 提交完整问题；页面只展示后端实际返回的数据，不在浏览器中推导统计结论。 */
async function submitAnalysis() {
  const cleanQuestion = question.value.trim()
  if (!cleanQuestion) return show('请输入要分析的数据问题', 'error')
  loading.value = true
  result.value = null
  try {
    result.value = await analyzeOrderData(cleanQuestion)
  } catch (error) {
    show(error instanceof Error ? error.message : '数据分析失败', 'error')
  } finally {
    loading.value = false
  }
}

/** 对等待澄清的运行补充业务范围，并沿用原会话继续执行。 */
async function submitClarification() {
  if (!result.value || !clarification.value.trim()) return show('请输入补充信息', 'error')
  loading.value = true
  try {
    result.value = await continueTextToSql(result.value.conversationId, clarification.value.trim())
    clarification.value = ''
  } catch (error) {
    show(error instanceof Error ? error.message : '继续分析失败', 'error')
  } finally { loading.value = false }
}

/** 选择示例后直接填入输入框，仍由用户主动提交。 */
function useExample(example: string) {
  question.value = example
}

/** 清空本次问题与结果，不影响 Python 中其他会话的短期状态。 */
function resetAnalysis() {
  question.value = ''
  result.value = null
  clarification.value = ''
}

/** 复制模型生成或Java实际执行的SQL。 */
async function copySql(sql: string) {
  try {
    await navigator.clipboard.writeText(sql)
    show('SQL已复制', 'success')
  } catch {
    show('浏览器未允许复制，请手动选择SQL', 'error')
  }
}

function displayCell(value: unknown) {
  if (value === null || value === undefined) return '—'
  if (typeof value === 'object') return JSON.stringify(value)
  return String(value)
}
</script>

<template>
  <div class="text-sql-page page-enter">
    <section class="analysis-hero">
      <div>
        <p class="eyebrow">TEXT-TO-SQL ANALYTICS</p>
        <h2>用自然语言分析业务数据</h2>
        <p>系统根据订单业务规则和真实表结构生成只读 SQL，由 Java 完成安全校验后查询数据库。</p>
      </div>
      <div class="analysis-flow" aria-label="数据分析流程">
        <span><Sparkles :size="20" />理解问题</span>
        <span><Braces :size="20" />生成 SQL</span>
        <span><Database :size="20" />安全查询</span>
        <span><BarChart3 :size="20" />分析结果</span>
      </div>
    </section>

    <section class="question-card">
      <header><div><p class="eyebrow">ASK YOUR DATA</p><h3>输入分析问题</h3></div><small>当前范围：订单、学生、教学、学习、作业、考试与 AI</small></header>
      <textarea
        v-model="question"
        maxlength="2000"
        placeholder="例如：最近30天每天支付成功的订单金额是多少？"
        :disabled="loading"
        @keydown.ctrl.enter="submitAnalysis"
      ></textarea>
      <div class="example-list">
        <button v-for="example in examples" :key="example" type="button" :disabled="loading" @click="useExample(example)">{{ example }}</button>
      </div>
      <footer>
        <span>Ctrl + Enter 快速执行</span>
        <div>
          <button class="secondary" type="button" :disabled="loading" @click="resetAnalysis"><RotateCcw :size="16" />重置</button>
          <button class="primary" type="button" :disabled="loading || !question.trim()" @click="submitAnalysis">
            <LoaderCircle v-if="loading" class="spin" :size="17" /><Play v-else :size="17" />{{ loading ? '正在分析…' : '开始分析' }}
          </button>
        </div>
      </footer>
    </section>

    <section v-if="loading" class="analysis-running">
      <LoaderCircle class="spin" :size="30" /><div><strong>正在生成并校验查询</strong><span>模型分析、数据库查询和结果总结可能需要一些时间。</span></div>
    </section>

    <template v-else-if="result">
      <section class="answer-card">
        <header><span><Sparkles :size="20" /></span><div><p class="eyebrow">ANALYSIS</p><h3>分析结论</h3></div><b>{{ result.rowCount }} 行结果</b></header>
        <p>{{ result.finalAnswer }}</p>
        <div v-if="result.analysis.findings.length" class="finding-grid">
          <article v-for="finding in result.analysis.findings" :key="finding"><CheckCircle2 :size="16" /><span>{{ finding }}</span></article>
        </div>
        <div v-if="result.analysis.warnings.length" class="warning-list">
          <span v-for="warning in result.analysis.warnings" :key="warning"><AlertTriangle :size="15" />{{ warning }}</span>
        </div>
      </section>

      <section v-if="result.interrupted" class="clarification-card"><MessageSquareWarning :size="22" /><div><strong>需要补充信息</strong><span>{{ result.finalAnswer }}</span><div><input v-model="clarification" placeholder="例如：统计支付成功的订单金额" @keyup.enter="submitClarification" /><button class="primary" @click="submitClarification">继续分析</button></div></div></section>

      <section v-if="!result.interrupted" class="sql-grid">
        <article><header><span>模型生成 SQL</span><button type="button" @click="copySql(result.sql)"><Copy :size="15" />复制</button></header><pre>{{ result.sql }}</pre></article>
        <article><header><span>Java 实际执行 SQL</span><button type="button" @click="copySql(result.executedSql)"><Copy :size="15" />复制</button></header><pre>{{ result.executedSql }}</pre></article>
      </section>

      <section v-if="!result.interrupted" class="result-card">
        <header><div><Table2 :size="19" /><h3>查询结果</h3></div><span>{{ result.usedTables.join(' · ') }}</span></header>
        <div v-if="hasRows" class="table-scroll"><table><thead><tr><th v-for="column in result.columns" :key="column">{{ column }}</th></tr></thead><tbody><tr v-for="(row, index) in result.rows" :key="index"><td v-for="column in result.columns" :key="column">{{ displayCell(row[column]) }}</td></tr></tbody></table></div>
        <div v-else class="empty-result"><Table2 :size="28" /><strong>查询完成，没有匹配数据</strong></div>
      </section>
    </template>

    <section v-else class="analysis-empty"><BarChart3 :size="31" /><strong>等待第一次数据分析</strong><span>输入业务数据问题，分析结果、SQL 和数据表会显示在这里。</span></section>
  </div>
</template>

<style scoped>
.text-sql-page{display:grid;gap:20px;max-width:1650px;margin:0 auto;color:#173d35}.analysis-hero{display:grid;grid-template-columns:1fr 1.2fr;align-items:center;gap:28px;min-height:180px;padding:32px 38px;border-radius:21px;color:#effbf7;background:radial-gradient(circle at 95% -15%,rgba(56,189,155,.3),transparent 34%),linear-gradient(125deg,#0f3932,#102b27 72%,#182e2a);box-shadow:0 18px 44px rgba(18,52,45,.14)}.eyebrow{margin:0;color:#54a995;font:700 9px Georgia,serif;letter-spacing:.18em}.analysis-hero h2{margin:8px 0 10px;font:600 32px "Noto Serif SC","STSong",serif;letter-spacing:.06em}.analysis-hero p:last-child{max-width:620px;margin:0;color:#aec9c1;font-size:11px;line-height:1.8}.analysis-flow{display:grid;grid-template-columns:repeat(4,1fr);gap:10px}.analysis-flow span{height:82px;display:grid;place-items:center;align-content:center;gap:9px;border:1px solid rgba(126,216,194,.2);border-radius:12px;background:rgba(255,255,255,.04);color:#a9d9cd;font-size:10px;font-weight:700}.question-card,.answer-card,.result-card,.analysis-empty,.analysis-running,.sql-grid article{border:1px solid #dce5e1;border-radius:17px;background:#fff;box-shadow:0 10px 30px rgba(31,62,55,.055)}.question-card>header,.result-card>header{display:flex;align-items:flex-end;justify-content:space-between;padding:20px 24px;border-bottom:1px solid #e2e9e6}.question-card h3,.answer-card h3,.result-card h3{margin:5px 0 0;font:600 20px "Noto Serif SC","STSong",serif}.question-card>header small{color:#83948f;font-size:10px}.question-card>textarea{width:calc(100% - 48px);min-height:125px;margin:22px 24px 12px;padding:15px;border:1px solid #cad8d3;border-radius:10px;box-sizing:border-box;resize:vertical;color:#29483f;font:13px/1.8 inherit;outline:0}.question-card>textarea:focus{border-color:#4da88f;box-shadow:0 0 0 3px rgba(31,128,109,.08)}.example-list{display:flex;flex-wrap:wrap;gap:8px;padding:0 24px 20px}.example-list button{padding:7px 10px;border:1px solid #d7e2de;border-radius:999px;background:#f7faf8;color:#587168;font-size:9px}.question-card>footer{display:flex;align-items:center;justify-content:space-between;padding:14px 24px;border-top:1px solid #e2e9e6;background:#fafbf9;color:#95a29e;font-size:9px}.question-card>footer div{display:flex;gap:9px}.question-card footer button{height:40px;display:flex;align-items:center;gap:7px;padding:0 16px;border-radius:8px;font-size:11px;font-weight:700}.secondary{border:1px solid #d3ddd9;background:#fff;color:#61756f}.primary{border:0;background:#173d35;color:#fff}.analysis-running,.analysis-empty{min-height:175px;display:flex;align-items:center;justify-content:center;gap:15px;color:#19816c}.analysis-running div,.analysis-empty{display:grid;place-items:center;align-content:center}.analysis-running div{place-items:start;gap:5px}.analysis-running span,.analysis-empty span{color:#8c9b96;font-size:10px}.answer-card{overflow:hidden}.answer-card>header{display:flex;align-items:center;gap:12px;padding:19px 24px;border-bottom:1px solid #e2e9e6}.answer-card>header>span{width:40px;height:40px;display:grid;place-items:center;border-radius:10px;background:#19836d;color:#fff}.answer-card>header>b{margin-left:auto;color:#71847e;font-size:10px}.answer-card>p{margin:0;padding:25px 28px;color:#34574d;font-size:14px;line-height:1.9;white-space:pre-wrap}.finding-grid{display:grid;grid-template-columns:repeat(2,1fr);gap:9px;padding:0 24px 22px}.finding-grid article{display:flex;gap:8px;padding:12px;border-radius:9px;background:#edf7f3;color:#356157;font-size:10px}.finding-grid svg{flex:none;color:#1b8a70}.warning-list{display:grid;gap:6px;padding:14px 24px;background:#fff8ef;border-top:1px solid #f0dfca}.warning-list span{display:flex;gap:7px;color:#a56534;font-size:10px}.sql-grid{display:grid;grid-template-columns:1fr 1fr;gap:20px}.sql-grid article{overflow:hidden}.sql-grid header{display:flex;align-items:center;justify-content:space-between;padding:13px 17px;border-bottom:1px solid #304943;background:#17342f;color:#c9ded8;font-size:10px;font-weight:700}.sql-grid button{display:flex;align-items:center;gap:5px;border:0;background:transparent;color:#8fc9ba;font-size:9px}.sql-grid pre{min-height:100px;margin:0;padding:18px;overflow:auto;background:#102723;color:#c9e0da;font:11px/1.75 Consolas,monospace;white-space:pre-wrap}.result-card{overflow:hidden}.result-card>header div{display:flex;align-items:center;gap:9px}.result-card>header span{color:#769087;font:9px Consolas,monospace}.table-scroll{overflow:auto}table{width:100%;border-collapse:collapse}th,td{padding:12px 16px;border-bottom:1px solid #e5ebe8;text-align:left;white-space:nowrap}th{background:#f4f8f6;color:#526a62;font-size:10px}td{color:#3f5c53;font-size:11px}.empty-result{min-height:150px;display:grid;place-items:center;align-content:center;gap:8px;color:#8da099;font-size:12px}@media(max-width:950px){.analysis-hero,.sql-grid{grid-template-columns:1fr}.analysis-flow{grid-template-columns:1fr 1fr}.finding-grid{grid-template-columns:1fr}}@media(max-width:620px){.analysis-hero{padding:25px 20px}.question-card>header,.question-card>footer{align-items:flex-start;flex-direction:column;gap:10px}.question-card>footer div{width:100%}.question-card footer button{flex:1;justify-content:center}.analysis-flow{grid-template-columns:1fr 1fr}.question-card>textarea{width:calc(100% - 32px);margin-left:16px;margin-right:16px}.example-list{padding-left:16px;padding-right:16px}}
.clarification-card{display:flex;gap:14px;padding:20px;border:1px solid #ead5b8;border-radius:14px;background:#fff8ee;color:#9a642d}.clarification-card>div{display:grid;gap:7px;flex:1}.clarification-card span{color:#766657;font-size:11px}.clarification-card>div>div{display:flex;gap:8px}.clarification-card input{flex:1;height:39px;padding:0 11px;border:1px solid #dfc9aa;border-radius:8px;background:#fff;outline:0}@media(max-width:620px){.clarification-card>div>div{flex-direction:column}}</style>



