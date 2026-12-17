<template>
  <view class="picker-mask" @click.self="emit('close')">
    <view class="picker-panel" role="dialog" aria-label="从名录选择物种">
      <view class="picker-header">
        <text>选择{{ kind === 'animal' ? '动物' : '植物' }}物种</text>
        <button size="mini" @click="emit('close')">关闭</button>
      </view>
      <view class="picker-search">
        <input v-model="keyword" placeholder="中文名、拉丁名或别名" confirm-type="search" @confirm="search()" />
        <button size="mini" @click="search()">搜索</button>
      </view>
      <text class="picker-status" v-if="savedAt">离线名录 · {{ formatFieldDate(savedAt) }}</text>
      <text class="picker-status" v-if="error">{{ error }}</text>
      <scroll-view scroll-y class="picker-list">
        <text v-if="!results.length && !error" class="picker-status">{{ busy ? '正在查找…' : '暂无匹配物种，可关闭后手工记录' }}</text>
        <view v-for="item in results" :key="item.id" class="picker-option" @click="emit('select', item)">
          <text>{{ item.chineseName || item.speciesNameLatin }}</text>
          <text>{{ item.speciesNameLatin }}</text>
          <text v-if="item.familyName || item.genusName">{{ [item.familyName, item.genusName].filter(Boolean).join(' · ') }}</text>
        </view>
        <button v-if="results.length < total" size="mini" :disabled="busy" @click="search(false)">加载更多</button>
      </scroll-view>
    </view>
  </view>
</template>

<script setup lang="ts">
import { formatFieldDate } from '@/utils/field-date';
import { onBeforeUnmount, onMounted, ref } from 'vue';
import { searchSurveySpecies, type SpeciesOption } from '@/utils/offline-reference';

const props = defineProps<{ kind: 'animal' | 'plant' }>();
const emit = defineEmits<{ (event: 'close'): void; (event: 'select', item: SpeciesOption): void }>();
const keyword = ref(''), error = ref(''), busy = ref(false), total = ref(0), savedAt = ref(0);
const results = ref<SpeciesOption[]>([]);
let applied = '', page = 0, revision = 0;

async function search(reset = true) {
  if (!reset && busy.value) return;
  if (reset) {
    applied = keyword.value.trim();
    results.value = [];
    savedAt.value = total.value = page = 0;
  }
  const current = ++revision;
  const nextPage = page + 1;
  busy.value = true;
  error.value = '';
  try {
    let response = await searchSurveySpecies(props.kind, applied, nextPage);
    // Online and downloaded lists may differ. Restart pagination after switching sources.
    const restart = page > 0 && response.savedAt !== savedAt.value;
    if (restart) response = await searchSurveySpecies(props.kind, applied, 1);
    if (current !== revision) return;
    results.value = restart || reset ? response.list : [...results.value, ...response.list];
    total.value = response.total;
    savedAt.value = response.savedAt;
    page = restart ? 1 : nextPage;
  } catch (e: any) {
    if (current === revision) error.value = e?.message || '名录加载失败，请检查网络后重试';
  } finally {
    if (current === revision) busy.value = false;
  }
}
onMounted(() => search());
onBeforeUnmount(() => { revision++; });
</script>

<style scoped>
.picker-mask { position: fixed; inset: 0; z-index: 2000; background: #142e2188; display: flex; align-items: flex-end; }
.picker-panel { width: 100%; padding: 24rpx 24rpx calc(24rpx + env(safe-area-inset-bottom)); background: #fff; border-radius: 28rpx 28rpx 0 0; box-sizing: border-box; }
.picker-header,.picker-search { display: flex; align-items: center; justify-content: space-between; gap: 16rpx; margin-bottom: 18rpx; }
.picker-header { color: #264c37; font-size: 32rpx; font-weight: 700; }
.picker-header button,.picker-search button { margin: 0; flex-shrink: 0; }
.picker-search input { flex: 1; min-width: 0; padding: 14rpx; background: #f0f5ef; border-radius: 10rpx; font-size: 26rpx; }
.picker-list { height: 42vh; }
.picker-status { display: block; padding: 10rpx 0; font-size: 24rpx; color: #5d6f64; }
.picker-option { padding: 20rpx 6rpx; border-bottom: 1rpx solid #e5ece6; overflow-wrap: anywhere; }
.picker-option text { display: block; font-size: 25rpx; color: #52705c; }
.picker-option text:first-child { font-weight: 700; font-size: 28rpx; color: #243e30; }
</style>
