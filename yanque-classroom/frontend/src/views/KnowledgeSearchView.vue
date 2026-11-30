<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue'
import {
  ArrowRight, BookOpenText, BrainCircuit, CheckCircle2, Copy,
  Database, FileSearch, LoaderCircle, RotateCcw, Search, Sparkles,
} from 'lucide-vue-next'
import { getKnowledgeBases, getKnowledgeDocuments, searchKnowledge } from '@/api/knowledge'
import { useToast } from '@/composables/toast'
import type {
  KnowledgeBase, KnowledgeDocument, KnowledgeSearchResult,
} from '@/types/knowledge'

const { show } = useToast()
const bases = ref<KnowledgeBase[]>([])
const documents = ref<KnowledgeDocument[]>([])
const loadingBases = ref(false)
const loadingDocuments = ref(false)
const searching = ref(false)
const result = ref<KnowledgeSearchResult | null>(null)
const form = reactive({
  knowledgeBaseId: 0,
  documentId: 0,
  question: '',
  limit: 8,
})

const activeBases = computed(() => bases.value.filter(item => item.status === 'ACTIVE'))
const indexedDocuments = computed(() =>
  documents.value.filter(item => item.indexStatus === 'INDEXED'),
)
const selectedBase = computed(() =>
  activeBases.value.find(item => item.id === form.knowledgeBaseId),
)
const selectedScope = computed(() => {
  if (!selectedBase.value) return '尚未选择检索范围'
  const document = indexedDocuments.value.find(item => item.id === form.documentId)
  return document
    ? `${selectedBase.value.knowledgeBaseName} / ${document.documentName}`
    : `${selectedBase.value.knowledgeBaseName} / 全部已索引文档`
})

/** 只读取 ACTIVE 知识库，页面不允许对停用知识库发起检索。 */
async function loadBases() {
  loadingBases.value = true
  try {
    const page = await getKnowledgeBases({ status: 'ACTIVE', pageNum: 1, pageSize: 100 })
    bases.value = page.list
    if (!form.knowledgeBaseId && page.list.length) form.knowledgeBaseId = page.list[0].id
  } catch (error) {
    show(error instanceof Error ? error.message : '知识库加载失败', 'error')
  } finally {
    loadingBases.value = false
  }
}

/** 知识库变化后重新读取文档，防止把上一个知识库的 documentId 带入请求。 */
async function loadDocuments(knowledgeBaseId: number) {
  form.documentId = 0
  documents.value = []
  result.value = null
  if (!knowledgeBaseId) return
  loadingDocuments.value = true
  try {
    documents.value = await getKnowledgeDocuments(knowledgeBaseId)
  } catch (error) {
    show(error instanceof Error ? error.message : '知识库文档加载失败', 'error')
  } finally {
    loadingDocuments.value = false
  }
}

/** 发起 Java -> Python 的完整 RAG 调试链路。 */
async function submitSearch() {
  if (!form.knowledgeBaseId) return show('请选择知识库', 'error')
  if (!form.question.trim()) return show('请输入要测试的问题', 'error')
  if (!Number.isInteger(form.limit) || form.limit < 1 || form.limit > 20) {
    return show('召回数量必须是 1 到 20 的整数', 'error')
  }
  searching.value = true
  result.value = null
  try {
    result.value = await searchKnowledge({
      knowledgeBaseId: form.knowledgeBaseId,
      documentId: form.documentId || undefined,
      question: form.question.trim(),
      limit: form.limit,
    })
  } catch (error) {
    show(error instanceof Error ? error.message : '知识库检索失败', 'error')
  } finally {
    searching.value = false
  }
}

function resetSearch() {
  form.question = ''
  form.limit = 8
  result.value = null
}

async function copyText(value: string, label: string) {
  try {
    await navigator.clipboard.writeText(value)
    show(`${label}已复制`, 'success')
  } catch {
    show('浏览器未允许复制，请手动选择文本', 'error')
  }
}

function score(value?: number) {
  return typeof value === 'number' ? value.toFixed(4) : '—'
}

watch(() => form.knowledgeBaseId, loadDocuments)
onMounted(loadBases)
</script>

<template>
  <div class="retrieval-page page-enter">
    <section class="retrieval-hero">
      <div class="hero-copy">
        <p class="eyebrow">RAG QUALITY CONSOLE</p>
        <h2>检索实验室</h2>
        <p>用真实问题检查知识库范围、向量召回和 Rerank 结果，再核对大模型是否忠实引用资料。</p>
      </div>
      <div class="flow-line" aria-label="检索处理流程">
        <span><BrainCircuit :size="19" /><b>问题向量化</b></span><ArrowRight :size="15" />
        <span><Database :size="19" /><b>Milvus 召回</b></span><ArrowRight :size="15" />
        <span><FileSearch :size="19" /><b>Rerank 重排</b></span><ArrowRight :size="15" />
        <span><Sparkles :size="19" /><b>生成回答</b></span>
      </div>
    </section>

    <section class="query-panel">
      <header>
        <div><p class="eyebrow">SEARCH SCOPE</p><h3>定义本次检索范围</h3></div>
        <small>{{ selectedScope }}</small>
      </header>
      <div class="query-grid">
        <label>
          <span>知识库 *</span>
          <select v-model.number="form.knowledgeBaseId" :disabled="loadingBases || searching">
            <option :value="0">请选择启用中的知识库</option>
            <option v-for="item in activeBases" :key="item.id" :value="item.id">
              {{ item.knowledgeBaseName }}（{{ item.indexedDocumentCount }} 份已索引）
            </option>
          </select>
        </label>
        <label>
          <span>文档范围</span>
          <select v-model.number="form.documentId" :disabled="!form.knowledgeBaseId || loadingDocuments || searching">
            <option :value="0">全部已索引文档</option>
            <option v-for="item in indexedDocuments" :key="item.id" :value="item.id">
              {{ item.documentName }} · {{ item.chunkCount }} chunks
            </option>
          </select>
          <small>不选择文档时搜索整个知识库；未完成索引的文档不会出现在这里。</small>
        </label>
        <label class="limit-field">
          <span>向量召回数量 *</span>
          <input v-model.number="form.limit" type="number" min="1" max="20" step="1" :disabled="searching" />
          <small>召回 1–20 条候选，再取最相关片段参与回答。</small>
        </label>
        <label class="question-field">
          <span>测试问题 *</span>
          <textarea
            v-model="form.question"
            maxlength="2000"
            placeholder="例如：请假审批通过后，应该怎样安排补课？"
            :disabled="searching"
            @keydown.ctrl.enter="submitSearch"
          ></textarea>
          <small>Ctrl + Enter 可以直接执行检索。</small>
        </label>
      </div>
      <footer>
        <button class="reset-button" type="button" :disabled="searching" @click="resetSearch">
          <RotateCcw :size="16" />重置
        </button>
        <button class="search-button" type="button" :disabled="searching || !form.knowledgeBaseId" @click="submitSearch">
          <LoaderCircle v-if="searching" class="spin" :size="17" />
          <Search v-else :size="17" />
          {{ searching ? '正在执行 RAG 链路…' : '开始检索' }}
        </button>
      </footer>
    </section>

    <section v-if="searching" class="running-card">
      <LoaderCircle class="spin" :size="28" />
      <div><strong>正在分析知识库</strong><span>问题向量化、向量召回与重排可能需要一些时间。</span></div>
    </section>

    <template v-else-if="result">
      <section class="answer-panel">
        <header>
          <div class="answer-mark"><Sparkles :size="21" /></div>
          <div><p class="eyebrow">GROUNDED ANSWER</p><h3>基于知识库的回答</h3></div>
          <button v-if="result.answer" type="button" title="复制回答" @click="copyText(result.answer, '回答')"><Copy :size="16" /></button>
        </header>
        <p v-if="result.answer" class="answer-content">{{ result.answer }}</p>
        <p v-else class="answer-empty">检索已完成，当前未生成大模型回答。</p>
        <footer>
          <span :class="{ degraded: result.rerankDegraded }">
            <CheckCircle2 :size="14" />
            {{ result.rerankDegraded ? 'Rerank 已降级，当前按向量分排序' : 'Rerank 正常完成' }}
          </span>
          <b>{{ result.hits.length }} 个最终证据片段</b>
        </footer>
      </section>

      <section class="evidence-panel">
        <header>
          <div><p class="eyebrow">RERANKED EVIDENCE</p><h3>重排后的 Chunk</h3></div>
          <span>同时保留向量分与重排分，方便判断排序是否改善。</span>
        </header>
        <div v-if="result.hits.length" class="hit-list">
          <article v-for="(hit, index) in result.hits" :key="hit.nodeId" class="hit-card">
            <div class="hit-rank"><small>RANK</small><strong>{{ String(index + 1).padStart(2, '0') }}</strong></div>
            <div class="hit-body">
              <header>
                <div>
                  <BookOpenText :size="16" />
                  <strong>{{ hit.documentName }}</strong>
                  <span>CHUNK {{ hit.chunkIndex }}</span>
                  <em v-if="hit.headerPath">{{ hit.headerPath }}</em>
                </div>
                <button type="button" title="复制片段" @click="copyText(hit.content, '片段')"><Copy :size="15" /></button>
              </header>
              <p>{{ hit.content }}</p>
              <footer>
                <span>最终分 <b>{{ score(hit.score) }}</b></span>
                <span>向量分 <b>{{ score(hit.vectorScore) }}</b></span>
                <span>重排分 <b>{{ score(hit.rerankScore) }}</b></span>
                <code>{{ hit.nodeId }}</code>
              </footer>
            </div>
          </article>
        </div>
        <div v-else class="no-hit"><FileSearch :size="30" /><strong>没有召回相关片段</strong><span>请检查文档是否已索引，或尝试换一种问题表达。</span></div>
      </section>

      <details v-if="result.prompt" class="prompt-panel">
        <summary>查看最终提示词 <span>用于核对送给模型的资料范围</span></summary>
        <div><button type="button" @click="copyText(result.prompt, '提示词')"><Copy :size="15" />复制</button><pre>{{ result.prompt }}</pre></div>
      </details>
    </template>

    <section v-else class="empty-console">
      <div><Search :size="29" /></div>
      <strong>等待第一次检索</strong>
      <span>选择知识库、可选文档并输入问题，结果会在这里按重排顺序展开。</span>
    </section>
  </div>
</template>

<style scoped>
.retrieval-page{display:grid;gap:20px;max-width:1650px;margin:0 auto;color:#173d35}.retrieval-hero{min-height:190px;display:grid;grid-template-columns:minmax(360px,1fr) minmax(650px,1.35fr);align-items:center;gap:35px;padding:32px 38px;overflow:hidden;position:relative;border-radius:21px;color:#eef8f4;background:radial-gradient(circle at 92% -20%,rgba(77,180,154,.25),transparent 35%),linear-gradient(125deg,#103b33,#102d29 73%,#172d29);box-shadow:0 18px 45px rgba(22,53,47,.14)}
.retrieval-hero:after{content:"";width:310px;height:310px;position:absolute;right:-185px;bottom:-225px;border:1px solid rgba(129,213,192,.12);border-radius:50%;box-shadow:0 0 0 42px rgba(129,213,192,.025),0 0 0 84px rgba(129,213,192,.02)}.hero-copy{position:relative;z-index:1}.hero-copy h2{margin:7px 0 10px;font:600 34px "Noto Serif SC","STSong",serif;letter-spacing:.08em}.hero-copy>p:last-child{max-width:570px;margin:0;color:#a8c3bc;font-size:12px;line-height:1.8}.flow-line{display:flex;align-items:center;justify-content:flex-end;gap:9px;position:relative;z-index:1}.flow-line>svg{color:#4f8276}.flow-line span{width:116px;height:83px;display:grid;place-items:center;align-content:center;gap:9px;color:#8fd6c5;border:1px solid rgba(125,206,186,.2);border-radius:13px;background:rgba(255,255,255,.035)}.flow-line b{color:#c9ded8;font-size:10px;font-weight:600}
.query-panel,.answer-panel,.evidence-panel,.prompt-panel,.empty-console,.running-card{border:1px solid #dce4e0;border-radius:17px;background:#fff;box-shadow:0 10px 32px rgba(31,62,55,.055)}.query-panel>header,.evidence-panel>header{display:flex;align-items:flex-end;justify-content:space-between;padding:21px 24px;border-bottom:1px solid #e2e8e5}.query-panel h3,.evidence-panel h3,.answer-panel h3{margin:5px 0 0;font:600 20px "Noto Serif SC","STSong",serif}.query-panel>header>small,.evidence-panel>header>span{color:#84948f;font-size:10px}.query-grid{display:grid;grid-template-columns:1fr 1fr 180px;gap:17px;padding:22px 24px}.query-grid label{display:grid;align-content:start;gap:8px;color:#526962;font-size:11px;font-weight:700}.query-grid select,.query-grid input,.query-grid textarea{width:100%;border:1px solid #ccd9d4;border-radius:9px;background:#fff;color:#29463e;outline:0;transition:.2s}.query-grid select,.query-grid input{height:45px;padding:0 12px}.query-grid textarea{min-height:112px;padding:13px;resize:vertical;line-height:1.7}.query-grid select:focus,.query-grid input:focus,.query-grid textarea:focus{border-color:#58a893;box-shadow:0 0 0 3px rgba(31,128,109,.08)}.query-grid label>small{color:#93a09c;font-size:9px;font-weight:400;line-height:1.5}.question-field{grid-column:1/-1}.query-panel>footer{display:flex;justify-content:flex-end;gap:10px;padding:15px 24px;border-top:1px solid #e2e8e5;background:#fafbf8}.reset-button,.search-button{height:42px;display:inline-flex;align-items:center;justify-content:center;gap:8px;padding:0 17px;border-radius:8px;font-size:12px;font-weight:700}.reset-button{color:#60726d;border:1px solid #d2dcd8;background:#fff}.search-button{min-width:145px;color:#fff;border:0;background:#173c35;box-shadow:0 8px 20px rgba(23,60,53,.16)}
.running-card{min-height:150px;display:flex;align-items:center;justify-content:center;gap:16px;color:#16816b}.running-card div{display:grid;gap:5px}.running-card strong{font:600 16px "Noto Serif SC",serif}.running-card span{color:#8b9995;font-size:10px}.answer-panel{overflow:hidden}.answer-panel>header{display:flex;align-items:center;gap:13px;padding:20px 24px;border-bottom:1px solid #e1e8e5}.answer-mark{width:42px;height:42px;display:grid;place-items:center;color:#fff;border-radius:11px;background:#19836d}.answer-panel>header button,.hit-body header button{margin-left:auto;width:35px;height:35px;display:grid;place-items:center;color:#637973;border:1px solid #d7e0dd;border-radius:8px;background:#fff}.answer-content,.answer-empty{min-height:90px;margin:0;padding:25px 28px;color:#34554c;font-size:14px;line-height:1.9;white-space:pre-wrap}.answer-empty{color:#94a09c}.answer-panel>footer{display:flex;justify-content:space-between;align-items:center;padding:13px 24px;border-top:1px solid #e1e8e5;background:#f7faf8;color:#71837e;font-size:10px}.answer-panel>footer span{display:flex;align-items:center;gap:6px;color:#16816b}.answer-panel>footer span.degraded{color:#bd713b}
.hit-list{display:grid}.hit-card{display:grid;grid-template-columns:78px 1fr;border-bottom:1px solid #e4e9e7}.hit-card:last-child{border-bottom:0}.hit-rank{display:grid;place-items:center;align-content:start;gap:5px;padding-top:25px;border-right:1px solid #e4e9e7;background:#f8faf8}.hit-rank small{color:#9aa8a4;font:700 8px Georgia,serif;letter-spacing:.15em}.hit-rank strong{color:#1b806b;font:27px Georgia,serif}.hit-body{min-width:0;padding:22px 24px}.hit-body>header{display:flex;align-items:center}.hit-body>header>div{min-width:0;display:flex;align-items:center;gap:8px;color:#1b806b}.hit-body>header strong{overflow:hidden;color:#315249;font-size:12px;text-overflow:ellipsis;white-space:nowrap}.hit-body>header span,.hit-body>header em{padding:4px 7px;border-radius:999px;background:#edf6f3;color:#237765;font-size:8px;font-style:normal}.hit-body>p{margin:16px 0;color:#526862;font-size:12px;line-height:1.8;white-space:pre-wrap}.hit-body>footer{display:flex;align-items:center;gap:18px;color:#899793;font-size:9px}.hit-body>footer b{color:#1c6556;font:600 11px Georgia,serif}.hit-body code{margin-left:auto;max-width:220px;overflow:hidden;color:#a0aaa7;text-overflow:ellipsis;white-space:nowrap}.no-hit,.empty-console{min-height:260px;display:grid;place-items:center;align-content:center;gap:9px;color:#91a29d}.no-hit strong,.empty-console strong{color:#486159;font:600 15px "Noto Serif SC",serif}.no-hit span,.empty-console span{font-size:10px}
.prompt-panel{overflow:hidden}.prompt-panel summary{padding:18px 23px;color:#33594f;font-size:12px;font-weight:700;cursor:pointer}.prompt-panel summary span{margin-left:8px;color:#96a29e;font-size:9px;font-weight:400}.prompt-panel>div{position:relative;border-top:1px solid #e1e8e5;background:#142c28}.prompt-panel button{position:absolute;right:14px;top:14px;display:flex;align-items:center;gap:6px;padding:7px 10px;color:#b7d8cf;border:1px solid rgba(183,216,207,.2);border-radius:7px;background:rgba(255,255,255,.05);font-size:9px}.prompt-panel pre{max-height:390px;margin:0;padding:24px;overflow:auto;color:#c8ddd7;font:11px/1.8 Consolas,monospace;white-space:pre-wrap}.empty-console div{width:55px;height:55px;display:grid;place-items:center;color:#18816b;border-radius:50%;background:#eaf5f2}
@media(max-width:1200px){.retrieval-hero{grid-template-columns:1fr}.flow-line{justify-content:flex-start}.query-grid{grid-template-columns:1fr 1fr}.limit-field{grid-column:1/-1}.query-panel>header{align-items:flex-start;flex-direction:column;gap:8px}}@media(max-width:760px){.retrieval-hero{padding:27px 23px}.flow-line{display:grid;grid-template-columns:1fr 1fr}.flow-line>svg{display:none}.flow-line span{width:auto}.query-grid{grid-template-columns:1fr}.question-field,.limit-field{grid-column:auto}.query-panel>header,.query-grid,.query-panel>footer,.evidence-panel>header{padding-left:17px;padding-right:17px}.evidence-panel>header{align-items:flex-start;flex-direction:column;gap:7px}.hit-card{grid-template-columns:52px 1fr}.hit-body{padding:18px 14px}.hit-body>header>div{align-items:flex-start;flex-wrap:wrap}.hit-body>footer{align-items:flex-start;flex-wrap:wrap;gap:8px 13px}.hit-body code{width:100%;margin-left:0}.answer-panel>footer{align-items:flex-start;flex-direction:column;gap:8px}}
</style>
