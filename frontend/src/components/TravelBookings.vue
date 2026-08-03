<template>
  <section class="booking-page">
    <div class="booking-toolbar">
      <div class="booking-tabs">
        <button
          v-for="x in tabs"
          :key="x.key"
          :class="{ active: tab === x.key }"
          @click="tab = x.key"
        >
          {{ x.label }} {{ count(x.key) }}
        </button>
      </div>
      <button class="primary-action" @click="startCreate">
        添加{{ label }}
      </button>
    </div>
    <p v-if="loading" class="guide-state">正在加载出行信息…</p>
    <p v-else-if="error" class="guide-state error">{{ error }}</p>
    <div v-else class="booking-grid">
      <article v-for="item in visibleItems" :key="item.id" class="booking-card">
        <div class="booking-card-head">
          <span>{{ label }}</span
          ><b>{{
            item.bookingStatus === "COMPLETED" ? "已完成" : "已确认预订"
          }}</b>
        </div>
        <template v-if="tab === 'hotel'"
          ><h3>{{ hotel(item).hotelName }}</h3>
          <p>{{ hotel(item).location }}</p>
          <strong
            >{{ hotel(item).checkInDate }} →
            {{ hotel(item).checkOutDate }}</strong
          ><small
            >{{ hotel(item).rooms }} 间房 · {{ hotel(item).guests }} 人</small
          ></template
        ><template v-else-if="tab === 'flight'"
          ><h3>
            {{ flight(item).flightNumber }} ·
            {{ flight(item).airlineName || "航空公司未填写" }}
          </h3>
          <p>
            {{ flight(item).departureAirport }} →
            {{ flight(item).arrivalAirport }}
          </p>
          <strong
            >{{ formatTime(flight(item).departureAt) }} →
            {{ formatTime(flight(item).arrivalAt) }}</strong
          ><small>{{
            flight(item).cabinClass || "舱位未填写"
          }}</small></template
        ><template v-else
          ><h3>{{ train(item).trainNumber }}</h3>
          <p>
            {{ train(item).departureStation }} →
            {{ train(item).arrivalStation }}
          </p>
          <strong
            >{{ formatTime(train(item).departureAt) }} →
            {{ formatTime(train(item).arrivalAt) }}</strong
          ><small>{{ train(item).seatClass || "席别未填写" }}</small></template
        >
        <div class="booking-actions">
          <button @click="startEdit(item)">编辑</button
          ><button class="danger" @click="remove(item.id)">删除</button>
        </div>
      </article>
      <p v-if="!visibleItems.length" class="booking-empty">
        暂无已确认或历史{{ label }}
      </p>
    </div>
    <div v-if="editing" class="booking-dialog">
      <strong>{{ editId ? "编辑" : "添加" }}{{ label }}</strong>
      <form @submit.prevent="save">
        <template v-if="tab === 'hotel'"
          ><input
            v-model="hotelForm.hotelName"
            required
            placeholder="酒店名称" /><input
            v-model="hotelForm.location"
            required
            placeholder="酒店位置" /><label
            >入住日期<input
              v-model="hotelForm.checkInDate"
              required
              type="date" /></label
          ><label
            >离店日期<input
              v-model="hotelForm.checkOutDate"
              required
              type="date" /></label
          ><label
            >房间数<input
              v-model.number="hotelForm.rooms"
              required
              min="1"
              type="number" /></label
          ><label
            >入住人数<input
              v-model.number="hotelForm.guests"
              required
              min="1"
              type="number" /></label></template
        ><template v-else-if="tab === 'flight'"
          ><input
            v-model="flightForm.flightNumber"
            required
            placeholder="航班号" /><input
            v-model="flightForm.airlineName"
            placeholder="航空公司" /><input
            v-model="flightForm.departureAirport"
            required
            placeholder="出发机场" /><input
            v-model="flightForm.arrivalAirport"
            required
            placeholder="到达机场" /><label
            >起飞时间<input
              v-model="flightForm.departureAt"
              required
              type="datetime-local" /></label
          ><label
            >抵达时间<input
              v-model="flightForm.arrivalAt"
              required
              type="datetime-local" /></label
          ><input
            v-model="flightForm.cabinClass"
            placeholder="舱位" /></template
        ><template v-else
          ><input
            v-model="trainForm.trainNumber"
            required
            placeholder="车次" /><input
            v-model="trainForm.departureStation"
            required
            placeholder="出发站" /><input
            v-model="trainForm.arrivalStation"
            required
            placeholder="到达站" /><label
            >出发时间<input
              v-model="trainForm.departureAt"
              required
              type="datetime-local" /></label
          ><label
            >到达时间<input
              v-model="trainForm.arrivalAt"
              required
              type="datetime-local" /></label
          ><input v-model="trainForm.seatClass" placeholder="席别" /></template
        ><select v-model="status">
          <option value="BOOKED">已确认预订</option>
          <option value="COMPLETED">已完成</option>
        </select>
        <p v-if="formError" class="form-error">{{ formError }}</p>
        <div>
          <button type="button" @click="editing = false">取消</button
          ><button class="primary-action" :disabled="saving">
            {{ saving ? "保存中…" : "保存" }}
          </button>
        </div>
      </form>
    </div>
    <button v-if="editing" class="confirm-backdrop" @click="editing = false" />
  </section>
</template>
<script setup lang="ts">
import { computed, onMounted, reactive, ref } from "vue";
import {
  deleteFlight,
  deleteHotel,
  deleteTrain,
  fetchBookings,
  saveFlight,
  saveHotel,
  saveTrain,
  type BookingOverview,
  type BookingStatus,
  type FlightBooking,
  type HotelBooking,
  type TrainBooking,
} from "../api/travelBookings";
type Tab = "hotel" | "flight" | "train";
type Item = HotelBooking | FlightBooking | TrainBooking;
const tabs: { key: Tab; label: string }[] = [
  { key: "hotel", label: "酒店" },
  { key: "flight", label: "机票" },
  { key: "train", label: "高铁票" },
];
const tab = ref<Tab>("hotel"),
  data = reactive<BookingOverview>({ hotels: [], flights: [], trains: [] }),
  loading = ref(true),
  error = ref(""),
  editing = ref(false),
  editId = ref<number>(),
  saving = ref(false),
  formError = ref(""),
  status = ref<BookingStatus>("BOOKED");
const hotelForm = reactive({
    hotelName: "",
    location: "",
    checkInDate: "",
    checkOutDate: "",
    rooms: 1,
    guests: 1,
  }),
  flightForm = reactive({
    flightNumber: "",
    airlineName: "",
    departureAirport: "",
    arrivalAirport: "",
    departureAt: "",
    arrivalAt: "",
    cabinClass: "",
  }),
  trainForm = reactive({
    trainNumber: "",
    departureStation: "",
    arrivalStation: "",
    departureAt: "",
    arrivalAt: "",
    seatClass: "",
  });
const label = computed(() => tabs.find((x) => x.key === tab.value)!.label),
  visibleItems = computed<Item[]>(() =>
    tab.value === "hotel"
      ? data.hotels
      : tab.value === "flight"
        ? data.flights
        : data.trains,
  );
const count = (x: Tab) =>
  x === "hotel"
    ? data.hotels.length
    : x === "flight"
      ? data.flights.length
      : data.trains.length;
onMounted(async () => {
  try {
    Object.assign(data, await fetchBookings());
  } catch (e) {
    error.value = e instanceof Error ? e.message : "加载失败";
  } finally {
    loading.value = false;
  }
});
const hotel = (x: Item) => x as HotelBooking,
  flight = (x: Item) => x as FlightBooking,
  train = (x: Item) => x as TrainBooking,
  formatTime = (v: string) => v.replace("T", " ").slice(0, 16);
function startCreate() {
  editId.value = undefined;
  status.value = "BOOKED";
  formError.value = "";
  Object.assign(hotelForm, {
    hotelName: "",
    location: "",
    checkInDate: "",
    checkOutDate: "",
    rooms: 1,
    guests: 1,
  });
  Object.assign(flightForm, {
    flightNumber: "",
    airlineName: "",
    departureAirport: "",
    arrivalAirport: "",
    departureAt: "",
    arrivalAt: "",
    cabinClass: "",
  });
  Object.assign(trainForm, {
    trainNumber: "",
    departureStation: "",
    arrivalStation: "",
    departureAt: "",
    arrivalAt: "",
    seatClass: "",
  });
  editing.value = true;
}
function startEdit(x: Item) {
  editId.value = x.id;
  status.value = x.bookingStatus;
  formError.value = "";
  if (tab.value === "hotel") Object.assign(hotelForm, hotel(x));
  else if (tab.value === "flight") Object.assign(flightForm, flight(x));
  else Object.assign(trainForm, train(x));
  editing.value = true;
}
async function save() {
  saving.value = true;
  formError.value = "";
  try {
    if (tab.value === "hotel")
      upsert(
        data.hotels,
        await saveHotel(
          { ...hotelForm, bookingStatus: status.value },
          editId.value,
        ),
      );
    else if (tab.value === "flight")
      upsert(
        data.flights,
        await saveFlight(
          { ...flightForm, bookingStatus: status.value },
          editId.value,
        ),
      );
    else
      upsert(
        data.trains,
        await saveTrain(
          { ...trainForm, bookingStatus: status.value },
          editId.value,
        ),
      );
    editing.value = false;
  } catch (e) {
    formError.value = e instanceof Error ? e.message : "保存失败";
  } finally {
    saving.value = false;
  }
}
function upsert<T extends { id: number }>(list: T[], v: T) {
  const i = list.findIndex((x) => x.id === v.id);
  i < 0 ? list.unshift(v) : list.splice(i, 1, v);
}
async function remove(id: number) {
  if (!confirm(`确认删除这条${label.value}记录？`)) return;
  try {
    if (tab.value === "hotel") {
      await deleteHotel(id);
      data.hotels = data.hotels.filter((x) => x.id !== id);
    } else if (tab.value === "flight") {
      await deleteFlight(id);
      data.flights = data.flights.filter((x) => x.id !== id);
    } else {
      await deleteTrain(id);
      data.trains = data.trains.filter((x) => x.id !== id);
    }
  } catch (e) {
    error.value = e instanceof Error ? e.message : "删除失败";
  }
}
</script>
