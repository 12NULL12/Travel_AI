<template>
  <article :class="['message-row', message.role]">
    <div :class="['message-bubble', { error: message.error }]">
      <div class="message-label">{{ message.role === 'user' ? '你' : 'AI 旅游规划助手' }}</div>
      <div v-if="displayedContent" class="message-content">{{ displayedContent }}</div>
      <div v-if="externalLinks.length" class="message-links">
        <a v-for="link in externalLinks" :key="link.url" :href="link.url" target="_blank" rel="noopener noreferrer">{{ link.label }}</a>
      </div>
      <div v-if="message.status" class="message-status"><span class="pulse" />{{ message.status }}</div>
      <div v-if="message.role === 'assistant' && metadata.length" class="message-metadata">
        <span v-for="item in metadata" :key="item.label"><strong>{{ item.label }}：</strong>{{ item.value }}</span>
      </div>
    </div>
  </article>
</template>

<script setup lang="ts">
import { computed } from 'vue'

export interface ChatMessageMetadata { source?: string; queryTime?: string }
export interface ChatMessageModel {
  id: number
  role: 'user' | 'assistant'
  content: string
  status?: string
  error?: boolean
  metadata?: ChatMessageMetadata
}

const props = defineProps<{ message: ChatMessageModel }>()
interface ExternalLink { label: string; url: string }

const externalLinks = computed<ExternalLink[]>(() => [...props.message.content.matchAll(/^外部查询\s*[：:]\s*([^|\n]+)\|(https:\/\/[A-Za-z0-9./?&=_~:%+#@!$'()*+,;-]+)/gm)]
  .map((match) => ({ label: match[1].trim(), url: match[2] })))
const displayedContent = computed(() => props.message.content
  .replace(/^外部查询\s*[：:]\s*[^|\n]+\|https:\/\/[A-Za-z0-9./?&=_~:%+#@!$'()*+,;-]+\n?/gm, '')
  .trimEnd())
const metadata = computed(() => {
  const source = props.message.content.match(/数据来源\s*[：:]\s*([^\n\r]+)/)?.[1]?.trim()
  const queryTime = props.message.content.match(/查询时间\s*[：:]\s*([^\n\r]+)/)?.[1]?.trim()
  return [source ? { label: '数据来源', value: source } : null, queryTime ? { label: '查询时间', value: queryTime } : null]
    .filter((item): item is { label: string; value: string } => item !== null)
})
</script>
