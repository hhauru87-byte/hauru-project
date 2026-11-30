import { reactive } from 'vue'

export type ToastTone = 'success' | 'error' | 'info'
export interface ToastItem { id: number; message: string; tone: ToastTone }

const items = reactive<ToastItem[]>([])
let seed = 0

export function useToast() {
  function remove(id: number) {
    const index = items.findIndex((item) => item.id === id)
    if (index >= 0) items.splice(index, 1)
  }

  function show(message: string, tone: ToastTone = 'info') {
    const id = ++seed
    items.push({ id, message, tone })
    window.setTimeout(() => remove(id), 3200)
  }

  return { items, show, remove }
}
