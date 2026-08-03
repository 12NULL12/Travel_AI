<template>
  <aside class="sidebar">
    <div class="brand">
      <span class="brand-mark">旅</span>
      <div><strong>旅途智行</strong><small>智能旅行服务平台</small></div>
    </div>
    <nav>
      <p class="nav-label">旅行服务</p>
      <button
        v-for="item in items"
        :key="item.view"
        :class="['nav-item', { active: modelValue === item.view }]"
        type="button"
        @click="$emit('update:modelValue', item.view)"
      >
        <span class="nav-icon">{{ item.icon }}</span
        >{{ item.label }}
      </button>
    </nav>
  </aside>
</template>
<script setup lang="ts">
export type MainView =
  | "chat"
  | "travel-plan"
  | "travel-bookings"
  | "my-travel-plans"
  | "profile-memories"
  | "guide-plaza"
  | "guide-detail"
  | "guide-editor"
  | "favorite-guides"
  | "my-guides";
defineProps<{ modelValue: MainView }>();
defineEmits<{ "update:modelValue": [view: MainView] }>();
const items = [
  { view: "chat" as const, icon: "AI", label: "AI 旅游规划" },
  { view: "travel-bookings" as const, icon: "行", label: "我的机酒" },
  { view: "my-travel-plans" as const, icon: "计", label: "我的旅游计划" },
  { view: "profile-memories" as const, icon: "忆", label: "我的画像" },
  { view: "guide-plaza" as const, icon: "攻", label: "攻略广场" },
];
</script>
