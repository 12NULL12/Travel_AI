<template>
  <section class="plan-list-page">
    <div class="plan-list-toolbar">
      <div>
        <strong>已入库旅游计划</strong><span>共 {{ plans.length }} 份</span>
      </div>
      <button type="button" @click="load">刷新</button>
    </div>
    <p v-if="loading" class="guide-state">正在加载旅游计划…</p>
    <p v-else-if="error" class="guide-state error">{{ error }}</p>
    <div v-else class="plan-card-grid">
      <article v-for="plan in plans" :key="plan.id" class="plan-manage-card">
        <div class="plan-manage-head">
          <span>{{ plan.destination }} · {{ plan.days }} 天</span
          ><small>更新于 {{ formatTime(plan.updatedAt) }}</small>
        </div>
        <h2>{{ plan.title }}</h2>
        <p>{{ plan.summary }}</p>
        <div class="plan-assets">
          <span>酒店 {{ plan.hotelCount }}</span
          ><span>机票 {{ plan.flightCount }}</span
          ><span>高铁 {{ plan.trainCount }}</span>
        </div>
        <div class="plan-manage-actions">
          <button type="button" @click="$emit('edit', plan.id)">
            查看与修改</button
          ><button class="danger" type="button" @click="askDelete(plan)">
            删除
          </button>
        </div>
      </article>
      <p v-if="!plans.length" class="booking-empty">
        暂无已入库旅游计划，可在 AI 旅游规划的功能菜单中生成。
      </p>
    </div>
    <div v-if="deleting" class="confirm-dialog" role="dialog" aria-modal="true">
      <strong>确认删除这份旅游计划？</strong>
      <p>
        “{{
          deleting.title
        }}”以及该计划关联的酒店、机票和高铁信息将被删除，此操作无法撤销。
      </p>
      <p v-if="deleteError" class="error">{{ deleteError }}</p>
      <div>
        <button type="button" @click="deleting = undefined">取消</button
        ><button
          class="danger-solid"
          type="button"
          :disabled="deletingNow"
          @click="confirmDelete"
        >
          {{ deletingNow ? "删除中…" : "确认删除" }}
        </button>
      </div>
    </div>
    <button
      v-if="deleting"
      class="confirm-backdrop"
      type="button"
      @click="deleting = undefined"
    />
  </section>
</template>
<script setup lang="ts">
import { onMounted, ref } from "vue";
import {
  deleteTravelPlan,
  fetchTravelPlans,
  type TravelPlanSummary,
} from "../api/travelPlans";
defineEmits<{ edit: [id: number] }>();
const plans = ref<TravelPlanSummary[]>([]),
  loading = ref(true),
  error = ref(""),
  deleting = ref<TravelPlanSummary>(),
  deletingNow = ref(false),
  deleteError = ref("");
onMounted(load);
async function load() {
  loading.value = true;
  error.value = "";
  try {
    plans.value = await fetchTravelPlans();
  } catch (e) {
    error.value = e instanceof Error ? e.message : "旅游计划加载失败";
  } finally {
    loading.value = false;
  }
}
function formatTime(v: string) {
  return v?.replace("T", " ").slice(0, 16);
}
function askDelete(v: TravelPlanSummary) {
  deleting.value = v;
  deleteError.value = "";
}
async function confirmDelete() {
  if (!deleting.value || deletingNow.value) return;
  deletingNow.value = true;
  try {
    await deleteTravelPlan(deleting.value.id);
    plans.value = plans.value.filter((x) => x.id !== deleting.value!.id);
    deleting.value = undefined;
  } catch (e) {
    deleteError.value = e instanceof Error ? e.message : "旅游计划删除失败";
  } finally {
    deletingNow.value = false;
  }
}
</script>
