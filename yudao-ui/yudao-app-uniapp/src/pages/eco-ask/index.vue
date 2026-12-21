<template>
  <view class="ask-page">
    <view class="tools">
      <button v-for="tab in tabs" :key="tab.key" :class="{ active: mode === tab.key }"
        :disabled="busy" @click="changeTab(tab.key)">
        <uni-icons :type="tab.icon" :size="16" :color="mode === tab.key ? '#235d42' : '#64766a'" />
        <text>{{ tab.name }}</text>
        <text v-if="tab.key === 'drafts' && drafts.length" class="badge">{{ drafts.length }}</text>
      </button>
      <button class="new" :disabled="busy" @click="newChat"><uni-icons type="plus" :size="17" color="#27664b" />新对话</button>
    </view>
    <view v-if="!online" class="network">
      <uni-icons type="info" size="16" color="#865825" /><text>已离线，可查常见问题。暂存内容不会自动发送。</text>
    </view>
    <view v-else-if="drafts.length && !busy && mode === 'chat' && !loaded" class="draft-notice" @click="changeTab('drafts')">
      <text>本机有 {{ drafts.length }} 条暂存问题，确认后再发送。</text><text>查看 ›</text>
    </view>
    <view v-if="!valid" class="alert">登录信息已变更，请返回首页重新进入。</view>
    <template v-else>
      <view v-if="error" class="alert">
        <text>{{ error }}</text>
        <button v-if="mode === 'history' && online" @click="loadHistory(true)">重试</button>
      </view>
      <scroll-view v-if="mode === 'guide'" scroll-y class="viewport">
        <view class="paper">
          <view class="section-title">常见问题</view>
          <text class="muted">随 App 保存的操作指南，无需联网。</text>
          <input v-model="guideQuery" class="guide-filter" maxlength="80" confirm-type="search" placeholder="搜索操作指南，例如定位、补图" />
          <text v-if="!filteredGuides.length" class="empty">没有匹配的操作指南，请换个关键词。</text>
          <view v-for="item in filteredGuides" :key="item.id" class="guide">
            <button class="list-item" @click="topic = topic === item.id ? '' : item.id">
              <text class="grow">{{ item.title }}</text>
              <uni-icons :type="topic === item.id ? 'up' : 'down'" color="#678375" size="17" />
            </button>
            <view v-if="topic === item.id" class="guide-copy">
              <text selectable>{{ item.text }}</text>
              <text class="small-label">操作指南 · {{ item.category }}</text>
            </view>
          </view>
        </view>
      </scroll-view>
      <scroll-view v-else-if="mode === 'history'" scroll-y class="viewport">
        <view class="paper">
          <view class="section-title">历史对话</view>
          <text class="muted">仅显示当前机构下你自己的对话。</text>
          <text v-if="!online" class="empty">联网后可查看历史对话。</text>
          <template v-else>
            <button v-for="item in history" :key="item.id" class="list-item row" :disabled="busy || loading" @click="readThread(item.id)">
              <view class="grow"><text class="list-title">{{ item.title }}</text><text class="small-label">{{ questionTime(item.updatedAt) }}</text></view>
              <uni-icons type="right" size="17" color="#758a76" />
            </button>
            <text v-if="loading" class="empty">正在读取对话…</text>
            <text v-else-if="!history.length && !error" class="empty">还没有对话，点「新对话」开始提问。</text>
            <button v-else-if="hasMore && !error" class="more" @click="loadHistory(false)">加载更多</button>
          </template>
        </view>
      </scroll-view>
      <scroll-view v-else-if="mode === 'drafts'" scroll-y class="viewport">
        <view class="paper">
          <view class="section-title">暂存问题</view>
          <text class="muted">仅保存在当前账号的这台设备上，联网后请手动发送。</text>
          <text v-if="!drafts.length" class="empty">没有待发送的问题。</text>
          <view v-for="item in drafts" :key="item.question.requestId" class="draft-row">
            <text class="list-title" selectable>{{ item.question.message }}</text>
            <text class="small-label">{{ questionTime(item.savedAt) }} · {{ item.question.threadId ? '追问' : '新提问' }} · {{ item.attempted ? '待核对' : '未发送' }}</text>
            <view class="draft-actions">
              <button class="remove" @click="discard(item)">移除</button>
              <button class="pill" :disabled="loading" @click="resume(item)">查看问题</button>
            </view>
          </view>
        </view>
      </scroll-view>
      <template v-else>
        <scroll-view scroll-y class="viewport" :scroll-into-view="anchor" :scroll-with-animation="false">
          <view class="chat-body">
            <view v-if="!messages.length && !busy && !loading" class="intro">
              <view class="bubble-logo"><uni-icons type="chatbubble" color="#27674a" size="29" /></view>
              <view class="intro-title">想了解什么？</view>
              <text class="muted">向生物 AI 提问，了解动植物、生态环境和监测方法。</text>
              <view v-if="!loaded && !input.trim()" class="examples">
                <button v-for="sample in sampleQuestions" :key="sample" @click="suggest(sample)">
                  <text class="grow">{{ sample }}</text><uni-icons type="arrow-right" size="16" color="#678271" />
                </button>
              </view>
            </view>
            <text v-if="loading" class="empty">正在读取…</text>
            <view v-for="(m, idx) in messages" :id="'eco-turn-' + idx" :key="m.id" class="turn" :class="m.role">
              <text v-if="m.role === 'user'" class="self-text" selectable>{{ m.content }}</text>
              <view v-else class="answer">
                <view class="answer-head">
                  <view class="answer-name"><uni-icons type="chatbubble" size="17" color="#2d694e" />{{ engineName(m.response) }}</view>
                  <button class="copy" @click="copyAnswer(m.content)"><uni-icons type="copy" size="15" color="#647b6a" />复制</button>
                </view>
                <text class="message-text" selectable><text v-for="(part, pos) in answerParts(m.content)" :key="pos" :class="part.style">{{ part.text }}</text></text>
                <button v-if="(m.response?.evidence.length || 0) > 1" class="more-sources" @click="toggleSources(m.id)">
                  {{ allSources === m.id ? '收起检索资料' : '查看 ' + m.response?.evidence.length + ' 条检索资料' }}
                  <uni-icons :type="allSources === m.id ? 'up' : 'down'" size="14" color="#688773" />
                </button>
                <text v-if="m.id === allSources" class="source-note">这是 Ask 检索到的候选资料，请核对与问题是否相关。</text>
                <view v-for="(source, index) in visibleSources(m)" :key="index" class="source">
                  <button class="source-title" @click="toggleSource(m.id, index)">
                    <uni-icons type="paperclip" color="#427355" size="16" />
                    <text class="grow">参考资料 · {{ source.title }}</text>
                    <uni-icons :type="isExpanded(m.id, index) ? 'up' : 'down'" color="#688773" size="14" />
                  </button>
                  <view v-if="isExpanded(m.id, index)" class="excerpt">
                    <text selectable>{{ source.excerpt }}</text>
                  </view>
                </view>
                <text v-if="!m.response?.evidence.length" class="source-note">本条未附参考资料，请核实后使用。</text>
              </view>
            </view>
            <view v-if="busy" class="sending">
              <view class="turn user"><text class="self-text">{{ sending }}</text></view>
              <view class="thinking"><uni-icons type="chatbubble" color="#286149" size="18" />正在查找资料并组织回答…</view>
            </view>
            <view v-if="!busy && !loading && !input.trim() && suggestions.length" class="follow">
              <button class="pill" v-for="item in suggestions" :key="item" @click="suggest(item)">{{ item }}</button>
            </view>
            <view id="eco-chat-end" class="spacer" />
          </view>
        </scroll-view>
        <view class="compose">
          <view v-if="loaded && !busy" class="saved-state">
            <text>{{ loaded.attempted ? '发送结果待核对，请先查看历史，避免重复提问。' : '本机已暂存，确认后再发送。' }}</text>
            <button class="exit-draft" :disabled="busy" @click="newChat">稍后处理</button>
          </view>
          <view class="compose-row">
            <textarea class="editor" v-model="input" :maxlength="questionLimit" :disabled="busy || loading"
              :placeholder="messages.length ? '继续追问…' : '输入你的问题…'" auto-height :show-confirm-bar="false" :cursor-spacing="16" />
            <button class="send" :disabled="busy || loading || !input.trim()" @click="submit()">{{ busy ? '回答中' : !online ? '暂存' : loaded?.attempted ? '重试' : '发送' }}</button>
          </view>
          <text class="footnote">{{ input.length > 800 ? input.length + ' / 1000' : 'AI 回答仅供参考，请核对资料。请勿输入敏感信息。' }}</text>
        </view>
      </template>
    </template>
  </view>
</template>

<script setup lang="ts">
import { computed, nextTick, onMounted, ref, watch } from 'vue'
import { onBackPress, onLoad, onUnload } from '@dcloudio/uni-app'
import { accountScope } from '@/utils/account-scope'
import { useNetworkStatus } from '@/utils/reconnect'
import { answerParts, answeredPair, ecoAskApi, engineName, historyPageSize, makeQuestion, questionLimit, questionTime,
  sampleQuestions, type EcoMessage, type EcoSummary } from '@/api/bio/eco-ask'
import { consumeEcoNavigation, ecoGuides, readEcoDrafts, removeEcoDraft, stashEcoQuestion, type EcoDraft } from '@/utils/eco-drafts'

type Mode = 'chat' | 'guide' | 'drafts' | 'history'
const tabs = [
  { key: 'guide', icon: 'help', name: '常见问题' },
  { key: 'history', icon: 'clock', name: '历史' },
  { key: 'drafts', icon: 'folder', name: '暂存' }
] as const
const online = useNetworkStatus()
const guideQuery = ref('')
const filteredGuides = computed(() => {
  const term = guideQuery.value.trim().toLowerCase()
  return term ? ecoGuides.filter(g => [g.title, g.category, g.text, ...g.match].some(t => t.toLowerCase().includes(term))) : ecoGuides
})
const owner = accountScope()
const valid = computed(() => !!owner && accountScope() === owner)
const mode = ref<Mode>('chat'), topic = ref(''), error = ref(''), input = ref(''), sending = ref('')
const busy = ref(false), loading = ref(false), hasMore = ref(false), anchor = ref('')
const drafts = ref<EcoDraft[]>([]), loaded = ref<EcoDraft>(), messages = ref<EcoMessage[]>([])
const history = ref<EcoSummary[]>([]), threadId = ref<string>(), expanded = ref('')
const allSources = ref('')
function visibleSources(m: EcoMessage) {
  const rows = m.response?.evidence || []
  return rows.length === 1 || m.id === allSources.value ? rows : []
}
function toggleSources(id: string) {
  allSources.value = id === allSources.value ? '' : id
  expanded.value = ''
}
const suggestions = computed(() => messages.value[messages.value.length - 1]?.response?.suggestions || [])
let revision = 0, alive = true
const active = (version: number) => alive && version === revision && valid.value
const notify = (title: string) => uni.showToast({ title, icon: 'none' })
const trouble = (e: any) => e?.code === 403 ? '当前账号没有生态问答权限，请联系机构管理员。'
  : e?.message && e.message !== 'Unauthorized' ? e.message : '网络或服务暂不可用，请稍后再试。'
function refresh() {
  if (!valid.value) return
  try { drafts.value = readEcoDrafts(owner) } catch (e) { error.value = trouble(e) }
}
function scrollChat(showAnswer = false) {
  anchor.value = ''
  const target = showAnswer && messages.value.length > 1 ? 'eco-turn-' + (messages.value.length - 2) : 'eco-chat-end'
  nextTick(() => { if (alive) anchor.value = target })
}
function resetThread() {
  messages.value = []; threadId.value = undefined; expanded.value = ''; loaded.value = undefined
  input.value = ''; allSources.value = ''
}
function newChat() {
  if (busy.value) return
  if (!preserveInput()) return
  revision++; loading.value = false; error.value = ''; mode.value = 'chat'; resetThread()
}
function changeTab(next: Mode) {
  if (busy.value) return
  if (next === mode.value) next = 'chat'
  revision++; mode.value = next; loading.value = false; error.value = ''; refresh()
  if (next === 'history' && online.value) void loadHistory(true)
}
async function loadHistory(reset: boolean) {
  if (!valid.value || !online.value) return
  const run = ++revision
  loading.value = true; error.value = ''
  if (reset) { history.value = []; hasMore.value = false }
  try {
    const page = await ecoAskApi.history(history.value.length)
    if (!active(run)) return
    history.value = [...history.value, ...page.filter(t => !history.value.some(h => h.id === t.id))]
    hasMore.value = page.length === historyPageSize
  } catch (e) { if (active(run)) error.value = trouble(e) }
  finally { if (active(run)) loading.value = false }
}
async function readThread(id: string, draft?: EcoDraft) {
  if (!online.value) { error.value = '联网后才能读取原对话，问题仍在本机。'; return }
  if (!preserveInput()) return
  const run = ++revision
  loading.value = true; error.value = ''
  try {
    const data = await ecoAskApi.thread(id)
    if (!active(run)) return
    resetThread(); mode.value = 'chat'; threadId.value = id; messages.value = data.messages
    if (draft) {
      loaded.value = draft; input.value = draft.question.message
      if (draft.question.parentId !== messages.value[messages.value.length - 1]?.id) {
        error.value = '原对话已有新消息，请核对后再决定是否追问。'
      }
    }
    scrollChat(true)
  } catch (e) { if (active(run)) error.value = trouble(e) }
  finally { if (active(run)) loading.value = false }
}
function resume(item: EcoDraft) {
  if (item.question.threadId) return void readThread(item.question.threadId, item)
  if (!preserveInput()) return
  resetThread(); mode.value = 'chat'; error.value = ''; input.value = item.question.message; loaded.value = item
}
function discard(item: EcoDraft) {
  uni.showModal({ title: '移除暂存问题？', content: '只移除这台设备上的暂存，不影响已发送的历史对话。',
    success: ({ confirm }) => {
      if (!confirm || !alive || !valid.value) return
      try {
        removeEcoDraft(owner, item.question.requestId)
        if (loaded.value?.question.requestId === item.question.requestId) { loaded.value = undefined; input.value = '' }
        refresh()
      } catch (e) { error.value = trouble(e) }
    }
  })
}
function buildQuestion() {
  const last = messages.value[messages.value.length - 1]
  if (loaded.value?.question.message === input.value.trim()) return { ...loaded.value.question, parentId: last?.id }
  return makeQuestion(input.value, threadId.value, last?.id)
}
function preserveInput() {
  if (!valid.value || !input.value.trim() || busy.value || loaded.value?.question.message === input.value.trim()) return true
  try {
    const q = buildQuestion()
    stashEcoQuestion(owner, q, false, loaded.value?.question.requestId)
    loaded.value = { question: q, savedAt: Date.now(), attempted: false }
    refresh(); return true
  } catch (e) { error.value = trouble(e); return false }
}
function suggest(value: string) {
  if (busy.value || loading.value || !value || input.value.trim()) return
  input.value = value
  if (online.value) void submit()
}
async function submit(confirmedOnline = false) {
  if (!valid.value || busy.value || loading.value || !input.value.trim()) return
  const run = ++revision
  error.value = ''
  const attempt = online.value || confirmedOnline
  try {
    const q = buildQuestion()
    if (attempt && loaded.value?.attempted && q.requestId === loaded.value.question.requestId) {
      loading.value = true
      const decision = await new Promise<boolean>(resolve => uni.showModal({
        title: '确认再次发送？',
        content: '上次提问可能已收到回答。请先核对历史对话，重复发送会产生新的回答。',
        confirmText: '再次发送', cancelText: '取消',
        success: r => resolve(!!r.confirm), fail: () => resolve(false)
      }))
      if (!active(run) || !decision || !online.value) return
      loading.value = false
    }
    stashEcoQuestion(owner, q, attempt, loaded.value?.question.requestId)
    refresh()
    loaded.value = drafts.value.find(d => d.question.requestId === q.requestId)
    if (!attempt) { notify('问题已暂存，联网后请手动发送'); return }
    busy.value = true; sending.value = q.message; input.value = ''; scrollChat()
    const result = await ecoAskApi.ask(q)
    if (!active(run)) return
    const pair = answeredPair(q, result)
    if (!messages.value.some(m => m.id === result.messageId)) {
      if (q.parentId && q.parentId !== messages.value[messages.value.length - 1]?.id) {
        error.value = '对话已更新，请重新打开历史对话。'; input.value = q.message; return
      }
      messages.value.push(...pair)
    }
    threadId.value = result.threadId; loaded.value = undefined
    try { removeEcoDraft(owner, q.requestId); refresh() }
    catch { error.value = '回答已收到，暂存清理失败，可从暂存列表移除。' }
  } catch (e) {
    if (active(run)) { input.value = sending.value || input.value; error.value = trouble(e) }
  } finally {
    if (active(run)) { busy.value = false; loading.value = false; sending.value = ''; scrollChat(!error.value) }
  }
}
function copyAnswer(text: string) { uni.setClipboardData({ data: text }) }
function isExpanded(id: string, i: number) { return expanded.value === id + ':' + i }
function toggleSource(id: string, i: number) { expanded.value = isExpanded(id, i) ? '' : id + ':' + i }
watch(valid, ok => {
  if (ok) return
  revision++; resetThread(); drafts.value = []; history.value = []; sending.value = ''
})
watch(online, connected => {
  if (connected && mode.value === 'history' && !loading.value) void loadHistory(true)
  if (!connected && mode.value === 'chat' && !busy.value) preserveInput()
})
onLoad((options) => {
  if (!valid.value) return
  if (options?.view === 'history' || options?.view === 'drafts' || options?.view === 'guide') mode.value = options.view
  if (options?.topic && ecoGuides.some(g => g.id === options.topic)) topic.value = options.topic
})
onMounted(() => {
  refresh()
  if (!valid.value) return
  const requestId = consumeEcoNavigation(owner)
  const draft = drafts.value.find(row => row.question.requestId === requestId)
  if (draft && !draft.attempted && !draft.question.threadId) {
    loaded.value = draft; input.value = draft.question.message
    void submit(true)
  } else if (mode.value === 'history' && online.value && !loading.value) void loadHistory(true)
})
onBackPress((e) => {
  if (e.from === 'navigateBack') return false
  if (mode.value !== 'chat' && (messages.value.length || input.value.trim())) { changeTab('chat'); return true }
  return !preserveInput()
})
onUnload(() => { preserveInput(); alive = false; revision++ })
</script>

<style scoped>
.ask-page { position:fixed; top:var(--window-top,0px); bottom:var(--window-bottom,0px); left:0;right:0; display:flex; flex-direction:column; overflow:hidden; color:#19382a; background:#f4f7f1; font-size:15px; line-height:1.65; }
.ask-page button { border:0; padding:0; margin:0; display:flex; align-items:center; justify-content:center; gap:5px; line-height:1.45; min-width:0; min-height:40px; font-size:14px; text-align:left; color:#215b42; background:transparent; border-radius:10px; }
.ask-page button::after { border:none; }
.ask-page button:active { opacity:.7; }
.ask-page button[disabled] { color:#87968b; }
.tools,.network,.draft-notice,.alert,.saved-state,.compose-row,.answer-head,.answer-name,.draft-actions,.thinking { display:flex; align-items:center; gap:7px; }
.tools { flex-shrink:0; justify-content:space-between; gap:3px; background:white; padding:4px max(9px,calc((100% - 740px) / 2)); border-bottom:1px solid #e3e9df; }
.tools button { padding:0 5px; min-height:42px; color:#56705e; font-size:13px; }
.tools button.active { background:#e8f1e3; color:#215b42; font-weight:600; }
.tools .new { color:#225f41; font-weight:600; }
.badge { border-radius:8px; background:#f1e4ca; font-size:11px; padding:1px 5px; color:#895e20; }
.network,.draft-notice,.alert,.saved-state { padding:9px 15px; font-size:13px; line-height:1.5; color:#795621; background:#fff5df; justify-content:center; }
.draft-notice { background:#e6f0e2; color:#345842; justify-content:space-between; }
.alert { background:#fff1e7; color:#954526; }
.alert button { flex-shrink:0; min-height:32px; }
.viewport { flex:1; height:0; min-height:0; width:100%; }
.paper,.chat-body { box-sizing:border-box; max-width:760px; padding:16px; margin:0 auto; }
.section-title,.intro-title { font-size:20px; font-weight:670; }
.muted,.small-label,.empty { color:#627469; display:block; font-size:13px; }
.empty { padding:26px 8px; text-align:center; }
.small-label { margin-top:5px; font-size:12px; }
.grow { flex:1; min-width:0; word-break:break-word; }
.list-title { font-weight:550; white-space:pre-wrap; word-break:break-all; }
.guide,.draft-row,.ask-page .list-item.row { background:#fff; margin-top:11px; border-radius:14px; border:1px solid #e1e9df; }
.ask-page .list-item,.examples button { justify-content:space-between; padding:15px; font-size:15px; color:#2c4c3b; width:100%; box-sizing:border-box; }
.guide-copy { padding:0 15px 16px; font-size:14px; color:#3a5244; }
.guide-filter { height:44px; margin-top:12px; padding:0 14px; background:#fff; border:1px solid #cbdccc; border-radius:12px; font-size:15px; color:#21492f; }
.draft-row { padding:15px; }
.draft-actions { justify-content:flex-end; margin-top:10px; gap:16px; }
.ask-page .remove { color:#8f4934; font-size:13px; }
.ask-page .more { margin:12px auto; }
.intro { padding:22px 0 6px; text-align:center; }
.bubble-logo { background:#deecd9; border-radius:18px; width:55px; height:55px; margin:0 auto 15px; display:flex; justify-content:center; align-items:center; }
.intro-title { margin-bottom:5px; }
.examples { margin:24px auto 0; max-width:490px; }
.examples button { background:white; border-radius:14px; border:1px solid #dae6d6; margin-bottom:10px; font-size:14px; }
.turn { display:flex; margin-bottom:14px; }
.turn.user { justify-content:flex-end; }
.self-text,.message-text,.excerpt { word-break:break-word; overflow-wrap:anywhere; white-space:pre-wrap; }
.self-text { max-width:88%; border-radius:17px 17px 4px 17px; background:#265f46; color:white; padding:10px 15px; }
.answer { min-width:0; width:100%; max-width:680px; padding:7px 15px 13px; box-sizing:border-box; background:#fff; border:1px solid #dfe8df; border-radius:4px 16px 16px; }
.answer-head { justify-content:space-between; margin-bottom:3px; }
.answer-name { font-size:13px; font-weight:600; color:#316d4c; }
.ask-page .copy { font-size:12px; color:#61756a; min-height:36px; }
.message-text { display:block; line-height:1.8; white-space:pre-wrap; overflow-wrap:anywhere; }
.emphasis { font-weight:650; color:#164d36; }
.latin { font-style:italic; }
.source-note { display:block; margin-top:12px; font-size:12px; color:#647468; }
.source { border-top:1px solid #e3eadf; padding-top:4px; margin-top:13px; }
.ask-page .source-title { width:100%; justify-content:flex-start; color:#38634a; font-size:13px; }
.excerpt { color:#4d6856; font-size:13px; background:#f3f7f0; padding:10px 12px; border-radius:10px; }
.ask-page .more-sources { margin-top:10px; min-height:38px; font-size:13px; color:#385f48; background:#f1f6ed; width:100%; }
.follow { display:flex; align-items:flex-start; flex-wrap:wrap; gap:8px; }
.ask-page .pill { color:#295e41; background:#fff; padding:7px 12px; border:1px solid #d3e0cf; border-radius:12px; font-size:13px; }
.thinking { color:#526f5b; padding:8px; font-size:14px; }
.spacer { height:6px; }
.compose { flex-shrink:0; padding:10px max(12px,calc((100% - 738px) / 2)) calc(8px + env(safe-area-inset-bottom)); border-top:1px solid #dee8dc; background:white; }
.compose-row { padding:6px; padding-left:12px; border:1px solid #cbdccc; border-radius:16px; background:#f9faf7; align-items:flex-end; }
.editor { width:0; flex:1; min-width:0; height:44px; min-height:26px; max-height:112px; padding:9px 0; line-height:26px; font-size:16px; }
.ask-page .send { min-height:44px; padding:0 16px; color:white; background:#256345; font-size:15px; font-weight:600; border-radius:12px; }
.ask-page .send[disabled] { color:#617669; background:#e1e9df; }
.saved-state { padding:0 0 7px; background:white; justify-content:space-between; color:#795621; }
.ask-page .exit-draft { flex-shrink:0; font-size:13px; min-height:32px; }
.footnote { display:block; color:#647468; font-size:11px; text-align:center; margin-top:7px; }
@media(max-width:370px) { .tools { padding:3px 4px; } .tools button { font-size:12px; padding:0 3px; gap:2px; } .paper,.chat-body { padding:11px; } .answer { padding:7px 12px 12px; } .badge { padding:1px 3px; } }
</style>
