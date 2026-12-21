<template>
  <view class="overview field-page">
    <view class="overview-top"><view><text class="field-kicker">BIODIVERSITY / 生态监测</text><text class="institution">{{ tenantName }}</text></view><view class="connection" :class="{ offline: !online }"><text class="connection-dot" />{{ online ? '在线' : '离线' }}</view></view>
    <view class="welcome-card">
      <image class="welcome-image" src="/static/images/site_bg.png" mode="aspectFill" aria-hidden="true" />
      <view class="welcome-shade" />
      <view class="welcome-content">
      <text class="welcome-date">{{ today }}</text>
      <text class="welcome-title">向自然出发<text class="welcome-second-line">记录每一份发现</text></text>
      <text class="welcome-subtitle">你好，{{ nickname || '调查员' }}，今天也一起探索。</text>
      <button class="start-survey" @click="$emit('tab', 'survey')"><uni-icons type="compose" size="21" color="#214e3d" /><text>开始新的调查</text><uni-icons type="arrow-right" size="18" color="#214e3d" /></button>
      </view>
    </view>
    <view class="overview-metrics">
      <view @click="openOffline"><text class="metric-number">{{ offlineCount }}</text><text>待同步</text></view>
      <view @click="openSubmissions(0)"><text class="metric-number">{{ pending ?? '—' }}</text><text>待审核</text></view>
      <view @click="openSubmissions(2)"><text class="metric-number" :class="{ attention: rejected }">{{ rejected ?? '—' }}</text><text>已退回</text></view>
    </view>
    <view v-if="error" class="overview-error"><text>{{ error }}</text><text class="field-link" @click="load">重试</text></view>
    <EcoAskEntry :online="online" :refresh-key="refreshKey" />
    <view class="shortcut-grid">
      <view @click="$emit('tab', 'species')"><view class="shortcut-icon species-icon"><uni-icons type="paperplane" size="24" color="#548454" /></view><text>物种查询</text></view>
      <view @click="$emit('tab', 'map')"><view class="shortcut-icon map-icon"><uni-icons type="map" size="24" color="#3c7f91" /></view><text>野外地图</text></view>
      <view @click="openSubmissions()"><view class="shortcut-icon submissions-icon"><uni-icons type="list" size="24" color="#a17a35" /></view><text>我的提交</text></view>
    </view>
    <view class="field-section-head"><text class="field-heading">继续采集</text><text class="field-caption">{{ drafts.length + legacyDrafts.length + fieldDrafts.length }} 份本地草稿</text></view>
    <view v-if="!drafts.length && !fieldDrafts.length && !legacyDrafts.length" class="field-card empty-draft"><view class="draft-icon"><uni-icons type="compose" size="26" color="#6c886a" /></view><view><text>下一次发现，从这里开始</text><text class="field-caption">填写时保存草稿，随时回来继续。</text></view></view>
    <view v-for="item in fieldDrafts.slice(0, 3)" :key="item.id" class="field-card draft-row" @click="resumeField(item)">
      <view class="draft-icon"><uni-icons type="compose" size="25" color="#3b704e" /></view>
      <view class="row-content"><text class="row-title">{{ item.label }}</text>
        <text class="field-caption">{{ item.hint || '本机草稿' }}{{ item.missingMedia ? ' · 附件缺失' : item.hasPhoto ? ' · 含照片' : '' }}{{ item.awaitingReceipt ? ' · 待核对' : '' }}</text>
        <text class="recent-time">{{ formatDate(item.updated) }}</text>
      </view><uni-icons type="right" size="15" color="#839482" />
    </view>
    <view v-if="legacyDrafts.length || fieldDrafts.length > 3" class="field-card draft-row" @click="openOffline">查看同步中心的全部草稿 ›</view>
    <view v-for="draft in drafts" :key="draft.key" class="field-card draft-row" @click="resumeDraft(draft)"><image v-if="draft.form.samplePhoto && !failedDraftPhotos[draft.key]" class="draft-photo" :src="draft.form.samplePhoto" mode="aspectFill" @error="failedDraftPhotos[draft.key] = true" /><view v-else class="draft-icon"><uni-icons type="compose" size="25" color="#3b704e" /></view><view class="row-content"><text class="draft-label">本地草稿 · {{ plantType(draft.type) }}</text><text class="row-title">{{ plantType(draft.type) }}调查</text><text class="field-caption">{{ draft.quadrat?.name || '尚未选择样方' }}</text><text class="recent-time">{{ formatDate(draft.updatedAt) }}</text></view><uni-icons type="right" size="15" color="#839482" /></view>
    <view class="field-section-head"><text class="field-heading">数据同步</text><text class="field-link" @click="openOffline">同步中心 · 下载离线资料 ›</text></view>
    <view v-if="references" class="field-card offline-check" @click="openOffline">
      <text class="row-title">离线资料已缓存 {{ references.saved }}/{{ references.total }} 组 · {{ tenantName }}</text>
      <text v-if="references.missing.length" class="field-caption">未下载 {{ references.missing.join('、') }}</text>
      <text v-if="references.empty.length" class="field-caption">暂无数据 {{ references.empty.join('、') }}</text>
      <text v-if="references.oldest" class="field-caption">最早更新于 {{ formatDate(references.oldest) }}，出发前请核对</text>
    </view>
    <view v-if="reconnectOwner === accountScope() && reconnectStatus && hasDeferred" class="field-caption" @click="openOffline">{{ reconnectStatus }}</view>
    <view class="field-card sync-panel"><view class="row-content"><text class="row-title">{{ offlineCount ? `${offlineCount} 条采集记录等待上传` : '本机暂无待上传记录' }}</text><text class="field-caption">{{ offlineCount ? '上传成功后进入管理端审核。' : '已提交记录的审核进度可在「我的提交」查看。' }}</text></view><button class="sync-action" :disabled="!online || !offlineCount || syncing" :loading="syncing" @click="$emit('sync')">{{ syncing ? '同步中' : '同步' }}</button></view>
    <view v-if="showQueue && offlineCount" class="field-card queue-panel"><view v-for="item in offlineQueue" :key="item.localId" class="queue-row"><text class="row-title">{{ item.title }}</text><text class="field-caption">{{ item.subtitle }}</text><text class="field-status pending">{{ item.awaitingReceipt ? '待核验' : item.syncOnReconnect ? '联网后同步' : '待上传' }}</text></view></view>
    <view class="field-section-head"><text class="field-heading">最近提交</text><text class="field-link" @click="openSubmissions()">查看全部 ›</text></view>
    <view class="field-card recent-panel">
      <view v-if="loading" class="field-empty">正在读取提交记录…</view>
      <view v-else-if="!recent.length" class="field-empty">{{ error ? '暂时无法读取，请稍后重试' : '暂无提交记录，开始记录你的第一次调查。' }}</view>
      <view v-for="item in recent" :key="item.id" class="recent-row" @click="openSubmissions(item.status)"><view class="recent-top"><text class="row-title">{{ item.bizTitle }}</text><text class="field-status" :class="statusClass(item.status)">{{ statusText(item.status) }}</text></view><text class="field-caption">{{ item.bizSummary || '调查记录' }}</text><text class="recent-time">{{ formatDate(item.submitTime) }} · 已上传</text></view>
    </view>
  </view>
</template>
<script setup lang="ts">
import EcoAskEntry from '@/components/EcoAskEntry.vue';
import { reconnectOwner, reconnectStatus } from '@/utils/reconnect';
import { referenceReadiness } from '@/utils/offline-reference';
import { computed, ref, watch } from 'vue';
import { appSubmissionApi, type MySubmission } from '@/api/app/submission';
import { listSurveyDrafts } from '@/utils/survey-draft';
import { listWork, type DraftInfo } from '@/utils/draft-db';
import { accountScope } from '@/utils/account-scope';
import { listPlantDrafts, type PlantDraft } from '@/utils/plant-draft';
import type { OfflineRecord } from '@/utils/offline';
const props = defineProps<{ tenantName: string; nickname?: string; online: boolean; offlineCount: number; offlineQueue: OfflineRecord[]; syncing: boolean; refreshKey: number }>();
defineEmits<{ (event: 'tab', value: 'home' | 'species' | 'survey' | 'map' | 'my'): void; (event: 'sync'): void }>();
const hasDeferred = computed(() => props.offlineQueue.some(item => item.syncOnReconnect));
const references = ref<ReturnType<typeof referenceReadiness>>();
const fieldDrafts = ref<DraftInfo[]>([]);
const legacyDrafts = ref<ReturnType<typeof listSurveyDrafts>>([]);
const drafts = ref<PlantDraft[]>([]), recent = ref<MySubmission[]>([]);
const failedDraftPhotos = ref<Record<string, boolean>>({});
const pending = ref<number | null>(null), rejected = ref<number | null>(null), loading = ref(false), error = ref(''), showQueue = ref(false);
const now = new Date(); const today = `${now.getMonth() + 1}月${now.getDate()}日 · 星期${'日一二三四五六'[now.getDay()]}`;
const plantType = (type: number) => ({ 1: '乔木', 2: '灌木', 3: '草本' }[type] || '植物');
const formatDate = (value: string | number) => {
  const raw = String(value); const date = /^\d{10,13}$/.test(raw) ? new Date(Number(raw) * (raw.length === 10 ? 1000 : 1)) : new Date(raw.replace(' ', 'T'));
  if (Number.isNaN(date.getTime())) return raw.replace('T', ' ').slice(0, 16);
  const pad = (number: number) => String(number).padStart(2, '0');
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}`;
};
const openSubmissions = (status?: number) => uni.navigateTo({ url: '/pages/submission/list' + ([0, 1, 2].includes(status!) ? `?status=${status}` : '') });
const openOffline = () => uni.navigateTo({ url: '/pages/offline/list' });
const resumeField = (item: DraftInfo) => {
  if (item.scope !== accountScope() || !/^\/pages\/(species\/edit|animal\/record|environment\/record|plant\/(site|quadrat|record))(\?|$)/.test(item.path)) return;
  uni.navigateTo({ url: item.path + (item.path.includes('?') ? '&' : '?') + 'workId=' + encodeURIComponent(item.id) });
};
const resumeDraft = (draft: PlantDraft) => uni.navigateTo({ url: `/pages/plant/record?type=${draft.type}&draft=1${draft.editId ? `&id=${draft.editId}` : ''}` });
const statusText = (status: number) => ({ 0: '待审核', 1: '已通过', 2: '已退回', 3: '处理中' }[status] || '未知状态');
const statusClass = (status: number) => ({ 0: 'pending', 1: 'approved', 2: 'rejected' }[status] || '');
let revision = 0;
const load = async () => {
  const current = ++revision;
  const owner = accountScope();
  try {
    references.value = owner ? referenceReadiness(owner) : undefined;
    drafts.value = listPlantDrafts();
    legacyDrafts.value = listSurveyDrafts();
    const rows = owner ? await listWork(owner) : [];
    if (current !== revision || owner !== accountScope()) return;
    fieldDrafts.value = rows.filter(row => row.state === 'editing');
  } catch { fieldDrafts.value = []; }
  pending.value = null; rejected.value = null; error.value = '';
  if (!props.online) { recent.value = []; loading.value = false; error.value = '当前离线，联网后可查看审核进度。'; return; }
  loading.value = true;
  const results = await Promise.allSettled([appSubmissionApi.getMyPage({ status: 0, pageNo: 1, pageSize: 1 }, true), appSubmissionApi.getMyPage({ status: 2, pageNo: 1, pageSize: 1 }, true), appSubmissionApi.getMyPage({ pageNo: 1, pageSize: 4 }, true)]);
  if (current !== revision) return;
  pending.value = results[0].status === 'fulfilled' ? results[0].value.total : null;
  rejected.value = results[1].status === 'fulfilled' ? results[1].value.total : null;
  recent.value = results[2].status === 'fulfilled' ? results[2].value.list || [] : [];
  if (results.some(result => result.status === 'rejected')) error.value = '部分数据暂时未能加载。';
  loading.value = false;
};
watch(() => [props.refreshKey, props.online], load, { immediate: true });
</script>
<style scoped>
.offline-check { margin-bottom: 16rpx; padding: 22rpx; }
.offline-check text { display: block; line-height: 1.65; }
.overview { padding: 28rpx 28rpx calc(180rpx + env(safe-area-inset-bottom)); background: #f7f8f4; }
.overview-top { display: flex; align-items: center; justify-content: space-between; gap: 14rpx; margin-bottom: 24rpx; }.overview-top>view:first-child { min-width: 0; }.institution { display: block; font-size: 27rpx; color: #344e3f; margin-top: 7rpx; overflow-wrap: anywhere; font-weight: 600; }.field-kicker { color: #7c897c; font-size: 19rpx; letter-spacing: 2rpx; }
.connection { display: flex; align-items: center; gap: 9rpx; padding: 10rpx 16rpx; background: #ebf1e8; color: #38624a; font-size: 22rpx; border-radius: 999rpx; white-space: nowrap; }.connection-dot { width: 10rpx; height: 10rpx; background: #5a9860; border-radius: 50%; }.connection.offline { color: #986528; background: #f7eddd; }.offline .connection-dot { background: #be913d; }
.welcome-card { position: relative; overflow: hidden; border-radius: 24rpx; background: #214e3d; min-height: 400rpx; }
.welcome-image,.welcome-shade { position: absolute; inset: 0; width: 100%; height: 100%; }.welcome-image { opacity: .96; }.welcome-shade { background: linear-gradient(90deg,rgba(12,39,31,.85),rgba(12,39,31,.42) 62%,rgba(12,39,31,.08)); }.welcome-content { position: relative; z-index: 1; padding: 28rpx 30rpx 36rpx; }
.welcome-date { font-size: 22rpx; color: #e0e8cf; letter-spacing: 1rpx; }.welcome-title { display: block; font-size: 46rpx; line-height: 1.4; font-weight: 700; letter-spacing: 2rpx; color: #fff; margin: 18rpx 0 10rpx; }.welcome-second-line { display: block; }.welcome-subtitle { display: block; font-size: 24rpx; color: #ecf1e5; overflow-wrap: anywhere; }
.start-survey { display: inline-flex; align-items: center; gap: 14rpx; background: #f3f3df; color: #214e3d; font-size: 27rpx; font-weight: 600; border-radius: 12rpx; min-height: 82rpx; line-height: 1.4; margin: 28rpx 0 0; padding: 0 22rpx; }.start-survey::after { border: 0; }.start-survey:active { background: #e4edda; }
.overview-metrics { position: relative; display: grid; grid-template-columns: repeat(3,minmax(0,1fr)); padding: 25rpx 0; margin: -12rpx 14rpx 24rpx; background: #fff; border-radius: 18rpx; border: 1px solid #e4e8df; box-shadow: 0 9rpx 24rpx #183c2910; }
.overview-metrics>view { text-align: center; font-size: 25rpx; color: #718070; border-right: 1px solid #e7e9e1; min-height: 90rpx; }.overview-metrics>view:last-child { border: 0; }.metric-number { display: block; font-size: 43rpx; line-height: 1.3; font-weight: 650; color: #234735; margin-bottom: 6rpx; font-variant-numeric: tabular-nums; }.overview-metrics>view:first-child .metric-number { color: #3c7382; }.overview-metrics>view:nth-child(2) .metric-number { color: #9b702e; }.metric-number.attention { color: #b25638; }
.shortcut-grid { display: grid; grid-template-columns: repeat(3,minmax(0,1fr)); gap: 16rpx; padding: 8rpx 0 10rpx; }.shortcut-grid>view { display: flex; flex-direction: column; align-items: center; gap: 13rpx; font-size: 25rpx; color: #3f5545; padding: 14rpx 0; }.shortcut-icon { width: 86rpx; height: 86rpx; border-radius: 22rpx; display: flex; align-items: center; justify-content: center; }.species-icon { background: #e4eddf; }.map-icon { background: #e2eef0; }.submissions-icon { background: #f3ead6; }
.field-section-head { margin: 30rpx 0 17rpx; }.field-heading { font-size: 32rpx; letter-spacing: 1rpx; }.field-section-head .field-caption { font-size: 23rpx; }.field-heading::before { content: ''; display: inline-block; vertical-align: middle; width: 6rpx; height: 25rpx; background: #8eaa70; margin-right: 13rpx; border-radius: 4rpx; }
.empty-draft,.draft-row { display: flex; align-items: center; gap: 22rpx; border-radius: 18rpx; box-shadow: none; }.empty-draft { background: #f0f3e9; border: 1px dashed #d4deca; padding: 23rpx; }.empty-draft text { display: block; font-size: 26rpx; color: #485f45; }.empty-draft .field-caption { font-size: 23rpx; margin-top: 6rpx; color: #74836b; }.draft-row { margin-bottom: 14rpx; padding: 20rpx; }.draft-icon,.draft-photo { width: 100rpx; height: 112rpx; border-radius: 12rpx; flex-shrink: 0; }.draft-icon { display: flex; align-items: center; justify-content: center; background: #e4eddd; }.empty-draft .draft-icon { width: 64rpx; height: 76rpx; background: transparent; }.draft-label { color: #899276; font-size: 21rpx; display: block; margin-bottom: 5rpx; }.row-content { flex: 1; min-width: 0; }.row-title { display: block; font-size: 27rpx; font-weight: 600; overflow-wrap: anywhere; }.row-content .field-caption { display: block; font-size: 24rpx; margin-top: 8rpx; }
.sync-panel { display: flex; align-items: center; gap: 18rpx; padding: 24rpx; background: #eaf0ee; border: 0; border-radius: 18rpx; }.sync-action { font-size: 24rpx; background: #27664b; color: white; border-radius: 12rpx; min-height: 76rpx; line-height: 76rpx; padding: 0 24rpx; flex-shrink: 0; }.sync-action::after { border: 0; }.sync-action[disabled] { background: #dae4de; color: #697f70; }.queue-panel { margin-top: 16rpx; }.queue-row { display: flex; flex-direction: column; align-items: flex-start; gap: 10rpx; padding: 14rpx 0; }
.recent-panel { padding: 0 24rpx; border-radius: 18rpx; border-color: #e6e9e0; }.recent-row { padding: 25rpx 0; border-bottom: 1px solid #edf0e8; }.recent-row:last-child { border: 0; }.recent-top { display: flex; align-items: flex-start; gap: 12rpx; margin-bottom: 8rpx; }.recent-top .row-title { flex: 1; }.recent-row .field-caption { display: block; }.recent-time { display: block; font-size: 22rpx; color: #7d8a77; margin-top: 10rpx; }.overview-error { display: flex; align-items: center; justify-content: space-between; gap: 16rpx; font-size: 24rpx; color: #9b7137; margin-bottom: 20rpx; }
.draft-row .row-content .field-caption { word-break: break-all; }
</style>
