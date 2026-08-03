<template>
  <section class="guide-page travel-plan-page">
    <button class="back-button" type="button" @click="$emit('back')">
      ← {{ planId ? "返回计划列表" : "返回对话" }}
    </button>
    <div v-if="loading" class="plan-loading">
      <strong>AI 正在整理最终旅游计划</strong>
      <p>正在根据当前对话汇总目的地、天数、路线、预算和偏好，请稍候。</p>
    </div>
    <p v-else-if="error && !plan" class="guide-state error">{{ error }}</p>
    <form
      v-else-if="plan"
      class="travel-plan-editor"
      @submit.prevent="confirmSave"
    >
      <div class="plan-heading">
        <div>
          <span>{{
            plan.id ? "已入库，可继续修改" : "AI 整理结果，请确认"
          }}</span>
          <h2>{{ plan.title }}</h2>
        </div>
        <span v-if="saved" class="plan-saved">保存成功</span>
      </div>
      <div class="editor-row">
        <label
          >计划标题<input
            v-model.trim="plan.title"
            :disabled="!editable"
            maxlength="100"
            required
        /></label>
        <label
          >目的地<input
            v-model.trim="plan.destination"
            :disabled="!editable"
            maxlength="200"
            required
        /></label>
      </div>
      <label
        >游玩天数<input
          v-model.number="plan.days"
          :disabled="!editable"
          type="number"
          min="1"
          max="365"
          required
      /></label>
      <label
        >计划摘要<textarea
          v-model.trim="plan.summary"
          :disabled="!editable"
          maxlength="500"
          required
        ></textarea>
      </label>
      <label
        >完整旅游计划<textarea
          v-model.trim="plan.content"
          :disabled="!editable"
          class="plan-content-editor"
          maxlength="100000"
          required
        ></textarea>
      </label>
      <section class="plan-items-section">
        <div class="plan-items-title">
          <h3>酒店安排</h3>
          <button v-if="editable" type="button" @click="addHotel">
            添加酒店
          </button>
        </div>
        <p v-if="!plan.hotels.length" class="empty-items">
          当前计划没有明确选择的酒店
        </p>
        <div
          v-for="(item, index) in plan.hotels"
          :key="`h${index}`"
          class="plan-item-grid"
        >
          <input
            v-model="item.hotelName"
            :disabled="!editable"
            placeholder="酒店名称"
          /><input
            v-model="item.location"
            :disabled="!editable"
            placeholder="位置"
          /><input
            v-model="item.checkInDate"
            :disabled="!editable"
            type="date"
          /><input
            v-model="item.checkOutDate"
            :disabled="!editable"
            type="date"
          /><select v-model="item.bookingStatus" :disabled="!editable">
            <option v-for="s in statuses" :key="s.value" :value="s.value">
              {{ s.label }}
            </option></select
          ><button
            v-if="editable"
            type="button"
            @click="plan.hotels.splice(index, 1)"
          >
            删除
          </button>
        </div>
      </section>
      <section class="plan-items-section">
        <div class="plan-items-title">
          <h3>航班安排</h3>
          <button v-if="editable" type="button" @click="addFlight">
            添加航班
          </button>
        </div>
        <p v-if="!plan.flights.length" class="empty-items">
          当前计划没有明确采用的航班
        </p>
        <div
          v-for="(item, index) in plan.flights"
          :key="`f${index}`"
          class="plan-item-grid"
        >
          <input
            v-model="item.flightNumber"
            :disabled="!editable"
            placeholder="航班号"
          /><input
            v-model="item.airlineName"
            :disabled="!editable"
            placeholder="航空公司"
          /><input
            v-model="item.departureAirport"
            :disabled="!editable"
            placeholder="出发机场"
          /><input
            v-model="item.arrivalAirport"
            :disabled="!editable"
            placeholder="到达机场"
          /><input
            v-model="item.departureAt"
            :disabled="!editable"
            type="datetime-local"
          /><input
            v-model="item.arrivalAt"
            :disabled="!editable"
            type="datetime-local"
          /><select v-model="item.bookingStatus" :disabled="!editable">
            <option v-for="s in statuses" :key="s.value" :value="s.value">
              {{ s.label }}
            </option></select
          ><button
            v-if="editable"
            type="button"
            @click="plan.flights.splice(index, 1)"
          >
            删除
          </button>
        </div>
      </section>
      <section class="plan-items-section">
        <div class="plan-items-title">
          <h3>高铁/列车安排</h3>
          <button v-if="editable" type="button" @click="addTrain">
            添加车次
          </button>
        </div>
        <p v-if="!plan.trains.length" class="empty-items">
          当前计划没有明确采用的高铁或列车
        </p>
        <div
          v-for="(item, index) in plan.trains"
          :key="`t${index}`"
          class="plan-item-grid"
        >
          <input
            v-model="item.trainNumber"
            :disabled="!editable"
            placeholder="车次"
          /><input
            v-model="item.departureStation"
            :disabled="!editable"
            placeholder="出发站"
          /><input
            v-model="item.arrivalStation"
            :disabled="!editable"
            placeholder="到达站"
          /><input
            v-model="item.departureAt"
            :disabled="!editable"
            type="datetime-local"
          /><input
            v-model="item.arrivalAt"
            :disabled="!editable"
            type="datetime-local"
          /><input
            v-model="item.seatClass"
            :disabled="!editable"
            placeholder="席别"
          /><select v-model="item.bookingStatus" :disabled="!editable">
            <option v-for="s in statuses" :key="s.value" :value="s.value">
              {{ s.label }}
            </option></select
          ><button
            v-if="editable"
            type="button"
            @click="plan.trains.splice(index, 1)"
          >
            删除
          </button>
        </div>
      </section>
      <p v-if="error" class="form-error">{{ error }}</p>
      <div class="editor-actions">
        <button type="button" :disabled="saving" @click="editable = !editable">
          {{ editable ? "完成修改" : "修改计划" }}
        </button>
        <button class="primary-action" type="submit" :disabled="saving">
          {{ saving ? "保存中…" : "确认生成" }}
        </button>
      </div>
    </form>
  </section>
</template>
<script setup lang="ts">
import { onMounted, ref } from "vue";
import {
  fetchTravelPlan,
  previewTravelPlan,
  saveTravelPlan,
  type BookingStatus,
  type TravelPlan,
} from "../api/travelPlans";
const props = defineProps<{ sessionId?: string; planId?: number }>();
const emit = defineEmits<{ back: []; saved: [TravelPlan] }>();
const plan = ref<TravelPlan>();
const loading = ref(true);
const saving = ref(false);
const editable = ref(false);
const saved = ref(false);
const error = ref("");
const statuses: { value: BookingStatus; label: string }[] = [
  { value: "PLANNED", label: "计划中" },
  { value: "BOOKED", label: "已预订/购票" },
  { value: "COMPLETED", label: "已完成" },
  { value: "CANCELLED", label: "已取消" },
];
function addHotel() {
  plan.value?.hotels.push({
    hotelName: "",
    location: "",
    checkInDate: "",
    checkOutDate: "",
    rooms: 1,
    guests: 1,
    bookingStatus: "PLANNED",
  });
}
function addFlight() {
  plan.value?.flights.push({
    flightNumber: "",
    airlineName: "",
    departureAirport: "",
    arrivalAirport: "",
    departureAt: "",
    arrivalAt: "",
    cabinClass: "",
    bookingStatus: "PLANNED",
  });
}
function addTrain() {
  plan.value?.trains.push({
    trainNumber: "",
    departureStation: "",
    arrivalStation: "",
    departureAt: "",
    arrivalAt: "",
    seatClass: "",
    bookingStatus: "PLANNED",
  });
}
onMounted(async () => {
  try {
    plan.value = props.planId
      ? await fetchTravelPlan(props.planId)
      : await previewTravelPlan(props.sessionId!);
  } catch (e) {
    error.value = e instanceof Error ? e.message : "旅游计划整理失败";
  } finally {
    loading.value = false;
  }
});
async function confirmSave() {
  if (!plan.value || saving.value) return;
  saving.value = true;
  error.value = "";
  saved.value = false;
  try {
    plan.value = await saveTravelPlan(plan.value);
    editable.value = false;
    saved.value = true;
    emit("saved", plan.value);
  } catch (e) {
    error.value = e instanceof Error ? e.message : "旅游计划保存失败";
  } finally {
    saving.value = false;
  }
}
</script>
