<template>
  <main class="auth-page">
    <section class="auth-intro">
      <span class="auth-brand">TRAVEL AI</span>
      <h1>把下一次出发，<br />变成清晰的计划。</h1>
      <p>登录后，你的旅行对话、路线灵感和历史方案都会安全地保存在专属空间。</p>
    </section>
    <section class="auth-card">
      <div class="auth-tabs">
        <button type="button" :class="{ active: mode === 'login' }" @click="setMode('login')">登录</button>
        <button type="button" :class="{ active: mode === 'register' }" @click="setMode('register')">注册</button>
      </div>
      <div class="auth-heading">
        <span>{{ mode === 'login' ? '欢迎回来' : '开启旅程' }}</span>
        <h2>{{ mode === 'login' ? '登录你的账户' : '创建一个新账户' }}</h2>
      </div>
      <form @submit.prevent="submit">
        <label v-if="mode === 'register'">显示名称（选填）<input v-model.trim="displayName" maxlength="50" autocomplete="name" placeholder="旅行者" /></label>
        <label>用户名<input v-model.trim="username" maxlength="32" autocomplete="username" placeholder="3-32位字母、数字或下划线" /></label>
        <label>密码<input v-model="password" type="password" maxlength="72" :autocomplete="mode === 'login' ? 'current-password' : 'new-password'" placeholder="至少8个字符" /></label>
        <p v-if="error" class="auth-error">{{ error }}</p>
        <button class="auth-submit" type="submit" :disabled="loading">{{ loading ? '请稍候…' : mode === 'login' ? '登录' : '注册并登录' }}</button>
      </form>
    </section>
  </main>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { login, register, type AuthUser } from '../api/auth'

const emit = defineEmits<{ authenticated: [user: AuthUser] }>()
const mode = ref<'login' | 'register'>('login')
const username = ref('')
const password = ref('')
const displayName = ref('')
const loading = ref(false)
const error = ref('')

function setMode(value: 'login' | 'register') {
  mode.value = value
  error.value = ''
}

async function submit() {
  error.value = ''
  if (!/^[A-Za-z0-9_]{3,32}$/.test(username.value)) {
    error.value = '用户名须为3到32位字母、数字或下划线'
    return
  }
  if (password.value.length < 8 || password.value.length > 72) {
    error.value = '密码须为8到72个字符'
    return
  }
  loading.value = true
  try {
    const user = mode.value === 'login'
      ? await login(username.value, password.value)
      : await register(username.value, password.value, displayName.value)
    emit('authenticated', user)
  } catch (cause) {
    error.value = cause instanceof Error ? cause.message : '请求失败，请稍后重试'
  } finally {
    loading.value = false
  }
}
</script>
