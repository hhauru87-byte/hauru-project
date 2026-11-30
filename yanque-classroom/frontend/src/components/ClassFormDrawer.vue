<script setup lang="ts">
import { computed, reactive, watch } from 'vue'
import { BookOpen, Building2, GraduationCap, LoaderCircle, ShieldCheck, UserRound, X } from 'lucide-vue-next'
import type { ClassOptions, ClassRecord, ClassSaveRequest } from '@/types/class'

const props = defineProps<{
  open: boolean
  mode: 'create' | 'edit'
  record?: ClassRecord | null
  options: ClassOptions
  loading?: boolean
}>()

const emit = defineEmits<{
  close: []
  submit: [payload: ClassSaveRequest]
}>()

const emptyForm = (): ClassSaveRequest => ({ classPeriod: '', campusId: 0, courseId: 0, headTeacherId: 0 })
const form = reactive<ClassSaveRequest>(emptyForm())
const errors = reactive<Record<string, string>>({})
const title = computed(() => props.mode === 'create' ? '创建班级' : '编辑班级档案')

/** 抽屉每次打开都从最新详情初始化，避免上次输入残留。 */
watch(() => [props.open, props.record, props.mode] as const, () => {
  if (!props.open) return
  Object.assign(form, emptyForm(), props.record ? {
    classPeriod: props.record.classPeriod,
    campusId: props.record.campusId,
    courseId: props.record.courseId,
    headTeacherId: props.record.headTeacherId,
  } : {})
  Object.keys(errors).forEach((key) => delete errors[key])
}, { immediate: true })

/** 与后端保持一致的必填校验，真正的角色和关联有效性仍由后端判定。 */
function handleSubmit() {
  Object.keys(errors).forEach((key) => delete errors[key])
  const classPeriod = form.classPeriod.trim()
  if (!classPeriod) errors.classPeriod = '请输入班级期数或班级名称'
  else if (classPeriod.length > 64) errors.classPeriod = '班级期数不能超过 64 个字符'
  if (!form.campusId) errors.campusId = '请选择所属校区'
  if (!form.courseId) errors.courseId = '请选择采用课程'
  if (!form.headTeacherId) errors.headTeacherId = '请选择班主任'
  if (Object.keys(errors).length) return
  emit('submit', { ...form, classPeriod })
}
</script>

<template>
  <Teleport to="body">
    <Transition name="drawer">
      <div v-if="open" class="drawer-mask" @mousedown.self="emit('close')">
        <aside class="drawer-panel class-form-drawer" role="dialog" aria-modal="true" :aria-label="title">
          <header class="drawer-header class-drawer-header">
            <div class="drawer-header__mark"><GraduationCap :size="24" /></div>
            <div><p class="eyebrow">CLASS PROFILE</p><h2>{{ title }}</h2></div>
            <button class="icon-button drawer-header__close" type="button" aria-label="关闭" @click="emit('close')"><X :size="20" /></button>
          </header>

          <form class="drawer-form class-form" @submit.prevent="handleSubmit">
            <section>
              <div class="form-section-title"><span>01</span><h3>班级标识</h3></div>
              <label class="field field--full">
                <span>班级期数 <b>*</b></span>
                <div class="class-input" :class="{ 'is-error': errors.classPeriod }">
                  <ShieldCheck :size="18" />
                  <input v-model="form.classPeriod" maxlength="64" placeholder="例如：Java 2026 第 08 期" />
                </div>
                <small v-if="errors.classPeriod" class="field-error">{{ errors.classPeriod }}</small>
                <small v-else class="field-hint">现有数据允许同名期数，系统以班级 ID 区分。</small>
              </label>
            </section>

            <section>
              <div class="form-section-title"><span>02</span><h3>教学归属</h3></div>
              <div class="class-form-grid">
                <label class="field">
                  <span>所属校区 <b>*</b></span>
                  <div class="class-select" :class="{ 'is-error': errors.campusId }"><Building2 :size="17" /><select v-model.number="form.campusId"><option :value="0">请选择校区</option><option v-for="item in options.campuses" :key="item.id" :value="item.id">{{ item.name }}</option></select></div>
                  <small v-if="errors.campusId" class="field-error">{{ errors.campusId }}</small>
                </label>
                <label class="field">
                  <span>采用课程 <b>*</b></span>
                  <div class="class-select" :class="{ 'is-error': errors.courseId }"><BookOpen :size="17" /><select v-model.number="form.courseId"><option :value="0">请选择课程</option><option v-for="item in options.courses" :key="item.id" :value="item.id">{{ item.name }} · {{ item.extra === 'OFFLINE' ? '线下' : '线上' }}</option></select></div>
                  <small v-if="errors.courseId" class="field-error">{{ errors.courseId }}</small>
                </label>
              </div>
              <p v-if="mode === 'edit' && record?.scheduleCount" class="class-guard-note"><ShieldCheck :size="16" />该班级已有课表，后端会禁止直接更换课程；请先处理课表再修改。</p>
            </section>

            <section>
              <div class="form-section-title"><span>03</span><h3>班主任</h3></div>
              <label class="field field--full">
                <span>班主任账号 <b>*</b></span>
                <div class="class-select" :class="{ 'is-error': errors.headTeacherId }"><UserRound :size="17" /><select v-model.number="form.headTeacherId"><option :value="0">请选择班主任</option><option v-for="item in options.headTeachers" :key="item.id" :value="item.id">{{ item.name }}{{ item.extra ? ` · ${item.extra}` : '' }}</option></select></div>
                <small v-if="errors.headTeacherId" class="field-error">{{ errors.headTeacherId }}</small>
                <small v-else class="field-hint">这里只展示启用且拥有 HEAD_TEACHER 角色的用户。</small>
              </label>
            </section>

            <footer class="drawer-footer">
              <button class="button button--ghost" type="button" :disabled="loading" @click="emit('close')">取消</button>
              <button class="button button--primary class-primary" type="submit" :disabled="loading"><LoaderCircle v-if="loading" class="spin" :size="17" />{{ loading ? '保存中…' : mode === 'create' ? '创建班级' : '保存修改' }}</button>
            </footer>
          </form>
        </aside>
      </div>
    </Transition>
  </Teleport>
</template>
