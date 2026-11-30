<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import {
  ChevronLeft, ChevronRight, ChevronsLeft, ChevronsRight, CirclePlus,
  PencilLine, RefreshCw, Search, Trash2, UserRoundCheck, UsersRound, UserRoundX, X,
} from 'lucide-vue-next'
import { createUser, deleteUser, getUserById, getUserPage, updateUser } from '@/api/user'
import { getAllRoles } from '@/api/system'
import { useToast } from '@/composables/toast'
import type { SystemRole } from '@/types/system'
import type { SystemUser, UserCreateRequest, UserQuery, UserUpdateRequest } from '@/types/user'
import ConfirmDialog from '@/components/ConfirmDialog.vue'
import UserFormDrawer from '@/components/UserFormDrawer.vue'

const { show } = useToast()
const loading = ref(false)
const submitLoading = ref(false)
const deleteLoading = ref(false)
const optionsLoading = ref(false)
const users = ref<SystemUser[]>([])
const roleOptions = ref<SystemRole[]>([])
const total = ref(0)
const drawerOpen = ref(false)
const drawerMode = ref<'create' | 'edit'>('create')
const currentUser = ref<SystemUser | null>(null)
const deleteTarget = ref<SystemUser | null>(null)

const filters = reactive({
  username: '', nickname: '', phone: '', status: '' as UserQuery['status'],
})
const query = reactive<UserQuery>({ pageNum: 1, pageSize: 10 })
const pageCount = computed(() => Math.max(1, Math.ceil(total.value / query.pageSize)))
const activeCount = computed(() => users.value.filter((user) => user.status === 'ACTIVE').length)
const inactiveCount = computed(() => users.value.filter((user) => user.status === 'INACTIVE').length)
const pageStart = computed(() => total.value ? (query.pageNum - 1) * query.pageSize + 1 : 0)
const pageEnd = computed(() => Math.min(query.pageNum * query.pageSize, total.value))

async function fetchUsers() {
  loading.value = true
  try {
    const result = await getUserPage({ ...query })
    users.value = result.list
    total.value = result.total
    query.pageNum = result.pageNum
    query.pageSize = result.pageSize
  } catch (e) {
    show(e instanceof Error ? e.message : '用户列表加载失败', 'error')
  } finally {
    loading.value = false
  }
}

/** 加载角色选项；停用角色也保留用于回显历史分配关系。 */
async function fetchRoleOptions() {
  optionsLoading.value = true
  try {
    roleOptions.value = await getAllRoles()
  } catch (e) {
    show(e instanceof Error ? e.message : '角色选项加载失败', 'error')
  } finally {
    optionsLoading.value = false
  }
}

function searchUsers() {
  query.pageNum = 1
  query.username = filters.username.trim() || undefined
  query.nickname = filters.nickname.trim() || undefined
  query.phone = filters.phone.trim() || undefined
  query.status = filters.status || undefined
  fetchUsers()
}

function resetFilters() {
  Object.assign(filters, { username: '', nickname: '', phone: '', status: '' })
  Object.assign(query, {
    pageNum: 1, username: undefined, nickname: undefined,
    phone: undefined, status: undefined,
  })
  fetchUsers()
}

function openCreate() {
  currentUser.value = null
  drawerMode.value = 'create'
  drawerOpen.value = true
}

async function openEdit(user: SystemUser) {
  try {
    currentUser.value = await getUserById(user.id)
    drawerMode.value = 'edit'
    drawerOpen.value = true
  } catch (e) {
    show(e instanceof Error ? e.message : '用户详情加载失败', 'error')
  }
}

async function handleSubmit(payload: UserCreateRequest | UserUpdateRequest) {
  submitLoading.value = true
  try {
    if (drawerMode.value === 'create') {
      await createUser(payload as UserCreateRequest)
      show('用户创建成功', 'success')
      query.pageNum = 1
    } else if (currentUser.value) {
      await updateUser(currentUser.value.id, payload as UserUpdateRequest)
      show('用户资料已更新', 'success')
    }
    drawerOpen.value = false
    await fetchUsers()
  } catch (e) {
    show(e instanceof Error ? e.message : '保存失败，请稍后重试', 'error')
  } finally {
    submitLoading.value = false
  }
}

async function handleDelete() {
  if (!deleteTarget.value) return
  deleteLoading.value = true
  try {
    await deleteUser(deleteTarget.value.id)
    show(`用户「${deleteTarget.value.nickname || deleteTarget.value.username}」已删除`, 'success')
    deleteTarget.value = null
    if (users.value.length === 1 && query.pageNum > 1) query.pageNum--
    await fetchUsers()
  } catch (e) {
    show(e instanceof Error ? e.message : '删除失败，请稍后重试', 'error')
  } finally {
    deleteLoading.value = false
  }
}

function goToPage(page: number) {
  if (page < 1 || page > pageCount.value || page === query.pageNum) return
  query.pageNum = page
  fetchUsers()
}

function changePageSize(event: Event) {
  query.pageSize = Number((event.target as HTMLSelectElement).value)
  query.pageNum = 1
  fetchUsers()
}

function formatDate(value: string | null) {
  if (!value) return '—'
  return new Intl.DateTimeFormat('zh-CN', {
    year: 'numeric', month: '2-digit', day: '2-digit',
    hour: '2-digit', minute: '2-digit', hour12: false,
  }).format(new Date(value))
}

onMounted(() => {
  fetchUsers()
  fetchRoleOptions()
})
</script>
<template>
  <div class="user-page page-enter">
    <section class="user-overview">
      <div class="user-overview__intro">
        <p class="eyebrow">SYSTEM USERS / DIRECTORY</p>
        <h2>用户名册</h2>
        <p>集中维护后台成员身份与账号状态。</p>
      </div>
      <div class="metric metric--primary">
        <div><span>用户总数</span><strong>{{ total }}</strong></div><UsersRound :size="25" />
      </div>
      <div class="metric">
        <div><span>本页启用</span><strong>{{ activeCount }}</strong></div><UserRoundCheck :size="24" />
      </div>
      <div class="metric">
        <div><span>本页停用</span><strong>{{ inactiveCount }}</strong></div><UserRoundX :size="24" />
      </div>
    </section>

    <section class="filter-panel">
      <div class="filter-fields">
        <label>
          <span>用户名</span>
          <div><Search :size="16" /><input v-model="filters.username" placeholder="模糊搜索用户名" @keyup.enter="searchUsers" /></div>
        </label>
        <label>
          <span>昵称</span>
          <div><input v-model="filters.nickname" placeholder="模糊搜索昵称" @keyup.enter="searchUsers" /></div>
        </label>
        <label>
          <span>手机号</span>
          <div><input v-model="filters.phone" placeholder="模糊搜索手机号" @keyup.enter="searchUsers" /></div>
        </label>
        <label>
          <span>账号状态</span>
          <div>
            <select v-model="filters.status">
              <option value="">全部状态</option>
              <option value="ACTIVE">正常启用</option>
              <option value="INACTIVE">已停用</option>
            </select>
          </div>
        </label>
      </div>
      <div class="filter-actions">
        <button class="button button--ghost" type="button" @click="resetFilters"><X :size="16" />重置</button>
        <button class="button button--dark" type="button" @click="searchUsers"><Search :size="16" />查询用户</button>
      </div>
    </section>

    <section class="data-panel">
      <header class="data-panel__header">
        <div><h3>用户列表</h3><span>共 {{ total }} 条记录</span></div>
        <div class="data-panel__actions">
          <button class="icon-button" type="button" title="刷新" :disabled="loading" @click="fetchUsers">
            <RefreshCw :class="{ spin: loading }" :size="18" />
          </button>
          <button class="button button--primary" type="button" @click="openCreate">
            <CirclePlus :size="17" />新增用户
          </button>
        </div>
      </header>

      <div class="table-scroll">
        <table class="user-table">
          <thead>
            <tr>
              <th>用户</th><th>所属角色</th><th>真实姓名</th><th>联系方式</th><th>飞书 Union ID</th>
              <th>状态</th><th>创建时间</th><th class="align-right">操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-if="loading" v-for="index in 5" :key="`skeleton-${index}`" class="skeleton-row">
              <td colspan="8"><span></span></td>
            </tr>
            <tr v-else-if="!users.length">
              <td colspan="8">
                <div class="empty-state">
                  <UsersRound :size="32" /><strong>没有找到用户</strong>
                  <span>试试调整筛选条件，或新增第一位用户。</span>
                </div>
              </td>
            </tr>
            <tr v-for="user in loading ? [] : users" :key="user.id">
              <td>
                <div class="user-cell">
                  <span class="user-avatar">{{ (user.nickname || user.username).slice(0, 1).toUpperCase() }}</span>
                  <div>
                    <strong>{{ user.nickname || '未设置昵称' }}</strong>
                    <small>@{{ user.username }} · ID {{ user.id }}</small>
                  </div>
                </div>
              </td>
              <td><span class="role-summary" :class="{ empty: !user.roleNames }" :title="user.roleNames || ''">{{ user.roleNames || '暂未分配' }}</span></td>
              <td><span class="main-value">{{ user.realName || '—' }}</span></td>
              <td>
                <div class="contact-cell">
                  <span>{{ user.phone || '—' }}</span><small>{{ user.email || '未设置邮箱' }}</small>
                </div>
              </td>
              <td><span class="union-code" :title="user.unionId || ''">{{ user.unionId || '—' }}</span></td>
              <td>
                <span class="status-badge" :class="user.status === 'ACTIVE' ? 'is-active' : 'is-inactive'">
                  <i></i>{{ user.status === 'ACTIVE' ? '正常' : '停用' }}
                </span>
              </td>
              <td><span class="date-cell">{{ formatDate(user.createdAt) }}</span></td>
              <td class="align-right">
                <div class="row-actions">
                  <button type="button" title="编辑用户资料与角色" @click="openEdit(user)"><PencilLine :size="16" /></button>
                  <button class="is-danger" type="button" title="删除用户" @click="deleteTarget = user"><Trash2 :size="16" /></button>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>

      <footer class="pagination">
        <div>
          <span>显示 {{ pageStart }}–{{ pageEnd }}，共 {{ total }} 条</span>
          <select :value="query.pageSize" @change="changePageSize">
            <option :value="10">10 条/页</option><option :value="20">20 条/页</option><option :value="50">50 条/页</option>
          </select>
        </div>
        <nav aria-label="分页">
          <button type="button" :disabled="query.pageNum === 1" @click="goToPage(1)"><ChevronsLeft :size="17" /></button>
          <button type="button" :disabled="query.pageNum === 1" @click="goToPage(query.pageNum - 1)"><ChevronLeft :size="17" /></button>
          <span><b>{{ query.pageNum }}</b> / {{ pageCount }}</span>
          <button type="button" :disabled="query.pageNum >= pageCount" @click="goToPage(query.pageNum + 1)"><ChevronRight :size="17" /></button>
          <button type="button" :disabled="query.pageNum >= pageCount" @click="goToPage(pageCount)"><ChevronsRight :size="17" /></button>
        </nav>
      </footer>
    </section>

    <UserFormDrawer
      :open="drawerOpen"
      :mode="drawerMode"
      :user="currentUser"
      :roles="roleOptions"
      :options-loading="optionsLoading"
      :loading="submitLoading"
      @close="drawerOpen = false"
      @submit="handleSubmit"
    />
    <ConfirmDialog
      :open="Boolean(deleteTarget)"
      title="确认删除该用户？"
      :description="deleteTarget ? `账号「${deleteTarget.username}」将被永久删除，同时清理其登录状态。此操作无法撤销。` : ''"
      :loading="deleteLoading"
      @cancel="deleteTarget = null"
      @confirm="handleDelete"
    />
  </div>
</template>
