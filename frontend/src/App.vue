<template>
  <div v-if="authLoading" class="auth-loading">正在检查登录状态…</div>
  <AuthView v-else-if="!currentUser" @authenticated="handleAuthenticated" />
  <div v-else class="app-shell">
    <AppSidebar v-model="sidebarView" />

    <main class="main-panel">
      <header class="topbar">
        <div>
          <p class="eyebrow">{{ viewEyebrow }}</p>
          <h1>{{ viewTitle }}</h1>
        </div>
        <div class="topbar-actions">
          <span class="current-user">{{ currentUser.displayName }}</span>
          <button
            class="logout-button"
            type="button"
            :disabled="logoutLoading"
            @click="handleLogout"
          >
            {{ logoutLoading ? "退出中…" : "退出登录" }}
          </button>
          <button
            v-if="currentView === 'chat'"
            class="right-menu-toggle"
            type="button"
            :aria-expanded="rightMenuOpen"
            aria-controls="right-function-menu"
            aria-label="切换功能菜单"
            @click="rightMenuOpen = !rightMenuOpen"
          >
            <span />
            <span />
            <span />
          </button>
        </div>
      </header>

      <template v-if="currentView === 'chat'">
        <section ref="messageArea" class="message-area">
          <div class="conversation">
            <section v-if="messages.length === 0" class="welcome-card">
              <span class="welcome-kicker">专属旅行灵感</span>
              <h2>今天想去哪里？</h2>
              <p>
                告诉我目的地、游玩天数、预算和兴趣偏好，路线与行程专家会协同生成专属方案。
              </p>
              <div class="examples">
                <button
                  v-for="example in examples"
                  :key="example.title"
                  type="button"
                  @click="send(example.query)"
                >
                  <strong>{{ example.title }}</strong>
                  <span>{{ example.description }}</span>
                </button>
              </div>
            </section>

            <ChatMessage
              v-for="message in messages"
              :key="message.id"
              :message="message"
            />
          </div>
        </section>

        <footer class="composer-area">
          <ChatComposer :disabled="sending" @send="send" />
        </footer>
      </template>
      <GuidePlaza
        v-else-if="currentView === 'guide-plaza'"
        @view="openGuide"
        @favorites="navigate('favorite-guides')"
        @mine="navigate('my-guides')"
        @create="createGuide"
      />
      <TravelPlanWorkflow
        v-else-if="currentView === 'travel-plan'"
        :key="editingPlanId || sessionId"
        :session-id="editingPlanId ? undefined : sessionId"
        :plan-id="editingPlanId"
        @back="currentView = editingPlanId ? 'my-travel-plans' : 'chat'"
        @saved="handlePlanSaved"
      />
      <TravelBookings v-else-if="currentView === 'travel-bookings'" />
      <TravelPlanList
        v-else-if="currentView === 'my-travel-plans'"
        @edit="editTravelPlan"
      />
      <ProfileMemoryPage v-else-if="currentView === 'profile-memories'" />
      <GuideDetail
        v-else-if="currentView === 'guide-detail' && selectedGuideId"
        :key="selectedGuideId"
        :id="selectedGuideId"
        @back="currentView = previousGuideView"
        @edit="editGuide"
      />
      <GuideEditor
        v-else-if="currentView === 'guide-editor'"
        :key="editingGuideId || 0"
        :id="editingGuideId"
        @back="currentView = previousGuideView"
        @saved="openGuide"
      />
      <GuideList
        v-else-if="currentView === 'favorite-guides'"
        key="favorites"
        mode="favorites"
        @view="openGuide"
        @edit="editGuide"
        @create="createGuide"
      />
      <GuideList
        v-else-if="currentView === 'my-guides'"
        key="mine"
        mode="mine"
        @view="openGuide"
        @edit="editGuide"
        @create="createGuide"
      />
    </main>

    <aside
      v-if="currentView === 'chat'"
      id="right-function-menu"
      :class="['right-function-menu', { open: rightMenuOpen }]"
      aria-label="功能菜单"
    >
      <div class="right-menu-header">
        <div>
          <span>快捷入口</span>
          <strong>功能菜单</strong>
        </div>
        <button
          type="button"
          aria-label="收起功能菜单"
          @click="rightMenuOpen = false"
        >
          ×
        </button>
      </div>
      <nav class="right-menu-actions" aria-label="任务功能">
        <button type="button" :disabled="sending" @click="newConversation">
          <span>＋</span>
          <div>
            <strong>新建任务</strong><small>开始一个新的旅行任务</small>
          </div>
        </button>
        <button type="button" @click="openHistory">
          <span>⌑</span>
          <div>
            <strong>历史任务</strong><small>查看并继续之前的任务</small>
          </div>
        </button>
        <button
          type="button"
          :disabled="sending || messages.length === 0"
          @click="openTravelPlan"
        >
          <span>计</span>
          <div>
            <strong>生成旅游计划</strong><small>由 AI 整理对话并确认入库</small>
          </div>
        </button>
        <button
          type="button"
          :disabled="sending || messages.length === 0 || extractingProfile"
          @click="extractCurrentProfile"
        >
          <span>忆</span>
          <div>
            <strong>{{ extractingProfile ? "正在提取画像…" : "提取并保存画像" }}</strong>
            <small>从当前对话提取长期偏好</small>
          </div>
        </button>
        <button type="button" :disabled="mapLoading" @click="openMap">
          <span>⌖</span>
          <div>
            <strong>查看地图</strong><small>根据当前对话展示旅游地图</small>
          </div>
        </button>
        <div v-if="profileExtractionMessage" :class="['profile-extract-feedback', { error: profileExtractionError }]">
          <span>{{ profileExtractionMessage }}</span>
          <button v-if="profileExtractionResult && !profileExtractionError" type="button" @click="openProfileMemories">查看我的画像</button>
        </div>
      </nav>
    </aside>
    <button
      v-if="currentView === 'chat' && rightMenuOpen"
      class="right-menu-backdrop"
      type="button"
      aria-label="关闭功能菜单"
      @click="rightMenuOpen = false"
    />

    <section v-if="historyOpen" class="history-dialog" aria-label="历史对话">
      <div class="history-dialog-header">
        <div><span>对话记录</span><strong>历史对话</strong></div>
        <div>
          <button type="button" @click="loadSessions">刷新</button
          ><button
            type="button"
            aria-label="关闭历史对话"
            @click="historyOpen = false"
          >
            ×
          </button>
        </div>
      </div>
      <div class="history-list">
        <p v-if="historyLoading" class="history-state">正在加载…</p>
        <p v-else-if="historyError" class="history-state error">
          {{ historyError }}
        </p>
        <p v-else-if="sessions.length === 0" class="history-state">
          暂无历史对话
        </p>
        <article
          v-for="session in sessions"
          v-else
          :key="session.id"
          :class="['history-item', { active: session.id === sessionId }]"
        >
          <button
            class="history-open"
            type="button"
            @click="openSession(session.id)"
          >
            <strong>{{ session.title }}</strong
            ><small>{{ formatSessionTime(session.updatedAt) }}</small>
          </button>
          <div class="history-item-actions">
            <button type="button" @click="startRename(session)">重命名</button>
            <button class="danger" type="button" @click="askDelete(session)">
              删除
            </button>
          </div>
        </article>
      </div>
    </section>
    <button
      v-if="historyOpen"
      class="dialog-backdrop"
      type="button"
      aria-label="关闭历史对话"
      @click="historyOpen = false"
    />

    <div
      v-if="renamingSession"
      class="confirm-dialog"
      role="dialog"
      aria-modal="true"
      aria-label="重命名对话"
    >
      <strong>重命名对话</strong>
      <input
        v-model="renameTitle"
        maxlength="100"
        @keyup.enter="confirmRename"
      />
      <p v-if="actionError">{{ actionError }}</p>
      <div>
        <button type="button" @click="renamingSession = null">取消</button
        ><button class="primary" type="button" @click="confirmRename">
          保存
        </button>
      </div>
    </div>
    <div
      v-if="deletingSession"
      class="confirm-dialog"
      role="dialog"
      aria-modal="true"
      aria-label="删除对话确认"
    >
      <strong>确认删除这个对话？</strong>
      <p>
        “{{ deletingSession.title }}”及其全部消息将被永久删除，此操作无法撤销。
      </p>
      <p v-if="actionError" class="error">{{ actionError }}</p>
      <div>
        <button type="button" @click="deletingSession = null">取消</button
        ><button class="danger-solid" type="button" @click="confirmDelete">
          确认删除
        </button>
      </div>
    </div>
    <button
      v-if="renamingSession || deletingSession"
      class="confirm-backdrop"
      type="button"
      aria-label="取消操作"
      @click="closeActionDialog"
    />

    <div
      v-if="mapChoices.length > 1"
      class="confirm-dialog"
      role="dialog"
      aria-modal="true"
      aria-label="选择地图地点"
    >
      <strong>想查看哪个地方的旅游地图？</strong>
      <p>当前对话涉及多个旅游目的地，请选择一个地点。</p>
      <div class="map-choice-list">
        <button
          v-for="place in mapChoices"
          :key="place"
          type="button"
          @click="showMap(place)"
        >
          {{ place }}
        </button>
      </div>
      <div><button type="button" @click="mapChoices = []">取消</button></div>
    </div>
    <div
      v-if="mapError"
      class="confirm-dialog"
      role="dialog"
      aria-modal="true"
      aria-label="地图提示"
    >
      <strong>暂时无法展示地图</strong>
      <p>{{ mapError }}</p>
      <div>
        <button class="primary" type="button" @click="mapError = ''">
          知道了
        </button>
      </div>
    </div>
    <button
      v-if="mapChoices.length > 1 || mapError"
      class="confirm-backdrop"
      type="button"
      aria-label="关闭地图提示"
      @click="closeMapPrompt"
    />
    <TravelMap
      v-if="mapDestination"
      :key="mapDestination"
      :destination="mapDestination"
      @close="mapDestination = ''"
    />
    <button
      v-if="mapDestination"
      class="map-backdrop"
      type="button"
      aria-label="关闭地图"
      @click="mapDestination = ''"
    />
    <div
      v-if="travelReminder"
      class="travel-reminder-dialog"
      role="dialog"
      aria-modal="true"
      aria-label="近期出行提醒"
    >
      <div class="travel-reminder-head">
        <div>
          <span>近期出行提醒</span>
          <h2>别忘了即将开始的行程</h2>
        </div>
        <button
          type="button"
          aria-label="关闭提醒"
          @click="travelReminder = null"
        >
          ×
        </button>
      </div>
      <div class="travel-reminder-list">
        <article v-for="x in travelReminder.hotels" :key="`h${x.id}`">
          <b>酒店</b>
          <div>
            <strong>{{ x.hotelName }}</strong
            ><span
              >{{ x.location }} · {{ x.checkInDate }} 入住，{{
                x.checkOutDate
              }}
              离店</span
            >
          </div>
        </article>
        <article v-for="x in travelReminder.flights" :key="`f${x.id}`">
          <b>机票</b>
          <div>
            <strong
              >{{ x.flightNumber }} · {{ x.departureAirport }} →
              {{ x.arrivalAirport }}</strong
            ><span>{{ formatReminderTime(x.departureAt) }} 起飞</span>
          </div>
        </article>
        <article v-for="x in travelReminder.trains" :key="`t${x.id}`">
          <b>高铁</b>
          <div>
            <strong
              >{{ x.trainNumber }} · {{ x.departureStation }} →
              {{ x.arrivalStation }}</strong
            ><span>{{ formatReminderTime(x.departureAt) }} 出发</span>
          </div>
        </article>
      </div>
      <div class="travel-reminder-actions">
        <button type="button" @click="travelReminder = null">知道了</button
        ><button
          class="primary-action"
          type="button"
          @click="openReminderBookings"
        >
          查看我的机酒
        </button>
      </div>
    </div>
    <button
      v-if="travelReminder"
      class="confirm-backdrop"
      type="button"
      aria-label="关闭出行提醒"
      @click="travelReminder = null"
    />
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onMounted, reactive, ref } from "vue";
import { fetchCurrentUser, logout, type AuthUser } from "./api/auth";
import {
  claimTravelReminder,
  type ReminderResponse,
} from "./api/travelReminders";
import {
  deleteChatSession,
  fetchChatMessages,
  fetchChatSessions,
  fetchMapContext,
  renameChatSession,
  streamChat,
  type ChatSessionSummary,
} from "./api/chat";
import AppSidebar, { type MainView } from "./components/AppSidebar.vue";
import GuidePlaza from "./components/GuidePlaza.vue";
import GuideDetail from "./components/GuideDetail.vue";
import GuideEditor from "./components/GuideEditor.vue";
import GuideList from "./components/GuideList.vue";
import AuthView from "./components/AuthView.vue";
import ChatComposer from "./components/ChatComposer.vue";
import ChatMessage, {
  type ChatMessageModel,
} from "./components/ChatMessage.vue";
import TravelMap from "./components/TravelMap.vue";
import TravelPlanWorkflow from "./components/TravelPlanWorkflow.vue";
import TravelBookings from "./components/TravelBookings.vue";
import TravelPlanList from "./components/TravelPlanList.vue";
import ProfileMemoryPage from "./components/ProfileMemoryPage.vue";
import {
  extractProfileMemories,
  type ProfileExtractionResult,
} from "./api/profileMemories";

const examples = [
  {
    title: "上海到杭州",
    description: "2 日人文美食之旅",
    query:
      "我想从上海去杭州玩2天，帮我规划交通和行程，预算1500元，喜欢人文和美食",
  },
  {
    title: "北京到天津",
    description: "跨城交通方案对比",
    query: "从北京到天津怎么去最方便？给出交通方案和耗时",
  },
  {
    title: "成都亲子游",
    description: "3 日美食与熊猫之旅",
    query: "帮我做一份成都3日游行程，喜欢美食和大熊猫，带小孩",
  },
  {
    title: "云南经典线",
    description: "昆明、大理、丽江 5 日游",
    query: "规划一个5天的云南之旅：昆明-大理-丽江，含跨城交通和每日行程",
  },
];

const currentView = ref<MainView>("chat");
const previousGuideView = ref<MainView>("guide-plaza");
const selectedGuideId = ref<number>();
const editingGuideId = ref<number>();
const editingPlanId = ref<number>();
const viewTitle = computed(
  () =>
    ({
      chat: "AI 旅游规划",
      "travel-plan": editingPlanId.value ? "修改旅游计划" : "确认旅游计划",
      "travel-bookings": "我的机酒",
      "my-travel-plans": "我的旅游计划",
      "profile-memories": "我的画像",
      "guide-plaza": "攻略广场",
      "guide-detail": "攻略详情",
      "guide-editor": editingGuideId.value ? "编辑攻略" : "发布攻略",
      "favorite-guides": "我的收藏",
      "my-guides": "我的攻略",
    })[currentView.value],
);
const viewEyebrow = computed(() =>
  currentView.value === "chat" || currentView.value === "travel-plan"
    ? "智能旅行助手"
    : currentView.value === "travel-bookings" ||
        currentView.value === "my-travel-plans"
      ? "旅行资产"
      : currentView.value === "profile-memories"
        ? "长期记忆"
        : "旅行攻略",
);
const sidebarView = computed<MainView>({
  get: () =>
    currentView.value === "travel-plan"
      ? editingPlanId.value
        ? "my-travel-plans"
        : "chat"
      : currentView.value === "guide-detail"
        ? previousGuideView.value
        : currentView.value === "guide-editor"
          ? "my-guides"
          : currentView.value,
  set: navigate,
});
const authLoading = ref(true);
const currentUser = ref<AuthUser | null>(null);
const travelReminder = ref<ReminderResponse | null>(null);
const logoutLoading = ref(false);
const rightMenuOpen = ref(false);
const historyOpen = ref(false);
const historyLoading = ref(false);
const historyError = ref("");
const sessions = ref<ChatSessionSummary[]>([]);
const renamingSession = ref<ChatSessionSummary | null>(null);
const deletingSession = ref<ChatSessionSummary | null>(null);
const renameTitle = ref("");
const actionError = ref("");
const mapLoading = ref(false);
const extractingProfile = ref(false);
const profileExtractionResult = ref<ProfileExtractionResult | null>(null);
const profileExtractionMessage = ref("");
const profileExtractionError = ref(false);
const mapChoices = ref<string[]>([]);
const mapDestination = ref("");
const mapError = ref("");
const sending = ref(false);
const messages = ref<ChatMessageModel[]>([]);
const messageArea = ref<HTMLElement | null>(null);
const sessionId = ref(createSessionId());
let nextMessageId = 1;

onMounted(async () => {
  try {
    currentUser.value = await fetchCurrentUser();
  } catch {
    currentUser.value = null;
  } finally {
    authLoading.value = false;
  }
  if (currentUser.value) await loadTravelReminder();
});

async function loadTravelReminder() {
  try {
    const value = await claimTravelReminder();
    travelReminder.value = value.show ? value : null;
  } catch {
    travelReminder.value = null;
  }
}
function handleAuthenticated(user: AuthUser) {
  currentUser.value = user;
  void loadTravelReminder();
}
function formatReminderTime(value: string) {
  return value.replace("T", " ").slice(0, 16);
}
function openReminderBookings() {
  travelReminder.value = null;
  navigate("travel-bookings");
}
function navigate(view: MainView) {
  if (view !== "travel-plan") editingPlanId.value = undefined;
  currentView.value = view;
  rightMenuOpen.value = false;
}
function editTravelPlan(id: number) {
  editingPlanId.value = id;
  currentView.value = "travel-plan";
}
function handlePlanSaved() {
  if (editingPlanId.value) currentView.value = "my-travel-plans";
}
function openGuide(id: number) {
  if (
    currentView.value !== "guide-detail" &&
    currentView.value !== "guide-editor"
  )
    previousGuideView.value = currentView.value;
  selectedGuideId.value = id;
  currentView.value = "guide-detail";
}
function editGuide(id: number) {
  if (
    currentView.value !== "guide-detail" &&
    currentView.value !== "guide-editor"
  )
    previousGuideView.value = currentView.value;
  editingGuideId.value = id;
  currentView.value = "guide-editor";
}
function createGuide() {
  previousGuideView.value = "my-guides";
  editingGuideId.value = undefined;
  currentView.value = "guide-editor";
}

function clearChatState() {
  sessionId.value = createSessionId();
  messages.value = [];
  sessions.value = [];
  nextMessageId = 1;
  sending.value = false;
  rightMenuOpen.value = false;
  historyOpen.value = false;
  historyLoading.value = false;
  historyError.value = "";
  renamingSession.value = null;
  deletingSession.value = null;
  renameTitle.value = "";
  actionError.value = "";
  mapLoading.value = false;
  extractingProfile.value = false;
  profileExtractionResult.value = null;
  profileExtractionMessage.value = "";
  profileExtractionError.value = false;
  mapChoices.value = [];
  mapDestination.value = "";
  mapError.value = "";
  currentView.value = "chat";
  selectedGuideId.value = undefined;
  editingGuideId.value = undefined;
}

async function handleLogout() {
  if (logoutLoading.value) return;
  logoutLoading.value = true;
  try {
    await logout();
    clearChatState();
    currentUser.value = null;
  } finally {
    logoutLoading.value = false;
  }
}

function createSessionId() {
  return `sess-${Date.now()}-${Math.random().toString(36).slice(2, 8)}`;
}

function openTravelPlan() {
  if (sending.value || messages.value.length === 0) return;
  rightMenuOpen.value = false;
  currentView.value = "travel-plan";
}

async function extractCurrentProfile() {
  if (sending.value || messages.value.length === 0 || extractingProfile.value) return;
  extractingProfile.value = true;
  profileExtractionResult.value = null;
  profileExtractionMessage.value = "";
  profileExtractionError.value = false;
  try {
    const result = await extractProfileMemories(sessionId.value);
    profileExtractionResult.value = result;
    profileExtractionMessage.value = result.accepted > 0
      ? `已保存 ${result.accepted} 条，忽略 ${result.rejected} 条`
      : `没有可保存的画像，已忽略 ${result.rejected} 条候选`;
  } catch (error) {
    profileExtractionError.value = true;
    profileExtractionMessage.value = error instanceof Error ? error.message : "对话画像提取失败";
  } finally {
    extractingProfile.value = false;
  }
}

function openProfileMemories() {
  navigate("profile-memories");
}

function newConversation() {
  currentView.value = "chat";
  if (sending.value) return;
  sessionId.value = createSessionId();
  messages.value = [];
  nextMessageId = 1;
  profileExtractionResult.value = null;
  profileExtractionMessage.value = "";
  profileExtractionError.value = false;
  historyOpen.value = false;
  rightMenuOpen.value = false;
}

async function openHistory() {
  currentView.value = "chat";
  rightMenuOpen.value = false;
  historyOpen.value = true;
  await loadSessions();
}

async function openMap() {
  currentView.value = "chat";
  rightMenuOpen.value = false;
  if (messages.value.length === 0) {
    mapError.value = "当前对话还没有旅游内容，请先告诉 AI 助手你想去哪里游玩。";
    return;
  }
  mapLoading.value = true;
  mapError.value = "";
  try {
    const result = await fetchMapContext(sessionId.value);
    if (result.destinations.length === 0) {
      mapError.value =
        "AI 助手无法从当前对话中确定旅游目的地，请先明确告诉助手你想去哪里游玩。";
    } else if (result.destinations.length === 1) {
      showMap(result.destinations[0]);
    } else {
      mapChoices.value = result.destinations;
    }
  } catch (error) {
    mapError.value =
      error instanceof Error ? error.message : "旅游目的地识别失败";
  } finally {
    mapLoading.value = false;
  }
}

function showMap(destination: string) {
  mapChoices.value = [];
  mapDestination.value = destination;
}

function closeMapPrompt() {
  mapChoices.value = [];
  mapError.value = "";
}

function startRename(session: ChatSessionSummary) {
  actionError.value = "";
  renameTitle.value = session.title;
  renamingSession.value = session;
}

function askDelete(session: ChatSessionSummary) {
  actionError.value = "";
  deletingSession.value = session;
}

function closeActionDialog() {
  renamingSession.value = null;
  deletingSession.value = null;
  actionError.value = "";
}

async function confirmRename() {
  const session = renamingSession.value;
  const title = renameTitle.value.trim();
  if (!session || !title) {
    actionError.value = "请输入对话名称";
    return;
  }
  try {
    await renameChatSession(session.id, title);
    session.title = title;
    renamingSession.value = null;
  } catch (error) {
    actionError.value = error instanceof Error ? error.message : "重命名失败";
  }
}

async function confirmDelete() {
  const session = deletingSession.value;
  if (!session) return;
  try {
    await deleteChatSession(session.id);
    sessions.value = sessions.value.filter((item) => item.id !== session.id);
    if (session.id === sessionId.value) newConversation();
    deletingSession.value = null;
  } catch (error) {
    actionError.value = error instanceof Error ? error.message : "删除会话失败";
  }
}

async function loadSessions() {
  historyLoading.value = true;
  historyError.value = "";
  try {
    sessions.value = await fetchChatSessions();
  } catch (error) {
    historyError.value =
      error instanceof Error ? error.message : "历史会话加载失败";
  } finally {
    historyLoading.value = false;
  }
}

async function openSession(id: string) {
  if (sending.value) return;
  historyLoading.value = true;
  historyError.value = "";
  try {
    const history = await fetchChatMessages(id);
    sessionId.value = id;
    nextMessageId = 1;
    messages.value = history.map((item) => ({
      id: nextMessageId++,
      role: item.role,
      content: item.content,
    }));
    profileExtractionResult.value = null;
    profileExtractionMessage.value = "";
    profileExtractionError.value = false;
    rightMenuOpen.value = false;
    historyOpen.value = false;
    await scrollToBottom();
  } catch (error) {
    historyError.value =
      error instanceof Error ? error.message : "历史消息加载失败";
  } finally {
    historyLoading.value = false;
  }
}

function formatSessionTime(value: string) {
  const date = new Date(value);
  return Number.isNaN(date.getTime())
    ? value
    : date.toLocaleString("zh-CN", { hour12: false });
}

async function scrollToBottom() {
  await nextTick();
  if (messageArea.value)
    messageArea.value.scrollTop = messageArea.value.scrollHeight;
}

function normalizeStreamText(content: string) {
  return content
    .replace(/\r\n?/g, "\n")
    .replace(/[ \t\u00a0]+\n/g, "\n")
    .replace(/\n{3,}/g, "\n\n");
}

async function send(message: string) {
  if (sending.value || !message.trim()) return;

  messages.value.push({
    id: nextMessageId++,
    role: "user",
    content: message.trim(),
  });
  const assistant = reactive<ChatMessageModel>({
    id: nextMessageId++,
    role: "assistant",
    content: "",
    status: "正在理解你的需求",
  });
  messages.value.push(assistant);
  sending.value = true;
  await scrollToBottom();

  try {
    await streamChat(
      { message: message.trim(), sessionId: sessionId.value },
      (event) => {
        if (event.name === "message")
          assistant.content = normalizeStreamText(
            assistant.content + event.data,
          );
        if (event.name === "status") assistant.status = event.data;
        if (event.name === "error") {
          assistant.error = true;
          assistant.content = event.data;
        }
        void scrollToBottom();
      },
    );
  } catch (error) {
    assistant.error = true;
    assistant.content =
      error instanceof Error ? error.message : "规划服务暂时不可用";
  } finally {
    assistant.status = "";
    sending.value = false;
    await scrollToBottom();
  }
}
</script>
