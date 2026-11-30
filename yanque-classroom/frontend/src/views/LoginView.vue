<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ArrowRight, Eye, EyeOff, Feather, LoaderCircle, LockKeyhole, UserRound } from 'lucide-vue-next'
import { useAuth } from '@/composables/auth'

const router = useRouter()
const { login } = useAuth()
const form = reactive({ username: '', password: '' })
const error = ref('')
const loading = ref(false)
const showPassword = ref(false)

async function handleSubmit() {
  error.value = ''
  if (!form.username.trim() || !form.password) {
    error.value = '请输入用户名和密码'
    return
  }
  loading.value = true
  try {
    await login(form.username.trim(), form.password)
    await router.replace('/system/users')
  } catch (e) {
    error.value = e instanceof Error ? e.message : '登录失败，请稍后重试'
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <main class="login-page">
    <div class="login-grain"></div>
    <section class="login-story">
      <div class="story-orbit story-orbit--one"></div>
      <div class="story-orbit story-orbit--two"></div>
      <div class="story-brand"><span class="story-brand__seal">燕</span><span>燕雀管理台</span></div>
      <div class="story-copy">
        <p class="eyebrow eyebrow--light">YANQUE · ADMINISTRATION</p>
        <h1>秩序有界，<br /><em>万事从容。</em></h1>
        <p>一个为业务秩序而生的管理中枢。人员、角色与权限，在这里清晰归位。</p>
      </div>
      <div class="story-footer"><span>01</span><i></i><p>当前阶段 · 用户管理</p></div>
      <Feather class="story-feather" :size="150" :stroke-width="0.7" />
    </section>

    <section class="login-zone">
      <div class="login-card">
        <div class="login-card__top">
          <span class="mini-seal">雀</span>
          <div><small>WELCOME BACK</small><strong>管理员登录</strong></div>
        </div>
        <p class="login-lead">使用系统账号进入管理后台</p>
        <form @submit.prevent="handleSubmit">
          <label class="login-field">
            <span>用户名</span>
            <div><UserRound :size="18" /><input v-model="form.username" autocomplete="username" placeholder="请输入登录用户名" /></div>
          </label>
          <label class="login-field">
            <span>密码</span>
            <div>
              <LockKeyhole :size="18" />
              <input v-model="form.password" :type="showPassword ? 'text' : 'password'" autocomplete="current-password" placeholder="请输入登录密码" />
              <button type="button" :aria-label="showPassword ? '隐藏密码' : '显示密码'" @click="showPassword = !showPassword">
                <EyeOff v-if="showPassword" :size="18" /><Eye v-else :size="18" />
              </button>
            </div>
          </label>
          <Transition name="fade"><p v-if="error" class="login-error">{{ error }}</p></Transition>
          <button class="login-submit" type="submit" :disabled="loading">
            <span>{{ loading ? '正在验证身份…' : '进入管理台' }}</span>
            <LoaderCircle v-if="loading" class="spin" :size="19" /><ArrowRight v-else :size="19" />
          </button>
        </form>
        <div class="login-hint"><i></i><span>凭证由后端安全验证，登录状态有效期为 7 天</span></div>
      </div>
    </section>
  </main>
</template>
