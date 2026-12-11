<template>
  <view class="survey-hub field-page" :class="'theme-' + category">
    <text class="field-kicker">FIELD SURVEY / 野外采集</text>
    <text class="hub-title">今天，观察什么？</text>
    <text class="field-caption">选择调查类型，开始采集或查看已有记录。</text>
    <view class="category-tabs">
      <button v-for="item in categories" :key="item.id" :class="{ active: category === item.id }" @click="category = item.id"><uni-icons :type="item.icon" size="19" color="currentColor" /><text>{{ item.title }}</text></button>
    </view>
    <view class="category-intro" :key="category"><image class="category-image" :src="categoryVisual.image" mode="aspectFill" aria-hidden="true" /><view class="category-shade" /><view class="category-copy"><text class="category-eyebrow">{{ categoryVisual.label }}</text><text class="category-title">{{ activeCategory.title }}监测</text><text class="category-description">{{ activeCategory.description }}</text></view></view>
    <view class="directory-heading"><text>选择调查项目</text><text>{{ activeCategory.items.length }} 个入口</text></view>
    <view class="survey-items">
      <view v-for="(item, index) in activeCategory.items" :key="item.name" class="survey-item field-card" :class="{ 'has-create': item.create }">
        <view class="survey-item-top"><view class="survey-icon"><uni-icons :type="item.icon" size="24" color="currentColor" /></view><view class="survey-item-meta"><text class="item-name">{{ item.name }}</text><text class="field-caption">{{ item.description }}</text></view><text class="survey-number">{{ String(index + 1).padStart(2, '0') }}</text></view>
        <view class="survey-item-actions"><button v-if="item.create" class="collect-button" @click="open(item.create)"><uni-icons type="plus" size="15" color="currentColor" />开始采集</button><button class="records-button" @click="open(item.list)">{{ item.create ? '查看记录' : '进入管理' }} <uni-icons type="right" size="14" color="currentColor" /></button></view>
      </view>
    </view>
    <view class="hub-footnote"><uni-icons type="info" size="17" color="#78887a" /><text>新增采集提交后，由管理端审核。</text></view>
  </view>
</template>
<script setup lang="ts">
import { computed, ref } from 'vue';
const category = ref('plant');
const categoryVisual = computed(() => ({
  plant: { image: '/static/images/tree_bg.png', label: 'PLANTS / 植物群落' },
  animal: { image: '/static/images/bird_bg.png', label: 'WILDLIFE / 野生动物' },
  environment: { image: '/static/images/site_bg.png', label: 'ENVIRONMENT / 自然环境' }
}[category.value]!));
const categories = [
  { id: 'plant', title: '植物', icon: 'map', description: '从样地到物种，记录植物群落变化', items: [
    { name: '样地与样方', description: '建立样地 · 管理调查样方', icon: 'location', list: '/pages/plant/site', create: '' },
    ...[{ type: 1, name: '乔木', description: '株数、胸径、树高与冠幅' }, { type: 2, name: '灌木', description: '株丛数、基径、高度与盖度' }, { type: 3, name: '草本', description: '密度、多度、高度与盖度' }].map(item => ({ ...item, icon: 'compose', list: `/pages/plant/record-list?type=${item.type}`, create: `/pages/plant/record?type=${item.type}` }))
  ] },
  { id: 'animal', title: '动物', icon: 'paperplane', description: '分类调查与专项监测', items: [
    ['bird', '鸟类', '样线、样点与网捕调查'], ['mammal', '兽类', '样线与红外相机调查'], ['fish', '鱼类', '鱼类群落调查'], ['amphibian', '两栖类', '两栖动物调查'], ['reptile', '爬行类', '爬行动物调查'], ['nest', '鸟巢监测', '鸟巢建档与繁殖记录'], ['epidemic', '疫源疫病', '巡护与动物异常监测']
  ].map(([type, name, description]) => ({ name, description, icon: 'paperplane', list: `/pages/animal/record-list?animalClass=${type}`, create: '' })) },
  { id: 'environment', title: '环境', icon: 'map-pin-ellipse', description: '关注气象、水文和水环境变化', items: [
    ['meteorology', '气象监测', '气象指标与现场观测'], ['hydrology', '水文监测', '水文指标与观测记录'], ['water-quality', '水质监测', '水质指标与采样记录'], ['station', '监测站', '监测点位与基础信息']
  ].map(([type, name, description]) => ({ name, description, icon: type === 'station' ? 'map-pin-ellipse' : 'tune', list: `/pages/environment/list?type=${type}`, create: '' })) }
];
const activeCategory = computed(() => categories.find(item => item.id === category.value)!);
const open = (url: string) => uni.navigateTo({ url });
</script>
<style scoped>
.survey-hub { --category-color: #2c6548; --category-soft: #e9f0e3; --category-muted: #719362; padding: 30rpx 28rpx calc(170rpx + env(safe-area-inset-bottom)); background: #f7f8f4; }
.theme-animal { --category-color: #8b612d; --category-soft: #f5ecdd; --category-muted: #b29560; }.theme-environment { --category-color: #316f84; --category-soft: #e5eff3; --category-muted: #7a9faa; }
.field-kicker { font-size: 19rpx; color: #7e8a7d; letter-spacing: 2rpx; }.hub-title { display: block; font-size: 43rpx; font-weight: 700; margin: 12rpx 0 10rpx; }.survey-hub>.field-caption { font-size: 25rpx; }
.category-tabs { display: flex; gap: 12rpx; margin: 28rpx 0 22rpx; }.category-tabs button { flex: 1; display: flex; justify-content: center; align-items: center; gap: 12rpx; margin: 0; padding: 0 12rpx; font-size: 28rpx; color: #778475; background: white; border: 1px solid #e1e6dc; border-radius: 14rpx; min-height: 82rpx; line-height: 1.4; }.category-tabs button::after,button::after { border: 0; }.category-tabs .active { background: var(--category-color); border-color: var(--category-color); color: white; font-weight: 600; }
.category-intro { position: relative; overflow: hidden; min-height: 248rpx; border-radius: 20rpx; background: var(--category-color); }.category-image,.category-shade { position: absolute; inset: 0; width: 100%; height: 100%; }.category-shade { background: linear-gradient(90deg,#102b20d9,#102b2070 65%,#102b201c); }.theme-animal .category-shade { background: linear-gradient(90deg,#372514d9,#37251460 70%,#37251415); }.theme-environment .category-shade { background: linear-gradient(90deg,#17394ad9,#17394a60 70%,#17394a15); }.category-copy { position: relative; z-index: 1; padding: 30rpx; }.category-eyebrow { color: #e5e9d6; font-size: 20rpx; letter-spacing: 2rpx; }.category-title { display: block; font-size: 42rpx; font-weight: 650; color: white; margin: 18rpx 0 12rpx; }.category-description { display: block; color: #f0f2e9; font-size: 25rpx; max-width: 480rpx; line-height: 1.6; }
.directory-heading { display: flex; justify-content: space-between; align-items: center; margin: 26rpx 2rpx 16rpx; font-size: 28rpx; font-weight: 600; color: #344a39; }.directory-heading text:last-child { font-size: 23rpx; font-weight: 400; color: #7b8975; }
.survey-items { display: flex; flex-direction: column; gap: 16rpx; }.survey-item { position: relative; padding: 22rpx; border-radius: 18rpx; border-color: #e4e8df; }.survey-item-top { display: flex; align-items: center; gap: 20rpx; }.survey-icon { width: 72rpx; height: 76rpx; display: flex; align-items: center; justify-content: center; border-radius: 15rpx; background: var(--category-soft); color: var(--category-color); flex-shrink: 0; }.survey-item-meta { flex: 1; min-width: 0; }.item-name { display: block; font-size: 30rpx; font-weight: 600; margin-bottom: 7rpx; }.survey-item-meta .field-caption { font-size: 24rpx; color: #778471; line-height: 1.4; }.survey-number { font-size: 25rpx; color: #b4bea9; font-weight: 500; align-self: flex-start; }
.survey-item-actions { display: flex; justify-content: flex-end; gap: 18rpx; margin: 14rpx 0 0 92rpx; }.survey-item-actions button { display: flex; align-items: center; justify-content: center; gap: 8rpx; margin: 0; font-size: 25rpx; line-height: 1.3; min-height: 70rpx; border-radius: 10rpx; padding: 0 18rpx; }.collect-button { background: var(--category-soft); color: var(--category-color); flex: 1; font-weight: 600; }.records-button { background: transparent; color: var(--category-color); flex: 1; }.survey-item:not(.has-create) .survey-item-actions { margin-top: 6rpx; }.survey-item:not(.has-create) .records-button { flex: none; min-height: 58rpx; padding-right: 0; }.hub-footnote { display: flex; align-items: center; gap: 10rpx; justify-content: center; color: #74846f; font-size: 23rpx; margin: 30rpx 0; }
.survey-item:not(.has-create) { display: flex; align-items: center; gap: 12rpx; }.survey-item:not(.has-create) .survey-item-top { flex: 1; min-width: 0; gap: 14rpx; }.survey-item:not(.has-create) .survey-number { display: none; }.survey-item:not(.has-create) .survey-item-actions { margin: 0; flex-shrink: 0; }.survey-item:not(.has-create) .records-button { white-space: nowrap; font-size: 24rpx; padding: 0; min-height: 76rpx; }
@media (prefers-reduced-motion: no-preference) { .category-intro { animation: category-reveal .18s ease-out; } @keyframes category-reveal { from { opacity: .5; transform: translateY(4px); } to { opacity: 1; transform: translateY(0); } } }
</style>
