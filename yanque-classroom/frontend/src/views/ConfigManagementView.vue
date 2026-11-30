<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import {
  Braces, ChevronLeft, ChevronRight, ChevronsLeft, ChevronsRight, CirclePlus,
  DatabaseZap, FileCode2, PencilLine, RefreshCw, Search, SlidersHorizontal, Trash2, X,
} from 'lucide-vue-next'
import { createConfig, deleteConfig, getConfigById, getConfigPage, updateConfig } from '@/api/system'
import ConfigFormDrawer from '@/components/ConfigFormDrawer.vue'
import ConfirmDialog from '@/components/ConfirmDialog.vue'
import { useToast } from '@/composables/toast'
import type { ConfigQuery, ConfigSaveRequest, SystemConfig } from '@/types/system'

const { show } = useToast()
const loading = ref(false)
const submitting = ref(false)
const deleting = ref(false)
const rows = ref<SystemConfig[]>([])
const total = ref(0)
const drawerOpen = ref(false)
const drawerMode = ref<'create' | 'edit'>('create')
const current = ref<SystemConfig | null>(null)
const deleteTarget = ref<SystemConfig | null>(null)
const filters = reactive({ keyword: '' })
const query = reactive<ConfigQuery>({ pageNum: 1, pageSize: 10 })

const pageCount = computed(() => Math.max(1, Math.ceil(total.value / query.pageSize)))
const pageStart = computed(() => total.value ? (query.pageNum - 1) * query.pageSize + 1 : 0)
const pageEnd = computed(() => Math.min(query.pageNum * query.pageSize, total.value))
const builtInCount = computed(() => rows.value.filter((item) => item.builtIn).length)
const jsonCount = computed(() => rows.value.filter((item) => item.valueType === 'JSON').length)

async function fetchRows() {
  loading.value = true
  try {
    const result = await getConfigPage({ ...query })
    rows.value = result.list
    total.value = result.total
    query.pageNum = result.pageNum
    query.pageSize = result.pageSize
  } catch (error) {
    show(error instanceof Error ? error.message : '动态配置加载失败', 'error')
  } finally {
    loading.value = false
  }
}

function search() {
  query.pageNum = 1
  query.keyword = filters.keyword.trim() || undefined
  fetchRows()
}

function reset() {
  filters.keyword = ''
  query.pageNum = 1
  query.keyword = undefined
  fetchRows()
}

function openCreate() {
  current.value = null
  drawerMode.value = 'create'
  drawerOpen.value = true
}

async function openEdit(row: SystemConfig) {
  try {
    current.value = await getConfigById(row.id)
    drawerMode.value = 'edit'
    drawerOpen.value = true
  } catch (error) {
    show(error instanceof Error ? error.message : '配置详情加载失败', 'error')
  }
}

async function save(payload: ConfigSaveRequest) {
  submitting.value = true
  try {
    if (drawerMode.value === 'create') {
      await createConfig(payload)
      query.pageNum = 1
      show('动态配置已创建并立即生效', 'success')
    } else if (current.value) {
      await updateConfig(current.value.id, payload)
      show('动态配置已更新并立即生效', 'success')
    }
    drawerOpen.value = false
    await fetchRows()
  } catch (error) {
    show(error instanceof Error ? error.message : '动态配置保存失败', 'error')
  } finally {
    submitting.value = false
  }
}

async function confirmDelete() {
  if (!deleteTarget.value) return
  deleting.value = true
  try {
    await deleteConfig(deleteTarget.value.id)
    show(`配置「${deleteTarget.value.configKey}」已删除`, 'success')
    deleteTarget.value = null
    if (rows.value.length === 1 && query.pageNum > 1) query.pageNum--
    await fetchRows()
  } catch (error) {
    show(error instanceof Error ? error.message : '配置删除失败', 'error')
  } finally {
    deleting.value = false
  }
}

function valuePreview(row: SystemConfig) {
  const value = row.configValue.replace(/\s+/g, ' ').trim()
  return value.length > 86 ? `${value.slice(0, 86)}…` : value
}

function goToPage(page: number) {
  if (page < 1 || page > pageCount.value || page === query.pageNum) return
  query.pageNum = page
  fetchRows()
}

function changePageSize(event: Event) {
  query.pageSize = Number((event.target as HTMLSelectElement).value)
  query.pageNum = 1
  fetchRows()
}

onMounted(fetchRows)
</script>

<template>
  <div class="config-page page-enter">
    <section class="config-overview">
      <div class="config-overview__copy">
        <p class="eyebrow">SYSTEM SETTINGS / LIVE PARAMETERS</p>
        <h2>运行参数台</h2>
        <p>集中维护系统运行时配置。保存后立即清除读取缓存，不需要重启后端。</p>
      </div>
      <div class="config-orbit" aria-hidden="true"><i></i><span><SlidersHorizontal :size="30" /></span></div>
      <div class="config-stat is-accent"><span>配置总数</span><strong>{{ total }}</strong><small>KEY / VALUE</small></div>
      <div class="config-stat"><span>本页内置</span><strong>{{ builtInCount }}</strong><small>PROTECTED</small></div>
      <div class="config-stat"><span>JSON 配置</span><strong>{{ jsonCount }}</strong><small>STRUCTURED</small></div>
    </section>

    <section class="filter-panel compact-filter config-filter">
      <div class="filter-fields">
        <label><span>配置关键字</span><div><Search :size="16" /><input v-model="filters.keyword" placeholder="搜索 Key 或配置值" @keyup.enter="search" /></div></label>
      </div>
      <div class="filter-actions">
        <button class="button button--ghost" type="button" @click="reset"><X :size="16" />重置</button>
        <button class="button button--dark" type="button" @click="search"><Search :size="16" />查询配置</button>
      </div>
    </section>

    <section class="data-panel config-data-panel">
      <header class="data-panel__header">
        <div><h3>动态配置列表</h3><span>直接对应现有 sys_config.k / v 数据</span></div>
        <div class="data-panel__actions">
          <button class="icon-button" type="button" title="刷新" :disabled="loading" @click="fetchRows"><RefreshCw :class="{ spin: loading }" :size="18" /></button>
          <button class="button button--primary" type="button" @click="openCreate"><CirclePlus :size="17" />新增配置</button>
        </div>
      </header>
      <div class="table-scroll">
        <table class="system-table config-table">
          <thead><tr><th>配置标识</th><th>当前值</th><th>值类型</th><th>来源</th><th class="align-right">操作</th></tr></thead>
          <tbody>
            <tr v-if="loading" v-for="index in 5" :key="`skeleton-${index}`" class="skeleton-row"><td colspan="5"><span></span></td></tr>
            <tr v-else-if="!rows.length"><td colspan="5"><div class="empty-state"><DatabaseZap :size="34" /><strong>没有找到动态配置</strong><span>调整查询条件，或创建第一个运行参数。</span></div></td></tr>
            <tr v-for="row in loading ? [] : rows" :key="row.id">
              <td><div class="config-key-cell"><span><FileCode2 :size="18" /></span><div><strong>{{ row.configKey }}</strong><small>CONFIG · {{ String(row.id).padStart(3, '0') }}</small></div></div></td>
              <td><code class="config-value" :title="row.configValue">{{ valuePreview(row) }}</code></td>
              <td><span class="config-type" :class="`is-${row.valueType.toLowerCase()}`"><Braces v-if="row.valueType === 'JSON'" :size="13" />{{ row.valueType }}</span></td>
              <td><span class="config-origin" :class="{ 'is-built-in': row.builtIn }">{{ row.builtIn ? '内置参数' : '自定义' }}</span></td>
              <td class="align-right"><div class="row-actions"><button type="button" title="编辑配置" @click="openEdit(row)"><PencilLine :size="16" /></button><button class="is-danger" type="button" :disabled="row.builtIn" :title="row.builtIn ? '内置配置不能删除' : '删除配置'" @click="deleteTarget = row"><Trash2 :size="16" /></button></div></td>
            </tr>
          </tbody>
        </table>
      </div>
      <footer class="pagination">
        <div><span>显示 {{ pageStart }}–{{ pageEnd }}，共 {{ total }} 条</span><select :value="query.pageSize" @change="changePageSize"><option :value="10">10 条/页</option><option :value="20">20 条/页</option><option :value="50">50 条/页</option></select></div>
        <nav aria-label="分页"><button type="button" :disabled="query.pageNum === 1" @click="goToPage(1)"><ChevronsLeft :size="17" /></button><button type="button" :disabled="query.pageNum === 1" @click="goToPage(query.pageNum - 1)"><ChevronLeft :size="17" /></button><span><b>{{ query.pageNum }}</b> / {{ pageCount }}</span><button type="button" :disabled="query.pageNum >= pageCount" @click="goToPage(query.pageNum + 1)"><ChevronRight :size="17" /></button><button type="button" :disabled="query.pageNum >= pageCount" @click="goToPage(pageCount)"><ChevronsRight :size="17" /></button></nav>
      </footer>
    </section>

    <ConfigFormDrawer :open="drawerOpen" :mode="drawerMode" :config="current" :loading="submitting" @close="drawerOpen = false" @submit="save" />
    <ConfirmDialog :open="Boolean(deleteTarget)" title="确认删除该动态配置？" :description="deleteTarget ? `配置「${deleteTarget.configKey}」删除后将立即停止提供该运行参数，且无法恢复。` : ''" :loading="deleting" @cancel="deleteTarget = null" @confirm="confirmDelete" />
  </div>
</template>

<style scoped>
.config-page { display: grid; gap: 22px; }
.config-overview { position: relative; display: grid; grid-template-columns: minmax(380px, 1.8fr) repeat(3, minmax(150px, .55fr)); min-height: 190px; overflow: hidden; border-radius: 22px; background: #103b33; color: #eef8f5; box-shadow: 0 18px 42px rgba(20, 52, 45, .13); }
.config-overview::before { content: ''; position: absolute; inset: 0; opacity: .2; background-image: linear-gradient(rgba(255,255,255,.08) 1px, transparent 1px), linear-gradient(90deg, rgba(255,255,255,.08) 1px, transparent 1px); background-size: 28px 28px; mask-image: linear-gradient(90deg, transparent, black); }
.config-overview__copy { position: relative; z-index: 1; align-self: center; padding: 34px 38px; }
.config-overview__copy .eyebrow { color: #77d8bf; }
.config-overview__copy h2 { margin: 8px 0 10px; font-family: 'Noto Serif SC', serif; font-size: 33px; }
.config-overview__copy > p:last-child { max-width: 560px; color: #a9c5bd; line-height: 1.75; }
.config-stat { position: relative; z-index: 1; display: flex; flex-direction: column; justify-content: center; padding: 28px; border-left: 1px solid rgba(255,255,255,.1); }
.config-stat span { color: #99b7af; font-size: 12px; }
.config-stat strong { margin: 7px 0; font-family: Georgia, serif; font-size: 34px; }
.config-stat small { color: #67bca5; font-size: 9px; letter-spacing: .17em; }
.config-stat.is-accent { background: #d66e3d; }.config-stat.is-accent span,.config-stat.is-accent small { color: #ffe1d2; }
.config-orbit { position: absolute; left: 50%; top: 50%; width: 230px; height: 230px; transform: translate(-50%,-50%); border: 1px solid rgba(123,219,192,.13); border-radius: 50%; }
.config-orbit i { position: absolute; inset: 34px; border: 1px solid rgba(123,219,192,.12); border-radius: 50%; }
.config-orbit span { position: absolute; display: grid; place-items: center; right: 9px; top: 46px; width: 52px; height: 52px; border-radius: 50%; background: rgba(119,216,191,.12); color: #77d8bf; }
.config-filter .filter-fields { flex: 1; }.config-filter label { width: min(680px, 100%); }
.config-key-cell { display: flex; align-items: center; gap: 12px; }.config-key-cell > span { display: grid; place-items: center; width: 38px; height: 38px; border: 1px solid #cfe1dc; border-radius: 10px; background: #edf7f4; color: #16816b; }.config-key-cell div { display: grid; gap: 4px; }.config-key-cell strong { color: #173d35; font-family: 'Cascadia Code', Consolas, monospace; font-size: 13px; }.config-key-cell small { color: #9ba8a4; font-size: 9px; letter-spacing: .12em; }
.config-value { display: block; max-width: 520px; overflow: hidden; color: #64746f; font-family: 'Cascadia Code', Consolas, monospace; font-size: 12px; text-overflow: ellipsis; white-space: nowrap; }
.config-type,.config-origin { display: inline-flex; align-items: center; gap: 5px; padding: 5px 9px; border-radius: 999px; background: #eef2f0; color: #65746f; font-size: 10px; font-weight: 800; letter-spacing: .06em; }.config-type.is-json { background: #e7f4f0; color: #16816b; }.config-type.is-number { background: #fff0e7; color: #bd5a2d; }.config-type.is-boolean { background: #edf0fa; color: #5365a2; }.config-origin.is-built-in { border: 1px solid #dccfa7; background: #faf5e5; color: #8d6b19; }
.row-actions button:disabled { cursor: not-allowed; opacity: .25; }
@media (max-width: 1180px) { .config-overview { grid-template-columns: 1fr repeat(3, 150px); }.config-overview__copy { padding: 30px; } }
@media (max-width: 860px) { .config-overview { grid-template-columns: 1fr 1fr; }.config-overview__copy { grid-column: 1 / -1; }.config-stat { min-height: 110px; border-top: 1px solid rgba(255,255,255,.1); }.config-stat:last-child { grid-column: 1 / -1; }.config-orbit { display: none; } }
</style>
