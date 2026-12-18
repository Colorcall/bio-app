<template>
  <view class="page">
    <view class="status-tabs">
      <view v-for="item in statuses" :key="String(item.value)" class="status-tab" :class="{ active: status === item.value }" @click="switchStatus(item.value)">
        {{ item.label }}
      </view>
    </view>
    <scroll-view scroll-y class="scroll" @scrolltolower="loadMore">
      <view v-if="loading" class="empty">正在加载提交记录...</view>
      <view v-else-if="loadError" class="empty"><text>{{ loadError }}</text><button size="mini" @click="load(true)">重试</button></view>
      <view v-else-if="list.length === 0" class="empty">
        <text class="empty-icon">📤</text>
        <text>暂无提交记录</text>
      </view>
      <view v-else class="cards">
        <view v-for="item in list" :key="item.id" class="card">
          <view class="card-head">
            <text class="title">{{ item.bizTitle }}</text>
            <text class="status" :class="`status-${item.status}`">{{ statusText(item.status) }}</text>
          </view>
          <text class="summary">{{ item.bizSummary || moduleText(item.moduleType) }}</text>
          <view class="meta">
            <text>{{ item.submissionNo }}</text>
            <text>{{ displayTime(item.submitTime) }}</text>
          </view>
          <view v-if="item.reviewComment" class="comment">
            <text class="comment-label">审核意见</text>
            <text>{{ item.reviewComment }}</text>
          </view>
          <button v-if="item.status === 1 && item.bizId && item.moduleType.startsWith('SPECIES_')"
            class="open-species" @click="showSpecies(item)">查看正式档案 ›</button>
          <text v-if="item.status === 1 && item.bizId" class="biz-id">正式数据编号：{{ item.bizId }}</text>
        </view>
      </view>
      <view v-if="list.length" class="more">{{ finished ? '已加载全部记录' : (loadingMore ? '加载中...' : '上拉加载更多') }}</view>
    </scroll-view>
    <SpeciesDetailSheet v-if="species" :id="species.id" :kind="species.kind" @close="species = null" />
  </view>
</template>

<script lang="ts">
import { defineComponent, ref } from 'vue';
import { onLoad, onShow } from '@dcloudio/uni-app';
import SpeciesDetailSheet from '@/components/SpeciesDetailSheet.vue';
import type { SpeciesKind } from '@/utils/species-detail';
import { appSubmissionApi, type MySubmission, type SubmissionModuleType } from '@/api/app/submission';

export default defineComponent({
  name: 'MySubmissionList',
  components: { SpeciesDetailSheet },
  setup() {
    const species = ref<{ id: number; kind: SpeciesKind } | null>(null);
    function showSpecies(item: MySubmission) {
      if (!item.bizId || item.status !== 1 || !item.moduleType.startsWith('SPECIES_')) return;
      species.value = { id: item.bizId, kind: item.moduleType.startsWith('SPECIES_ANIMAL_') ? 'animal' : 'plant' };
    }
    const status = ref<number | undefined>(undefined);
    const statuses = [
      { label: '全部', value: undefined },
      { label: '待审核', value: 0 },
      { label: '已通过', value: 1 },
      { label: '已退回', value: 2 }
    ];
    const list = ref<MySubmission[]>([]);
    const loading = ref(false);
    const loadingMore = ref(false);
    const pageNo = ref(1);
    const pageSize = 15;
    const finished = ref(false);
    const loadError = ref('');

    const load = async (reset = false) => {
      loadError.value = '';
      if (reset) {
        pageNo.value = 1;
        loading.value = true;
        finished.value = false;
      } else {
        if (finished.value || loadingMore.value) return;
        loadingMore.value = true;
      }
      try {
        const params: any = { pageNo: pageNo.value, pageSize };
        if (status.value !== undefined) params.status = status.value;
        const data = await appSubmissionApi.getMyPage(params);
        const rows = Array.isArray(data?.list) ? data.list : [];
        list.value = reset ? rows : list.value.concat(rows);
        finished.value = list.value.length >= Number(data?.total || 0) || rows.length < pageSize;
      } catch (error: any) {
        loadError.value = error?.message || '提交记录读取失败，请重试';
        if (!reset) pageNo.value = Math.max(1, pageNo.value - 1);
      } finally {
        loading.value = false;
        loadingMore.value = false;
      }
    };
    const switchStatus = (value: number | undefined) => { status.value = value; load(true); };
    const loadMore = () => { if (!finished.value) { pageNo.value++; load(false); } };
    const statusText = (value: number) => value === 1 ? '已通过' : value === 2 ? '已退回' : value === 3 ? '处理中' : '待审核';
    const displayTime = (value?: string | number) => {
      if (value === undefined || value === null || value === '') return '—';
      const raw = String(value);
      if (/^\d{10,13}$/.test(raw)) {
        const timestamp = raw.length === 10 ? Number(raw) * 1000 : Number(raw);
        const date = new Date(timestamp);
        if (!Number.isNaN(date.getTime())) {
          const pad = (part: number) => String(part).padStart(2, '0');
          return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} `
            + `${pad(date.getHours())}:${pad(date.getMinutes())}:${pad(date.getSeconds())}`;
        }
      }
      return raw.replace('T', ' ').substring(0, 19);
    };
    const moduleText = (value: SubmissionModuleType) => {
      const labels: Record<SubmissionModuleType, string> = {
        SPECIES_ANIMAL_CREATE: '动物名录新增', SPECIES_ANIMAL_UPDATE: '动物名录修改',
        SPECIES_PLANT_CREATE: '植物名录新增', SPECIES_PLANT_UPDATE: '植物名录修改',
        PLANT_SITE: '植物样地', PLANT_QUADRAT: '植物样方', PLANT_MONITOR: '植物监测',
        ANIMAL_BIRD: '鸟类调查', ANIMAL_MAMMAL: '兽类调查',
        ANIMAL_FISH: '鱼类调查', ANIMAL_AMPHIBIAN: '两栖类调查', ANIMAL_REPTILE: '爬行类调查',
        ANIMAL_NEST: '鸟巢档案', ANIMAL_NEST_RECORD: '单巢监测记录',
        ANIMAL_EPIDEMIC_RECORD: '疫源疫病监测',
        ENV_METEOROLOGY: '气象监测', ENV_HYDROLOGY: '水文监测', ENV_WATER_QUALITY: '水质监测', ENV_STATION: '监测站'
      };
      return labels[value] || value;
    };
    onLoad(options => { if (options?.status !== undefined && [0, 1, 2].includes(Number(options.status))) status.value = Number(options.status); });
    onShow(() => load(true));
    return { species, showSpecies, status, statuses, list, loading, loadingMore, finished, loadError, load, switchStatus, loadMore, statusText, displayTime, moduleText };
  }
});
</script>

<style scoped>
.page { height: 100vh; display: flex; flex-direction: column; background: #f4f8f6; }
.status-tabs { display: flex; padding: 20rpx 24rpx; gap: 12rpx; background: #fff; }
.status-tab { flex: 1; padding: 14rpx 4rpx; border-radius: 14rpx; background: #f1f4f2; color: #77867f; text-align: center; font-size: 23rpx; }
.status-tab.active { color: #1b5e20; background: #e5f4e8; font-weight: 700; }
.scroll { flex: 1; height: 0; }
.cards { padding: 24rpx; }
.card { margin-bottom: 20rpx; padding: 26rpx; border-radius: 22rpx; background: #fff; box-shadow: 0 5rpx 18rpx rgba(38, 75, 55, .06); }
.card-head { display: flex; align-items: center; justify-content: space-between; gap: 16rpx; }
.title { flex: 1; color: #263b30; font-size: 28rpx; font-weight: 800; }
.status { padding: 6rpx 14rpx; border-radius: 10rpx; font-size: 20rpx; font-weight: 700; }
.status-0 { color: #e65100; background: #fff3e0; }
.status-1 { color: #2e7d32; background: #e8f5e9; }
.status-2 { color: #c62828; background: #ffebee; }
.status-3 { color: #546e7a; background: #eceff1; }
.summary { display: block; margin-top: 12rpx; color: #60736a; font-size: 24rpx; }
.meta { display: flex; justify-content: space-between; margin-top: 18rpx; padding-top: 16rpx; border-top: 1rpx solid #edf1ef; color: #98a39e; font-size: 19rpx; }
.comment { display: flex; flex-direction: column; gap: 7rpx; margin-top: 16rpx; padding: 16rpx; border-radius: 12rpx; background: #fff7f7; color: #7a4d4d; font-size: 22rpx; }
.comment-label { color: #c62828; font-weight: 700; }
.open-species { display: block; margin: 10px 0 0; padding: 8px 10px; color: #265c38; font-size: 14px; line-height: 1.6; background: #eff6ed; }
.open-species::after { border: 0; }
.biz-id { display: block; margin-top: 14rpx; color: #2e7d32; font-size: 21rpx; }
.empty { height: 65vh; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 16rpx; color: #8e9b95; font-size: 25rpx; }
.empty-icon { font-size: 68rpx; }
.more { padding: 24rpx; text-align: center; color: #9ca8a2; font-size: 21rpx; }
</style>
