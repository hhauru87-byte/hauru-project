<script setup lang="ts">
import { computed, reactive, watch } from 'vue'
import { LoaderCircle, ShieldCheck, UserRoundPlus, X } from 'lucide-vue-next'
import type { SystemRole } from '@/types/system'
import type { SystemUser, UserCreateRequest, UserStatus, UserUpdateRequest } from '@/types/user'

const props = defineProps<{
  open: boolean
  mode: 'create' | 'edit'
  user?: SystemUser | null
  roles: SystemRole[]
  optionsLoading?: boolean
  loading?: boolean
}>()

const emit = defineEmits<{
  close: []
  submit: [payload: UserCreateRequest | UserUpdateRequest]
}>()

interface FormState {
  username: string
  password: string
  nickname: string
  realName: string
  phone: string
  email: string
  unionId: string
  status: UserStatus
  roleIds: number[]
}

const emptyForm = (): FormState => ({
  username: '', password: '', nickname: '', realName: '',
  phone: '', email: '', unionId: '', status: 'ACTIVE', roleIds: [],
})
const form = reactive<FormState>(emptyForm())
const errors = reactive<Record<string, string>>({})
const title = computed(() => props.mode === 'create' ? '新增系统用户' : '编辑用户资料')
const selectedRoleNames = computed(() => props.roles
  .filter((role) => form.roleIds.includes(role.id))
  .map((role) => role.roleName))

/** 每次打开都使用详情接口返回的角色 ID 初始化，避免残留上一次用户的授权。 */
watch(() => [props.open, props.user, props.mode] as const, () => {
  if (!props.open) return
  Object.assign(form, emptyForm(), props.user ? {
    username: props.user.username,
    nickname: props.user.nickname || '',
    realName: props.user.realName || '',
    phone: props.user.phone || '',
    email: props.user.email || '',
    unionId: props.user.unionId || '',
    status: props.user.status,
    roleIds: [...(props.user.roleIds || [])],
  } : {})
  Object.keys(errors).forEach((key) => delete errors[key])
}, { immediate: true })

function validate() {
  Object.keys(errors).forEach((key) => delete errors[key])
  if (!form.username.trim()) errors.username = '请输入登录用户名'
  if (props.mode === 'create' && !form.password.trim()) errors.password = '请输入初始密码'
  if (form.email && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(form.email)) errors.email = '邮箱格式不正确'
  return !Object.keys(errors).length
}

function handleSubmit() {
  if (!validate()) return
  const payload: UserCreateRequest | UserUpdateRequest = {
    username: form.username.trim(),
    nickname: form.nickname.trim(),
    realName: form.realName.trim(),
    phone: form.phone.trim(),
    email: form.email.trim(),
    unionId: form.unionId.trim(),
    status: form.status,
    // 提交完整角色集合，空数组表示创建无角色用户或清空原角色。
    roleIds: [...form.roleIds],
  }
  if (form.password.trim()) payload.password = form.password
  emit('submit', payload)
}
</script>

<template>
  <Teleport to="body">
    <Transition name="drawer">
      <div v-if="open" class="drawer-mask" @mousedown.self="emit('close')">
        <aside class="drawer-panel" role="dialog" aria-modal="true" :aria-label="title">
          <header class="drawer-header">
            <div class="drawer-header__mark"><UserRoundPlus :size="22" /></div>
            <div><p class="eyebrow">USER PROFILE</p><h2>{{ title }}</h2></div>
            <button class="icon-button drawer-header__close" type="button" aria-label="关闭" @click="emit('close')"><X :size="20" /></button>
          </header>

          <form class="drawer-form" @submit.prevent="handleSubmit">
            <section>
              <div class="form-section-title"><span>01</span><h3>身份凭证</h3></div>
              <div class="field-grid">
                <label class="field field--full">
                  <span>登录用户名 <b>*</b></span>
                  <input v-model="form.username" autocomplete="off" placeholder="例如：lingzhou" :class="{ 'is-error': errors.username }" />
                  <small v-if="errors.username" class="field-error">{{ errors.username }}</small>
                </label>
                <label class="field field--full">
                  <span>{{ mode === 'create' ? '初始密码' : '重置密码' }} <b v-if="mode === 'create'">*</b></span>
                  <input v-model="form.password" type="password" autocomplete="new-password" :placeholder="mode === 'create' ? '请输入初始密码' : '不修改请留空'" :class="{ 'is-error': errors.password }" />
                  <small v-if="errors.password" class="field-error">{{ errors.password }}</small>
                </label>
              </div>
            </section>

            <section>
              <div class="form-section-title"><span>02</span><h3>基本资料</h3></div>
              <div class="field-grid">
                <label class="field"><span>昵称</span><input v-model="form.nickname" placeholder="页面展示名称" /></label>
                <label class="field"><span>真实姓名</span><input v-model="form.realName" placeholder="用户真实姓名" /></label>
                <label class="field"><span>手机号</span><input v-model="form.phone" inputmode="tel" placeholder="请输入手机号" /></label>
                <label class="field">
                  <span>邮箱</span><input v-model="form.email" type="email" placeholder="name@example.com" :class="{ 'is-error': errors.email }" />
                  <small v-if="errors.email" class="field-error">{{ errors.email }}</small>
                </label>
                <label class="field field--full"><span>飞书 Union ID</span><input v-model="form.unionId" placeholder="选填，用于关联飞书身份" /></label>
              </div>
            </section>

            <section>
              <div class="form-section-title"><span>03</span><h3>访问角色</h3></div>
              <div class="assignment-summary">
                <div><ShieldCheck :size="18" /><span><strong>已选 {{ form.roleIds.length }} 个角色</strong><small>{{ selectedRoleNames.length ? selectedRoleNames.join('、') : '暂不授予后台权限' }}</small></span></div>
                <em>用户权限由所选角色合并获得</em>
              </div>
              <div v-if="optionsLoading" class="assignment-loading"><LoaderCircle class="spin" :size="18" />正在加载角色…</div>
              <div v-else-if="!roles.length" class="assignment-empty">暂无可选角色，请先到“角色管理”创建角色并绑定权限。</div>
              <div v-else class="assignment-grid role-assignment-grid">
                <label v-for="role in roles" :key="role.id" class="assignment-card" :class="{ selected: form.roleIds.includes(role.id), muted: role.status === 'INACTIVE' }">
                  <input v-model="form.roleIds" type="checkbox" :value="role.id" />
                  <i></i>
                  <span><strong>{{ role.roleName }}</strong><small>{{ role.roleCode }} · {{ role.permissionCount || 0 }} 项权限</small></span>
                  <b>{{ role.status === 'ACTIVE' ? '启用' : '停用' }}</b>
                </label>
              </div>
              <p class="assignment-hint">停用角色可以保留关系，但不会参与后端鉴权；未选择角色的用户只能登录，无法访问受保护接口。</p>
            </section>

            <section>
              <div class="form-section-title"><span>04</span><h3>账号状态</h3></div>
              <div class="status-choice">
                <label :class="{ active: form.status === 'ACTIVE' }"><input v-model="form.status" type="radio" value="ACTIVE" /><i></i><span><strong>正常启用</strong><small>允许登录系统</small></span></label>
                <label :class="{ active: form.status === 'INACTIVE' }"><input v-model="form.status" type="radio" value="INACTIVE" /><i></i><span><strong>暂时停用</strong><small>禁止账号登录</small></span></label>
              </div>
            </section>

            <footer class="drawer-footer">
              <button class="button button--ghost" type="button" :disabled="loading" @click="emit('close')">取消</button>
              <button class="button button--primary" type="submit" :disabled="loading">
                <LoaderCircle v-if="loading" class="spin" :size="17" />
                {{ loading ? '保存中…' : mode === 'create' ? '创建用户' : '保存修改' }}
              </button>
            </footer>
          </form>
        </aside>
      </div>
    </Transition>
  </Teleport>
</template>