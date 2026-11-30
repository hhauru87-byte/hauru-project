<script setup>
import { ref } from 'vue'
import { login } from './api'

const emit = defineEmits(['success'])
const username = ref('demo-admin')
const password = ref('123456')
const loading = ref(false)
const error = ref('')

async function submit() {
  if (loading.value) {
    return
  }

  loading.value = true
  error.value = ''

  try {
    const loginUser = await login(username.value, password.value)
    emit('success', loginUser)
  } catch (e) {
    error.value = e.message
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <main class="login-page">
    <section class="login-shell">
      <aside class="login-intro">
        <div class="login-intro-brand">
          <span>B</span>
          <div>
            <b>Bear MCP</b>
            <small>Enterprise Control Plane</small>
          </div>
        </div>

        <div class="login-intro-copy">
          <span class="login-eyebrow">MCP 能力治理平台</span>
          <h1>让企业 AI 能力<br />可管理、可授权、可审计</h1>
          <p>统一管理 Tool、Prompt、Resource、Skill 与 API，建立从能力创作到安全调用的完整治理闭环。</p>
        </div>

        <div class="login-capabilities">
          <span>统一能力目录</span>
          <span>精细权限控制</span>
          <span>全链路调用审计</span>
        </div>
      </aside>

      <div class="login-panel">
        <div class="login-brand">
          <span>B</span>
          <div>
            <b>Bear MCP</b>
            <small>管理控制台</small>
          </div>
        </div>

        <div class="login-copy">
          <span class="login-eyebrow">安全访问</span>
          <h2>欢迎回来</h2>
          <p>使用您的管理账号登录企业 MCP 控制台。</p>
        </div>

        <a-alert
          v-if="error"
          :message="error"
          type="error"
          show-icon
          style="margin-bottom: 16px"
        />

        <a-form layout="vertical" @submit.prevent="submit">
          <a-form-item label="用户名">
            <a-input
              v-model:value="username"
              size="large"
              autocomplete="username"
              placeholder="请输入用户名"
              @pressEnter="submit"
            />
          </a-form-item>

          <a-form-item label="密码">
            <a-input-password
              v-model:value="password"
              size="large"
              autocomplete="current-password"
              placeholder="请输入密码"
              @pressEnter="submit"
            />
          </a-form-item>

          <a-button
            html-type="submit"
            type="primary"
            size="large"
            block
            :loading="loading"
            @click="submit"
          >
            登录管理控制台
          </a-button>

          <p class="login-security-note">账号权限由系统管理员统一分配</p>
        </a-form>
      </div>
    </section>
  </main>
</template>
