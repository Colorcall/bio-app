<template>
  <view class="page">
    <scroll-view scroll-x class="kind-tabs" :show-scrollbar="false">
      <view class="kind-row">
        <view
          v-for="item in kinds"
          :key="item.value"
          class="kind-tab"
          :class="{ active: kind === item.value }"
          @click="switchKind(item.value)"
        >
          <text class="kind-icon">{{ item.icon }}</text>
          <text>{{ item.label }}</text>
        </view>
      </view>
    </scroll-view>

    <view class="search-bar">
      <uni-icons type="search" size="18" color="#8a9a93" />
      <input
        v-model="keyword"
        class="search-input"
        :placeholder="`搜索${config.title}名称`"
        confirm-type="search"
        @confirm="load(true)"
      />
      <text v-if="keyword" class="clear" @click="clearSearch">×</text>
    </view>

    <scroll-view scroll-y class="record-scroll" @scrolltolower="loadMore">
      <view v-if="loading" class="state">正在加载{{ config.title }}数据...</view>
      <view v-else-if="records.length === 0" class="state">
        <text class="state-icon">{{ config.icon }}</text>
        <text>暂无{{ config.title }}数据</text>
      </view>
      <view v-else class="cards">
        <view v-for="record in records" :key="record.id" class="record-card" @click="editRecord(record)">
          <view class="card-head">
            <view class="title-wrap">
              <view class="icon-box" :style="{ backgroundColor: config.color + '18' }">{{ config.icon }}</view>
              <view class="title-meta">
                <text class="record-title">{{ recordName(record) }}</text>
                <text class="record-date">{{ displayDate(record[config.dateKey]) }}</text>
              </view>
            </view>
            <uni-icons type="right" size="16" color="#b4c0ba" />
          </view>
          <view class="metrics">
            <view v-for="metric in visibleSummary(record)" :key="metric.key" class="metric">
              <text class="metric-label">{{ metric.label }}</text>
              <text class="metric-value">{{ metric.value }}</text>
            </view>
          </view>
          <view v-if="kind === 'station'" class="station-map-link" @click.stop="viewMap(record)">地图位置 ›</view>
        </view>
      </view>
      <view v-if="records.length" class="more">{{ finished ? '已加载全部数据' : (loadingMore ? '加载中...' : '上拉加载更多') }}</view>
      <view class="bottom-space"></view>
    </scroll-view>

    <view class="add-button" :style="{ backgroundColor: config.color }" @click="createRecord">
      <uni-icons type="plusempty" size="22" color="#fff" />
      <text>新增</text>
    </view>
  </view>
</template>

<script lang="ts">
import { computed, defineComponent, onMounted, ref } from 'vue';
import { onShow } from '@dcloudio/uni-app';
import { environmentApi, type EnvironmentKind } from '@/api/environment';
import { environmentConfigs, isEnvironmentKind } from './form-config';
import { surveyMapUrl } from '@/api/webgis/survey-records';

export default defineComponent({
  name: 'EnvironmentList',
  setup() {
    const viewMap = (record: any) => uni.navigateTo({ url: surveyMapUrl('station', record.id) });
    const kind = ref<EnvironmentKind>('meteorology');
    const keyword = ref('');
    const records = ref<any[]>([]);
    const pageNo = ref(1);
    const pageSize = 15;
    const loading = ref(false);
    const loadingMore = ref(false);
    const finished = ref(false);
    const initialized = ref(false);

    const kinds: Array<{ value: EnvironmentKind; label: string; icon: string }> = [
      { value: 'meteorology', label: '气象', icon: '🌦️' },
      { value: 'hydrology', label: '水文', icon: '🌊' },
      { value: 'water-quality', label: '水质', icon: '💧' },
      { value: 'station', label: '监测站', icon: '📡' }
    ];
    const config = computed(() => environmentConfigs[kind.value]);

    const readRouteKind = () => {
      const pages = getCurrentPages();
      const page = pages[pages.length - 1] as any;
      const value = String(page?.$page?.options?.type || page?.options?.type || '');
      if (isEnvironmentKind(value)) kind.value = value;
    };

    const load = async (reset = false) => {
      if (reset) {
        pageNo.value = 1;
        finished.value = false;
        loading.value = true;
      } else {
        if (finished.value || loadingMore.value) return;
        loadingMore.value = true;
      }
      try {
        const params: any = { pageNo: pageNo.value, pageSize };
        if (keyword.value.trim()) params[config.value.searchKey] = keyword.value.trim();
        const data: any = await environmentApi.getPage(kind.value, params);
        const rows = Array.isArray(data?.list) ? data.list : [];
        records.value = reset ? rows : records.value.concat(rows);
        finished.value = records.value.length >= Number(data?.total || 0) || rows.length < pageSize;
      } catch (e) {
        if (reset) records.value = [];
      } finally {
        loading.value = false;
        loadingMore.value = false;
      }
    };

    const switchKind = (value: EnvironmentKind) => {
      if (kind.value === value) return;
      kind.value = value;
      keyword.value = '';
      uni.setNavigationBarTitle({ title: config.value.title });
      load(true);
    };

    const clearSearch = () => {
      keyword.value = '';
      load(true);
    };
    const loadMore = () => {
      if (finished.value || loading.value || loadingMore.value) return;
      pageNo.value++;
      load(false);
    };
    const createRecord = () => uni.navigateTo({ url: `/pages/environment/record?type=${kind.value}` });
    const editRecord = (record: any) => uni.navigateTo({ url: `/pages/environment/record?type=${kind.value}&id=${record.id}` });
    const recordName = (record: any) => record[config.value.nameKey] || `未命名${config.value.title}`;
    const displayDate = (value: any) => value ? String(value).replace('T', ' ').substring(0, 19) : '未记录日期';
    const visibleSummary = (record: any) => config.value.summary
      .map((item) => {
        const raw = item.key === 'statusText' ? (Number(record.status) === 1 ? '启用' : '停用') : record[item.key];
        return { ...item, value: raw === null || raw === undefined || raw === '' ? '—' : `${raw}${item.unit || ''}` };
      })
      .filter((item) => item.value !== '—');

    onMounted(() => {
      readRouteKind();
      uni.setNavigationBarTitle({ title: config.value.title });
      initialized.value = true;
      load(true);
    });
    onShow(() => {
      if (initialized.value) load(true);
    });

    return {
      kind, kinds, config, keyword, records, loading, loadingMore, finished,
      load, loadMore, switchKind, clearSearch, createRecord, editRecord,
      recordName, displayDate, visibleSummary, viewMap
    };
  }
});
</script>

<style scoped>
.station-map-link { color:#28724c; font-size:25rpx; margin-top:18rpx; }
.page { height: 100vh; display: flex; flex-direction: column; background: #f4f8f6; }
.kind-tabs { flex-shrink: 0; background: #fff; white-space: nowrap; }
.kind-row { display: inline-flex; padding: 18rpx 24rpx; gap: 16rpx; }
.kind-tab { display: flex; align-items: center; gap: 8rpx; padding: 14rpx 24rpx; border-radius: 999rpx; background: #f0f4f2; color: #64746d; font-size: 24rpx; }
.kind-tab.active { color: #1b5e20; background: #e4f4e8; font-weight: 700; }
.kind-icon { font-size: 26rpx; }
.search-bar { margin: 22rpx 24rpx 6rpx; padding: 18rpx 22rpx; display: flex; align-items: center; background: #fff; border-radius: 18rpx; box-shadow: 0 4rpx 16rpx rgba(21, 73, 49, 0.05); }
.search-input { flex: 1; margin-left: 14rpx; font-size: 26rpx; }
.clear { padding: 0 8rpx; font-size: 36rpx; color: #a6b1ac; }
.record-scroll { flex: 1; height: 0; }
.cards { padding: 18rpx 24rpx; }
.record-card { padding: 26rpx; margin-bottom: 20rpx; background: #fff; border-radius: 22rpx; box-shadow: 0 5rpx 18rpx rgba(35, 72, 54, 0.06); }
.card-head, .title-wrap { display: flex; align-items: center; }
.card-head { justify-content: space-between; }
.icon-box { width: 72rpx; height: 72rpx; display: flex; align-items: center; justify-content: center; border-radius: 20rpx; font-size: 34rpx; }
.title-meta { margin-left: 18rpx; display: flex; flex-direction: column; }
.record-title { color: #24372e; font-size: 29rpx; font-weight: 800; }
.record-date { margin-top: 7rpx; color: #8b9992; font-size: 21rpx; }
.metrics { display: flex; flex-wrap: wrap; gap: 14rpx; margin-top: 22rpx; padding-top: 20rpx; border-top: 1rpx solid #edf1ef; }
.metric { min-width: 28%; display: flex; flex-direction: column; }
.metric-label { font-size: 20rpx; color: #93a099; }
.metric-value { margin-top: 6rpx; font-size: 24rpx; color: #3b5146; font-weight: 700; }
.state { height: 55vh; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 18rpx; color: #8c9a93; font-size: 25rpx; }
.state-icon { font-size: 70rpx; }
.more { padding: 18rpx; text-align: center; color: #a1ada7; font-size: 22rpx; }
.bottom-space { height: 150rpx; }
.add-button { position: fixed; right: 34rpx; bottom: 46rpx; z-index: 20; display: flex; align-items: center; gap: 8rpx; padding: 20rpx 30rpx; border-radius: 999rpx; color: #fff; font-size: 26rpx; font-weight: 700; box-shadow: 0 10rpx 28rpx rgba(31, 86, 57, 0.25); }
</style>
