<template>
  <div class="composer">
    <textarea
      v-model="value"
      :disabled="disabled"
      rows="1"
      placeholder="描述你的旅行需求，例如出发地、目的地、天数、预算和偏好"
      @keydown="onKeydown"
    />
    <button type="button" :disabled="disabled || !value.trim()" @click="submit">发送</button>
  </div>
  <p class="composer-tip">按 Enter 发送，Shift + Enter 换行</p>
</template>

<script setup lang="ts">
import { ref } from 'vue'

const props = defineProps<{ disabled: boolean }>()
const emit = defineEmits<{ send: [message: string] }>()
const value = ref('')

function submit() {
  const message = value.value.trim()
  if (!message || props.disabled) return
  value.value = ''
  emit('send', message)
}

function onKeydown(event: KeyboardEvent) {
  if (event.key === 'Enter' && !event.shiftKey) {
    event.preventDefault()
    submit()
  }
}
</script>
