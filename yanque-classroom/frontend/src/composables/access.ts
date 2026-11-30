import { computed, ref } from 'vue'
import { getCurrentUserAccess } from '@/api/access'
import { adminMenuGroups } from '@/config/adminMenu'

const loaded = ref(false)
const superAdmin = ref(false)
const permissionCodes = ref<Set<string>>(new Set())
let loadingPromise: Promise<void> | null = null

/** 当前用户访问控制状态；全局共享，避免每个页面重复请求。 */
export function useAccessControl() {
  const accessLoaded = computed(() => loaded.value)

  function hasPermission(permissionCode: string) {
    return superAdmin.value || permissionCodes.value.has(permissionCode)
  }

  /**
   * 首次进入后台时读取权限；并发路由和布局请求会复用同一个 Promise。
   */
  async function ensureAccess(force = false) {
    if (loaded.value && !force) return
    if (loadingPromise && !force) return loadingPromise

    loadingPromise = getCurrentUserAccess()
      .then((access) => {
        superAdmin.value = access.superAdmin
        permissionCodes.value = new Set(access.permissionCodes || [])
        loaded.value = true
      })
      .finally(() => {
        loadingPromise = null
      })
    return loadingPromise
  }

  /** 获取用户能够进入的第一个子菜单，供登录跳转和无权限重定向使用。 */
  function firstAccessiblePath() {
    for (const group of adminMenuGroups) {
      const item = group.items.find((candidate) => hasPermission(candidate.permissionCode))
      if (item) return item.path
    }
    return null
  }

  /** 退出登录或切换用户时清空内存权限，防止串用上一账号的菜单。 */
  function resetAccess() {
    loaded.value = false
    superAdmin.value = false
    permissionCodes.value = new Set()
    loadingPromise = null
  }

  return {
    accessLoaded, superAdmin: computed(() => superAdmin.value),
    permissionCodes: computed(() => permissionCodes.value),
    hasPermission, ensureAccess, firstAccessiblePath, resetAccess,
  }
}
