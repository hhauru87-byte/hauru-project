<script setup lang="ts">
import { computed, onMounted, reactive, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  ChevronDown, LogOut, Menu, PanelLeftClose, PanelLeftOpen,
  ShieldCheck, Sparkles, X,
} from 'lucide-vue-next'
import { useAuth } from '@/composables/auth'
import { useAccessControl } from '@/composables/access'
import { adminMenuGroups } from '@/config/adminMenu'

const route = useRoute()
const router = useRouter()
const { logout } = useAuth()
const { accessLoaded, ensureAccess, hasPermission } = useAccessControl()
const sidebarCollapsed = reactive({ value: false })
const mobileOpen = reactive({ value: false })
const openGroups = reactive<Record<string, boolean>>({
  system: route.path.startsWith('/system'),
  campus: route.path.startsWith('/campus'),
})
const pageTitle = computed(() => String(route.meta.title || '后台管理'))
const pageCaption = computed(() => String(route.meta.caption || 'ADMINISTRATION'))

/**
 * 普通用户只保留拥有 MENU 权限的子项；超级管理员由 hasPermission 统一放行。
 * 一级目录自身有权限或至少存在一个可见子项时才展示。
 */
const visibleMenuGroups = computed(() => adminMenuGroups
  .map((group) => ({
    ...group,
    items: group.items.filter((item) => hasPermission(item.permissionCode)),
  }))
  .filter((group) => hasPermission(group.permissionCode) || group.items.length > 0))

/** 切换路由时自动展开当前所在的一级目录。 */
watch(() => route.path, (path) => {
  const activeGroup = adminMenuGroups.find((group) => group.items.some((item) => item.path === path))
  if (activeGroup) openGroups[activeGroup.key] = true
}, { immediate: true })

/** 路由守卫通常已加载权限；这里作为布局直接挂载时的安全兜底。 */
onMounted(() => {
  ensureAccess().catch(() => undefined)
})

function handleLogout() {
  logout()
  router.replace('/login')
}

function navigate(path: string) {
  mobileOpen.value = false
  router.push(path)
}
</script>

<template>
  <div class="admin-shell" :class="{ 'is-collapsed': sidebarCollapsed.value }">
    <div v-if="mobileOpen.value" class="mobile-scrim" @click="mobileOpen.value = false"></div>
    <aside class="sidebar" :class="{ 'is-mobile-open': mobileOpen.value }">
      <div class="brand">
        <div class="brand__seal">燕</div>
        <div class="brand__copy"><strong>燕雀</strong><span>ADMIN CONSOLE</span></div>
        <button class="mobile-close" type="button" aria-label="关闭菜单" @click="mobileOpen.value = false"><X :size="19" /></button>
      </div>

      <nav class="side-nav" aria-label="后台主菜单">
        <p class="side-nav__label">管理中枢</p>

        <div v-if="!accessLoaded" class="nav-loading" aria-label="正在加载菜单">
          <span v-for="index in 3" :key="index"></span>
        </div>

        <template v-else>
          <section
            v-for="group in visibleMenuGroups"
            :key="group.key"
            class="nav-group"
            :class="{ 'nav-group--campus': group.accent === 'campus' }"
          >
            <button
              class="nav-root"
              :class="{ 'active-root': group.items.some((item) => route.path === item.path) }"
              type="button"
              :aria-expanded="Boolean(openGroups[group.key])"
              @click="openGroups[group.key] = !openGroups[group.key]"
            >
              <span class="nav-root__icon"><component :is="group.icon" :size="19" /></span>
              <span class="nav-copy"><strong>{{ group.label }}</strong><small>{{ group.caption }}</small></span>
              <ChevronDown class="nav-chevron" :class="{ rotate: openGroups[group.key] }" :size="16" />
            </button>
            <Transition name="menu-slide">
              <div v-show="openGroups[group.key]" class="nav-children">
                <button
                  v-for="item in group.items"
                  :key="item.path"
                  type="button"
                  :class="{ active: route.path === item.path }"
                  @click="navigate(item.path)"
                >
                  <component :is="item.icon" :size="18" />
                  <span class="nav-copy"><strong>{{ item.label }}</strong><small>{{ item.caption }}</small></span>
                  <i></i>
                </button>
                <div v-if="!group.items.length" class="nav-group-empty">暂无可访问子目录</div>
              </div>
            </Transition>
          </section>

          <div v-if="!visibleMenuGroups.length" class="nav-access-empty">
            <ShieldCheck :size="21" />
            <span><strong>暂无目录权限</strong><small>请联系管理员分配角色</small></span>
          </div>
        </template>
      </nav>

      <div class="sidebar-note">
        <Sparkles :size="18" />
        <div><strong>动态权限目录</strong><span>菜单随当前角色权限实时生成</span></div>
      </div>
      <div class="sidebar-footer">
        <div class="avatar">管</div>
        <div class="sidebar-footer__copy"><strong>当前用户</strong><span>Authenticated</span></div>
        <button type="button" title="退出登录" @click="handleLogout"><LogOut :size="18" /></button>
      </div>
    </aside>

    <main class="main-panel">
      <header class="topbar">
        <div class="topbar__left">
          <button class="mobile-menu" type="button" aria-label="打开菜单" @click="mobileOpen.value = true"><Menu :size="21" /></button>
          <button class="collapse-toggle" type="button" :aria-label="sidebarCollapsed.value ? '展开菜单' : '收起菜单'" @click="sidebarCollapsed.value = !sidebarCollapsed.value">
            <PanelLeftOpen v-if="sidebarCollapsed.value" :size="20" /><PanelLeftClose v-else :size="20" />
          </button>
          <div class="page-identity"><span>{{ pageCaption }}</span><h1>{{ pageTitle }}</h1></div>
        </div>
        <div class="topbar__right">
          <span class="service-dot"></span><span>服务就绪</span><em></em>
          <small>{{ new Date().toLocaleDateString('zh-CN', { month: 'long', day: 'numeric', weekday: 'short' }) }}</small>
        </div>
      </header>
      <div class="page-canvas"><RouterView /></div>
    </main>
  </div>
</template>