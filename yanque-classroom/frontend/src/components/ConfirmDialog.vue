<script setup lang="ts">
import { AlertTriangle, X } from 'lucide-vue-next'

defineProps<{
  open: boolean
  title: string
  description: string
  loading?: boolean
}>()

const emit = defineEmits<{
  confirm: []
  cancel: []
}>()
</script>

<template>
  <Teleport to="body">
    <Transition name="fade">
      <div v-if="open" class="dialog-mask" @mousedown.self="emit('cancel')">
        <div class="confirm-card" role="alertdialog" aria-modal="true" :aria-label="title">
          <button class="icon-button confirm-card__close" type="button" aria-label="关闭" @click="emit('cancel')">
            <X :size="18" />
          </button>
          <div class="confirm-card__icon"><AlertTriangle :size="24" /></div>
          <p class="eyebrow">DANGER ZONE</p>
          <h3>{{ title }}</h3>
          <p class="confirm-card__description">{{ description }}</p>
          <div class="confirm-card__actions">
            <button class="button button--ghost" type="button" :disabled="loading" @click="emit('cancel')">取消</button>
            <button class="button button--danger" type="button" :disabled="loading" @click="emit('confirm')">
              {{ loading ? '删除中…' : '确认删除' }}
            </button>
          </div>
        </div>
      </div>
    </Transition>
  </Teleport>
</template>
