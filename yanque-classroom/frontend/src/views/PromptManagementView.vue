<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import {
  ArchiveRestore, CheckCircle2, ChevronLeft, ChevronRight, ChevronsLeft, ChevronsRight,
  CirclePlus, Clock3, Code2, FileClock, PencilLine, RefreshCw, Rocket, Search, Trash2, X,
} from 'lucide-vue-next'
import {
  createPrompt, createPromptVersion, deletePrompt, getPromptPage, getPromptVersions,
  publishPromptVersion, updatePrompt,
} from '@/api/prompt'
import ConfirmDialog from '@/components/ConfirmDialog.vue'
import { useToast } from '@/composables/toast'
import type {
  PromptCreateRequest, PromptStatus, PromptTemplate, PromptUpdateRequest, PromptVersion,
} from '@/types/prompt'

const { show } = useToast()
const loading = ref(false)
const saving = ref(false)
const rows = ref<PromptTemplate[]>([])
const total = ref(0)
const filters = reactive({ keyword: '', agentCode: '', status: '' as PromptStatus | '' })
const query = reactive({ pageNum: 1, pageSize: 10 })
const editorOpen = ref(false)
const editorMode = ref<'create' | 'edit'>('create')
const editing = ref<PromptTemplate | null>(null)
const versionsOpen = ref(false)
const versionTarget = ref<PromptTemplate | null>(null)
const versions = ref<PromptVersion[]>([])
const versionLoading = ref(false)
const newVersionOpen = ref(false)
const deleteTarget = ref<PromptTemplate | null>(null)

const createForm = reactive<PromptCreateRequest>({ code: '', name: '', agentCode: '', description: '', status: 'ENABLED', content: '', variables: '', changeNote: '', publishNow: false })
const editForm = reactive<PromptUpdateRequest>({ name: '', agentCode: '', description: '', status: 'ENABLED' })
const versionForm = reactive({ content: '', variables: '', changeNote: '' })
const pageCount = computed(() => Math.max(1, Math.ceil(total.value / query.pageSize)))
const enabledCount = computed(() => rows.value.filter((item) => item.status === 'ENABLED').length)
const publishedCount = computed(() => rows.value.filter((item) => item.activeVersionId != null).length)
const pageStart = computed(() => total.value ? (query.pageNum - 1) * query.pageSize + 1 : 0)
const pageEnd = computed(() => Math.min(query.pageNum * query.pageSize, total.value))

async function fetchRows() {
  loading.value = true
  try {
    const result = await getPromptPage({
      ...query,
      keyword: filters.keyword.trim() || undefined,
      agentCode: filters.agentCode.trim() || undefined,
      status: filters.status,
    })
    rows.value = result.list
    total.value = result.total
  } catch (error) { show(error instanceof Error ? error.message : '提示词加载失败', 'error') }
  finally { loading.value = false }
}

function resetCreateForm() {
  Object.assign(createForm, { code: '', name: '', agentCode: '', description: '', status: 'ENABLED', content: '', variables: '', changeNote: '', publishNow: false })
}
function openCreate() { resetCreateForm(); editorMode.value = 'create'; editing.value = null; editorOpen.value = true }
function openEdit(row: PromptTemplate) {
  editing.value = row
  Object.assign(editForm, { name: row.name, agentCode: row.agentCode, description: row.description || '', status: row.status })
  editorMode.value = 'edit'; editorOpen.value = true
}

/** 模板正文不在编辑接口中覆盖；修改正文必须生成一个可追溯的新版本。 */
async function saveTemplate() {
  saving.value = true
  try {
    if (editorMode.value === 'create') {
      await createPrompt({ ...createForm })
      show(createForm.publishNow ? '提示词 V1 已创建并发布' : '提示词 V1 已保存为草稿', 'success')
    } else if (editing.value) {
      await updatePrompt(editing.value.id, { ...editForm })
      show('模板资料已更新', 'success')
    }
    editorOpen.value = false
    await fetchRows()
  } catch (error) { show(error instanceof Error ? error.message : '保存失败', 'error') }
  finally { saving.value = false }
}

async function openVersions(row: PromptTemplate) {
  versionTarget.value = row; versionsOpen.value = true; versionLoading.value = true
  try { versions.value = await getPromptVersions(row.id) }
  catch (error) { show(error instanceof Error ? error.message : '版本历史加载失败', 'error') }
  finally { versionLoading.value = false }
}
function openNewVersion() {
  Object.assign(versionForm, { content: '', variables: '', changeNote: '' })
  newVersionOpen.value = true
}
async function saveVersion() {
  if (!versionTarget.value) return
  saving.value = true
  try {
    await createPromptVersion(versionTarget.value.id, { ...versionForm })
    show('新版本已保存，发布前不会影响线上提示词', 'success')
    newVersionOpen.value = false
    await openVersions(versionTarget.value)
    await fetchRows()
  } catch (error) { show(error instanceof Error ? error.message : '版本保存失败', 'error') }
  finally { saving.value = false }
}
async function publish(version: PromptVersion) {
  if (!versionTarget.value || version.active) return
  saving.value = true
  try {
    const isRollback = versionTarget.value.activeVersionNo != null && version.versionNo < versionTarget.value.activeVersionNo
    await publishPromptVersion(versionTarget.value.id, version.id)
    show(isRollback ? `已回滚到 V${version.versionNo}` : `V${version.versionNo} 已发布`, 'success')
    await fetchRows()
    const current = rows.value.find((item) => item.id === versionTarget.value?.id)
    if (current) await openVersions(current)
  } catch (error) { show(error instanceof Error ? error.message : '发布失败', 'error') }
  finally { saving.value = false }
}
async function confirmDelete() {
  if (!deleteTarget.value) return
  saving.value = true
  try { await deletePrompt(deleteTarget.value.id); deleteTarget.value = null; show('未发布模板已删除', 'success'); await fetchRows() }
  catch (error) { show(error instanceof Error ? error.message : '删除失败', 'error') }
  finally { saving.value = false }
}
function search() { query.pageNum = 1; fetchRows() }
function reset() { Object.assign(filters, { keyword: '', agentCode: '', status: '' }); query.pageNum = 1; fetchRows() }
function goToPage(page: number) { if (page < 1 || page > pageCount.value) return; query.pageNum = page; fetchRows() }
function formatTime(value: string) { return value ? value.replace('T', ' ').slice(0, 16) : '—' }
function variablesText(value: string) {
  try { const parsed = JSON.parse(value || '[]'); return Array.isArray(parsed) ? parsed.join('、') || '无变量' : Object.keys(parsed).join('、') || '无变量' }
  catch { return value || '无变量' }
}

onMounted(fetchRows)
</script>

<template>
  <div class="prompt-page page-enter">
    <section class="prompt-hero">
      <div class="prompt-hero__copy"><p class="eyebrow">PROMPT OPS / VERSION CONTROL</p><h2>提示词工作台</h2><p>模板负责稳定身份，版本负责保存正文。发布与回滚只切换生效版本，不覆盖历史记录。</p></div>
      <div class="prompt-flow" aria-hidden="true"><span><Code2 :size="22" />Template</span><i></i><span><FileClock :size="22" />Version</span><i></i><span><Rocket :size="22" />Release</span></div>
      <div class="prompt-stat"><small>本页模板</small><strong>{{ rows.length }}</strong><em>TEMPLATES</em></div>
      <div class="prompt-stat"><small>正常启用</small><strong>{{ enabledCount }}</strong><em>ENABLED</em></div>
      <div class="prompt-stat is-accent"><small>已经发布</small><strong>{{ publishedCount }}</strong><em>ACTIVE</em></div>
    </section>

    <section class="filter-panel compact-filter prompt-filter">
      <div class="filter-fields">
        <label><span>模板关键字</span><div><Search :size="16" /><input v-model="filters.keyword" placeholder="名称、编码或使用场景" @keyup.enter="search" /></div></label>
        <label><span>Agent 编码</span><div><Code2 :size="16" /><input v-model="filters.agentCode" placeholder="例如 student_chat" @keyup.enter="search" /></div></label>
        <label><span>运行状态</span><select v-model="filters.status"><option value="">全部状态</option><option value="ENABLED">正常启用</option><option value="DISABLED">暂时停用</option></select></label>
      </div>
      <div class="filter-actions"><button class="button button--ghost" type="button" @click="reset"><X :size="16" />重置</button><button class="button button--dark" type="button" @click="search"><Search :size="16" />查询</button></div>
    </section>

    <section class="data-panel">
      <header class="data-panel__header"><div><h3>提示词模板</h3><span>一行一个模板，正文修改请进入版本管理</span></div><div class="data-panel__actions"><button class="icon-button" type="button" :disabled="loading" title="刷新" @click="fetchRows"><RefreshCw :size="18" :class="{ spin: loading }" /></button><button class="button button--primary" type="button" @click="openCreate"><CirclePlus :size="17" />新建提示词</button></div></header>
      <div class="table-scroll"><table class="system-table prompt-table"><thead><tr><th>模板身份</th><th>所属 Agent</th><th>状态</th><th>当前版本</th><th>使用场景</th><th>更新时间</th><th class="align-right">操作</th></tr></thead><tbody>
        <tr v-if="loading" v-for="n in 5" :key="n" class="skeleton-row"><td colspan="7"><span></span></td></tr>
        <tr v-else-if="!rows.length"><td colspan="7"><div class="empty-state"><Code2 :size="34" /><strong>还没有提示词模板</strong><span>创建模板与 V1，随后选择是否发布。</span></div></td></tr>
        <tr v-for="row in loading ? [] : rows" :key="row.id">
          <td><div class="identity"><span><Code2 :size="18" /></span><div><strong>{{ row.name }}</strong><code>{{ row.code }}</code></div></div></td>
          <td><code class="agent-code">{{ row.agentCode }}</code></td>
          <td><span class="status-pill" :class="row.status === 'ENABLED' ? 'is-enabled' : 'is-disabled'">{{ row.status === 'ENABLED' ? '正常启用' : '暂时停用' }}</span></td>
          <td><button class="version-link" type="button" @click="openVersions(row)"><b>{{ row.activeVersionNo ? `V${row.activeVersionNo}` : '未发布' }}</b><small>共 {{ row.versionCount }} 个版本</small></button></td>
          <td><p class="description" :title="row.description || ''">{{ row.description || '暂无使用场景说明' }}</p></td>
          <td><span class="time"><Clock3 :size="14" />{{ formatTime(row.updateTime) }}</span></td>
          <td class="align-right"><div class="row-actions"><button type="button" title="版本管理" @click="openVersions(row)"><FileClock :size="16" /></button><button type="button" title="编辑资料" @click="openEdit(row)"><PencilLine :size="16" /></button><button class="is-danger" type="button" :disabled="row.activeVersionId != null" :title="row.activeVersionId ? '已发布模板需停用保留，不能删除' : '删除模板'" @click="deleteTarget = row"><Trash2 :size="16" /></button></div></td>
        </tr>
      </tbody></table></div>
      <footer class="pagination"><div><span>显示 {{ pageStart }}–{{ pageEnd }}，共 {{ total }} 条</span><select v-model.number="query.pageSize" @change="query.pageNum = 1; fetchRows()"><option :value="10">10 条/页</option><option :value="20">20 条/页</option><option :value="50">50 条/页</option></select></div><nav><button :disabled="query.pageNum === 1" @click="goToPage(1)"><ChevronsLeft :size="17" /></button><button :disabled="query.pageNum === 1" @click="goToPage(query.pageNum - 1)"><ChevronLeft :size="17" /></button><span><b>{{ query.pageNum }}</b> / {{ pageCount }}</span><button :disabled="query.pageNum >= pageCount" @click="goToPage(query.pageNum + 1)"><ChevronRight :size="17" /></button><button :disabled="query.pageNum >= pageCount" @click="goToPage(pageCount)"><ChevronsRight :size="17" /></button></nav></footer>
    </section>

    <Transition name="drawer"><div v-if="editorOpen" class="drawer-mask" @mousedown.self="editorOpen = false"><aside class="drawer-panel prompt-drawer"><header><div><p>01 / PROMPT PROFILE</p><h3>{{ editorMode === 'create' ? '新建提示词模板' : '编辑模板资料' }}</h3></div><button @click="editorOpen = false"><X :size="20" /></button></header><form class="drawer-body" @submit.prevent="saveTemplate">
      <div class="section-title"><b>01</b><span>模板身份</span></div>
      <div v-if="editorMode === 'create'" class="form-grid"><label class="wide"><span>提示词编码 *</span><input v-model="createForm.code" required maxlength="100" placeholder="例如 student_chat_system" /><small>创建后作为稳定业务标识，不支持修改。</small></label><label><span>模板名称 *</span><input v-model="createForm.name" required maxlength="100" /></label><label><span>所属 Agent *</span><input v-model="createForm.agentCode" required maxlength="100" placeholder="例如 student_chat" /></label><label class="wide"><span>使用场景</span><textarea v-model="createForm.description" rows="3" maxlength="500" /></label><label class="wide"><span>状态 *</span><select v-model="createForm.status"><option value="ENABLED">正常启用</option><option value="DISABLED">暂时停用</option></select></label></div>
      <div v-else class="form-grid"><label><span>模板名称 *</span><input v-model="editForm.name" required maxlength="100" /></label><label><span>所属 Agent *</span><input v-model="editForm.agentCode" required maxlength="100" /></label><label class="wide"><span>使用场景</span><textarea v-model="editForm.description" rows="3" maxlength="500" /></label><label class="wide"><span>状态 *</span><select v-model="editForm.status"><option value="ENABLED">正常启用</option><option value="DISABLED">暂时停用</option></select></label></div>
      <template v-if="editorMode === 'create'"><div class="section-title"><b>02</b><span>初始版本 V1</span></div><div class="form-grid"><label class="wide"><span>提示词正文 *</span><textarea v-model="createForm.content" class="prompt-content" required rows="12" maxlength="50000" placeholder="你是一名……&#10;&#10;请根据 {{context}} 回答 {{question}}" /></label><label class="wide"><span>变量定义 JSON</span><textarea v-model="createForm.variables" rows="3" placeholder='可留空自动提取；或填写 ["context", "question"]' /><small>系统会校验正文中的 <code v-pre>{{variable}}</code> 是否都已定义。</small></label><label class="wide"><span>版本说明</span><input v-model="createForm.changeNote" maxlength="500" placeholder="说明本次提示词的用途或调整内容" /></label><label class="publish-option"><input v-model="createForm.publishNow" type="checkbox" /><span><b>创建后立即发布 V1</b><small>不勾选则保存为草稿，不影响运行端。</small></span></label></div></template>
      <footer><button class="button button--ghost" type="button" @click="editorOpen = false">取消</button><button class="button button--primary" type="submit" :disabled="saving">{{ saving ? '保存中…' : '保存模板' }}</button></footer>
    </form></aside></div></Transition>

    <Transition name="drawer"><div v-if="versionsOpen && versionTarget" class="drawer-mask" @mousedown.self="versionsOpen = false"><aside class="drawer-panel version-drawer"><header><div><p>VERSION HISTORY / {{ versionTarget.code }}</p><h3>{{ versionTarget.name }}</h3></div><button @click="versionsOpen = false"><X :size="20" /></button></header><div class="version-toolbar"><div><strong>版本历史</strong><small>每次调整新增版本，历史正文不会被覆盖</small></div><button class="button button--primary" @click="openNewVersion"><CirclePlus :size="16" />新增版本</button></div><div class="version-list">
      <div v-if="versionLoading" class="version-empty">正在读取版本历史…</div>
      <article v-for="version in versions" :key="version.id" :class="{ 'is-active': version.active }"><div class="version-head"><div><span>V{{ version.versionNo }}</span><b v-if="version.active"><CheckCircle2 :size="13" />当前生效</b><em v-else>历史版本</em></div><time>{{ formatTime(version.createTime) }}</time></div><p>{{ version.changeNote || '未填写版本说明' }}</p><pre>{{ version.content }}</pre><div class="version-meta"><span>变量：{{ variablesText(version.variables) }}</span><button v-if="!version.active" type="button" :disabled="saving || versionTarget.status === 'DISABLED'" @click="publish(version)"><ArchiveRestore v-if="versionTarget.activeVersionNo && version.versionNo < versionTarget.activeVersionNo" :size="15" /><Rocket v-else :size="15" />{{ versionTarget.activeVersionNo && version.versionNo < versionTarget.activeVersionNo ? `回滚到 V${version.versionNo}` : `发布 V${version.versionNo}` }}</button><span v-else>线上版本</span></div></article>
    </div></aside></div></Transition>

    <div v-if="newVersionOpen" class="prompt-modal-mask" @mousedown.self="newVersionOpen = false"><form class="prompt-modal" @submit.prevent="saveVersion"><header><div><p>NEW IMMUTABLE VERSION</p><h3>新增提示词版本</h3></div><button type="button" @click="newVersionOpen = false"><X :size="20" /></button></header><div class="modal-body"><label><span>提示词正文 *</span><textarea v-model="versionForm.content" class="prompt-content" required rows="14" maxlength="50000" /></label><label><span>变量定义 JSON</span><textarea v-model="versionForm.variables" rows="3" placeholder="留空将从正文自动提取" /></label><label><span>版本说明</span><input v-model="versionForm.changeNote" maxlength="500" placeholder="这次为什么修改？" /></label></div><footer><button class="button button--ghost" type="button" @click="newVersionOpen = false">取消</button><button class="button button--primary" type="submit" :disabled="saving">保存新版本</button></footer></form></div>
    <ConfirmDialog :open="Boolean(deleteTarget)" title="确认删除未发布模板？" :description="deleteTarget ? `模板「${deleteTarget.name}」及其草稿版本会一并删除，且无法恢复。` : ''" :loading="saving" @cancel="deleteTarget = null" @confirm="confirmDelete" />
  </div>
</template>

<style scoped>
.prompt-page{display:grid;gap:22px}.prompt-hero{position:relative;display:grid;grid-template-columns:minmax(420px,1.6fr) minmax(350px,1.15fr) repeat(3,minmax(125px,.46fr));min-height:190px;overflow:hidden;border-radius:22px;background:#103b33;color:#edf8f5;box-shadow:0 18px 42px rgba(20,52,45,.13)}.prompt-hero__copy{align-self:center;padding:32px 36px}.prompt-hero__copy .eyebrow{color:#77d8bf}.prompt-hero h2{margin:8px 0 10px;font:33px 'Noto Serif SC',serif}.prompt-hero__copy>p:last-child{max-width:570px;color:#a9c5bd;line-height:1.7}.prompt-flow{display:flex;align-items:center;justify-content:center;gap:10px}.prompt-flow span{display:grid;place-items:center;gap:8px;width:86px;height:86px;border:1px solid rgba(119,216,191,.24);border-radius:16px;color:#a9cfc4;font-size:10px}.prompt-flow i{width:22px;height:1px;background:#397265}.prompt-stat{display:flex;flex-direction:column;justify-content:center;padding:20px;border-left:1px solid rgba(255,255,255,.1)}.prompt-stat small{color:#a4bdb6}.prompt-stat strong{margin:7px 0;font:32px Georgia,serif}.prompt-stat em{color:#67bca5;font-size:9px;letter-spacing:.15em}.prompt-stat.is-accent{background:#d66e3d}.prompt-stat.is-accent em{color:#ffe1d2}.prompt-filter .filter-fields{flex:1;display:grid;grid-template-columns:1.4fr 1fr .7fr}.prompt-table th:nth-child(1){width:20%}.prompt-table th:nth-child(2){width:13%}.prompt-table th:nth-child(3){width:10%}.prompt-table th:nth-child(4){width:11%}.prompt-table th:nth-child(5){width:20%}.prompt-table th:nth-child(6){width:14%}.identity{display:flex;align-items:center;gap:12px}.identity>span{display:grid;place-items:center;width:38px;height:38px;border-radius:10px;background:#e9f5f1;color:#16816b}.identity div{display:grid;gap:4px}.identity strong{color:#173d35}.identity code,.agent-code{color:#68807a;font:11px 'Cascadia Code',Consolas,monospace}.status-pill{display:inline-flex;padding:5px 9px;border-radius:99px;font-size:10px;font-weight:800}.status-pill.is-enabled{background:#e5f4ef;color:#16816b}.status-pill.is-disabled{background:#f1efeb;color:#8d8b84}.version-link{display:grid;gap:3px;padding:0;border:0;background:transparent;text-align:left;cursor:pointer}.version-link b{color:#147b67}.version-link small{color:#98a29e}.description{max-width:300px;margin:0;overflow:hidden;color:#66766f;text-overflow:ellipsis;white-space:nowrap}.time{display:flex;align-items:center;gap:6px;color:#84918c;font-size:11px}.row-actions button:disabled{cursor:not-allowed;opacity:.25}.prompt-drawer{width:min(760px,100vw)}.version-drawer{width:min(920px,100vw)}.prompt-drawer>header,.version-drawer>header,.prompt-modal>header{display:flex;align-items:center;justify-content:space-between;min-height:88px;padding:20px 27px;border-bottom:1px solid #dddcd4}.prompt-drawer header p,.version-drawer header p,.prompt-modal header p{margin:0 0 5px;color:#218c76;font:700 10px Georgia,serif;letter-spacing:.14em}.prompt-drawer header h3,.version-drawer header h3,.prompt-modal header h3{margin:0;color:#183b34;font:25px 'Noto Serif SC',serif}.prompt-drawer header button,.version-drawer header button,.prompt-modal header button{display:grid;place-items:center;width:40px;height:40px;border:1px solid #d9ddd8;border-radius:10px;background:white;cursor:pointer}.drawer-body{display:flex;min-height:0;flex:1;flex-direction:column;overflow:auto}.section-title{display:flex;align-items:center;gap:10px;margin:25px 27px 15px;color:#34564e}.section-title b{color:#1c8a74;font:italic 10px Georgia,serif}.form-grid{display:grid;grid-template-columns:1fr 1fr;gap:15px;padding:0 27px}.form-grid label,.modal-body label{display:grid;gap:7px;color:#5d6d68;font-size:11px;font-weight:700}.form-grid .wide{grid-column:1/-1}.form-grid input,.form-grid select,.form-grid textarea,.modal-body input,.modal-body textarea{width:100%;padding:12px 13px;border:1px solid #d8dcd7;border-radius:9px;background:#fff;color:#263d36;outline:none}.form-grid input:focus,.form-grid textarea:focus,.modal-body textarea:focus{border-color:#4ba590;box-shadow:0 0 0 3px rgba(75,165,144,.1)}.form-grid small{color:#9aa49f;font-weight:400}.prompt-content{font:12px/1.75 'Cascadia Code',Consolas,monospace;resize:vertical}.publish-option{grid-column:1/-1!important;display:flex!important;align-items:center;gap:11px;padding:13px;border:1px solid #cae1da;border-radius:10px;background:#eff8f5}.publish-option>input{width:17px}.publish-option>span{display:grid;gap:2px}.drawer-body>footer,.prompt-modal>footer{display:flex;justify-content:flex-end;gap:10px;margin-top:auto;padding:20px 27px;border-top:1px solid #dddcd4}.version-toolbar{display:flex;align-items:center;justify-content:space-between;padding:20px 27px;border-bottom:1px solid #e3e4dd}.version-toolbar>div{display:grid;gap:4px}.version-toolbar strong{color:#183b34}.version-toolbar small{color:#909b97}.version-list{min-height:0;flex:1;padding:20px 27px;overflow:auto}.version-list article{margin-bottom:14px;padding:18px;border:1px solid #dfe2dc;border-radius:13px;background:#fff}.version-list article.is-active{border-color:#7fc1b2;background:#f0f8f5}.version-head,.version-head>div,.version-meta{display:flex;align-items:center;justify-content:space-between;gap:10px}.version-head span{color:#174b40;font:700 20px Georgia,serif}.version-head b,.version-head em{display:inline-flex;align-items:center;gap:4px;padding:4px 8px;border-radius:99px;background:#dff2ec;color:#16816b;font-size:10px;font-style:normal}.version-head em{background:#f0efeb;color:#838a86}.version-head time{color:#99a39f;font-size:10px}.version-list article>p{color:#71807b;font-size:11px}.version-list pre{max-height:180px;padding:13px;overflow:auto;border-radius:9px;background:#132d28;color:#d5e9e3;font:11px/1.65 'Cascadia Code',Consolas,monospace;white-space:pre-wrap}.version-meta{color:#85928d;font-size:10px}.version-meta button{display:flex;align-items:center;gap:5px;padding:7px 10px;border:0;border-radius:8px;background:#d66e3d;color:#fff;cursor:pointer}.version-meta button:disabled{cursor:not-allowed;opacity:.45}.version-empty{padding:50px;text-align:center;color:#94a09b}.prompt-modal-mask{position:fixed;z-index:140;inset:0;display:grid;place-items:center;padding:25px;background:rgba(9,25,22,.54);backdrop-filter:blur(4px)}.prompt-modal{width:min(760px,100%);max-height:92vh;overflow:auto;border-radius:18px;background:#f7f5ef;box-shadow:0 30px 80px rgba(0,0,0,.25)}.modal-body{display:grid;gap:15px;padding:24px 27px}.prompt-modal>footer{margin:0}.button:disabled{cursor:not-allowed;opacity:.55}@media(max-width:1250px){.prompt-hero{grid-template-columns:1fr repeat(3,140px)}.prompt-flow{display:none}}@media(max-width:820px){.prompt-hero{grid-template-columns:1fr 1fr}.prompt-hero__copy{grid-column:1/-1}.prompt-stat:last-child{grid-column:1/-1}.prompt-filter .filter-fields,.form-grid{grid-template-columns:1fr}.form-grid .wide{grid-column:auto}.prompt-table{min-width:1100px}}
</style>
