<template>
  <view class="species-lib">
    <!-- 顶部：动物/植物切换 + 搜索 -->
    <view class="lib-header">
      <view class="seg">
        <view class="seg-item" :class="{ active: type === 'animal' }" @click="switchType('animal')">动物</view>
        <view class="seg-item" :class="{ active: type === 'plant' }" @click="switchType('plant')">植物</view>
      </view>
      <view class="lib-search">
        <uni-icons type="search" size="18" color="#9aa0a6" />
        <input class="lib-search-input" v-model="keyword" :placeholder="`搜索${type === 'animal' ? '动物' : '植物'}名称`"
               confirm-type="search" @confirm="onSearch" />
        <text v-if="keyword" class="lib-search-clear" @click="clearSearch">×</text>
      </view>
    </view>

    <!-- 列表 -->
    <scroll-view scroll-y class="lib-scroll" @scrolltolower="loadMore">
      <view v-if="loading" class="lib-tip">
        <text class="lib-spin">✦</text>
        <text>正在加载名录...</text>
      </view>
      <view v-else-if="list.length === 0" class="lib-tip">
        <text class="lib-empty-icon">🔍</text>
        <text>未找到相关物种</text>
      </view>

      <view v-else class="card-grid">
        <view class="sp-card" v-for="item in list" :key="item.id" @click="openDetail(item)">
          <view class="sp-img-wrap">
            <image v-if="item.image" class="sp-img" :src="item.image" mode="aspectFill" />
            <view v-else class="sp-img-empty"><text>{{ type === 'animal' ? '🦌' : '🌿' }}</text></view>
            <text v-if="item.protection" class="sp-protect">{{ item.protection }}</text>
          </view>
          <view class="sp-body">
            <text class="sp-name">{{ item.name || '未命名' }}</text>
            <text class="sp-latin">{{ item.latin || '—' }}</text>
            <text v-if="item.family" class="sp-family">{{ item.family }}</text>
          </view>
        </view>
      </view>

      <view v-if="!loading && list.length > 0" class="lib-more">
        <text>{{ finished ? '已经到底啦' : (loadingMore ? '加载中...' : '上拉加载更多') }}</text>
      </view>
      <view class="lib-bottom-pad"></view>
    </scroll-view>

    <!-- 详情弹层 -->
    <view v-if="detail" class="detail-mask" @click="closeDetail">
      <view class="detail-sheet" @click.stop>
        <view class="detail-handle"></view>
        <scroll-view scroll-y class="detail-scroll">
          <image v-if="detail.image" class="detail-img" :src="detail.image" mode="aspectFill" />
          <view v-else class="detail-img detail-img-empty"><text>{{ type === 'animal' ? '🦌' : '🌿' }}</text></view>
          <view class="detail-pad">
            <view class="detail-title-row">
              <text class="detail-name">{{ detail.name }}</text>
              <text v-if="detail.protection" class="detail-badge">{{ detail.protection }}</text>
            </view>
            <text class="detail-latin">{{ detail.latin }}</text>
            <view class="detail-taxo">
              <text v-if="detail.class" class="taxo-chip">纲 {{ detail.class }}</text>
              <text v-if="detail.order" class="taxo-chip">目 {{ detail.order }}</text>
              <text v-if="detail.family" class="taxo-chip">科 {{ detail.family }}</text>
              <text v-if="detail.endangered" class="taxo-chip danger">{{ detail.endangered }}</text>
            </view>
            <view v-if="detail.alias" class="detail-block">
              <text class="detail-label">别名</text>
              <text class="detail-text">{{ detail.alias }}</text>
            </view>
            <view v-if="detail.morphology" class="detail-block">
              <text class="detail-label">形态特征</text>
              <text class="detail-text">{{ detail.morphology }}</text>
            </view>
            <view v-if="detail.habitat" class="detail-block">
              <text class="detail-label">栖息生境</text>
              <text class="detail-text">{{ detail.habitat }}</text>
            </view>
            <view v-if="detail.distribution" class="detail-block">
              <text class="detail-label">分布</text>
              <text class="detail-text">{{ detail.distribution }}</text>
            </view>
          </view>
        </scroll-view>
        <view class="detail-close" @click="closeDetail">关闭</view>
      </view>
    </view>
  </view>
</template>

<script lang="ts">
import { defineComponent, ref } from 'vue';
import { speciesApi } from '@/api/bio/species';

export default defineComponent({
  name: 'SpeciesLibrary',
  setup() {
    const type = ref<'animal' | 'plant'>('animal');
    const keyword = ref('');
    const list = ref<any[]>([]);
    const pageNo = ref(1);
    const pageSize = 20;
    const total = ref(0);
    const loading = ref(false);
    const loadingMore = ref(false);
    const finished = ref(false);
    const detail = ref<any>(null);

    const pick = (...vals: any[]) => vals.find((v) => v && typeof v === 'string') || '';

    const normalize = (raw: any) => {
      if (type.value === 'animal') {
        return {
          id: raw.animalId,
          name: raw.chineseName,
          latin: raw.speciesNameLatin,
          image: pick(raw.appearanceImageUrl, raw.headImageUrl, raw.bodyImageUrl, raw.habitatImageUrl, raw.tailImageUrl, raw.limpsImageUrl),
          protection: raw.protectionLevel,
          endangered: raw.endangeredLevel,
          family: raw.familyName,
          order: raw.orderName,
          class: raw.className,
          alias: raw.alias,
          morphology: raw.morphology,
          habitat: raw.habitat,
          distribution: raw.distributionDescription
        };
      }
      return {
        id: raw.plantId,
        name: raw.chineseName,
        latin: raw.speciesNameLatin,
        image: pick(raw.wholeImageUrl, raw.communityImageUrl, raw.leafImageUrl, raw.flowerImageUrl, raw.fruitImageUrl, raw.stemImageUrl, raw.rootImageUrl),
        protection: raw.protectionLevel,
        endangered: raw.endangeredLevel,
        family: raw.familyName,
        order: raw.orderName,
        class: raw.className,
        alias: raw.alias,
        morphology: raw.morphology,
        habitat: raw.habitat,
        distribution: raw.distributionDescription
      };
    };

    const fetchPage = async (reset: boolean) => {
      if (reset) {
        pageNo.value = 1;
        finished.value = false;
        loading.value = true;
      } else {
        if (finished.value || loadingMore.value) return;
        loadingMore.value = true;
      }
      try {
        const params: any = { pageNo: pageNo.value, pageSize, displayed: true };
        if (keyword.value) params.chineseName = keyword.value;
        const data = type.value === 'animal'
          ? await speciesApi.getAnimalPage(params)
          : await speciesApi.getPlantPage(params);
        const rows = (data && (data as any).list) || [];
        total.value = (data && (data as any).total) || 0;
        const mapped = rows.map(normalize);
        list.value = reset ? mapped : list.value.concat(mapped);
        if (list.value.length >= total.value || rows.length < pageSize) {
          finished.value = true;
        }
      } catch (e) {
        console.log('加载名录失败', e);
        if (reset) list.value = [];
      } finally {
        loading.value = false;
        loadingMore.value = false;
      }
    };

    const switchType = (t: 'animal' | 'plant') => {
      if (type.value === t) return;
      type.value = t;
      keyword.value = '';
      fetchPage(true);
    };

    const onSearch = () => fetchPage(true);
    const clearSearch = () => { keyword.value = ''; fetchPage(true); };

    const loadMore = () => {
      if (finished.value || loadingMore.value || loading.value) return;
      pageNo.value++;
      fetchPage(false);
    };

    const openDetail = (item: any) => { detail.value = item; };
    const closeDetail = () => { detail.value = null; };

    fetchPage(true);

    return {
      type, keyword, list, loading, loadingMore, finished, detail,
      switchType, onSearch, clearSearch, loadMore, openDetail, closeDetail
    };
  }
});
</script>

<style scoped>
.species-lib { display: flex; flex-direction: column; height: 100%; }

/* 头部 */
.lib-header { padding: 24rpx 24rpx 12rpx; background: #f7fbfa; }
.seg { display: flex; background: #eef2f0; border-radius: 16rpx; padding: 6rpx; margin-bottom: 20rpx; }
.seg-item { flex: 1; text-align: center; font-size: 26rpx; font-weight: 700; color: #7f8c8d; padding: 16rpx 0; border-radius: 12rpx; transition: all 0.2s; }
.seg-item.active { background: #fff; color: #2e7d32; box-shadow: 0 4rpx 12rpx rgba(0,0,0,0.06); }
.lib-search { display: flex; align-items: center; background: #fff; border-radius: 16rpx; padding: 16rpx 22rpx; border: 1rpx solid #e6ebe8; }
.lib-search-input { flex: 1; font-size: 26rpx; margin-left: 12rpx; }
.lib-search-clear { font-size: 36rpx; color: #bbb; padding: 0 8rpx; line-height: 1; }

/* 列表 */
.lib-scroll { flex: 1; height: 0; padding: 0 24rpx; }
.lib-tip { display: flex; flex-direction: column; align-items: center; justify-content: center; padding: 140rpx 0; color: #9aa0a6; font-size: 26rpx; gap: 16rpx; }
.lib-spin { font-size: 48rpx; color: #2e7d32; animation: spin 1.4s linear infinite; }
.lib-empty-icon { font-size: 70rpx; }
@keyframes spin { 100% { transform: rotate(360deg); } }

.card-grid { display: flex; flex-wrap: wrap; gap: 20rpx; padding-top: 16rpx; }
.sp-card { width: calc(50% - 10rpx); background: #fff; border-radius: 20rpx; overflow: hidden; box-shadow: 0 6rpx 18rpx rgba(0,0,0,0.05); }
.sp-img-wrap { position: relative; width: 100%; height: 220rpx; background: #eef3f0; }
.sp-img { width: 100%; height: 100%; }
.sp-img-empty { width: 100%; height: 100%; display: flex; align-items: center; justify-content: center; font-size: 60rpx; }
.sp-protect { position: absolute; left: 12rpx; top: 12rpx; background: rgba(229,57,53,0.92); color: #fff; font-size: 18rpx; padding: 4rpx 12rpx; border-radius: 8rpx; font-weight: 600; max-width: 80%; overflow: hidden; }
.sp-body { padding: 16rpx 18rpx 20rpx; }
.sp-name { font-size: 28rpx; font-weight: 800; color: #1c2833; display: block; }
.sp-latin { font-size: 20rpx; color: #95a5a6; font-style: italic; margin-top: 6rpx; display: block; }
.sp-family { font-size: 20rpx; color: #2e7d32; background: #e8f5e9; padding: 2rpx 12rpx; border-radius: 8rpx; margin-top: 12rpx; display: inline-block; }

.lib-more { text-align: center; padding: 28rpx 0; color: #b0b8b4; font-size: 22rpx; }
.lib-bottom-pad { height: 40rpx; }

/* 详情弹层 */
.detail-mask { position: fixed; left: 0; right: 0; top: 0; bottom: 0; background: rgba(0,0,0,0.5); z-index: 200; display: flex; align-items: flex-end; }
.detail-sheet { width: 100%; max-height: 86vh; background: #fff; border-radius: 32rpx 32rpx 0 0; display: flex; flex-direction: column; overflow: hidden; }
.detail-handle { width: 80rpx; height: 8rpx; border-radius: 4rpx; background: #e0e0e0; margin: 16rpx auto 0; }
.detail-scroll { flex: 1; }
.detail-img { width: 100%; height: 380rpx; }
.detail-img-empty { display: flex; align-items: center; justify-content: center; font-size: 100rpx; background: #eef3f0; }
.detail-pad { padding: 28rpx 32rpx 20rpx; }
.detail-title-row { display: flex; align-items: center; justify-content: space-between; }
.detail-name { font-size: 38rpx; font-weight: 800; color: #1c2833; }
.detail-badge { font-size: 20rpx; color: #fff; background: #e53935; padding: 6rpx 16rpx; border-radius: 10rpx; font-weight: 600; }
.detail-latin { font-size: 24rpx; color: #95a5a6; font-style: italic; margin-top: 8rpx; display: block; }
.detail-taxo { display: flex; flex-wrap: wrap; gap: 12rpx; margin-top: 20rpx; }
.taxo-chip { font-size: 20rpx; color: #546e7a; background: #f0f4f8; padding: 6rpx 16rpx; border-radius: 10rpx; }
.taxo-chip.danger { color: #e65100; background: #fff3e0; }
.detail-block { margin-top: 26rpx; }
.detail-label { font-size: 24rpx; font-weight: 800; color: #2e7d32; display: block; margin-bottom: 10rpx; }
.detail-text { font-size: 25rpx; color: #455a64; line-height: 1.7; }
.detail-close { text-align: center; padding: 26rpx 0; font-size: 28rpx; font-weight: 700; color: #2e7d32; border-top: 1rpx solid #f0f0f0; }
</style>
