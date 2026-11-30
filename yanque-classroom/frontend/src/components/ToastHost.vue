<script setup lang="ts">
import { CircleCheck, CircleX, Info, X } from 'lucide-vue-next'
import { useToast } from '@/composables/toast'

const { items, remove } = useToast()
</script>

<template>
  <Teleport to="body">
    <div class="toast-stack" aria-live="polite">
      <TransitionGroup name="toast">
        <div v-for="item in items" :key="item.id" class="toast" :class="`toast--${item.tone}`">
          <CircleCheck v-if="item.tone === 'success'" :size="18" />
          <CircleX v-else-if="item.tone === 'error'" :size="18" />
          <Info v-else :size="18" />
          <span>{{ item.message }}</span>
          <button type="button" aria-label="关闭通知" @click="remove(item.id)"><X :size="15" /></button>
        </div>
      </TransitionGroup>
    </div>
  </Teleport>
</template>
