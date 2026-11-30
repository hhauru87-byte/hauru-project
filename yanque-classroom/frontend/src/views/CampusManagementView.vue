<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import {
  Building2, ChevronLeft, ChevronRight, ChevronsLeft, ChevronsRight,
  CirclePlus, MapPinned, PencilLine, Phone, RefreshCw, Search,
  Trash2, UserRoundCheck, X,
} from 'lucide-vue-next'
import {
  createCampus, deleteCampus, getCampusById, getCampusPage, updateCampus,
} from '@/api/campus'
import { useToast } from '@/composables/toast'
import type {
  Campus, CampusCreateRequest, CampusQuery, CampusUpdateRequest,
} from '@/types/campus'
import CampusFormDrawer from '@/components/CampusFormDrawer.vue'
import ConfirmDialog from '@/components/ConfirmDialog.vue'

const { show } = useToast()
const loading = ref(false)
const submitLoading = ref(false)
const deleteLoading = ref(false)
const campuses = ref<Campus[]>([])
const total = ref(0)
const drawerOpen = ref(false)
const drawerMode = ref<'create' | 'edit'>('create')
const currentCampus = ref<Campus | null>(null)
const deleteTarget = ref<Campus | null>(null)

const filters = reactive({ campusLocation: '', managerName: '', managerPhone: '' })
const query = reactive<CampusQuery>({ pageNum: 1, pageSize: 10 })
const pageCount = computed(() => Math.max(1, Math.ceil(total.value / query.pageSize)))
const pageStart = computed(() => total.value ? (query.pageNum - 1) * query.pageSize + 1 : 0)
const pageEnd = computed(() => Math.min(query.pageNum * query.pageSize, total.value))
const currentPageCount = computed(() => campuses.value.length)
const managerCount = computed(() => new Set(campuses.value.map((campus) => campus.managerName)).size)

/** 按当前分页和筛选条件读取校区列表。 */
async function fetchCampuses() {
  loading.value = true
  try {
    const result = await getCampusPage({ ...query })
    campuses.value = result.list
    total.value = result.total
    query.pageNum = result.pageNum
    query.pageSize = result.pageSize
  } catch (error) {
    show(error instanceof Error ? error.message : '校区列表加载失败', 'error')
  } finally {
    loading.value = false
  }
}

/** 将筛选表单同步到请求参数，并从第一页查询。 */
function searchCampuses() {
  query.pageNum = 1
  query.campusLocation = filters.campusLocation.trim() || undefined
  query.managerName = filters.managerName.trim() || undefined
  query.managerPhone = filters.managerPhone.trim() || undefined
  fetchCampuses()
}

/** 清空筛选条件并恢复第一页。 */
function resetFilters() {
  Object.assign(filters, { campusLocation: '', managerName: '', managerPhone: '' })
  Object.assign(query, {
    pageNum: 1, campusLocation: undefined, managerName: undefined, managerPhone: undefined,
  })
  fetchCampuses()
}

function openCreate() {
  currentCampus.value = null
  drawerMode.value = 'create'
  drawerOpen.value = true
}

/** 编辑前重新读取详情，确保展示数据库中的最新资料。 */
async function openEdit(campus: Campus) {
  try {
    currentCampus.value = await getCampusById(campus.id)
    drawerMode.value = 'edit'
    drawerOpen.value = true
  } catch (error) {
    show(error instanceof Error ? error.message : '校区详情加载失败', 'error')
  }
}

/** 根据抽屉模式调用新增或修改接口。 */
async function handleSubmit(payload: CampusCreateRequest | CampusUpdateRequest) {
  submitLoading.value = true
  try {
    if (drawerMode.value === 'create') {
      await createCampus(payload as CampusCreateRequest)
      show('校区创建成功', 'success')
      query.pageNum = 1
    } else if (currentCampus.value) {
      await updateCampus(currentCampus.value.id, payload as CampusUpdateRequest)
      show('校区资料已更新', 'success')
    }
    drawerOpen.value = false
    await fetchCampuses()
  } catch (error) {
    show(error instanceof Error ? error.message : '校区保存失败，请稍后重试', 'error')
  } finally {
    submitLoading.value = false
  }
}

/** 删除成功后处理当前页最后一条数据的分页回退。 */
async function handleDelete() {
  if (!deleteTarget.value) return
  deleteLoading.value = true
  try {
    await deleteCampus(deleteTarget.value.id)
    show(`校区「${deleteTarget.value.campusLocation}」已删除`, 'success')
    deleteTarget.value = null
    if (campuses.value.length === 1 && query.pageNum > 1) query.pageNum--
    await fetchCampuses()
  } catch (error) {
    show(error instanceof Error ? error.message : '校区删除失败，请稍后重试', 'error')
  } finally {
    deleteLoading.value = false
  }
}

function goToPage(page: number) {
  if (page < 1 || page > pageCount.value || page === query.pageNum) return
  query.pageNum = page
  fetchCampuses()
}

function changePageSize(event: Event) {
  query.pageSize = Number((event.target as HTMLSelectElement).value)
  query.pageNum = 1
  fetchCampuses()
}

function formatDate(value: string | null) {
  if (!value) return '—'
  return new Intl.DateTimeFormat('zh-CN', {
    year: 'numeric', month: '2-digit', day: '2-digit',
    hour: '2-digit', minute: '2-digit', hour12: false,
  }).format(new Date(value))
}

onMounted(fetchCampuses)
</script>

<template>
  <div class="user-page campus-page page-enter">
    <section class="user-overview campus-overview">
      <div class="user-overview__intro">
        <p class="eyebrow eyebrow--campus">CAMPUS NETWORK / DIRECTORY</p>
        <h2>校区名册</h2>
        <p>维护线下授课地点与负责人，让排课、班级和值班都从同一份基础资料出发。</p>
      </div>
      <div class="metric metric--campus-primary">
        <div><span>校区总数</span><strong>{{ total }}</strong></div><Building2 :size="26" />
      </div>
      <div class="metric">
        <div><span>本页展示</span><strong>{{ currentPageCount }}</strong></div><MapPinned :size="25" />
      </div>
      <div class="metric">
        <div><span>本页负责人</span><strong>{{ managerCount }}</strong></div><UserRoundCheck :size="25" />
      </div>
    </section>

    <section class="filter-panel campus-filter">
      <div class="filter-fields">
        <label>
          <span>校区地点</span>
          <div><Search :size="16" /><input v-model="filters.campusLocation" placeholder="模糊搜索授课地点" @keyup.enter="searchCampuses" /></div>
        </label>
        <label>
          <span>负责人</span>
          <div><input v-model="filters.managerName" placeholder="模糊搜索姓名" @keyup.enter="searchCampuses" /></div>
        </label>
        <label>
          <span>联系电话</span>
          <div><Phone :size="15" /><input v-model="filters.managerPhone" placeholder="模糊搜索电话" @keyup.enter="searchCampuses" /></div>
        </label>
      </div>
      <div class="filter-actions">
        <button class="button button--ghost" type="button" @click="resetFilters"><X :size="16" />重置</button>
        <button class="button button--dark" type="button" @click="searchCampuses"><Search :size="16" />查询校区</button>
      </div>
    </section>

    <section class="data-panel campus-data-panel">
      <header class="data-panel__header">
        <div><h3>校区列表</h3><span>共 {{ total }} 条基础资料</span></div>
        <div class="data-panel__actions">
          <button class="icon-button" type="button" title="刷新" :disabled="loading" @click="fetchCampuses">
            <RefreshCw :class="{ spin: loading }" :size="18" />
          </button>
          <button class="button button--primary campus-create-button" type="button" @click="openCreate">
            <CirclePlus :size="17" />新增校区
          </button>
        </div>
      </header>

      <div class="table-scroll">
        <table class="system-table campus-table">
          <thead>
            <tr><th>校区地点</th><th>负责人</th><th>联系电话</th><th>创建时间</th><th>最近更新</th><th class="align-right">操作</th></tr>
          </thead>
          <tbody>
            <tr v-if="loading" v-for="index in 5" :key="`campus-skeleton-${index}`" class="skeleton-row">
              <td colspan="6"><span></span></td>
            </tr>
            <tr v-else-if="!campuses.length">
              <td colspan="6">
                <div class="empty-state campus-empty">
                  <Building2 :size="34" /><strong>没有找到校区</strong>
                  <span>调整筛选条件，或新增第一条线下校区资料。</span>
                </div>
              </td>
            </tr>
            <tr v-for="campus in loading ? [] : campuses" :key="campus.id">
              <td>
                <div class="campus-location-cell">
                  <span><MapPinned :size="19" /></span>
                  <div><strong :title="campus.campusLocation">{{ campus.campusLocation }}</strong><small>CAMPUS · {{ String(campus.id).padStart(3, '0') }}</small></div>
                </div>
              </td>
              <td><div class="campus-manager-cell"><span>{{ campus.managerName.slice(0, 1) }}</span><strong>{{ campus.managerName }}</strong></div></td>
              <td><a class="campus-phone" :href="`tel:${campus.managerPhone}`"><Phone :size="14" />{{ campus.managerPhone }}</a></td>
              <td><span class="date-cell">{{ formatDate(campus.createdAt) }}</span></td>
              <td><span class="date-cell">{{ formatDate(campus.updatedAt) }}</span></td>
              <td class="align-right">
                <div class="row-actions">
                  <button type="button" title="编辑校区" @click="openEdit(campus)"><PencilLine :size="16" /></button>
                  <button class="is-danger" type="button" title="删除校区" @click="deleteTarget = campus"><Trash2 :size="16" /></button>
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

    <CampusFormDrawer
      :open="drawerOpen" :mode="drawerMode" :campus="currentCampus" :loading="submitLoading"
      @close="drawerOpen = false" @submit="handleSubmit"
    />
    <ConfirmDialog
      :open="Boolean(deleteTarget)" title="确认删除该校区？"
      :description="deleteTarget ? `校区「${deleteTarget.campusLocation}」将被永久删除。若已有班级、值班或宿舍楼引用，系统会拒绝本次操作。` : ''"
      :loading="deleteLoading" @cancel="deleteTarget = null" @confirm="handleDelete"
    />
  </div>
</template>
