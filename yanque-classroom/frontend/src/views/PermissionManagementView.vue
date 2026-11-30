<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import {
  Braces, ChevronLeft, ChevronRight, ChevronsLeft, ChevronsRight, CirclePlus,
  KeyRound, ListTree, MousePointerClick, PencilLine, RefreshCw, Search, Trash2, X,
} from 'lucide-vue-next'
import {
  createPermission, deletePermission, getAllPermissions, getPermissionById,
  getPermissionPage, updatePermission,
} from '@/api/system'
import { useToast } from '@/composables/toast'
import type {
  PermissionCreateRequest, PermissionQuery, PermissionUpdateRequest, SystemPermission,
} from '@/types/system'
import ConfirmDialog from '@/components/ConfirmDialog.vue'
import PermissionFormDrawer from '@/components/PermissionFormDrawer.vue'

const { show } = useToast()
const loading = ref(false)
const submitLoading = ref(false)
const deleteLoading = ref(false)
const permissions = ref<SystemPermission[]>([])
const permissionOptions = ref<SystemPermission[]>([])
const total = ref(0)
const drawerOpen = ref(false)
const drawerMode = ref<'create' | 'edit'>('create')
const currentPermission = ref<SystemPermission | null>(null)
const deleteTarget = ref<SystemPermission | null>(null)

const filters = reactive({
  keyword: '', parentId: '', permissionType: '' as PermissionQuery['permissionType'],
  status: '' as PermissionQuery['status'],
})
const query = reactive<PermissionQuery>({ pageNum: 1, pageSize: 10 })
const pageCount = computed(() => Math.max(1, Math.ceil(total.value / query.pageSize)))
const apiCount = computed(() => permissions.value.filter((item) => item.permissionType === 'API').length)
const menuCount = computed(() => permissions.value.filter((item) => item.permissionType === 'MENU').length)
const buttonCount = computed(() => permissions.value.filter((item) => item.permissionType === 'BUTTON').length)
const pageStart = computed(() => total.value ? (query.pageNum - 1) * query.pageSize + 1 : 0)
const pageEnd = computed(() => Math.min(query.pageNum * query.pageSize, total.value))

const permissionNameMap = computed(() => new Map(
  permissionOptions.value.map((item) => [item.id, item.permissionName]),
))

/** 将后端保存的父权限 ID 转换成用户可读的权限名称。 */
function getParentName(parentId: number) {
  return parentId === 0 ? '根权限' : permissionNameMap.value.get(parentId) || `未知权限 #${parentId}`
}

/** 获取完整权限集合，用于父级下拉框和列表名称映射。 */
async function fetchPermissionOptions() {
  try {
    permissionOptions.value = await getAllPermissions()
  } catch (e) {
    show(e instanceof Error ? e.message : '父权限选项加载失败', 'error')
  }
}

/** 获取权限分页数据。父级和类型过滤参数只有填写后才发送。 */
async function fetchPermissions() {
  loading.value = true
  try {
    const result = await getPermissionPage({ ...query })
    permissions.value = result.list
    total.value = result.total
    query.pageNum = result.pageNum
    query.pageSize = result.pageSize
  } catch (e) {
    show(e instanceof Error ? e.message : '权限列表加载失败', 'error')
  } finally {
    loading.value = false
  }
}

function searchPermissions() {
  query.pageNum = 1
  query.keyword = filters.keyword.trim() || undefined
  query.parentId = filters.parentId === '' ? undefined : Number(filters.parentId)
  query.permissionType = filters.permissionType || undefined
  query.status = filters.status || undefined
  fetchPermissions()
}

function resetFilters() {
  Object.assign(filters, { keyword: '', parentId: '', permissionType: '', status: '' })
  Object.assign(query, {
    pageNum: 1, keyword: undefined, parentId: undefined,
    permissionType: undefined, status: undefined,
  })
  fetchPermissions()
}

function openCreate() {
  currentPermission.value = null
  drawerMode.value = 'create'
  drawerOpen.value = true
}

async function openEdit(permission: SystemPermission) {
  try {
    currentPermission.value = await getPermissionById(permission.id)
    drawerMode.value = 'edit'
    drawerOpen.value = true
  } catch (e) {
    show(e instanceof Error ? e.message : '权限详情加载失败', 'error')
  }
}

async function handleSubmit(payload: PermissionCreateRequest | PermissionUpdateRequest) {
  submitLoading.value = true
  try {
    if (drawerMode.value === 'create') {
      await createPermission(payload as PermissionCreateRequest)
      show('权限创建成功', 'success')
      query.pageNum = 1
    } else if (currentPermission.value) {
      await updatePermission(currentPermission.value.id, payload as PermissionUpdateRequest)
      show('权限资料已更新', 'success')
    }
    drawerOpen.value = false
    await Promise.all([fetchPermissions(), fetchPermissionOptions()])
  } catch (e) {
    show(e instanceof Error ? e.message : '权限保存失败', 'error')
  } finally {
    submitLoading.value = false
  }
}

async function handleDelete() {
  if (!deleteTarget.value) return
  deleteLoading.value = true
  try {
    await deletePermission(deleteTarget.value.id)
    show(`权限「${deleteTarget.value.permissionName}」已删除`, 'success')
    deleteTarget.value = null
    if (permissions.value.length === 1 && query.pageNum > 1) query.pageNum--
    await Promise.all([fetchPermissions(), fetchPermissionOptions()])
  } catch (e) {
    show(e instanceof Error ? e.message : '权限删除失败', 'error')
  } finally {
    deleteLoading.value = false
  }
}

function goToPage(page: number) {
  if (page < 1 || page > pageCount.value || page === query.pageNum) return
  query.pageNum = page
  fetchPermissions()
}

function changePageSize(event: Event) {
  query.pageSize = Number((event.target as HTMLSelectElement).value)
  query.pageNum = 1
  fetchPermissions()
}

function formatDate(value: string | null) {
  if (!value) return '—'
  return new Intl.DateTimeFormat('zh-CN', {
    year: 'numeric', month: '2-digit', day: '2-digit',
    hour: '2-digit', minute: '2-digit', hour12: false,
  }).format(new Date(value))
}

const typeLabel = { API: '接口', MENU: '菜单', BUTTON: '按钮' } as const
onMounted(() => Promise.all([fetchPermissions(), fetchPermissionOptions()]))
</script>

<template>
  <div class="user-page page-enter">
    <section class="user-overview permission-overview">
      <div class="user-overview__intro">
        <p class="eyebrow">SYSTEM PERMISSIONS / CAPABILITIES</p>
        <h2>权限图谱</h2>
        <p>统一维护菜单、按钮与接口权限编码，驱动后端注解鉴权。</p>
      </div>
      <div class="metric metric--primary"><div><span>权限总数</span><strong>{{ total }}</strong></div><KeyRound :size="25" /></div>
      <div class="metric"><div><span>本页接口</span><strong>{{ apiCount }}</strong></div><Braces :size="24" /></div>
      <div class="metric metric-split"><div><span>菜单 / 按钮</span><strong>{{ menuCount }}<small>/</small>{{ buttonCount }}</strong></div><MousePointerClick :size="24" /></div>
    </section>

    <section class="filter-panel">
      <div class="filter-fields">
        <label><span>权限关键字</span><div><Search :size="16" /><input v-model="filters.keyword" placeholder="搜索编码或名称" @keyup.enter="searchPermissions" /></div></label>
        <label>
          <span>父权限</span>
          <div>
            <select v-model="filters.parentId">
              <option value="">全部父级</option>
              <option value="0">无父级（根权限）</option>
              <option v-for="item in permissionOptions" :key="item.id" :value="String(item.id)">{{ item.permissionName }}</option>
            </select>
          </div>
        </label>
        <label><span>权限类型</span><div><select v-model="filters.permissionType"><option value="">全部类型</option><option value="API">API 接口</option><option value="MENU">菜单</option><option value="BUTTON">按钮</option></select></div></label>
        <label><span>权限状态</span><div><select v-model="filters.status"><option value="">全部状态</option><option value="ACTIVE">正常启用</option><option value="INACTIVE">已停用</option></select></div></label>
      </div>
      <div class="filter-actions"><button class="button button--ghost" type="button" @click="resetFilters"><X :size="16" />重置</button><button class="button button--dark" type="button" @click="searchPermissions"><Search :size="16" />查询权限</button></div>
    </section>

    <section class="data-panel">
      <header class="data-panel__header">
        <div><h3>权限列表</h3><span>共 {{ total }} 条记录</span></div>
        <div class="data-panel__actions"><button class="icon-button" type="button" title="刷新" :disabled="loading" @click="fetchPermissions"><RefreshCw :class="{ spin: loading }" :size="18" /></button><button class="button button--primary" type="button" @click="openCreate"><CirclePlus :size="17" />新增权限</button></div>
      </header>
      <div class="table-scroll">
        <table class="system-table permission-table">
          <thead><tr><th>权限</th><th>权限编码</th><th>类型</th><th>父级 / 排序</th><th>接口路径备注</th><th>状态</th><th>创建时间</th><th class="align-right">操作</th></tr></thead>
          <tbody>
            <tr v-if="loading" v-for="index in 5" :key="`skeleton-${index}`" class="skeleton-row"><td colspan="8"><span></span></td></tr>
            <tr v-else-if="!permissions.length"><td colspan="8"><div class="empty-state"><ListTree :size="32" /><strong>没有找到权限</strong><span>调整筛选条件，或新增第一条权限资源。</span></div></td></tr>
            <tr v-for="permission in loading ? [] : permissions" :key="permission.id">
              <td><div class="resource-cell"><span class="resource-mark resource-mark--key"><KeyRound :size="16" /></span><div><strong>{{ permission.permissionName }}</strong><small>权限 ID {{ permission.id }}</small></div></div></td>
              <td><span class="code-chip" :title="permission.permissionCode">{{ permission.permissionCode }}</span></td>
              <td><span class="type-badge" :class="`is-${permission.permissionType.toLowerCase()}`">{{ typeLabel[permission.permissionType] }}</span></td>
              <td><div class="hierarchy-cell"><span :title="`父权限 ID ${permission.parentId}`">{{ getParentName(permission.parentId) }}</span><small>排序 {{ permission.sortNum }} · ID {{ permission.parentId }}</small></div></td>
              <td><span class="description-cell code-path" :title="permission.apiPath || permission.description || ''">{{ permission.apiPath || permission.description || '—' }}</span></td>
              <td><span class="status-badge" :class="permission.status === 'ACTIVE' ? 'is-active' : 'is-inactive'"><i></i>{{ permission.status === 'ACTIVE' ? '正常' : '停用' }}</span></td>
              <td><span class="date-cell">{{ formatDate(permission.createdAt) }}</span></td>
              <td class="align-right"><div class="row-actions"><button type="button" title="编辑权限" @click="openEdit(permission)"><PencilLine :size="16" /></button><button class="is-danger" type="button" title="删除权限" @click="deleteTarget = permission"><Trash2 :size="16" /></button></div></td>
            </tr>
          </tbody>
        </table>
      </div>
      <footer class="pagination">
        <div><span>显示 {{ pageStart }}–{{ pageEnd }}，共 {{ total }} 条</span><select :value="query.pageSize" @change="changePageSize"><option :value="10">10 条/页</option><option :value="20">20 条/页</option><option :value="50">50 条/页</option></select></div>
        <nav aria-label="分页"><button type="button" :disabled="query.pageNum === 1" @click="goToPage(1)"><ChevronsLeft :size="17" /></button><button type="button" :disabled="query.pageNum === 1" @click="goToPage(query.pageNum - 1)"><ChevronLeft :size="17" /></button><span><b>{{ query.pageNum }}</b> / {{ pageCount }}</span><button type="button" :disabled="query.pageNum >= pageCount" @click="goToPage(query.pageNum + 1)"><ChevronRight :size="17" /></button><button type="button" :disabled="query.pageNum >= pageCount" @click="goToPage(pageCount)"><ChevronsRight :size="17" /></button></nav>
      </footer>
    </section>

    <PermissionFormDrawer :open="drawerOpen" :mode="drawerMode" :permission="currentPermission" :permission-options="permissionOptions" :loading="submitLoading" @close="drawerOpen = false" @submit="handleSubmit" />
    <ConfirmDialog :open="Boolean(deleteTarget)" title="确认删除该权限？" :description="deleteTarget ? `权限「${deleteTarget.permissionName}」将被永久删除。存在子权限或已分配给角色时，后端会拒绝删除。` : ''" :loading="deleteLoading" @cancel="deleteTarget = null" @confirm="handleDelete" />
  </div>
</template>
