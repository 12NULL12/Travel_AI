<template>
  <section class="map-view">
    <header>
      <div><span>高德地图</span><strong>{{ destination }}旅游地图</strong></div>
      <button type="button" @click="$emit('close')">×</button>
    </header>
    <div ref="container" class="map-container" />
    <p v-if="error" class="map-error">{{ error }}</p>
    <footer>当前展示“{{ destination }}”的城市地图，可自由缩放和拖动；后续可单独标记用户选定的酒店或地点。</footer>
  </section>
</template>

<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref } from 'vue'
import { fetchAmapConfig } from '../api/chat'

const props = defineProps<{ destination: string }>()
defineEmits<{ close: [] }>()
const container = ref<HTMLElement | null>(null)
const error = ref('')
let map: any = null

function loadScript(key: string) {
  return new Promise<void>((resolve, reject) => {
    if ((window as any).AMap) return resolve()
    const existing = document.querySelector<HTMLScriptElement>('script[data-amap]')
    if (existing) {
      existing.addEventListener('load', () => resolve(), { once: true })
      existing.addEventListener('error', () => reject(new Error('高德地图加载失败')), { once: true })
      return
    }
    const script = document.createElement('script')
    script.dataset.amap = 'true'
    script.src = `https://webapi.amap.com/maps?v=2.0&key=${encodeURIComponent(key)}&plugin=AMap.DistrictSearch`
    script.onload = () => resolve()
    script.onerror = () => reject(new Error('高德地图加载失败'))
    document.head.appendChild(script)
  })
}

onMounted(async () => {
  try {
    const config = await fetchAmapConfig()
    if (!config.key || config.key.startsWith('请填写')) throw new Error('尚未配置高德 JavaScript API Key')
    ;(window as any)._AMapSecurityConfig = { securityJsCode: config.securityCode }
    await loadScript(config.key)
    const AMap = (window as any).AMap
    map = new AMap.Map(container.value, { zoom: 9, viewMode: '2D' })
    const districtSearch = new AMap.DistrictSearch({ subdistrict: 0, extensions: 'base' })
    districtSearch.search(props.destination, (status: string, result: any) => {
      const district = status === 'complete' ? result?.districtList?.[0] : null
      if (district?.center) map.setZoomAndCenter(9, district.center, false)
      else error.value = `未能定位“${props.destination}”`
    })
  } catch (cause) {
    error.value = cause instanceof Error ? cause.message : '地图加载失败'
  }
})

onBeforeUnmount(() => map?.destroy())
</script>
