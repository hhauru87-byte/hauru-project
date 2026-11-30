<script setup lang="ts">
import { computed, reactive, watch } from 'vue'
import { KeyRound, LoaderCircle, X } from 'lucide-vue-next'
import type {
  PermissionCreateRequest, PermissionType, PermissionUpdateRequest,
  ResourceStatus, SystemPermission,
} from '@/types/system'

const props = defineProps<{
  open: boolean
  mode: 'create' | 'edit'
  permission?: SystemPermission | null
  permissionOptions: SystemPermission[]
  loading?: boolean
}>()
const emit = defineEmits<{
  close: []
  submit: [payload: PermissionCreateRequest | PermissionUpdateRequest]
}>()

interface FormState {
  parentId: number
  permissionCode: string
  permissionName: string
  permissionType: PermissionType
  apiPath: string
  sortNum: number
  description: string
  status: ResourceStatus
}

const emptyForm = (): FormState => ({
  parentId: 0, permissionCode: '', permissionName: '', permissionType: 'API',
  apiPath: '', sortNum: 0, description: '', status: 'ACTIVE',
})
const form = reactive<FormState>(emptyForm())
const errors = reactive<Record<string, string>>({})
const title = computed(() => props.mode === 'create' ? '新增系统权限' : '编辑权限资料')

/**
 * 编辑时排除当前权限及其全部后代，避免用户选择后形成循环权限树。
 * 页面显示权限名称，选项值仍然使用后端需要的权限 ID。
 */
const parentOptions = computed(() => {
  const excludedIds = new Set<number>()
  if (props.permission) {
    excludedIds.add(props.permission.id)
    let changed = true
    while (changed) {
      changed = false
      props.permissionOptions.forEach((item) => {
        if (excludedIds.has(item.parentId) && !excludedIds.has(item.id)) {
          excludedIds.add(item.id)
          changed = true
        }
      })
    }
  }
  return props.permissionOptions.filter((item) => !excludedIds.has(item.id))
})

/** 用详情接口的数据初始化表单，保证编辑时字段完整。 */
watch(() => [props.open, props.permission, props.mode] as const, () => {
  if (!props.open) return
  Object.assign(form, emptyForm(), props.permission ? {
    parentId: props.permission.parentId,
    permissionCode: props.permission.permissionCode,
    permissionName: props.permission.permissionName,
    permissionType: props.permission.permissionType,
    apiPath: props.permission.apiPath || '',
    sortNum: props.permission.sortNum,
    description: props.permission.description || '',
    status: props.permission.status,
  } : {})
  Object.keys(errors).forEach((key) => delete errors[key])
}, { immediate: true })

function handleSubmit() {
  Object.keys(errors).forEach((key) => delete errors[key])
  if (!form.permissionCode.trim()) errors.permissionCode = '请输入权限编码'
  if (!form.permissionName.trim()) errors.permissionName = '请输入权限名称'
  if (form.sortNum < 0) errors.sortNum = '排序值不能小于 0'
  if (form.permissionCode.trim().length > 100) errors.permissionCode = '权限编码不能超过 100 个字符'
  if (form.permissionName.trim().length > 100) errors.permissionName = '权限名称不能超过 100 个字符'
  if (Object.keys(errors).length) return
  emit('submit', {
    parentId: Number(form.parentId), permissionCode: form.permissionCode.trim(),
    permissionName: form.permissionName.trim(), permissionType: form.permissionType,
    apiPath: form.apiPath.trim(), sortNum: Number(form.sortNum),
    description: form.description.trim(), status: form.status,
  })
}
</script>

<template>
  <Teleport to="body">
    <Transition name="drawer">
      <div v-if="open" class="drawer-mask" @mousedown.self="emit('close')">
        <aside class="drawer-panel" role="dialog" aria-modal="true" :aria-label="title">
          <header class="drawer-header">
            <div class="drawer-header__mark"><KeyRound :size="22" /></div>
            <div><p class="eyebrow">PERMISSION PROFILE</p><h2>{{ title }}</h2></div>
            <button class="icon-button drawer-header__close" type="button" aria-label="关闭" @click="emit('close')"><X :size="20" /></button>
          </header>
          <form class="drawer-form" @submit.prevent="handleSubmit">
            <section>
              <div class="form-section-title"><span>01</span><h3>权限标识</h3></div>
              <div class="field-grid">
                <label class="field field--full">
                  <span>权限编码 <b>*</b></span>
                  <input v-model="form.permissionCode" maxlength="100" placeholder="例如：system:article:list" :class="{ 'is-error': errors.permissionCode }" />
                  <small v-if="errors.permissionCode" class="field-error">{{ errors.permissionCode }}</small>
                  <small v-else class="field-hint">该编码会写入自定义鉴权注解，请与后端常量保持一致。</small>
                </label>
                <label class="field"><span>权限名称 <b>*</b></span><input v-model="form.permissionName" maxlength="100" placeholder="例如：文章查询" :class="{ 'is-error': errors.permissionName }" /><small v-if="errors.permissionName" class="field-error">{{ errors.permissionName }}</small></label>
                <label class="field"><span>权限类型 <b>*</b></span><select v-model="form.permissionType"><option value="API">API 接口</option><option value="MENU">菜单</option><option value="BUTTON">按钮</option></select></label>
              </div>
            </section>
            <section>
              <div class="form-section-title"><span>02</span><h3>层级与接口</h3></div>
              <div class="field-grid">
                <label class="field">
                  <span>父权限</span>
                  <select v-model.number="form.parentId">
                    <option :value="0">无父级（根权限）</option>
                    <option v-for="item in parentOptions" :key="item.id" :value="item.id">
                      {{ item.permissionName }}（{{ item.permissionCode }}）
                    </option>
                  </select>
                  <small class="field-hint">显示权限名称，保存时自动提交对应的父权限 ID。</small>
                </label>
                <label class="field"><span>同级排序</span><input v-model.number="form.sortNum" type="number" min="0" :class="{ 'is-error': errors.sortNum }" /><small v-if="errors.sortNum" class="field-error">{{ errors.sortNum }}</small></label>
                <label class="field field--full"><span>API 路径备注</span><input v-model="form.apiPath" maxlength="255" placeholder="例如：GET /api/articles" /><small class="field-hint">仅作说明；当前实际鉴权以权限编码和自定义注解为准。</small></label>
              </div>
            </section>
            <section>
              <div class="form-section-title"><span>03</span><h3>说明与状态</h3></div>
              <label class="field"><span>权限说明</span><textarea v-model="form.description" maxlength="255" rows="3" placeholder="说明此权限控制的操作范围"></textarea></label>
              <div class="status-choice form-status-gap">
                <label :class="{ active: form.status === 'ACTIVE' }"><input v-model="form.status" type="radio" value="ACTIVE" /><i></i><span><strong>正常启用</strong><small>参与权限判断</small></span></label>
                <label :class="{ active: form.status === 'INACTIVE' }"><input v-model="form.status" type="radio" value="INACTIVE" /><i></i><span><strong>暂时停用</strong><small>权限不再生效</small></span></label>
              </div>
            </section>
            <footer class="drawer-footer">
              <button class="button button--ghost" type="button" :disabled="loading" @click="emit('close')">取消</button>
              <button class="button button--primary" type="submit" :disabled="loading"><LoaderCircle v-if="loading" class="spin" :size="17" />{{ loading ? '保存中…' : mode === 'create' ? '创建权限' : '保存修改' }}</button>
            </footer>
          </form>
        </aside>
      </div>
    </Transition>
  </Teleport>
</template>
