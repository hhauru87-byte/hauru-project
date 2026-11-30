<script setup lang="ts">
import { computed, reactive, watch } from 'vue'
import { Building2, LoaderCircle, MapPinned, Phone, UserRound, X } from 'lucide-vue-next'
import type { Campus, CampusCreateRequest, CampusUpdateRequest } from '@/types/campus'

const props = defineProps<{
  open: boolean
  mode: 'create' | 'edit'
  campus?: Campus | null
  loading?: boolean
}>()

const emit = defineEmits<{
  close: []
  submit: [payload: CampusCreateRequest | CampusUpdateRequest]
}>()

interface FormState {
  campusLocation: string
  managerName: string
  managerPhone: string
}

const emptyForm = (): FormState => ({
  campusLocation: '', managerName: '', managerPhone: '',
})
const form = reactive<FormState>(emptyForm())
const errors = reactive<Record<string, string>>({})
const title = computed(() => props.mode === 'create' ? '新增校区' : '编辑校区资料')

/** 每次打开抽屉都从详情重新初始化，避免残留上一次编辑内容。 */
watch(() => [props.open, props.campus, props.mode] as const, () => {
  if (!props.open) return
  Object.assign(form, emptyForm(), props.campus ? {
    campusLocation: props.campus.campusLocation,
    managerName: props.campus.managerName,
    managerPhone: props.campus.managerPhone,
  } : {})
  Object.keys(errors).forEach((key) => delete errors[key])
}, { immediate: true })

/** 前端先做与后端一致的必填、长度和电话字符校验。 */
function handleSubmit() {
  Object.keys(errors).forEach((key) => delete errors[key])
  const campusLocation = form.campusLocation.trim()
  const managerName = form.managerName.trim()
  const managerPhone = form.managerPhone.trim()

  if (!campusLocation) errors.campusLocation = '请输入校区地点'
  else if (campusLocation.length > 255) errors.campusLocation = '校区地点不能超过 255 个字符'

  if (!managerName) errors.managerName = '请输入负责人姓名'
  else if (managerName.length > 64) errors.managerName = '负责人不能超过 64 个字符'

  if (!managerPhone) errors.managerPhone = '请输入负责人电话'
  else if (managerPhone.length > 32) errors.managerPhone = '负责人电话不能超过 32 个字符'
  else if (!/^[0-9+()\-\s]+$/.test(managerPhone)) errors.managerPhone = '电话只能包含数字、空格、+、- 和括号'

  if (Object.keys(errors).length) return
  emit('submit', { campusLocation, managerName, managerPhone })
}
</script>

<template>
  <Teleport to="body">
    <Transition name="drawer">
      <div v-if="open" class="drawer-mask" @mousedown.self="emit('close')">
        <aside class="drawer-panel campus-drawer" role="dialog" aria-modal="true" :aria-label="title">
          <header class="drawer-header campus-drawer__header">
            <div class="drawer-header__mark"><Building2 :size="23" /></div>
            <div><p class="eyebrow">CAMPUS PROFILE</p><h2>{{ title }}</h2></div>
            <button class="icon-button drawer-header__close" type="button" aria-label="关闭" @click="emit('close')"><X :size="20" /></button>
          </header>

          <form class="drawer-form" @submit.prevent="handleSubmit">
            <section>
              <div class="form-section-title"><span>01</span><h3>授课地点</h3></div>
              <label class="field field--full campus-location-field">
                <span>校区地点 <b>*</b></span>
                <div class="campus-input-wrap" :class="{ 'is-error': errors.campusLocation }">
                  <MapPinned :size="18" />
                  <input v-model="form.campusLocation" maxlength="255" placeholder="例如：杭州市余杭区精诚电力科技园" />
                </div>
                <small v-if="errors.campusLocation" class="field-error">{{ errors.campusLocation }}</small>
                <small v-else class="field-hint">填写可以直接用于线下导航和排课识别的详细地点。</small>
              </label>
            </section>

            <section>
              <div class="form-section-title"><span>02</span><h3>校区负责人</h3></div>
              <div class="field-grid">
                <label class="field">
                  <span>负责人姓名 <b>*</b></span>
                  <div class="campus-input-wrap" :class="{ 'is-error': errors.managerName }">
                    <UserRound :size="17" />
                    <input v-model="form.managerName" maxlength="64" placeholder="请输入姓名" />
                  </div>
                  <small v-if="errors.managerName" class="field-error">{{ errors.managerName }}</small>
                </label>
                <label class="field">
                  <span>负责人电话 <b>*</b></span>
                  <div class="campus-input-wrap" :class="{ 'is-error': errors.managerPhone }">
                    <Phone :size="17" />
                    <input v-model="form.managerPhone" maxlength="32" placeholder="手机号或座机" />
                  </div>
                  <small v-if="errors.managerPhone" class="field-error">{{ errors.managerPhone }}</small>
                </label>
              </div>
            </section>

            <section>
              <div class="form-section-title"><span>03</span><h3>维护说明</h3></div>
              <div class="campus-form-note">
                <Building2 :size="20" />
                <p><strong>校区是排课和线下业务的基础资料。</strong><span>已经被班级、值班或宿舍楼使用的校区，后端会阻止直接删除，避免留下失效关联。</span></p>
              </div>
            </section>

            <footer class="drawer-footer">
              <button class="button button--ghost" type="button" :disabled="loading" @click="emit('close')">取消</button>
              <button class="button button--primary" type="submit" :disabled="loading">
                <LoaderCircle v-if="loading" class="spin" :size="17" />
                {{ loading ? '保存中…' : mode === 'create' ? '创建校区' : '保存修改' }}
              </button>
            </footer>
          </form>
        </aside>
      </div>
    </Transition>
  </Teleport>
</template>
