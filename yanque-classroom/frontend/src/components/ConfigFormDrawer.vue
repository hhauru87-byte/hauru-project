<script setup lang="ts">
import { computed, reactive, watch } from 'vue'
import { Braces, Save, Sparkles, X } from 'lucide-vue-next'
import type { SystemConfig, ConfigSaveRequest } from '@/types/system'

const props = defineProps<{
  open: boolean
  mode: 'create' | 'edit'
  config: SystemConfig | null
  loading?: boolean
}>()
const emit = defineEmits<{
  close: []
  submit: [payload: ConfigSaveRequest]
}>()

const form = reactive({ configKey: '', configValue: '' })
const errors = reactive({ configKey: '', configValue: '' })
const title = computed(() => props.mode === 'create' ? '新增动态配置' : '编辑动态配置')
const inferredType = computed(() => {
  const value = form.configValue.trim()
  if (value.startsWith('{') || value.startsWith('[')) return 'JSON'
  if (/^(true|false)$/i.test(value)) return 'BOOLEAN'
  if (/^-?\d+(\.\d+)?$/.test(value)) return 'NUMBER'
  return 'TEXT'
})

watch(() => [props.open, props.config, props.mode] as const, () => {
  if (!props.open) return
  form.configKey = props.config?.configKey || ''
  form.configValue = props.config?.configValue || ''
  errors.configKey = ''
  errors.configValue = ''
}, { immediate: true })

/** JSON 配置支持一键格式化，格式错误时保留原文并给出提示。 */
function formatJson() {
  try {
    form.configValue = JSON.stringify(JSON.parse(form.configValue), null, 2)
    errors.configValue = ''
  } catch {
    errors.configValue = '当前内容不是合法 JSON，无法格式化'
  }
}

function validate() {
  errors.configKey = !form.configKey.trim()
    ? '请输入配置 Key'
    : !/^[A-Za-z][A-Za-z0-9._-]*$/.test(form.configKey.trim())
      ? '必须以字母开头，仅支持字母、数字、点、横线和下划线'
      : ''
  errors.configValue = !form.configValue.trim() ? '请输入配置值' : ''
  return !errors.configKey && !errors.configValue
}

function handleSubmit() {
  if (!validate()) return
  emit('submit', {
    configKey: form.configKey.trim(),
    configValue: form.configValue.trim(),
  })
}
</script>

<template>
  <Teleport to="body">
    <Transition name="drawer">
      <div v-if="open" class="drawer-mask" @mousedown.self="emit('close')">
        <aside class="drawer-panel config-drawer" role="dialog" aria-modal="true" :aria-label="title">
          <header class="drawer-header config-drawer__header">
            <div class="drawer-header__mark"><Braces :size="22" /></div>
            <div><p>RUNTIME CONFIGURATION</p><h2>{{ title }}</h2></div>
            <button class="icon-button drawer-header__close" type="button" aria-label="关闭" @click="emit('close')"><X :size="20" /></button>
          </header>

          <form class="drawer-form config-form" @submit.prevent="handleSubmit">
            <div class="config-editor-intro">
              <Sparkles :size="18" />
              <p><strong>保存后立即生效</strong><span>后端会清除该 Key 的本地缓存，不需要重新启动服务。</span></p>
            </div>
            <div class="drawer-form__section"><span>01</span><h3>配置标识</h3><i></i></div>
            <label class="field">
              <span>配置 Key <b>*</b></span>
              <input v-model="form.configKey" :disabled="Boolean(config?.builtIn)" maxlength="100" list="known-config-keys" placeholder="例如：feature.exam.enabled" />
              <datalist id="known-config-keys">
                <option value="tos.upload.expire.seconds" />
                <option value="tos.preview.expire.seconds" />
                <option value="student.tag.options" />
                <option value="teaching.schedule.rule" />
              </datalist>
              <small v-if="errors.configKey" class="field-error">{{ errors.configKey }}</small>
              <small v-else class="field-hint">{{ config?.builtIn ? '内置配置被业务代码引用，Key 不允许修改。' : '建议使用模块.场景.属性的稳定命名方式。' }}</small>
            </label>

            <div class="drawer-form__section"><span>02</span><h3>运行值</h3><i></i></div>
            <div class="config-value-toolbar">
              <span>识别类型 <b :class="`is-${inferredType.toLowerCase()}`">{{ inferredType }}</b></span>
              <button v-if="inferredType === 'JSON'" type="button" @click="formatJson"><Braces :size="15" />格式化 JSON</button>
            </div>
            <label class="field">
              <span>配置值 <b>*</b></span>
              <textarea v-model="form.configValue" class="config-code-editor" maxlength="500" rows="12" spellcheck="false" placeholder="输入文本、数字、布尔值或 JSON"></textarea>
              <small v-if="errors.configValue" class="field-error">{{ errors.configValue }}</small>
              <small v-else class="field-hint">{{ form.configValue.length }}/500 · JSON 会在后端再次校验语法。</small>
            </label>

            <footer class="drawer-footer">
              <button class="button button--ghost" type="button" :disabled="loading" @click="emit('close')">取消</button>
              <button class="button button--primary" type="submit" :disabled="loading"><Save :size="17" />{{ loading ? '保存中…' : '保存配置' }}</button>
            </footer>
          </form>
        </aside>
      </div>
    </Transition>
  </Teleport>
</template>

<style scoped>
.config-drawer { width: min(620px, 100vw); }
.config-drawer__header { background: linear-gradient(135deg, #f5f2e9 0%, #eef7f3 100%); }
.config-editor-intro { display: flex; gap: 12px; padding: 14px 16px; border: 1px solid #cfe5dc; border-radius: 12px; background: #f1f9f6; color: #137460; }
.config-editor-intro p { display: grid; gap: 3px; margin: 0; }
.config-editor-intro span { color: #6e817b; font-size: 12px; }
.config-value-toolbar { display: flex; align-items: center; justify-content: space-between; margin-bottom: 10px; color: #71817c; font-size: 12px; }
.config-value-toolbar b { margin-left: 7px; padding: 4px 8px; border-radius: 999px; background: #e5f3ef; color: #167a66; font-size: 10px; letter-spacing: .08em; }
.config-value-toolbar button { display: inline-flex; align-items: center; gap: 6px; border: 0; background: transparent; color: #16836d; cursor: pointer; font-weight: 700; }
.config-code-editor { min-height: 250px; font-family: 'Cascadia Code', 'JetBrains Mono', Consolas, monospace; font-size: 13px; line-height: 1.65; tab-size: 2; }
</style>
