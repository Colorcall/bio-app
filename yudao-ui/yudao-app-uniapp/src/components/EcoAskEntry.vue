<template>
  <view class="eco-entry">
    <view class="entry-top">
      <button class="entry-title" @click="open('chat')">
        <view class="entry-icon"><uni-icons type="chatbubble" size="18" color="#236348" /></view>
        <text>生态问答</text>
      </button>
      <view class="entry-links">
        <button v-if="count" class="pending" @click="open('drafts')">暂存 {{ count }}</button>
        <button class="history" @click="open('history')">
          <uni-icons type="clock" color="#577563" size="15" /><text>历史对话</text>
        </button>
      </view>
    </view>
    <view class="ask-input">
      <input v-model="text" :maxlength="questionLimit" confirm-type="send" placeholder="问生物 AI，了解物种和监测方法"
        placeholder-class="eco-placeholder" @confirm="submit(text)" />
      <button class="submit" :disabled="opening" @click="submit(text)">{{ online ? '提问' : '暂存' }}</button>
    </view>
    <view v-if="!online" class="offline-info">离线时可查常见问题，新问题暂存在手机。</view>
    <view class="entry-suggestions">
      <button v-if="online" @click="submit(sampleQuestions[0])">{{ sampleQuestions[0] }}</button>
      <button v-else @click="open('guide')">常见问题</button>
      <button @click="online ? submit(sampleQuestions[1]) : open('guide&topic=sync')">{{ sampleQuestions[1] }}</button>
    </view>
    <text v-if="error" class="entry-error">{{ error }}</text>
  </view>
</template>

<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { accountScope } from '@/utils/account-scope'
import { makeQuestion, questionLimit, sampleQuestions } from '@/api/bio/eco-ask'
import { openEcoDraft, readEcoDrafts, stashEcoQuestion } from '@/utils/eco-drafts'
const props = defineProps<{ online: boolean; refreshKey: number }>()
const text = ref(''), count = ref(0), error = ref(''), opening = ref(false)
let timer: ReturnType<typeof setTimeout> | undefined
function refresh() {
  try { count.value = readEcoDrafts().length }
  catch (e: any) { error.value = e.message }
}
function open(view: string) {
  uni.navigateTo({ url: '/pages/eco-ask/index?view=' + view })
}
function submit(value: string) {
  if (opening.value) return
  error.value = ''
  if (!value.trim()) return open(props.online ? 'chat' : 'guide')
  const owner = accountScope()
  if (!owner) { error.value = '请先登录。'; return }
  try {
    const q = makeQuestion(value)
    stashEcoQuestion(owner, q)
    if (text.value === value) text.value = ''
    if (!props.online) {
      uni.showToast({ title: '已暂存，联网后请手动发送', icon: 'none' })
      return
    }
    opening.value = true
    openEcoDraft(owner, q.requestId)
    timer = setTimeout(() => { opening.value = false }, 650)
  } catch (e: any) { error.value = e.message || '未能保存问题，请稍后再试。' }
}
watch(() => props.refreshKey, refresh)
watch(() => accountScope(), () => { text.value = ''; error.value = ''; refresh() })
// #ifdef H5
// The parent learns the network state after the child mounts. Warm up the route on that transition.
watch(() => props.online, online => {
  if (online) void import('@/pages/eco-ask/index.vue').catch(() => {})
}, { immediate: true })
// #endif
onMounted(() => { refresh(); uni.$on('eco:drafts', refresh) })
onBeforeUnmount(() => { if (timer) clearTimeout(timer); uni.$off('eco:drafts', refresh) })
</script>

<style scoped>
.eco-entry { padding:16rpx 24rpx 19rpx; background:linear-gradient(112deg,#eef6e9,#fff 90%); border:1px solid #cddfc9; border-radius:24rpx; margin:2rpx 0 15rpx; }
.eco-entry button { margin:0; padding:0; min-width:0; border:0; display:flex; align-items:center; justify-content:center; line-height:1.38; color:#28573e; background:transparent; font-size:24rpx; border-radius:14rpx; }
.eco-entry button::after { border:0; }
.eco-entry button:active { opacity:.72; }
.entry-top,.entry-links,.ask-input,.entry-suggestions { display:flex; align-items:center; }
.entry-top { justify-content:space-between; gap:8rpx; flex-wrap:wrap; }
.entry-links { gap:18rpx; }
.eco-entry .entry-title { font-weight:650; font-size:31rpx; letter-spacing:1rpx; min-height:64rpx; gap:11rpx; }
.entry-icon { width:48rpx; height:48rpx; border-radius:15rpx; display:flex;align-items:center;justify-content:center;background:#daecd8; }
.eco-entry .history,.eco-entry .pending { gap:6rpx; font-size:24rpx; color:#526e5d; min-height:64rpx; }
.eco-entry .pending { color:#955813; }
.ask-input { border-radius:20rpx; background:#fff; padding:8rpx 9rpx 8rpx 22rpx; border:1px solid #d6e4d6; margin-top:10rpx; gap:12rpx; }
.ask-input input { flex:1; min-width:0; height:75rpx; font-size:28rpx; color:#183b29; }
.eco-placeholder { color:#809080; }
.eco-entry .submit { flex-shrink:0; padding:0 25rpx; min-height:74rpx; font-size:27rpx; background:#27664b; color:white; font-weight:600; border-radius:15rpx; }
.entry-suggestions { flex-wrap:wrap; margin-top:15rpx; gap:10rpx; }
.eco-entry .entry-suggestions button { background:#ffffff; border:1px solid #d8e6d5; border-radius:15rpx; padding:12rpx 16rpx; font-size:23rpx; min-height:60rpx; }
.entry-error,.offline-info { display:block; margin-top:12rpx; color:#905523; font-size:24rpx; line-height:1.5; }
@media(min-width:600px) { .eco-entry { padding:13px 18px 16px; } .eco-entry .entry-title {font-size:18px;min-height:38px;} .eco-entry .history,.eco-entry .pending,.eco-entry .entry-suggestions button {font-size:14px;min-height:36px;} .ask-input input,.eco-entry .submit {font-size:16px; height:44px;min-height:44px;} .entry-icon{width:30px;height:30px;} }
</style>
