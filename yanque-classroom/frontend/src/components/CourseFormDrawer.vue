<script setup lang="ts">
import { computed, reactive, watch } from 'vue'
import { BookOpenText, Cloud, FolderOpen, GraduationCap, LoaderCircle, MapPin, X } from 'lucide-vue-next'
import type { Course, CourseCreateRequest, CourseUpdateRequest } from '@/types/course'

const props = defineProps<{
  open: boolean
  mode: 'create' | 'edit'
  course?: Course | null
  loading?: boolean
}>()

const emit = defineEmits<{
  close: []
  submit: [payload: CourseCreateRequest | CourseUpdateRequest]
}>()

interface FormState {
  courseName: string
  courseDays: number
  teachingMode: 'ONLINE' | 'OFFLINE'
  materialPath: string
}

const emptyForm = (): FormState => ({
  courseName: '', courseDays: 1, teachingMode: 'OFFLINE', materialPath: '',
})
const form = reactive<FormState>(emptyForm())
const errors = reactive<Record<string, string>>({})
const title = computed(() => props.mode === 'create' ? '新增课程' : '编辑课程资料')

/** 每次打开时从最新课程详情初始化表单，避免残留上一次输入。 */
watch(() => [props.open, props.course, props.mode] as const, () => {
  if (!props.open) return
  Object.assign(form, emptyForm(), props.course ? {
    courseName: props.course.courseName,
    courseDays: props.course.courseDays,
    teachingMode: props.course.teachingMode,
    materialPath: props.course.materialPath,
  } : {})
  Object.keys(errors).forEach((key) => delete errors[key])
}, { immediate: true })

/** 执行与后端一致的必填和长度校验。 */
function handleSubmit() {
  Object.keys(errors).forEach((key) => delete errors[key])
  const courseName = form.courseName.trim()
  const materialPath = form.materialPath.trim()
  if (!courseName) errors.courseName = '请输入课程名称'
  else if (courseName.length > 128) errors.courseName = '课程名称不能超过 128 个字符'
  if (!Number.isInteger(Number(form.courseDays)) || form.courseDays < 1 || form.courseDays > 3650) {
    errors.courseDays = '计划天数必须是 1–3650 的整数'
  }
  if (!materialPath) errors.materialPath = '请输入课程资料路径'
  else if (materialPath.length > 500) errors.materialPath = '资料路径不能超过 500 个字符'
  if (Object.keys(errors).length) return
  emit('submit', {
    courseName,
    courseDays: Number(form.courseDays),
    teachingMode: form.teachingMode,
    materialPath,
  })
}
</script>

<template>
  <Teleport to="body">
    <Transition name="drawer">
      <div v-if="open" class="drawer-mask" @mousedown.self="emit('close')">
        <aside class="drawer-panel course-form-drawer" role="dialog" aria-modal="true" :aria-label="title">
          <header class="drawer-header course-drawer-header">
            <div class="drawer-header__mark"><GraduationCap :size="24" /></div>
            <div><p class="eyebrow">COURSE PROFILE</p><h2>{{ title }}</h2></div>
            <button class="icon-button drawer-header__close" type="button" aria-label="关闭" @click="emit('close')"><X :size="20" /></button>
          </header>

          <form class="drawer-form course-form" @submit.prevent="handleSubmit">
            <section>
              <div class="form-section-title"><span>01</span><h3>课程标识</h3></div>
              <label class="field field--full">
                <span>课程名称 <b>*</b></span>
                <div class="course-input" :class="{ 'is-error': errors.courseName }">
                  <BookOpenText :size="18" /><input v-model="form.courseName" maxlength="128" placeholder="例如：Java 全栈就业班" />
                </div>
                <small v-if="errors.courseName" class="field-error">{{ errors.courseName }}</small>
              </label>
              <label class="field field--full course-days-field">
                <span>计划课程天数 <b>*</b></span>
                <input v-model.number="form.courseDays" type="number" min="1" max="3650" />
                <small v-if="errors.courseDays" class="field-error">{{ errors.courseDays }}</small>
                <small v-else class="field-hint">这是课程计划周期，不会因增删大纲条目自动改变。</small>
              </label>
            </section>

            <section>
              <div class="form-section-title"><span>02</span><h3>授课方式</h3></div>
              <div class="course-mode-grid">
                <button type="button" :class="{ 'is-active': form.teachingMode === 'OFFLINE' }" @click="form.teachingMode = 'OFFLINE'">
                  <MapPin :size="21" /><span><strong>线下课程</strong><small>按第几天维护课程内容</small></span>
                </button>
                <button type="button" :class="{ 'is-active': form.teachingMode === 'ONLINE' }" @click="form.teachingMode = 'ONLINE'">
                  <Cloud :size="21" /><span><strong>线上课程</strong><small>按阶段维护，不设置天数</small></span>
                </button>
              </div>
              <p v-if="mode === 'edit' && course?.detailCount" class="course-mode-warning">已有课程大纲时，后端会禁止切换授课方式，避免线下天数与线上阶段数据互相覆盖。</p>
            </section>

            <section>
              <div class="form-section-title"><span>03</span><h3>课程资料</h3></div>
              <label class="field field--full">
                <span>资料路径 <b>*</b></span>
                <div class="course-input" :class="{ 'is-error': errors.materialPath }">
                  <FolderOpen :size="18" /><input v-model="form.materialPath" maxlength="500" placeholder="网盘链接、对象存储地址或资料目录" />
                </div>
                <small v-if="errors.materialPath" class="field-error">{{ errors.materialPath }}</small>
              </label>
            </section>

            <footer class="drawer-footer">
              <button class="button button--ghost" type="button" :disabled="loading" @click="emit('close')">取消</button>
              <button class="button button--primary course-primary" type="submit" :disabled="loading">
                <LoaderCircle v-if="loading" class="spin" :size="17" />
                {{ loading ? '保存中…' : mode === 'create' ? '创建课程' : '保存修改' }}
              </button>
            </footer>
          </form>
        </aside>
      </div>
    </Transition>
  </Teleport>
</template>
