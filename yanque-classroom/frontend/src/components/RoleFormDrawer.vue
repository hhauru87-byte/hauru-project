<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue'
import { LoaderCircle, Search, ShieldCheck, ShieldPlus, X } from 'lucide-vue-next'
import type {
  ResourceStatus, RoleCreateRequest, RoleUpdateRequest,
  SystemPermission, SystemRole,
} from '@/types/system'

const props = defineProps<{
  open: boolean
  mode: 'create' | 'edit'
  role?: SystemRole | null
  permissions: SystemPermission[]
  optionsLoading?: boolean
  loading?: boolean
}>()
const emit = defineEmits<{
  close: []
  submit: [payload: RoleCreateRequest | RoleUpdateRequest]
}>()

interface FormState {
  roleCode: string
  roleName: string
  description: string
  status: ResourceStatus
  permissionIds: number[]
}

const emptyForm = (): FormState => ({
  roleCode: '', roleName: '', description: '', status: 'ACTIVE', permissionIds: [],
})
const form = reactive<FormState>(emptyForm())
const errors = reactive<Record<string, string>>({})
const permissionKeyword = ref('')
const title = computed(() => props.mode === 'create' ? '新增系统角色' : '编辑角色资料')
const filteredPermissions = computed(() => {
  const keyword = permissionKeyword.value.trim().toLowerCase()
  if (!keyword) return props.permissions
  return props.permissions.filter((permission) =>
    permission.permissionName.toLowerCase().includes(keyword)
    || permission.permissionCode.toLowerCase().includes(keyword))
})
const enabledVisibleIds = computed(() => filteredPermissions.value
  .filter((permission) => permission.status === 'ACTIVE')
  .map((permission) => permission.id))
const allVisibleSelected = computed(() => enabledVisibleIds.value.length > 0
  && enabledVisibleIds.value.every((id) => form.permissionIds.includes(id)))

/** 每次打开都使用角色详情中的权限集合初始化。 */
watch(() => [props.open, props.role, props.mode] as const, () => {
  if (!props.open) return
  Object.assign(form, emptyForm(), props.role ? {
    roleCode: props.role.roleCode,
    roleName: props.role.roleName,
    description: props.role.description || '',
    status: props.role.status,
    permissionIds: [...(props.role.permissionIds || [])],
  } : {})
  permissionKeyword.value = ''
  Object.keys(errors).forEach((key) => delete errors[key])
}, { immediate: true })

/** 全选只处理当前搜索结果中的启用权限，保留其它已选项。 */
function toggleVisiblePermissions() {
  if (allVisibleSelected.value) {
    form.permissionIds = form.permissionIds.filter((id) => !enabledVisibleIds.value.includes(id))
  } else {
    form.permissionIds = [...new Set([...form.permissionIds, ...enabledVisibleIds.value])]
  }
}

function handleSubmit() {
  Object.keys(errors).forEach((key) => delete errors[key])
  if (!form.roleCode.trim()) errors.roleCode = '请输入角色编码'
  if (!form.roleName.trim()) errors.roleName = '请输入角色名称'
  if (form.roleCode.trim().length > 64) errors.roleCode = '角色编码不能超过 64 个字符'
  if (form.roleName.trim().length > 64) errors.roleName = '角色名称不能超过 64 个字符'
  if (form.description.trim().length > 255) errors.description = '角色描述不能超过 255 个字符'
  if (Object.keys(errors).length) return
  emit('submit', {
    roleCode: form.roleCode.trim(), roleName: form.roleName.trim(),
    description: form.description.trim(), status: form.status,
    // 提交完整权限集合，后端会在事务中替换原关系并清理用户权限缓存。
    permissionIds: [...form.permissionIds],
  })
}
</script>

<template>
  <Teleport to="body">
    <Transition name="drawer">
      <div v-if="open" class="drawer-mask" @mousedown.self="emit('close')">
        <aside class="drawer-panel" role="dialog" aria-modal="true" :aria-label="title">
          <header class="drawer-header">
            <div class="drawer-header__mark"><ShieldPlus :size="22" /></div>
            <div><p class="eyebrow">ROLE PROFILE</p><h2>{{ title }}</h2></div>
            <button class="icon-button drawer-header__close" type="button" aria-label="关闭" @click="emit('close')"><X :size="20" /></button>
          </header>
          <form class="drawer-form" @submit.prevent="handleSubmit">
            <section>
              <div class="form-section-title"><span>01</span><h3>角色标识</h3></div>
              <div class="field-grid">
                <label class="field field--full">
                  <span>角色编码 <b>*</b></span>
                  <input v-model="form.roleCode" maxlength="64" placeholder="例如：CONTENT_ADMIN" :class="{ 'is-error': errors.roleCode }" />
                  <small v-if="errors.roleCode" class="field-error">{{ errors.roleCode }}</small>
                  <small v-else class="field-hint">建议使用大写字母与下划线，编码是程序中的稳定标识。</small>
                </label>
                <label class="field field--full">
                  <span>角色名称 <b>*</b></span>
                  <input v-model="form.roleName" maxlength="64" placeholder="例如：内容管理员" :class="{ 'is-error': errors.roleName }" />
                  <small v-if="errors.roleName" class="field-error">{{ errors.roleName }}</small>
                </label>
              </div>
            </section>
            <section>
              <div class="form-section-title"><span>02</span><h3>角色说明</h3></div>
              <label class="field">
                <span>描述</span>
                <textarea v-model="form.description" maxlength="255" rows="4" placeholder="说明该角色的职责和使用范围"></textarea>
                <small v-if="errors.description" class="field-error">{{ errors.description }}</small>
              </label>
            </section>

            <section>
              <div class="form-section-title"><span>03</span><h3>权限范围</h3></div>
              <div class="assignment-summary">
                <div><ShieldCheck :size="18" /><span><strong>已选 {{ form.permissionIds.length }} 项权限</strong><small>菜单、按钮与 API 权限可以组合授权</small></span></div>
                <button type="button" @click="toggleVisiblePermissions">{{ allVisibleSelected ? '取消当前全选' : '全选当前启用项' }}</button>
              </div>
              <label class="assignment-search"><Search :size="16" /><input v-model="permissionKeyword" placeholder="搜索权限名称或编码" /></label>
              <div v-if="optionsLoading" class="assignment-loading"><LoaderCircle class="spin" :size="18" />正在加载权限…</div>
              <div v-else-if="!filteredPermissions.length" class="assignment-empty">没有匹配的权限，请先在“权限管理”维护权限。</div>
              <div v-else class="assignment-grid permission-assignment-grid">
                <label v-for="permission in filteredPermissions" :key="permission.id" class="assignment-card" :class="{ selected: form.permissionIds.includes(permission.id), muted: permission.status === 'INACTIVE' }">
                  <input v-model="form.permissionIds" type="checkbox" :value="permission.id" />
                  <i></i>
                  <span><strong>{{ permission.permissionName }}</strong><small>{{ permission.permissionCode }}</small></span>
                  <b>{{ permission.permissionType }}</b>
                </label>
              </div>
              <p class="assignment-hint">停用权限即使保留在角色中也不会生效；接口最终仍以 Controller 上的自定义权限注解编码为准。</p>
            </section>

            <section>
              <div class="form-section-title"><span>04</span><h3>角色状态</h3></div>
              <div class="status-choice">
                <label :class="{ active: form.status === 'ACTIVE' }"><input v-model="form.status" type="radio" value="ACTIVE" /><i></i><span><strong>正常启用</strong><small>角色参与鉴权</small></span></label>
                <label :class="{ active: form.status === 'INACTIVE' }"><input v-model="form.status" type="radio" value="INACTIVE" /><i></i><span><strong>暂时停用</strong><small>角色不再生效</small></span></label>
              </div>
            </section>
            <footer class="drawer-footer">
              <button class="button button--ghost" type="button" :disabled="loading" @click="emit('close')">取消</button>
              <button class="button button--primary" type="submit" :disabled="loading"><LoaderCircle v-if="loading" class="spin" :size="17" />{{ loading ? '保存中…' : mode === 'create' ? '创建角色' : '保存修改' }}</button>
            </footer>
          </form>
        </aside>
      </div>
    </Transition>
  </Teleport>
</template>