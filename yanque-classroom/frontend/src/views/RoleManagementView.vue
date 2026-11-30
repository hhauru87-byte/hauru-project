<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import {
  ChevronLeft, ChevronRight, ChevronsLeft, ChevronsRight, CirclePlus,
  PencilLine, RefreshCw, Search, ShieldCheck, ShieldOff, Trash2, UsersRound, X,
} from 'lucide-vue-next'
import { createRole, deleteRole, getAllPermissions, getRoleById, getRolePage, updateRole } from '@/api/system'
import { useToast } from '@/composables/toast'
import type { RoleCreateRequest, RoleQuery, RoleUpdateRequest, SystemPermission, SystemRole } from '@/types/system'
import ConfirmDialog from '@/components/ConfirmDialog.vue'
import RoleFormDrawer from '@/components/RoleFormDrawer.vue'

const { show } = useToast()
const loading = ref(false)
const submitLoading = ref(false)
const deleteLoading = ref(false)
const optionsLoading = ref(false)
const roles = ref<SystemRole[]>([])
const permissionOptions = ref<SystemPermission[]>([])
const total = ref(0)
const drawerOpen = ref(false)
const drawerMode = ref<'create' | 'edit'>('create')
const currentRole = ref<SystemRole | null>(null)
const deleteTarget = ref<SystemRole | null>(null)

const filters = reactive({ keyword: '', status: '' as RoleQuery['status'] })
const query = reactive<RoleQuery>({ pageNum: 1, pageSize: 10 })
const pageCount = computed(() => Math.max(1, Math.ceil(total.value / query.pageSize)))
const activeCount = computed(() => roles.value.filter((role) => role.status === 'ACTIVE').length)
const inactiveCount = computed(() => roles.value.filter((role) => role.status === 'INACTIVE').length)
const pageStart = computed(() => total.value ? (query.pageNum - 1) * query.pageSize + 1 : 0)
const pageEnd = computed(() => Math.min(query.pageNum * query.pageSize, total.value))

/** 获取角色分页数据，并以服务端返回的分页信息校正当前页。 */
async function fetchRoles() {
  loading.value = true
  try {
    const result = await getRolePage({ ...query })
    roles.value = result.list
    total.value = result.total
    query.pageNum = result.pageNum
    query.pageSize = result.pageSize
  } catch (e) {
    show(e instanceof Error ? e.message : '角色列表加载失败', 'error')
  } finally {
    loading.value = false
  }
}

/** 加载全部权限，用于角色抽屉中的权限范围选择。 */
async function fetchPermissionOptions() {
  optionsLoading.value = true
  try {
    permissionOptions.value = await getAllPermissions()
  } catch (e) {
    show(e instanceof Error ? e.message : '权限选项加载失败', 'error')
  } finally {
    optionsLoading.value = false
  }
}

function searchRoles() {
  query.pageNum = 1
  query.keyword = filters.keyword.trim() || undefined
  query.status = filters.status || undefined
  fetchRoles()
}

function resetFilters() {
  Object.assign(filters, { keyword: '', status: '' })
  Object.assign(query, { pageNum: 1, keyword: undefined, status: undefined })
  fetchRoles()
}

function openCreate() {
  currentRole.value = null
  drawerMode.value = 'create'
  drawerOpen.value = true
}

/** 编辑前重新查询详情，避免使用可能已过期的列表数据。 */
async function openEdit(role: SystemRole) {
  try {
    currentRole.value = await getRoleById(role.id)
    drawerMode.value = 'edit'
    drawerOpen.value = true
  } catch (e) {
    show(e instanceof Error ? e.message : '角色详情加载失败', 'error')
  }
}

async function handleSubmit(payload: RoleCreateRequest | RoleUpdateRequest) {
  submitLoading.value = true
  try {
    if (drawerMode.value === 'create') {
      await createRole(payload as RoleCreateRequest)
      show('角色创建成功', 'success')
      query.pageNum = 1
    } else if (currentRole.value) {
      await updateRole(currentRole.value.id, payload as RoleUpdateRequest)
      show('角色资料已更新', 'success')
    }
    drawerOpen.value = false
    await fetchRoles()
  } catch (e) {
    show(e instanceof Error ? e.message : '角色保存失败', 'error')
  } finally {
    submitLoading.value = false
  }
}

async function handleDelete() {
  if (!deleteTarget.value) return
  deleteLoading.value = true
  try {
    await deleteRole(deleteTarget.value.id)
    show(`角色「${deleteTarget.value.roleName}」已删除`, 'success')
    deleteTarget.value = null
    if (roles.value.length === 1 && query.pageNum > 1) query.pageNum--
    await fetchRoles()
  } catch (e) {
    show(e instanceof Error ? e.message : '角色删除失败', 'error')
  } finally {
    deleteLoading.value = false
  }
}

function goToPage(page: number) {
  if (page < 1 || page > pageCount.value || page === query.pageNum) return
  query.pageNum = page
  fetchRoles()
}

function changePageSize(event: Event) {
  query.pageSize = Number((event.target as HTMLSelectElement).value)
  query.pageNum = 1
  fetchRoles()
}

function formatDate(value: string | null) {
  if (!value) return '—'
  return new Intl.DateTimeFormat('zh-CN', {
    year: 'numeric', month: '2-digit', day: '2-digit',
    hour: '2-digit', minute: '2-digit', hour12: false,
  }).format(new Date(value))
}

onMounted(() => {
  fetchRoles()
  fetchPermissionOptions()
})
</script>

<template>
  <div class="user-page page-enter">
    <section class="user-overview role-overview">
      <div class="user-overview__intro">
        <p class="eyebrow">SYSTEM ROLES / ACCESS GROUPS</p>
        <h2>角色矩阵</h2>
        <p>维护职责分组，作为用户与权限之间的授权桥梁。</p>
      </div>
      <div class="metric metric--primary"><div><span>角色总数</span><strong>{{ total }}</strong></div><UsersRound :size="25" /></div>
      <div class="metric"><div><span>本页启用</span><strong>{{ activeCount }}</strong></div><ShieldCheck :size="24" /></div>
      <div class="metric"><div><span>本页停用</span><strong>{{ inactiveCount }}</strong></div><ShieldOff :size="24" /></div>
    </section>

    <section class="filter-panel compact-filter">
      <div class="filter-fields">
        <label><span>角色关键字</span><div><Search :size="16" /><input v-model="filters.keyword" placeholder="搜索角色编码或名称" @keyup.enter="searchRoles" /></div></label>
        <label><span>角色状态</span><div><select v-model="filters.status"><option value="">全部状态</option><option value="ACTIVE">正常启用</option><option value="INACTIVE">已停用</option></select></div></label>
      </div>
      <div class="filter-actions">
        <button class="button button--ghost" type="button" @click="resetFilters"><X :size="16" />重置</button>
        <button class="button button--dark" type="button" @click="searchRoles"><Search :size="16" />查询角色</button>
      </div>
    </section>

    <section class="data-panel">
      <header class="data-panel__header">
        <div><h3>角色列表</h3><span>共 {{ total }} 条记录</span></div>
        <div class="data-panel__actions">
          <button class="icon-button" type="button" title="刷新" :disabled="loading" @click="fetchRoles"><RefreshCw :class="{ spin: loading }" :size="18" /></button>
          <button class="button button--primary" type="button" @click="openCreate"><CirclePlus :size="17" />新增角色</button>
        </div>
      </header>
      <div class="table-scroll">
        <table class="system-table role-table">
          <thead><tr><th>角色</th><th>角色编码</th><th>职责说明</th><th>权限数</th><th>状态</th><th>创建时间</th><th class="align-right">操作</th></tr></thead>
          <tbody>
            <tr v-if="loading" v-for="index in 5" :key="`skeleton-${index}`" class="skeleton-row"><td colspan="7"><span></span></td></tr>
            <tr v-else-if="!roles.length"><td colspan="7"><div class="empty-state"><UsersRound :size="32" /><strong>没有找到角色</strong><span>调整筛选条件，或新增第一个业务角色。</span></div></td></tr>
            <tr v-for="role in loading ? [] : roles" :key="role.id">
              <td><div class="resource-cell"><span class="resource-mark">{{ role.roleName.slice(0, 1) }}</span><div><strong>{{ role.roleName }}</strong><small>角色 ID {{ role.id }}</small></div></div></td>
              <td><span class="code-chip">{{ role.roleCode }}</span></td>
              <td><span class="description-cell" :title="role.description || ''">{{ role.description || '暂无职责说明' }}</span></td>
              <td><span class="permission-count" :class="{ empty: !role.permissionCount }"><b>{{ role.permissionCount || 0 }}</b><small>项</small></span></td>
              <td><span class="status-badge" :class="role.status === 'ACTIVE' ? 'is-active' : 'is-inactive'"><i></i>{{ role.status === 'ACTIVE' ? '正常' : '停用' }}</span></td>
              <td><span class="date-cell">{{ formatDate(role.createdAt) }}</span></td>
              <td class="align-right"><div class="row-actions"><button type="button" title="编辑角色" @click="openEdit(role)"><PencilLine :size="16" /></button><button class="is-danger" type="button" title="删除角色" @click="deleteTarget = role"><Trash2 :size="16" /></button></div></td>
            </tr>
          </tbody>
        </table>
      </div>
      <footer class="pagination">
        <div><span>显示 {{ pageStart }}–{{ pageEnd }}，共 {{ total }} 条</span><select :value="query.pageSize" @change="changePageSize"><option :value="10">10 条/页</option><option :value="20">20 条/页</option><option :value="50">50 条/页</option></select></div>
        <nav aria-label="分页"><button type="button" :disabled="query.pageNum === 1" @click="goToPage(1)"><ChevronsLeft :size="17" /></button><button type="button" :disabled="query.pageNum === 1" @click="goToPage(query.pageNum - 1)"><ChevronLeft :size="17" /></button><span><b>{{ query.pageNum }}</b> / {{ pageCount }}</span><button type="button" :disabled="query.pageNum >= pageCount" @click="goToPage(query.pageNum + 1)"><ChevronRight :size="17" /></button><button type="button" :disabled="query.pageNum >= pageCount" @click="goToPage(pageCount)"><ChevronsRight :size="17" /></button></nav>
      </footer>
    </section>

    <RoleFormDrawer :open="drawerOpen" :mode="drawerMode" :role="currentRole" :permissions="permissionOptions" :options-loading="optionsLoading" :loading="submitLoading" @close="drawerOpen = false" @submit="handleSubmit" />
    <ConfirmDialog :open="Boolean(deleteTarget)" title="确认删除该角色？" :description="deleteTarget ? `角色「${deleteTarget.roleName}」将被永久删除。已分配给用户或权限的角色，后端会拒绝删除。` : ''" :loading="deleteLoading" @cancel="deleteTarget = null" @confirm="handleDelete" />
  </div>
</template>
