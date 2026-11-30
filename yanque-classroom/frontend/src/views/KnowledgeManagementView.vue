<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import {
  BookOpenText, BrainCircuit, CheckCircle2, CirclePlus, Database, Download,
  FileText, Layers3, PencilLine, RefreshCw, RotateCw, Search, Trash2, UploadCloud, X,
} from 'lucide-vue-next'
import {
  createKnowledgeBase, deleteKnowledgeBase, deleteKnowledgeDocument, getKnowledgeBases,
  getKnowledgeChunks, getKnowledgeDocuments, getKnowledgeDownloadUrl, indexKnowledgeDocument,
  reindexKnowledgeDocument, updateKnowledgeBase,
} from '@/api/knowledge'
import { createUploadPresign, uploadFileToTos } from '@/api/homework'
import { useToast } from '@/composables/toast'
import type { KnowledgeBase, KnowledgeBaseSave, KnowledgeChunk, KnowledgeDocument } from '@/types/knowledge'

const { show } = useToast()
const loading = ref(false)
const rows = ref<KnowledgeBase[]>([])
const total = ref(0)
const query = reactive({ keyword: '', status: '', pageNum: 1, pageSize: 12 })
const editorOpen = ref(false)
const editing = ref<KnowledgeBase | null>(null)
const form = reactive<KnowledgeBaseSave>({ knowledgeBaseName: '', description: '', status: 'ACTIVE' })

const documentOpen = ref(false)
const currentBase = ref<KnowledgeBase | null>(null)
const documents = ref<KnowledgeDocument[]>([])
const documentsLoading = ref(false)
const uploading = ref(false)
const reindexingId = ref<number | null>(null)
const fileInput = ref<HTMLInputElement>()

const chunksOpen = ref(false)
const chunks = ref<KnowledgeChunk[]>([])
const chunkDocument = ref<KnowledgeDocument | null>(null)
const chunksLoading = ref(false)

const activeCount = computed(() => rows.value.filter((item) => item.status === 'ACTIVE').length)
const indexedCount = computed(() => rows.value.reduce((sum, item) => sum + Number(item.indexedDocumentCount || 0), 0))
const pageCount = computed(() => Math.max(1, Math.ceil(total.value / query.pageSize)))

async function loadBases() {
  loading.value = true
  try {
    const result = await getKnowledgeBases({
      keyword: query.keyword.trim() || undefined,
      status: query.status || undefined,
      pageNum: query.pageNum,
      pageSize: query.pageSize,
    })
    rows.value = result.list
    total.value = result.total
  } catch (error) {
    show(error instanceof Error ? error.message : '知识库加载失败', 'error')
  } finally {
    loading.value = false
  }
}

/** 切换页码后重新读取，一行式列表仍保留服务端分页。 */
function goPage(page: number) {
  if (page < 1 || page > pageCount.value || page === query.pageNum) return
  query.pageNum = page
  loadBases()
}
function openCreate() {
  editing.value = null
  Object.assign(form, { knowledgeBaseName: '', description: '', status: 'ACTIVE' })
  editorOpen.value = true
}

function openEdit(item: KnowledgeBase) {
  editing.value = item
  Object.assign(form, {
    knowledgeBaseName: item.knowledgeBaseName,
    description: item.description || '',
    status: item.status,
  })
  editorOpen.value = true
}

async function saveBase() {
  if (!form.knowledgeBaseName.trim()) return show('请输入知识库名称', 'error')
  try {
    const payload = { ...form, knowledgeBaseName: form.knowledgeBaseName.trim(), description: form.description?.trim() }
    if (editing.value) await updateKnowledgeBase(editing.value.id, payload)
    else await createKnowledgeBase(payload)
    editorOpen.value = false
    show(editing.value ? '知识库已更新' : '知识库已创建', 'success')
    await loadBases()
  } catch (error) {
    show(error instanceof Error ? error.message : '知识库保存失败', 'error')
  }
}

async function removeBase(item: KnowledgeBase) {
  if (!window.confirm(`确定删除知识库“${item.knowledgeBaseName}”吗？知识库中有文档时不能删除。`)) return
  try {
    await deleteKnowledgeBase(item.id)
    show('知识库已删除', 'success')
    await loadBases()
  } catch (error) {
    show(error instanceof Error ? error.message : '知识库删除失败', 'error')
  }
}

async function openDocuments(item: KnowledgeBase) {
  currentBase.value = item
  documentOpen.value = true
  await loadDocuments()
}

async function loadDocuments() {
  if (!currentBase.value) return
  documentsLoading.value = true
  try {
    documents.value = await getKnowledgeDocuments(currentBase.value.id)
  } catch (error) {
    show(error instanceof Error ? error.message : '文档加载失败', 'error')
  } finally {
    documentsLoading.value = false
  }
}

function chooseMarkdown() {
  if (currentBase.value?.status !== 'ACTIVE') return show('停用的知识库不能上传文档', 'error')
  fileInput.value?.click()
}

/** 文件先通过预签名地址直传 TOS，成功后才让 Java 建档并触发 Python 入库。 */
async function uploadMarkdown(event: Event) {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0]
  input.value = ''
  if (!file || !currentBase.value) return
  if (!file.name.toLowerCase().endsWith('.md')) return show('知识库第一版只支持 .md 文件', 'error')
  if (file.size > 20 * 1024 * 1024) return show('Markdown 文件不能超过 20MB', 'error')

  uploading.value = true
  try {
    const safeName = file.name.replace(/[^a-zA-Z0-9._-]/g, '_')
    const objectKey = `knowledge-bases/${currentBase.value.id}/${Date.now()}-${safeName}`
    const sign = await createUploadPresign(objectKey, file.type || 'text/markdown')
    await uploadFileToTos(sign, file)
    await indexKnowledgeDocument(currentBase.value.id, {
      documentName: file.name, objectKey: sign.objectKey, fileSize: file.size,
    })
    show('文档已上传，并完成 LlamaIndex 切分入库', 'success')
    await Promise.all([loadDocuments(), loadBases()])
  } catch (error) {
    show(error instanceof Error ? error.message : '文档上传或索引失败', 'error')
    await loadDocuments()
  } finally {
    uploading.value = false
  }
}

async function reindex(item: KnowledgeDocument) {
  reindexingId.value = item.id
  try {
    await reindexKnowledgeDocument(item.id)
    show('文档已重新切分并覆盖旧向量', 'success')
    await loadDocuments()
  } catch (error) {
    show(error instanceof Error ? error.message : '重新入库失败', 'error')
    await loadDocuments()
  } finally {
    reindexingId.value = null
  }
}

async function openChunks(item: KnowledgeDocument) {
  chunkDocument.value = item
  chunksOpen.value = true
  chunksLoading.value = true
  try {
    chunks.value = (await getKnowledgeChunks(item.id)).list
  } catch (error) {
    chunks.value = []
    show(error instanceof Error ? error.message : '切块加载失败', 'error')
  } finally {
    chunksLoading.value = false
  }
}

async function download(item: KnowledgeDocument) {
  try {
    const result = await getKnowledgeDownloadUrl(item.id)
    window.open(result.downloadUrl, '_blank', 'noopener,noreferrer')
  } catch (error) {
    show(error instanceof Error ? error.message : '下载地址生成失败', 'error')
  }
}

async function removeDocument(item: KnowledgeDocument) {
  if (!window.confirm(`确定删除“${item.documentName}”吗？其 Milvus 向量也会一起删除。`)) return
  try {
    await deleteKnowledgeDocument(item.id)
    show('文档记录和向量已删除', 'success')
    await Promise.all([loadDocuments(), loadBases()])
  } catch (error) {
    show(error instanceof Error ? error.message : '文档删除失败', 'error')
  }
}

function formatBytes(value: number) {
  if (value < 1024) return `${value} B`
  if (value < 1024 * 1024) return `${(value / 1024).toFixed(1)} KB`
  return `${(value / 1024 / 1024).toFixed(1)} MB`
}

const statusText: Record<string, string> = {
  PENDING: '等待入库', INDEXING: '正在入库', INDEXED: '索引完成', FAILED: '入库失败',
}

onMounted(loadBases)
</script>

<template>
  <div class="knowledge-page page-enter">
    <section class="knowledge-hero">
      <div>
        <p class="eyebrow">AI KNOWLEDGE / LLAMAINDEX PIPELINE</p>
        <h2>知识中枢</h2>
        <p>原始 Markdown 保存在 TOS，LlamaIndex 负责结构切分与向量化，Milvus 负责语义检索。</p>
      </div>
      <div class="pipeline" aria-label="知识库处理流程">
        <span><FileText :size="18" />Document</span><i></i>
        <span><Layers3 :size="18" />Node</span><i></i>
        <span><BrainCircuit :size="18" />Embedding</span><i></i>
        <span><Database :size="18" />Milvus</span>
      </div>
      <aside><small>当前页启用</small><strong>{{ activeCount }}</strong><em>ACTIVE BASES</em></aside>
      <aside class="accent"><small>完成索引</small><strong>{{ indexedCount }}</strong><em>DOCUMENTS</em></aside>
    </section>

    <section class="knowledge-toolbar">
      <label><Search :size="17" /><input v-model="query.keyword" placeholder="搜索知识库名称或说明" @keyup.enter="query.pageNum = 1; loadBases()" /></label>
      <select v-model="query.status" @change="query.pageNum = 1; loadBases()">
        <option value="">全部状态</option><option value="ACTIVE">正常启用</option><option value="INACTIVE">暂停使用</option>
      </select>
      <button class="button button--dark" @click="query.pageNum = 1; loadBases()"><Search :size="16" />查询</button>
      <button class="button button--primary" @click="openCreate"><CirclePlus :size="17" />新建知识库</button>
    </section>

    <section class="knowledge-list-panel">
      <header class="list-heading">
        <div><p class="eyebrow">KNOWLEDGE BASE REGISTRY</p><h3>知识库列表</h3></div>
        <span>共 {{ total }} 个知识库</span>
      </header>
      <div class="knowledge-table-wrap">
        <table class="knowledge-table">
          <thead><tr><th>知识库</th><th>状态</th><th>文档</th><th>索引进度</th><th>更新时间</th><th class="align-right">操作</th></tr></thead>
          <tbody>
            <tr v-if="loading" v-for="i in 5" :key="'loading-' + i" class="row-skeleton"><td colspan="6"><span></span></td></tr>
            <tr v-else-if="!rows.length"><td colspan="6"><div class="empty"><BrainCircuit :size="38" /><strong>还没有知识库</strong><span>创建知识库后即可上传 Markdown 文档。</span></div></td></tr>
            <tr v-for="item in loading ? [] : rows" :key="item.id">
              <td><div class="base-identity"><span><BookOpenText :size="20" /></span><div><strong>{{ item.knowledgeBaseName }}</strong><small>{{ item.description || '暂未填写知识库说明。' }}</small></div></div></td>
              <td><span class="base-status" :class="item.status.toLowerCase()">{{ item.status === 'ACTIVE' ? '正常启用' : '暂停使用' }}</span></td>
              <td><b class="metric-number">{{ item.documentCount }}</b><small class="metric-unit">份</small></td>
              <td><div class="index-progress"><span><b>{{ item.indexedDocumentCount }}</b> / {{ item.documentCount }}</span><i><em :style="{ width: String(item.documentCount ? Math.round(item.indexedDocumentCount / item.documentCount * 100) : 0) + '%' }"></em></i></div></td>
              <td><span class="updated-time">{{ item.updatedAt?.replace('T', ' ').slice(0, 16) }}</span></td>
              <td class="align-right"><div class="row-buttons"><button class="documents-button" @click="openDocuments(item)"><FileText :size="16" />文档</button><button title="编辑" @click="openEdit(item)"><PencilLine :size="16" /></button><button class="danger" title="删除" @click="removeBase(item)"><Trash2 :size="16" /></button></div></td>
            </tr>
          </tbody>
        </table>
      </div>
      <footer class="list-pagination"><span>第 {{ query.pageNum }} / {{ pageCount }} 页</span><div><button :disabled="query.pageNum <= 1" @click="goPage(query.pageNum - 1)">上一页</button><button :disabled="query.pageNum >= pageCount" @click="goPage(query.pageNum + 1)">下一页</button></div></footer>
    </section>
    <div v-if="editorOpen" class="overlay" @click.self="editorOpen = false">
      <section class="modal editor-modal">
        <header><div><p class="eyebrow">KNOWLEDGE PROFILE</p><h3>{{ editing ? '编辑知识库' : '新建知识库' }}</h3></div><button @click="editorOpen = false"><X /></button></header>
        <div class="modal-body">
          <label>知识库名称 *<input v-model="form.knowledgeBaseName" maxlength="100" placeholder="例如：Java课程学习规则" /></label>
          <label>知识库说明<textarea v-model="form.description" maxlength="500" rows="5" placeholder="说明该知识库收录的资料范围和使用场景"></textarea></label>
          <div class="status-choice">
            <label :class="{ selected: form.status === 'ACTIVE' }"><input v-model="form.status" type="radio" value="ACTIVE" /><CheckCircle2 :size="18" /><span><b>正常启用</b><small>可上传文档并参与后续检索</small></span></label>
            <label :class="{ selected: form.status === 'INACTIVE' }"><input v-model="form.status" type="radio" value="INACTIVE" /><X :size="18" /><span><b>暂停使用</b><small>保留资料但不参与业务</small></span></label>
          </div>
        </div>
        <footer><button class="button button--ghost" @click="editorOpen = false">取消</button><button class="button button--primary" @click="saveBase">保存知识库</button></footer>
      </section>
    </div>

    <div v-if="documentOpen" class="overlay drawer-overlay" @click.self="documentOpen = false">
      <aside class="document-drawer">
        <header>
          <div><p class="eyebrow">DOCUMENT INDEX</p><h3>{{ currentBase?.knowledgeBaseName }}</h3><span>上传、重建索引并检查 LlamaIndex 切块。</span></div>
          <button @click="documentOpen = false"><X /></button>
        </header>
        <div class="drawer-actions">
          <input ref="fileInput" hidden type="file" accept=".md,text/markdown" @change="uploadMarkdown" />
          <button class="button button--primary" :disabled="uploading || currentBase?.status !== 'ACTIVE'" @click="chooseMarkdown">
            <UploadCloud :size="17" />{{ uploading ? '上传并入库中…' : '上传 Markdown' }}
          </button>
          <button class="icon-action" :disabled="documentsLoading" @click="loadDocuments"><RefreshCw :class="{ spin: documentsLoading }" :size="17" /></button>
        </div>
        <div class="document-list">
          <div v-if="documentsLoading" class="drawer-empty">正在读取文档…</div>
          <div v-else-if="!documents.length" class="drawer-empty"><FileText :size="34" />当前知识库还没有文档</div>
          <article v-for="doc in documents" :key="doc.id" class="document-row">
            <span class="file-icon"><FileText :size="20" /></span>
            <div class="document-main">
              <div><strong>{{ doc.documentName }}</strong><em :class="doc.indexStatus.toLowerCase()">{{ statusText[doc.indexStatus] }}</em></div>
              <p>v{{ doc.version }} · {{ formatBytes(doc.fileSize) }} · {{ doc.chunkCount }} 个 Node<span v-if="doc.vectorDim"> · {{ doc.vectorDim }} 维</span></p>
              <small v-if="doc.errorMessage" class="error-text">{{ doc.errorMessage }}</small>
            </div>
            <div class="document-actions">
              <button :disabled="doc.indexStatus !== 'INDEXED'" title="查看切块" @click="openChunks(doc)"><Layers3 :size="16" /></button>
              <button title="下载原文" @click="download(doc)"><Download :size="16" /></button>
              <button :disabled="doc.indexStatus === 'INDEXING' || reindexingId === doc.id" title="重新入库" @click="reindex(doc)"><RotateCw :class="{ spin: reindexingId === doc.id }" :size="16" /></button>
              <button class="danger" :disabled="doc.indexStatus === 'INDEXING'" title="删除" @click="removeDocument(doc)"><Trash2 :size="16" /></button>
            </div>
          </article>
        </div>
      </aside>
    </div>

    <div v-if="chunksOpen" class="overlay" @click.self="chunksOpen = false">
      <section class="modal chunks-modal">
        <header><div><p class="eyebrow">LLAMAINDEX NODES</p><h3>{{ chunkDocument?.documentName }}</h3></div><button @click="chunksOpen = false"><X /></button></header>
        <div class="chunks-list">
          <div v-if="chunksLoading" class="drawer-empty">正在从 Milvus 读取切块…</div>
          <article v-for="chunk in chunks" :key="chunk.nodeId">
            <header><b>NODE {{ String(chunk.chunkIndex).padStart(2, '0') }}</b><span>{{ chunk.headerPath || '未识别标题路径' }}</span></header>
            <p>{{ chunk.content }}</p>
          </article>
        </div>
      </section>
    </div>
  </div>
</template>

<style scoped>
.knowledge-page{display:grid;gap:22px}.knowledge-hero{position:relative;display:grid;grid-template-columns:minmax(410px,1.5fr) minmax(430px,1fr) 145px 155px;min-height:196px;overflow:hidden;border-radius:22px;background:#0e3931;color:#eef8f5;box-shadow:0 18px 44px rgba(22,53,47,.14)}.knowledge-hero>div:first-child{padding:34px 38px;align-self:center}.eyebrow{margin:0;color:#61cbb0;font-size:10px;font-weight:800;letter-spacing:.17em}.knowledge-hero h2{margin:8px 0;font:34px 'Noto Serif SC',serif}.knowledge-hero p:not(.eyebrow){max-width:650px;color:#a7c5bd;line-height:1.75}.pipeline{display:flex;align-items:center;justify-content:center;gap:8px}.pipeline span{display:grid;place-items:center;gap:7px;width:82px;height:75px;border:1px solid rgba(129,218,195,.22);border-radius:14px;background:rgba(255,255,255,.035);color:#b8d9d0;font-size:10px}.pipeline i{width:18px;height:1px;background:#3c7568}.knowledge-hero aside{display:flex;flex-direction:column;justify-content:center;padding:24px;border-left:1px solid rgba(255,255,255,.1)}.knowledge-hero aside small{color:#9cbdb4}.knowledge-hero aside strong{margin:8px 0;font:34px Georgia,serif}.knowledge-hero aside em{color:#61cbb0;font-size:9px;letter-spacing:.13em}.knowledge-hero aside.accent{background:#d36b3a}.knowledge-hero aside.accent em,.knowledge-hero aside.accent small{color:#ffe3d5}
.knowledge-toolbar{display:flex;gap:12px;padding:18px;border:1px solid #dce5e1;border-radius:17px;background:#fff}.knowledge-toolbar label{display:flex;align-items:center;gap:10px;flex:1;padding:0 14px;border:1px solid #ccd9d4;border-radius:10px;color:#80918c}.knowledge-toolbar input{width:100%;border:0;outline:0}.knowledge-toolbar select{min-width:160px;padding:0 12px;border:1px solid #ccd9d4;border-radius:10px;background:#fff}.base-grid{display:grid;grid-template-columns:repeat(3,minmax(260px,1fr));gap:16px}.base-card{min-height:245px;padding:23px;border:1px solid #dce4e0;border-radius:17px;background:#fff;box-shadow:0 10px 30px rgba(31,62,55,.055)}.base-card>header{display:flex;justify-content:space-between}.base-card>header>span{display:grid;place-items:center;width:42px;height:42px;border-radius:12px;background:#e9f6f2;color:#16856d}.base-card small.active,.document-main em.indexed{color:#16856d;background:#e8f5f1}.base-card small.inactive,.document-main em.failed{color:#bd5a37;background:#fff0e9}.base-card>header small,.document-main em{height:max-content;padding:5px 9px;border-radius:999px;font-size:9px;font-style:normal;font-weight:800}.base-card h3{margin:21px 0 9px;color:#173d35;font:21px 'Noto Serif SC',serif}.base-card>p{height:48px;color:#7d8c87;font-size:12px;line-height:1.7}.base-metrics{display:flex;gap:24px;margin-top:17px;color:#7f8f8a;font-size:11px}.base-metrics b{color:#173d35;font-size:16px}.base-card>footer{display:flex;gap:8px;margin:20px -23px -23px;padding:14px 23px;border-top:1px solid #e4eae7}.base-card button,.modal>header button,.document-drawer>header button,.document-actions button,.icon-action{display:grid;place-items:center;width:36px;height:36px;border:1px solid #d6e0dc;border-radius:9px;background:#fff;color:#657a74}.base-card .documents-button{display:flex;width:auto;flex:1;gap:7px;color:#137c68;font-weight:700}.danger{color:#c45d42!important}.empty{grid-column:1/-1;display:grid;place-items:center;gap:9px;min-height:300px;border:1px dashed #cbd9d4;border-radius:18px;color:#91a09b}.empty strong{color:#35554d}.skeleton{animation:pulse 1.2s infinite;background:#edf2f0}
.overlay{position:fixed;z-index:60;inset:0;display:grid;place-items:center;padding:28px;background:rgba(13,35,31,.55);backdrop-filter:blur(5px)}.modal{width:min(680px,96vw);max-height:88vh;overflow:auto;border-radius:20px;background:#fbfaf5;box-shadow:0 30px 90px rgba(0,0,0,.25)}.modal>header,.document-drawer>header{display:flex;justify-content:space-between;align-items:flex-start;padding:25px 28px;border-bottom:1px solid #dfe5e1}.modal h3,.document-drawer h3{margin:7px 0 0;color:#173d35;font:25px 'Noto Serif SC',serif}.modal-body{display:grid;gap:20px;padding:27px}.modal-body>label{display:grid;gap:9px;color:#526a63;font-size:12px;font-weight:700}.modal-body input,.modal-body textarea{padding:14px;border:1px solid #ccd9d4;border-radius:10px;background:#fff;outline:0}.status-choice{display:grid;grid-template-columns:1fr 1fr;gap:12px}.status-choice label{display:flex;align-items:center;gap:11px;padding:16px;border:1px solid #d4dfdb;border-radius:12px;background:#fff}.status-choice label.selected{border-color:#69bdaa;background:#edf8f5;color:#137c68}.status-choice label input{display:none}.status-choice span{display:grid;gap:4px}.status-choice small{color:#8b9a95;font-size:10px}.modal>footer{display:flex;justify-content:flex-end;gap:10px;padding:17px 27px;border-top:1px solid #dfe5e1}
.drawer-overlay{place-items:stretch end;padding:0}.document-drawer{display:flex;flex-direction:column;width:min(920px,92vw);height:100%;background:#fbfaf5;box-shadow:-20px 0 60px rgba(0,0,0,.18)}.document-drawer>header span{color:#84938e;font-size:11px}.drawer-actions{display:flex;justify-content:flex-end;gap:9px;padding:18px 25px}.document-list{display:grid;align-content:start;gap:11px;overflow:auto;padding:0 25px 30px}.document-row{display:flex;align-items:center;gap:14px;padding:17px;border:1px solid #d9e3df;border-radius:14px;background:#fff}.file-icon{display:grid;place-items:center;width:42px;height:42px;border-radius:11px;background:#eaf5f2;color:#18816c}.document-main{min-width:0;flex:1}.document-main>div{display:flex;align-items:center;gap:9px}.document-main strong{overflow:hidden;color:#25483f;text-overflow:ellipsis;white-space:nowrap}.document-main p{margin:6px 0 0;color:#8b9995;font-size:11px}.document-main em.pending,.document-main em.indexing{color:#a56c22;background:#fff5df}.error-text{display:block;margin-top:7px;color:#c35d42}.document-actions{display:flex;gap:6px}.document-actions button:disabled{opacity:.3}.drawer-empty{display:grid;place-items:center;gap:10px;min-height:180px;color:#92a19c}.chunks-modal{width:min(920px,96vw)}.chunks-list{display:grid;gap:12px;max-height:68vh;overflow:auto;padding:22px}.chunks-list article{padding:17px;border:1px solid #dce4e1;border-radius:13px;background:#fff}.chunks-list article header{display:flex;justify-content:space-between;color:#16816b;font-size:10px;letter-spacing:.1em}.chunks-list article header span{color:#9b7a37;letter-spacing:0}.chunks-list article p{margin:13px 0 0;color:#526862;font-size:13px;line-height:1.75;white-space:pre-wrap}
.spin{animation:spin 1s linear infinite}@keyframes spin{to{transform:rotate(360deg)}}@keyframes pulse{50%{opacity:.45}}@media(max-width:1250px){.knowledge-hero{grid-template-columns:1fr 420px 140px}.knowledge-hero aside.accent{display:none}.base-grid{grid-template-columns:repeat(2,1fr)}}@media(max-width:850px){.knowledge-hero{grid-template-columns:1fr}.pipeline,.knowledge-hero aside{display:none}.knowledge-toolbar{flex-wrap:wrap}.knowledge-toolbar label{flex-basis:100%}.base-grid{grid-template-columns:1fr}.document-row{align-items:flex-start;flex-wrap:wrap}.document-actions{width:100%;justify-content:flex-end}}
.knowledge-list-panel{overflow:hidden;border:1px solid #dce4e0;border-radius:18px;background:#fff;box-shadow:0 12px 34px rgba(31,62,55,.06)}
.list-heading{display:flex;align-items:center;justify-content:space-between;padding:22px 25px;border-bottom:1px solid #e1e8e5}.list-heading h3{margin:6px 0 0;color:#173d35;font:21px 'Noto Serif SC',serif}.list-heading>span{color:#8a9994;font-size:11px}
.knowledge-table-wrap{overflow-x:auto}.knowledge-table{width:100%;border-collapse:collapse;table-layout:fixed}.knowledge-table th{padding:13px 20px;border-bottom:1px solid #e1e7e4;background:#f7f8f5;color:#83918d;font-size:10px;font-weight:800;letter-spacing:.08em;text-align:left}.knowledge-table th:first-child{width:38%}.knowledge-table th:nth-child(2){width:11%}.knowledge-table th:nth-child(3){width:8%}.knowledge-table th:nth-child(4){width:16%}.knowledge-table th:nth-child(5){width:13%}.knowledge-table th:last-child{width:14%}.knowledge-table td{padding:17px 20px;border-bottom:1px solid #e7ece9;color:#526862;font-size:12px;vertical-align:middle}.knowledge-table tbody tr{transition:background .2s ease}.knowledge-table tbody tr:hover{background:#f5faf8}
.base-identity{display:flex;align-items:center;gap:13px;min-width:0}.base-identity>span{display:grid;place-items:center;flex:0 0 42px;height:42px;border-radius:11px;background:#e9f6f2;color:#16856d}.base-identity>div{display:grid;min-width:0;gap:5px}.base-identity strong{overflow:hidden;color:#173d35;font:600 15px 'Noto Serif SC',serif;text-overflow:ellipsis;white-space:nowrap}.base-identity small{overflow:hidden;color:#8a9894;font-size:11px;text-overflow:ellipsis;white-space:nowrap}.base-status{display:inline-flex;padding:6px 10px;border-radius:999px;font-size:10px;font-weight:800}.base-status.active{background:#e8f5f1;color:#16856d}.base-status.inactive{background:#fff0e9;color:#bd5a37}
.metric-number{color:#173d35;font:22px Georgia,serif}.metric-unit{margin-left:4px;color:#9aa7a3}.index-progress{display:grid;gap:7px;max-width:150px}.index-progress>span{color:#768782;font-size:11px}.index-progress b{color:#16816b}.index-progress>i{display:block;height:5px;overflow:hidden;border-radius:99px;background:#e5ece9}.index-progress>i>em{display:block;height:100%;border-radius:inherit;background:linear-gradient(90deg,#17816c,#65c5ab);transition:width .35s ease}.updated-time{color:#81908b;font-variant-numeric:tabular-nums}.row-buttons{display:flex;justify-content:flex-end;gap:7px}.row-buttons button{display:grid;place-items:center;width:36px;height:36px;border:1px solid #d6e0dc;border-radius:9px;background:#fff;color:#657a74}.row-buttons .documents-button{display:flex;width:auto;padding:0 13px;gap:6px;color:#137c68;font-weight:700}
.row-skeleton td{padding:20px}.row-skeleton span{display:block;height:28px;border-radius:8px;background:#edf2f0;animation:pulse 1.2s infinite}.list-pagination{display:flex;align-items:center;justify-content:space-between;padding:14px 20px;background:#fafbf9;color:#899793;font-size:11px}.list-pagination div{display:flex;gap:8px}.list-pagination button{padding:7px 13px;border:1px solid #d4dfdb;border-radius:8px;background:#fff;color:#526862}.list-pagination button:disabled{cursor:not-allowed;opacity:.35}
@media(max-width:900px){.knowledge-table{min-width:880px}.knowledge-table th:first-child{width:340px}.list-heading{padding:18px}.knowledge-table td,.knowledge-table th{padding-left:15px;padding-right:15px}}
</style>