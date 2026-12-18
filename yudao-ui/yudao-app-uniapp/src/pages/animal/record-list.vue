<template>
  <view class="page-root">
    <!-- 动态背景和标题 -->
    <view class="top-bar" :style="{ backgroundImage: `url(${bgImage})` }">
      <view class="top-overlay"></view>
      <view class="top-content">
        <text class="top-title">{{ pageTitle }}</text>
        <text class="top-sub">{{ pageSubTitle }}</text>
      </view>
    </view>

    <view class="local-record-link" @click="openOfflineRecords">保存后找不到数据？查看本地暂存（可修改／删除） ›</view>
    <!-- 搜索 -->
    <view v-if="supported" class="search-wrapper">
      <uni-icons type="search" size="20" color="#999"></uni-icons>
      <input type="text" v-model="searchQuery" placeholder="搜索地点 / 记录人 / 调查方法" class="search-input" />
    </view>

    <!-- 未接入类群占位 -->
    <view v-if="!supported" class="building-box">
      <text class="building-icon">🚧</text>
      <text class="building-text">{{ pageTitle }} 移动端数据对接建设中</text>
      <text class="building-hint">该类群可先在电脑端管理后台录入与查看</text>
    </view>

    <!-- 监测事件列表（鸟类/兽类，真实接口） -->
    <scroll-view v-else scroll-y class="list-scroll">
      <view v-if="loading" class="loading-box">
        <text class="loading-spinner">✨</text>
        <text>正在同步云端监测数据...</text>
      </view>
      <view v-else-if="filteredList.length === 0" class="empty-box">
        <text class="empty-icon">📭</text>
        <text class="empty-text">暂无监测记录，点击下方按钮采集</text>
      </view>
      <view v-else>
        <view class="record-card" v-for="(item, idx) in filteredList" :key="item.id">
          <!-- 摘要行 -->
          <view class="card-header" @click="toggleExpand(idx)">
            <view class="header-main">
              <view class="header-top">
                <text class="card-name">{{ item.location || '未知地点' }}</text>
                <text v-if="item.method" class="trace-badge">{{ item.method }}</text>
              </view>
              <view class="header-meta">
                <text class="meta-person">🧑‍🌾 {{ item.person || '--' }}</text>
                <text class="meta-time">🕒 {{ item.time }}</text>
              </view>
              <view class="header-chips">
                <text v-if="item.code" class="meta-chip">📋 {{ item.code }}</text>
                <text v-if="item.weather" class="meta-chip">☁️ {{ item.weather }}</text>
                <text v-if="item.habitat" class="meta-chip">🌿 {{ item.habitat }}</text>
              </view>
            </view>
            <view class="expand-btn" :class="{ 'is-expanded': expandedIdx === idx }">
              <text class="expand-arrow">▼</text>
            </view>
          </view>

          <!-- 展开：物种明细 -->
          <view class="record-map-actions"><text @click.stop="viewMap(item)">地图位置</text><text @click.stop="viewDetail(item)">调查详情 ›</text></view>
          <view class="species-detail" :class="{ 'show-detail': expandedIdx === idx }">
            <view class="detail-inner" v-if="expandedIdx === idx">
              <view v-if="item.speciesLoading" class="detail-loading"><text>加载物种明细...</text></view>
              <view v-else-if="!item.speciesList || item.speciesList.length === 0" class="detail-empty">
                <text>该记录暂无物种明细</text>
              </view>
              <view v-else>
                <view class="species-item" v-for="(sp, si) in item.speciesList" :key="si">
                  <view class="sp-name-row">
                    <text class="sp-cn">{{ sp.name || '未命名物种' }}</text>
                    <text class="sp-lat" v-if="sp.latin">{{ sp.latin }}</text>
                  </view>
                  <view class="sp-metrics">
                    <view class="metric-box" v-if="sp.count != null"><text class="m-label">数量</text><text class="m-val">{{ sp.count }}</text></view>
                    <view class="metric-box" v-if="sp.extraLabel"><text class="m-label">{{ sp.extraLabel }}</text><text class="m-val">{{ sp.extraVal }}</text></view>
                  </view>
                </view>
              </view>
            </view>
          </view>
        </view>
      </view>
    </scroll-view>

    <!-- 悬浮创建按钮 -->
    <button v-if="supported" class="fab-btn" hover-class="btn-hover" @click="goToRecord">
      <text class="fab-icon">+</text>
      <text class="fab-text">采集记录</text>
    </button>
  </view>
</template>

<script lang="ts">
import { defineComponent, ref, computed } from 'vue';
import { onShow } from '@dcloudio/uni-app';
import { birdMonitorApi } from '@/api/animal/bird-monitor';
import { mammalMonitorApi } from '@/api/animal/mammal-monitor';
import { fishMonitorApi } from '@/api/animal/fish-monitor';
import { amphibMonitorApi } from '@/api/animal/amphib-monitor';
import { reptileMonitorApi } from '@/api/animal/reptile-monitor';
import { nestMonitorApi } from '@/api/animal/nest-monitor';
import { epidemicMonitorApi } from '@/api/animal/epidemic-monitor';
import { surveyMapUrl, surveyDetailUrl } from '@/api/webgis/survey-records';

export default defineComponent({
  name: 'AnimalRecordList',
  setup() {
    const openOfflineRecords = () => uni.navigateTo({ url: '/pages/offline/list' });
    const animalClass = ref('bird');
    // Nest monitoring and epidemic records do not store their own GPS position.
    const viewMap = (item: any) => {
      if (animalClass.value === 'nest' || animalClass.value === 'epidemic') { uni.showToast({ title: '该类记录不保存独立位置，请在鸟巢档案或监测站查看。', icon: 'none' }); return; }
      uni.navigateTo({ url: surveyMapUrl(animalClass.value, item.id) });
    };
    const viewDetail = (item: any) => {
      if (animalClass.value === 'nest' || animalClass.value === 'epidemic') { uni.showToast({ title: '点击记录标题可展开监测明细。', icon: 'none' }); return; }
      uni.navigateTo({ url: surveyDetailUrl(animalClass.value, item.id) });
    };
    const searchQuery = ref('');
    const loading = ref(false);
    const records = ref<any[]>([]);
    const expandedIdx = ref<number | null>(null);

    // 各类群页面配置；supported=true 表示移动端已对接真实后端接口
    const pageConfig: Record<string, any> = {
      bird: { title: '🦅 鸟类监测', sub: '记录不同生境下的鸟类多样性', bg: '/static/images/bird_bg.png', supported: true },
      mammal: { title: '🐅 兽类监测', sub: '野生兽类种群与分布监测', bg: '/static/images/mammal_bg.png', supported: true },
      fish: { title: '🐟 鱼类监测', sub: '水生鱼类及水体环境调查', bg: '/static/images/fish_bg.png', supported: true },
      amphibian: { title: '🐸 两栖动物', sub: '两栖类物种与种群监测', bg: '/static/images/amphibian_bg.png', supported: true },
      reptile: { title: '🦎 爬行动物', sub: '爬行类物种与种群监测', bg: '/static/images/amphibian_bg.png', supported: true },
      nest: { title: '🐣 鸟巢监测', sub: '鸟巢建档、占巢与繁殖记录', bg: '/static/images/bird_bg.png', supported: true },
      epidemic: { title: '🛡️ 疫源疫病监测', sub: '监测站巡护、种群与异常情况记录', bg: '/static/images/mammal_bg.png', supported: true }
    };

    const pageTitle = computed(() => pageConfig[animalClass.value]?.title || '动物监测');
    const pageSubTitle = computed(() => pageConfig[animalClass.value]?.sub || '');
    const bgImage = computed(() => pageConfig[animalClass.value]?.bg || '/static/images/bird_bg.png');
    const supported = computed(() => !!pageConfig[animalClass.value]?.supported);

    const formatTime = (t: any) => {
      if (!t) return '--';
      return String(t).substring(0, 16).replace('T', ' ');
    };

    // 将后端主表记录归一化为统一展示结构
    const normalizeRecord = (raw: any) => {
      if (animalClass.value === 'bird') {
        return {
          id: raw.id,
          location: raw.locationName,
          person: raw.observer,
          time: formatTime(raw.eventDate),
          method: raw.observationMethod,
          weather: raw.weather,
          habitat: '',
          code: raw.reportId,
          speciesList: null,
          speciesLoading: false
        };
      }
      if (animalClass.value === 'mammal') {
        return {
          id: raw.id,
          location: raw.surveyLocation,
          person: raw.noteTaker,
          time: formatTime(raw.surveyDate),
          method: raw.surveyType,
          weather: raw.weather,
          habitat: raw.habitat,
          code: raw.recordCode,
          speciesList: null,
          speciesLoading: false
        };
      }
      if (animalClass.value === 'fish') {
        return {
          id: raw.id,
          location: raw.waterBody || raw.sectionName,
          person: raw.observers,
          time: formatTime(raw.surveyDate),
          method: raw.surveyType,
          weather: raw.weather,
          habitat: '',
          code: raw.surveyCode,
          speciesList: null,
          speciesLoading: false
        };
      }
      if (animalClass.value === 'nest') {
        const resultMap: Record<string, string> = { '1': '成功', '2': '失败', '3': '未繁殖' };
        return {
          id: raw.id,
          location: raw.location || raw.nestCode,
          person: raw.observer,
          time: formatTime(raw.monitorDate || raw.monitorYear),
          method: '单巢监测',
          weather: '',
          habitat: raw.isOccupied ? '已占巢' : '未占巢',
          code: raw.nestCode,
          speciesList: [{
            name: raw.species || '未记录繁殖鸟种',
            latin: '',
            count: raw.chickCount ?? null,
            extraLabel: '繁殖结果',
            extraVal: resultMap[String(raw.breedingResult)] || raw.breedingResult || '未填写'
          }],
          speciesLoading: false
        };
      }
      if (animalClass.value === 'epidemic') {
        return {
          id: raw.id,
          location: raw.stationName || raw.patrolRoute,
          person: raw.monitorUser,
          time: formatTime(raw.monitorDate),
          method: '巡护监测',
          weather: '',
          habitat: raw.patrolRoute,
          code: raw.stationId ? `监测站 ${raw.stationId}` : '',
          speciesList: [{
            name: raw.speciesName || '未记录物种',
            latin: '',
            count: raw.populationCount ?? null,
            extraLabel: raw.ecoFeatures ? '生态特征' : '',
            extraVal: raw.ecoFeatures || ''
          }],
          speciesLoading: false
        };
      }
      // amphibian / reptile
      return {
        id: raw.id,
        location: raw.siteName,
        person: raw.observers || raw.recorder,
        time: formatTime(raw.surveyDate),
        method: raw.surveyType,
        weather: raw.weather,
        habitat: raw.habitatType,
        code: raw.surveyCode,
        speciesList: null,
        speciesLoading: false
      };
    };

    // 各类群列表 API 分派
    const listApi: Record<string, (params: any) => Promise<any>> = {
      bird: (p) => birdMonitorApi.getBirdMonitorPage(p),
      mammal: (p) => mammalMonitorApi.getMammalMonitorPage(p),
      fish: (p) => fishMonitorApi.getFishMonitorPage(p),
      amphibian: (p) => amphibMonitorApi.getAmphibMonitorPage(p),
      reptile: (p) => reptileMonitorApi.getReptileMonitorPage(p),
      nest: (p) => nestMonitorApi.getNestRecordPage(p),
      epidemic: (p) => epidemicMonitorApi.getRecordPage(p)
    };

    const fetchRecords = async () => {
      if (!supported.value) {
        records.value = [];
        return;
      }
      loading.value = true;
      expandedIdx.value = null;
      try {
        const params = { pageNo: 1, pageSize: 50 };
        const fn = listApi[animalClass.value];
        const data = fn ? await fn(params) : null;
        const list = (data && (data as any).list) || [];
        records.value = list.map(normalizeRecord);
      } catch (e) {
        console.log('获取动物监测记录失败', e);
        records.value = [];
      } finally {
        loading.value = false;
      }
    };

    // 归一化子表物种明细（兼容不同 DO 字段命名）
    const normalizeSpecies = (raw: any) => {
      if (animalClass.value === 'bird') {
        const adult = raw.countAdult ?? 0;
        const juv = raw.countJuvenile ?? 0;
        return {
          name: raw.scientificName,
          latin: raw.latinName,
          count: adult + juv || null,
          extraLabel: raw.behaviorType ? '行为' : (raw.habitatType ? '生境' : ''),
          extraVal: raw.behaviorType || raw.habitatType || ''
        };
      }
      if (animalClass.value === 'mammal') {
        return {
          name: raw.speciesName,
          latin: '',
          count: raw.individualCount ?? null,
          extraLabel: raw.traceType ? '痕迹类型' : (raw.traceCount != null ? '痕迹数' : ''),
          extraVal: raw.traceType || (raw.traceCount != null ? raw.traceCount : '')
        };
      }
      if (animalClass.value === 'fish') {
        return {
          name: raw.chineseName || raw.speciesName,
          latin: raw.scientificName || '',
          count: raw.count ?? raw.eggCount ?? raw.releaseCount ?? null,
          extraLabel: raw.gearMethod ? '渔具' : (raw.actionType ? '类型' : ''),
          extraVal: raw.gearMethod || raw.actionType || ''
        };
      }
      // amphibian / reptile
      const total = (raw.countAdult ?? 0) + (raw.countSubadult ?? 0) + (raw.countLarva ?? 0)
        + (raw.countFemale ?? 0) + (raw.countMale ?? 0) + (raw.countJuv ?? 0);
      return {
        name: raw.speciesCn || raw.chineseName,
        latin: raw.speciesSci || raw.scientificName || '',
        count: total || raw.count || null,
        extraLabel: raw.behaviorType ? '行为' : (raw.habitatType ? '生境' : ''),
        extraVal: raw.behaviorType || raw.habitatType || ''
      };
    };

    // 展开时默认加载主要子表
    const fetchDetailList = async (recordId: number): Promise<any[]> => {
      if (animalClass.value === 'bird') return await birdMonitorApi.getSurveyDetailList(recordId) || [];
      if (animalClass.value === 'mammal') return await mammalMonitorApi.getSpeciesList(recordId) || [];
      if (animalClass.value === 'fish') return await fishMonitorApi.getObsAdultCatchAList(recordId) || [];
      if (animalClass.value === 'amphibian') return await amphibMonitorApi.getObsGeneralAList(recordId) || [];
      if (animalClass.value === 'reptile') return await reptileMonitorApi.getObsGeneralAList(recordId) || [];
      if (animalClass.value === 'nest' || animalClass.value === 'epidemic') {
        return records.value.find((item) => item.id === recordId)?.speciesList || [];
      }
      return [];
    };

    const toggleExpand = async (idx: number) => {
      if (expandedIdx.value === idx) {
        expandedIdx.value = null;
        return;
      }
      expandedIdx.value = idx;
      const rec = filteredList.value[idx];
      if (rec.speciesList) return;
      rec.speciesLoading = true;
      try {
        const data = await fetchDetailList(rec.id);
        const list = Array.isArray(data) ? data : [];
        rec.speciesList = list.map(normalizeSpecies);
      } catch (e) {
        console.error('获取物种明细失败', e);
        rec.speciesList = [];
      } finally {
        rec.speciesLoading = false;
      }
    };

    const filteredList = computed(() => {
      if (!searchQuery.value) return records.value;
      const q = searchQuery.value.toLowerCase();
      return records.value.filter((r: any) =>
        [r.location, r.person, r.method, r.code].some(
          (v) => v && String(v).toLowerCase().includes(q)
        )
      );
    });

    onShow(() => {
      const pages = getCurrentPages();
      const page = pages[pages.length - 1] as any;
      const opts = page?.$page?.options || page?.options || {};
      if (opts.animalClass) {
        animalClass.value = opts.animalClass;
      }
      fetchRecords();
    });

    // 各类群调查方法选项
    const methodOptions: Record<string, Array<{ label: string; value: string }>> = {
      bird: [
        { label: '样点/样线/分区观测', value: 'point_transect' },
        { label: '鸟体测量', value: 'measurement' },
        { label: '红外相机记录', value: 'camera' },
        { label: '声纹记录', value: 'acoustic' }
      ],
      mammal: [
        { label: '样线调查', value: 'transect' },
        { label: '红外相机', value: 'camera' }
      ],
      fish: [
        { label: '渔获物与生物学测量（表A）', value: 'adult_catch' },
        { label: '早期资源（表B）', value: 'early_resource' },
        { label: '声呐探测（表C）', value: 'sonar' },
        { label: '标记重捕（表D）', value: 'mark_recap' }
      ],
      amphibian: [
        { label: '常规观测（表A）', value: 'general' },
        { label: '标记重捕（表B）', value: 'mark_recap' },
        { label: '红外相机（表C）', value: 'camera' }
      ],
      reptile: [
        { label: '常规观测（表A）', value: 'general' },
        { label: '标记重捕（表B）', value: 'recapture' },
        { label: '红外相机（表C）', value: 'camera' }
      ],
      nest: [
        { label: '新建鸟巢档案', value: 'archive' },
        { label: '新增单巢监测记录', value: 'observation' }
      ],
      epidemic: [
        { label: '新增巡护监测记录', value: 'record' }
      ]
    };

    const goToRecord = () => {
      const options = methodOptions[animalClass.value];
      if (!options || options.length === 0) {
        uni.navigateTo({ url: `/pages/animal/record?animalClass=${animalClass.value}` });
        return;
      }
      if (options.length === 1) {
        uni.navigateTo({ url: `/pages/animal/record?animalClass=${animalClass.value}&method=${options[0].value}` });
        return;
      }
      uni.showActionSheet({
        itemList: options.map(m => m.label),
        success: (res) => {
          const method = options[res.tapIndex].value;
          uni.navigateTo({ url: `/pages/animal/record?animalClass=${animalClass.value}&method=${method}` });
        }
      });
    };

    return {
      animalClass, pageTitle, pageSubTitle, bgImage, supported,
      searchQuery, loading, records, filteredList, expandedIdx,
      toggleExpand, goToRecord, openOfflineRecords, viewMap, viewDetail
    };
  }
});
</script>

<style scoped>
.record-map-actions { display:flex; gap:28rpx; padding:0 28rpx 20rpx; color:#2e7250; font-size:25rpx; }
.local-record-link { padding: 20rpx 24rpx; color: #32694c; background: #eaf4ed; font-size: 24rpx; }
.page-root { display: flex; flex-direction: column; height: 100vh; background: #f7fbfa; }

.top-bar { 
  position: relative;
  height: 320rpx;
  background-size: cover;
  background-position: center;
  border-radius: 0 0 48rpx 48rpx;
  box-shadow: 0 10rpx 30rpx rgba(0,0,0,0.1);
  overflow: hidden;
}
.top-overlay {
  position: absolute;
  top: 0; left: 0; right: 0; bottom: 0;
  background: linear-gradient(to bottom, rgba(0,0,0,0.1) 0%, rgba(0,0,0,0.75) 100%);
  z-index: 1;
}
.top-content {
  position: relative;
  z-index: 2;
  padding: 60rpx 40rpx 0;
}
.top-title { font-size: 44rpx; font-weight: 800; color: #fff; display: block; text-shadow: 0 4rpx 12rpx rgba(0,0,0,0.3); }
.top-sub { font-size: 24rpx; color: rgba(255,255,255,0.9); margin-top: 16rpx; display: block; font-weight: 500; line-height: 1.5; }

.search-wrapper { display: flex; align-items: center; background: #fff; border-radius: 16rpx; padding: 18rpx 24rpx; margin: -50rpx 24rpx 8rpx; position: relative; z-index: 10; border: 1px solid #e0e0e0; box-shadow: 0 8rpx 24rpx rgba(0,0,0,0.06); }
.search-input { flex: 1; font-size: 26rpx; margin-left: 12rpx; background: transparent; outline: none; border: none; }
.list-scroll { flex: 1; padding: 16rpx 24rpx 180rpx; }

/* 未接入类群占位 */
.building-box { flex: 1; display: flex; flex-direction: column; align-items: center; justify-content: center; padding: 120rpx 40rpx; }
.building-icon { font-size: 100rpx; }
.building-text { font-size: 30rpx; font-weight: 700; color: #2c3e50; margin-top: 24rpx; }
.building-hint { font-size: 24rpx; color: #95a5a6; margin-top: 12rpx; }

/* 加载/空态 */
.loading-box, .empty-box { display: flex; flex-direction: column; align-items: center; padding: 120rpx 0; color: #999; }
.loading-spinner { font-size: 60rpx; animation: spin 2s linear infinite; margin-bottom: 20rpx; }
@keyframes spin { 100% { transform: rotate(360deg); } }
.empty-icon { font-size: 80rpx; }
.empty-text { font-size: 26rpx; margin-top: 20rpx; }

/* 记录卡片 */
.record-card { background: #fff; border-radius: 20rpx; margin-bottom: 20rpx; overflow: hidden; box-shadow: 0 4rpx 16rpx rgba(0,0,0,0.06); }
.card-header { display: flex; align-items: center; justify-content: space-between; padding: 28rpx; }
.header-main { flex: 1; }
.header-top { display: flex; align-items: center; gap: 16rpx; margin-bottom: 14rpx; }
.card-name { font-size: 30rpx; font-weight: 800; color: #2c3e50; }
.trace-badge { font-size: 20rpx; padding: 4rpx 14rpx; border-radius: 8rpx; font-weight: 600; background: #e0f2f1; color: #00796b; }
.header-meta { display: flex; gap: 24rpx; margin-bottom: 14rpx; }
.meta-person, .meta-time { font-size: 24rpx; color: #7f8c8d; font-weight: 500; }
.header-chips { display: flex; gap: 14rpx; flex-wrap: wrap; }
.meta-chip { font-size: 20rpx; color: #546e7a; background: #f0f4f8; padding: 6rpx 16rpx; border-radius: 12rpx; font-weight: 500; }

.expand-btn { width: 60rpx; height: 60rpx; border-radius: 50%; background: #f8f9fa; display: flex; justify-content: center; align-items: center; transition: all 0.3s ease; flex-shrink: 0; }
.expand-btn.is-expanded { background: #e0f2f1; transform: rotate(180deg); }
.expand-arrow { font-size: 22rpx; color: #7f8c8d; }
.is-expanded .expand-arrow { color: #00796b; }

/* 展开物种明细 */
.species-detail { max-height: 0; opacity: 0; overflow: hidden; transition: all 0.4s ease; }
.species-detail.show-detail { max-height: 2000px; opacity: 1; }
.detail-inner { border-top: 1px solid #f0f0f0; padding: 20rpx 28rpx 28rpx; background: #fafcfb; }
.detail-loading, .detail-empty { text-align: center; padding: 30rpx 0; color: #95a5a6; font-size: 24rpx; font-weight: 500; }
.species-item { padding: 22rpx 0; border-bottom: 1px dashed #e0e0e0; }
.species-item:last-child { border-bottom: none; padding-bottom: 0; }
.sp-name-row { display: flex; align-items: baseline; gap: 16rpx; margin-bottom: 14rpx; }
.sp-cn { font-size: 28rpx; font-weight: 800; color: #00695c; }
.sp-lat { font-size: 22rpx; color: #7f8c8d; font-style: italic; }
.sp-metrics { display: flex; flex-wrap: wrap; gap: 16rpx; }
.metric-box { background: #fff; border: 1px solid #e0f2f1; border-radius: 12rpx; padding: 8rpx 16rpx; display: flex; flex-direction: column; align-items: flex-start; min-width: 120rpx; }
.m-label { font-size: 18rpx; color: #95a5a6; margin-bottom: 4rpx; }
.m-val { font-size: 24rpx; font-weight: 700; color: #00796b; }

.fab-btn { position: fixed; bottom: 60rpx; right: 32rpx; background: linear-gradient(135deg, #009688, #00796b); color: #fff; display: flex; align-items: center; padding: 20rpx 36rpx; border-radius: 60rpx; box-shadow: 0 8rpx 24rpx rgba(0, 150, 136, 0.35); z-index: 99; border: none; }
.fab-icon { font-size: 36rpx; margin-right: 10rpx; }
.fab-text { font-size: 28rpx; font-weight: 600; }
.btn-hover { opacity: 0.85; transform: scale(0.98); }
</style>
