import { computed, ref } from 'vue'
import { login as loginRequest } from '@/api/user'
import { useAccessControl } from '@/composables/access'

const token = ref(localStorage.getItem('yq_token') || '')

export function useAuth() {
  const { resetAccess } = useAccessControl()
  const isAuthenticated = computed(() => Boolean(token.value))

  async function login(username: string, password: string) {
    resetAccess()
    const result = await loginRequest({ username, password })
    localStorage.setItem('yq_token', result.token)
    localStorage.setItem('yq_sign_secret', result.signSecret)
    token.value = result.token
  }

  function logout() {
    resetAccess()
    localStorage.removeItem('yq_token')
    localStorage.removeItem('yq_sign_secret')
    token.value = ''
  }

  return { isAuthenticated, login, logout }
}
