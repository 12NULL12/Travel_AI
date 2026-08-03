<template>
  <section class="profile-page">
    <div class="profile-toolbar">
      <div><strong>长期用户画像</strong><span>默认管理有效画像，共 {{ total }} 条</span></div>
      <button class="primary-action" type="button" @click="startCreate">新增画像</button>
    </div>

    <form class="profile-search-panel" @submit.prevent="runSemanticSearch">
      <div>
        <strong>语义检索测试</strong>
        <span>独立测试关键词与向量融合召回，结果会显示 fusedScore</span>
      </div>
      <input v-model="searchQuery" placeholder="例如：我喜欢慢节奏的美食旅行" />
      <button class="primary-action" type="submit" :disabled="searching || !searchQuery.trim()">
        {{ searching ? "检索中…" : "混合检索" }}
      </button>
      <button v-if="searchMode" type="button" @click="clearSearch">清除检索</button>
    </form>

    <form v-if="!searchMode" class="profile-filters" @submit.prevent="applyFilters">
      <select v-model="filters.category">
        <option value="">全部分类</option>
        <option v-for="item in categories" :key="item.value" :value="item.value">{{ item.label }}</option>
      </select>
      <select v-model="filters.key">
        <option value="">全部画像键</option>
        <option v-for="key in allowedKeys" :key="key.value" :value="key.value">{{ key.label }}</option>
      </select>
      <input v-model="filters.keyword" placeholder="关键词 / 值 / 证据" />
      <button class="primary-action" type="submit">筛选</button>
      <button type="button" @click="refresh">刷新</button>
    </form>

    <div v-if="searchMode" class="profile-result-heading">
      <div><strong>混合检索结果</strong><span>查询：“{{ activeSearchQuery }}”，共 {{ searchItems.length }} 条</span></div>
      <button type="button" @click="clearSearch">返回管理列表</button>
    </div>

    <p v-if="loading || searching" class="guide-state">{{ searching ? "正在执行混合检索…" : "正在加载用户画像…" }}</p>
    <p v-else-if="error" class="guide-state error">{{ error }}</p>
    <template v-else>
      <div class="profile-card-grid">
        <article v-for="item in displayedItems" :key="item.memory.id" class="profile-card">
          <div class="profile-card-head">
            <span>{{ categoryName(item.memory.category) }}</span>
            <div>
              <b v-if="item.score !== undefined">fusedScore {{ formatScore(item.score) }}</b>
              <b :class="['profile-status', item.memory.status.toLowerCase()]">{{ item.memory.status }}</b>
            </div>
          </div>
          <h2>{{ keyName(item.memory.key) }}</h2>
          <p class="profile-value">{{ item.memory.value }}</p>
          <div class="profile-details">
            <span>置信度 <strong>{{ formatConfidence(item.memory.confidence) }}</strong></span>
            <span>来源 <strong>{{ sourceName(item.memory.sourceType) }}</strong></span>
            <span>更新 <strong>{{ formatTime(item.memory.updatedAt) }}</strong></span>
          </div>
          <div v-if="item.memory.keywords?.length" class="guide-tags">
            <span v-for="keyword in item.memory.keywords" :key="keyword">{{ keyword }}</span>
          </div>
          <p class="profile-evidence"><strong>证据</strong>{{ item.memory.evidence || "无" }}</p>
          <div class="profile-card-actions">
            <button type="button" @click="startEdit(item.memory)">编辑</button>
            <button class="danger" type="button" @click="askDelete(item.memory)">删除</button>
          </div>
        </article>
      </div>
      <p v-if="displayedItems.length === 0" class="booking-empty">
        {{ searchMode ? "本次混合检索没有召回画像。" : "暂无用户画像，可手动新增或从聊天对话中提取。" }}
      </p>
    </template>

    <div v-if="!searchMode && !loading && !error && total > 0" class="guide-pagination">
      <button type="button" :disabled="page <= 1" @click="changePage(page - 1)">上一页</button>
      <span>第 {{ page }} / {{ totalPages }} 页</span>
      <button type="button" :disabled="page >= totalPages" @click="changePage(page + 1)">下一页</button>
    </div>

    <p v-if="success" class="profile-success">{{ success }}</p>

    <div v-if="editing" class="profile-dialog" role="dialog" aria-modal="true">
      <strong>{{ editing.id ? "编辑画像" : "新增画像" }}</strong>
      <form @submit.prevent="save">
        <label>分类<select v-model="form.category" required><option v-for="item in categories" :key="item.value" :value="item.value">{{ item.label }}</option></select></label>
        <label>画像键<select v-model="form.key" required><option v-for="key in allowedKeys" :key="key.value" :value="key.value">{{ key.label }}</option></select></label>
        <label class="profile-wide">画像值<textarea v-model="form.value" maxlength="500" required /></label>
        <label class="profile-wide">关键词（逗号分隔）<input v-model="form.keywords" placeholder="美食, 慢节奏" /></label>
        <label>置信度（0-1）<input v-model.number="form.confidence" type="number" min="0" max="1" step="0.01" required /></label>
        <label class="profile-wide">证据<textarea v-model="form.evidence" maxlength="1000" /></label>
        <p v-if="formError" class="form-error">{{ formError }}</p>
        <div class="profile-dialog-actions">
          <button type="button" :disabled="saving" @click="closeEditor">取消</button>
          <button class="primary-action" type="submit" :disabled="saving">{{ saving ? "保存中…" : "保存" }}</button>
        </div>
      </form>
    </div>
    <button v-if="editing" class="confirm-backdrop" type="button" aria-label="关闭画像表单" @click="closeEditor" />

    <div v-if="deleting" class="confirm-dialog" role="dialog" aria-modal="true">
      <strong>确认删除这条用户画像？</strong>
      <p>“{{ keyName(deleting.key) }}：{{ deleting.value }}”将被永久删除，此操作无法撤销。</p>
      <p v-if="deleteError" class="error">{{ deleteError }}</p>
      <div><button type="button" @click="deleting = undefined">取消</button><button class="danger-solid" type="button" :disabled="deletingNow" @click="confirmDelete">{{ deletingNow ? "删除中…" : "确认删除" }}</button></div>
    </div>
    <button v-if="deleting" class="confirm-backdrop" type="button" aria-label="取消删除" @click="deleting = undefined" />
  </section>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from "vue";
import {
  createProfileMemory,
  deleteProfileMemory,
  fetchProfileMemories,
  searchProfileMemories,
  updateProfileMemory,
  type ProfileCategory,
  type ProfileMemory,
  type ProfileMemorySaveRequest,
  type ProfileMemorySearchItem,
} from "../api/profileMemories";

const categories: { value: ProfileCategory; label: string }[] = [
  { value: "FACT", label: "事实" },
  { value: "PREFERENCE", label: "偏好" },
  { value: "BEHAVIOR", label: "行为" },
  { value: "CONSTRAINT", label: "约束" },
];
const allowedKeys = [
  { value: "home_city", label: "常住城市（单值）" },
  { value: "language", label: "语言偏好（单值）" },
  { value: "travel_style", label: "旅行风格（单值）" },
  { value: "transport", label: "交通偏好（可多条）" },
  { value: "accommodation", label: "住宿偏好（可多条）" },
  { value: "food", label: "饮食偏好（可多条）" },
  { value: "budget", label: "预算偏好（单值）" },
  { value: "pace", label: "行程节奏（单值）" },
  { value: "companions", label: "同行偏好（可多条）" },
  { value: "interests", label: "兴趣爱好（可多条）" },
  { value: "avoid", label: "避雷事项（可多条）" },
  { value: "accessibility", label: "无障碍需求（可多条）" },
  { value: "booking", label: "预订偏好（单值）" },
  { value: "seat", label: "座位偏好（单值）" },
];
const filters = reactive<{ category: "" | ProfileCategory; key: string; keyword: string }>({ category: "", key: "", keyword: "" });
const memories = ref<ProfileMemory[]>([]);
const searchItems = ref<ProfileMemorySearchItem[]>([]);
const page = ref(1);
const size = 12;
const total = ref(0);
const loading = ref(true);
const searching = ref(false);
const error = ref("");
const success = ref("");
const searchQuery = ref("");
const activeSearchQuery = ref("");
const searchMode = ref(false);
const editing = ref<ProfileMemory | { id?: undefined }>();
const saving = ref(false);
const formError = ref("");
const deleting = ref<ProfileMemory>();
const deletingNow = ref(false);
const deleteError = ref("");
const form = reactive({ category: "PREFERENCE" as ProfileCategory, key: "travel_style", value: "", keywords: "", confidence: 1, evidence: "" });
const totalPages = computed(() => Math.max(1, Math.ceil(total.value / size)));
const displayedItems = computed(() => searchMode.value
  ? searchItems.value.map((item) => ({ memory: item.memory, score: item.fusedScore }))
  : memories.value.map((memory) => ({ memory, score: undefined as number | undefined })));

onMounted(load);
async function load() {
  loading.value = true; error.value = "";
  try {
    const result = await fetchProfileMemories({ category: filters.category || undefined, key: filters.key, keyword: filters.keyword, page: page.value, size });
    memories.value = result.items; total.value = result.total; page.value = result.page;
  } catch (e) { error.value = e instanceof Error ? e.message : "用户画像加载失败"; }
  finally { loading.value = false; }
}
function applyFilters() { page.value = 1; void load(); }
function refresh() { success.value = ""; void load(); }
function changePage(value: number) { page.value = value; void load(); }
async function runSemanticSearch() {
  const q = searchQuery.value.trim(); if (!q || searching.value) return;
  searching.value = true; searchMode.value = true; activeSearchQuery.value = q; error.value = ""; success.value = "";
  try { searchItems.value = await searchProfileMemories(q, 20); }
  catch (e) { error.value = e instanceof Error ? e.message : "画像混合检索失败"; }
  finally { searching.value = false; }
}
function clearSearch() { searchMode.value = false; searchItems.value = []; activeSearchQuery.value = ""; searchQuery.value = ""; error.value = ""; void load(); }
function startCreate() { Object.assign(form, { category: "PREFERENCE", key: "travel_style", value: "", keywords: "", confidence: 1, evidence: "" }); editing.value = {}; formError.value = ""; }
function startEdit(memory: ProfileMemory) { Object.assign(form, { category: memory.category, key: memory.key, value: memory.value, keywords: (memory.keywords || []).join(", "), confidence: memory.confidence, evidence: memory.evidence || "" }); editing.value = memory; formError.value = ""; }
function closeEditor() { if (!saving.value) editing.value = undefined; }
async function save() {
  if (!editing.value || saving.value) return;
  const keywords = form.keywords.split(/[,，]/).map((x) => x.trim()).filter(Boolean);
  if (!form.value.trim()) { formError.value = "请输入画像值"; return; }
  if (keywords.length > 20) { formError.value = "关键词最多 20 个"; return; }
  const request: ProfileMemorySaveRequest = { category: form.category, key: form.key, value: form.value.trim(), keywords, confidence: form.confidence, evidence: form.evidence.trim() };
  saving.value = true; formError.value = "";
  try {
    if (editing.value.id) await updateProfileMemory(editing.value.id, request); else await createProfileMemory(request);
    success.value = editing.value.id ? "画像修改成功" : "画像新增成功"; editing.value = undefined; await load();
  } catch (e) { formError.value = e instanceof Error ? e.message : "画像保存失败"; }
  finally { saving.value = false; }
}
function askDelete(memory: ProfileMemory) { deleting.value = memory; deleteError.value = ""; }
async function confirmDelete() {
  if (!deleting.value || deletingNow.value) return; deletingNow.value = true;
  try { await deleteProfileMemory(deleting.value.id); deleting.value = undefined; success.value = "画像删除成功"; if (!searchMode.value && memories.value.length === 1 && page.value > 1) page.value--; if (searchMode.value) await runSemanticSearch(); else await load(); }
  catch (e) { deleteError.value = e instanceof Error ? e.message : "画像删除失败"; }
  finally { deletingNow.value = false; }
}
function categoryName(value: ProfileCategory) { return categories.find((item) => item.value === value)?.label || value; }
function keyName(value: string) { return allowedKeys.find((item) => item.value === value)?.label.replace(/（(?:单值|可多条)）$/, "") || value; }
function sourceName(value: string) { return value === "MANUAL" ? "手动维护" : value === "CONVERSATION" ? "对话提取" : value; }
function formatConfidence(value: number) { return `${Math.round(value * 100)}%`; }
function formatScore(value: number) { return value.toFixed(4); }
function formatTime(value: string) { const date = new Date(value); return Number.isNaN(date.getTime()) ? value : date.toLocaleString("zh-CN", { hour12: false }); }
</script>
