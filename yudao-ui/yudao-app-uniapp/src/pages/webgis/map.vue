<template>
  <view class="map-root">
    <!-- 顶部信息栏 -->
    <view class="map-topbar" :style="topInset">
      <view class="back-btn" @click="goBack">‹</view>
      <text class="topbar-title">野外调查地图</text>
      <view class="topbar-right">
        <view class="topbar-badge" v-if="mapSettingName">{{ mapSettingName }}</view>
        <view class="topbar-btn" @click="locateUser">{{ locating ? '取消定位' : '定位' }}</view>
      </view>
    </view>

    <!-- 图层控制面板 -->
    <view class="layer-panel" v-show="showLayerPanel">
      <view class="layer-panel-header">
        <text class="panel-title">图层管理</text>
        <text class="panel-close" @click="showLayerPanel = false">×</text>
      </view>
      <!-- #ifdef H5 || APP-PLUS -->
      <view class="basemap-options">
        <view v-for="item in basemaps" :key="item.id" class="basemap-option" :class="{ selected: currentBasemap === item.id }" @click="switchBasemap(item.id)">{{ item.name }}</view>
      </view>
      <!-- #endif -->
      <scroll-view scroll-y class="layer-list">
        <!-- #ifdef H5 -->
        <LocalMapLayers v-if="mapInstance" ref="localLayers" :map="mapInstance" :auto-fit="!surveyRecordId" @imported="onLocalLayerFocus" />
        <!-- #endif -->
        <view class="managed-layer-header">
          <text>管理端图层 · {{ layers.length }}</text>
          <button size="mini" :aria-busy="refreshingLayers" :loading="refreshingLayers" :disabled="refreshingLayers || loading" @click="refreshManagedLayers">刷新</button>
        </view>
        <view v-if="layerSyncError" class="layer-error">{{ layerSyncError }}</view>
        <view v-if="layers.length === 0 && !layerSyncError" class="empty-tip">当前租户尚未配置业务图层。管理端保存后点击刷新即可同步。</view>
        <view v-for="ly in layers" :key="ly.id" class="layer-item">
          <view class="layer-meta">
            <text class="layer-name">{{ ly.name }}</text>
            <text class="layer-type">{{ ly.serviceType || ly.providerType || '业务图层' }}</text>
            <text v-if="ly._error" class="layer-error">{{ ly._error }}</text>
          </view>
          <switch :checked="!!ly._visible" :disabled="!!ly._unsupported" @change="onLayerToggle(ly, $event)" color="#2e7d32" style="transform: scale(0.7)" />
        </view>
      </scroll-view>
    </view>

    <!-- 地图容器 -->
    <!-- #ifdef APP-PLUS -->
    <NativeMapCanvas v-if="!loading" :key="canvasKey" :scene="scene" @event="onMapEvent" />
    <!-- #endif -->
    <!-- #ifdef H5 -->
    <view id="leaflet-map" class="map-canvas"></view>
    <!-- #endif -->
    <!-- #ifdef APP-HARMONY || MP-WEIXIN -->
    <map
      class="map-canvas"
      :latitude="mapCenter.latitude"
      :longitude="mapCenter.longitude"
      :scale="mapCenter.scale"
      :show-location="false"
    />
    <view class="harmony-map-tip">
      <text>当前版本使用系统地图，暂不支持叠加业务图层。</text>
    </view>
    <!-- #endif -->

    <!-- 悬浮按钮：图层切换 -->
    <view class="fab-layer" @click="showLayerPanel = !showLayerPanel">
      <text class="fab-ic">图层</text>
    </view>
    <view class="fab-reset" @click="resetView">复位</view>
    <!-- #ifdef H5 || APP-PLUS -->
    <SurveyMapRecords v-if="ready" ref="surveyPanel" @draw="drawSurvey" @focus="focusSurvey" :initial-kind="surveyKind" :record-id="surveyRecordId" />
    <!-- #endif -->
    <!-- #ifdef H5 -->
    <view class="fab-import" @click="openImport">导入</view>
    <!-- #endif -->
    <view v-if="!loading && (mapError || configNotice || tileLoading || reducedTiles)" class="map-notice" :class="{ 'is-error': mapError }">
      <text>{{ mapError || (tileLoading ? '正在加载底图…' : reducedTiles ? '高清底图暂不可用，已放大显示可用底图。' : configNotice) }}</text>
      <text v-if="mapError || reducedTiles" class="retry-action" @click="retryMap">重试</text>
    </view>

    <!-- 底部信息条 -->
    <view class="map-info">
      <template v-if="userLocation">
        <text class="info-txt">经度 {{ userLocation.lng.toFixed(6) }} · 纬度 {{ userLocation.lat.toFixed(6) }}</text>
        <text class="info-detail">{{ coordinateSystem }} · {{ locationStatus }}</text>
      </template>
      <text v-else class="info-txt">{{ locationStatus || '点击右上角「定位」，查看当前位置' }}</text>
    </view>

    <view class="loading-mask" v-if="loading">
      <text class="loading-txt">{{ loadingText }}</text>
    </view>
  </view>
</template>

<script lang="ts">
import { defineComponent, computed, ref, shallowRef, reactive, markRaw, nextTick, watch, onMounted, onBeforeUnmount } from 'vue';
import { onLoad } from '@dcloudio/uni-app';
import { webgisApi } from '@/api/webgis/map';
import { useFieldLocation } from '@/utils/field-location';
import type { MapEvent, MapScene, SurveyDrawing } from '@/utils/map-view';
import type { ManagedLayer } from '@/utils/map-overlay';
// #ifdef H5
import L from 'leaflet';
import 'leaflet/dist/leaflet.css';
import { createMapView } from '@/utils/map-view';
import LocalMapLayers from '@/components/LocalMapLayers.vue';
// #endif
// #ifdef APP-PLUS
import NativeMapCanvas from '@/components/NativeMapCanvas.vue';
// #endif
// #ifdef APP-PLUS || H5
import { prepareOverlay } from '@/utils/map-overlay';
import SurveyMapRecords from '@/components/SurveyMapRecords.vue';
import { surveyKinds } from '@/api/webgis/survey-records';
// #endif

export default defineComponent({
  name: 'WebgisMap',
  components: {
    // #ifdef H5
    LocalMapLayers,
    // #endif
    // #ifdef APP-PLUS
    NativeMapCanvas,
    // #endif
    // #ifdef APP-PLUS || H5
    SurveyMapRecords,
    // #endif
  },
  setup() {
    let topInset = {};
    // #ifdef APP-PLUS
    topInset = { paddingTop: (uni.getSystemInfoSync().statusBarHeight || 0) + 'px' };
    // #endif
    const mapInstance = shallowRef<any>(null);
    const localLayers = ref<any>(null), surveyPanel = ref<any>(null);
    const surveyKind = ref(''), surveyRecordId = ref('');
    let entryAction = '', disposed = false, revision = 0;
    const nextRevision = () => ++revision;
    const mapCenter = ref({ latitude: 39.9, longitude: 116.4, scale: 10 });
    let defaultView = { ...mapCenter.value };
    const userLocation = ref<MapScene['user']>(null);
    const { locating, locate, status: locationStatus } = useFieldLocation();
    let coordinateSystem = 'WGS84';
    // #ifdef APP-HARMONY || MP-WEIXIN
    coordinateSystem = 'GCJ-02';
    // #endif
    const mapSettingName = ref(''), mapError = ref(''), configNotice = ref(''), layerSyncError = ref('');
    const loading = ref(true), loadingText = ref('正在准备地图…'), showLayerPanel = ref(false);
    const refreshingLayers = ref(false), tileLoading = ref(false), reducedTiles = ref(false);
    const layers = ref<ManagedLayer[]>([]);
    const basemaps = [{ id: 'streets', name: '街道' }, { id: 'satellite', name: '影像' }, { id: 'terrain', name: '地形' }];
    const currentBasemap = ref('streets');
    const baseVersion = ref(0);
    const view = ref<MapScene['view']>({ points: [[39.9, 116.4]], zoom: 10, version: 0 });
    const surveys = shallowRef<MapScene['surveys']>({ items: [], visible: true, version: 0 });
    const scene = computed<MapScene>(() => ({
      base: { type: currentBasemap.value, version: baseVersion.value },
      view: view.value, user: userLocation.value, surveys: surveys.value,
      overlays: layers.value.flatMap(ly => ly.drawing ? [{ ...ly.drawing, visible: ly._visible }] : [])
    }));

    function drawSurvey(items: SurveyDrawing[], visible: boolean) {
      surveys.value = { items, visible, version: nextRevision() };
    }
    function focusSurvey(points: [number, number][]) {
      view.value = { points, version: nextRevision() };
    }
    function switchBasemap(type: string) {
      currentBasemap.value = type;
      baseVersion.value++;
      mapError.value = '';
    }
    function resetView() {
      if (localLayers.value?.fitAll()) return;
      mapCenter.value = { ...defaultView };
      view.value = { points: [[defaultView.latitude, defaultView.longitude]], zoom: defaultView.scale, version: nextRevision() };
    }
    const goBack = () => uni.navigateBack({ fail: () => uni.reLaunch({ url: '/pages/index/index' }) });
    const openImport = () => localLayers.value?.chooseFile();
    const onLocalLayerFocus = () => { showLayerPanel.value = false; configNotice.value = ''; };
    const locateUser = () => {
      if (loading.value) return;
      locate(fix => {
        if (disposed) return;
        userLocation.value = { lat: fix.latitude, lng: fix.longitude, accuracy: fix.accuracy };
        mapCenter.value = { latitude: fix.latitude, longitude: fix.longitude, scale: 16 };
        view.value = { points: [[fix.latitude, fix.longitude]], zoom: 16, version: nextRevision() };
      }, userLocation.value, coordinateSystem === 'GCJ-02' ? 'gcj02' : 'wgs84');
    };

    let renderTimer: ReturnType<typeof setTimeout> | undefined;
    const ready = ref(false);
    const canvasKey = ref(0);
    function onMapEvent(event: MapEvent) {
      if (disposed) return;
      if (event.type === 'ready' || event.type === 'error') {
        clearTimeout(renderTimer);
        ready.value = event.type === 'ready';
        if (event.error) mapError.value = event.error;
        tileLoading.value = false;
      } else if (event.type === 'tiles') {
        tileLoading.value = !!event.loading;
        reducedTiles.value = !!event.reduced;
        mapError.value = event.error || '';
      } else if (event.type === 'overlay') {
        const ly = layers.value.find(row => String(row.id) === event.id);
        if (ly && ly._error !== (event.error || '')) ly._error = event.error || '';
      } else if (event.type === 'select') surveyPanel.value?.pick(event.id);
    }

    function onLayerToggle(ly: ManagedLayer, event: any) {
      if (!ly._unsupported) ly._visible = !!event.detail.value;
    }
    async function installManagedLayers(list: any[], sources: any[]) {
      const ds = new Map(sources.map(s => [s.id, s]));
      const previous = new Map(layers.value.map(l => [l.id, l._visible]));
      const sorted = [...list].sort((a, b) => (a.sort ?? a.order ?? 0) - (b.sort ?? b.order ?? 0));
      const next = await Promise.all(sorted.map(async info => {
        const layer = reactive<ManagedLayer>({
          id: info.id, name: info.name, serviceType: info.serviceType, providerType: info.providerType,
          _visible: previous.get(info.id) ?? (info.visible !== false && info.visible !== 0),
          _unsupported: false, _error: ''
        });
        // #ifdef APP-PLUS || H5
        try {
          const d = await prepareOverlay(layer, info, ds.get(info.datasourceId), nextRevision);
          if (d) layer.drawing = markRaw(d);
          else layer._error = '服务地址缺失或图层类型暂不支持';
        } catch { layer._error = '图层加载失败，请检查地图服务后刷新重试'; }
        // #endif
        // #ifdef APP-HARMONY || MP-WEIXIN
        layer._error = '系统地图暂不支持此图层';
        // #endif
        if (!layer.drawing) { layer._visible = false; layer._unsupported = true; }
        return layer;
      }));
      if (disposed) { next.forEach(l => l.dispose?.()); return; }
      layers.value.forEach(l => l.dispose?.());
      layers.value = next;
    }
    async function refreshManagedLayers() {
      if (refreshingLayers.value || disposed) return;
      refreshingLayers.value = true;
      try {
        const [list, sources] = await Promise.all([webgisApi.getLayerList(), webgisApi.getDatasourceList()]);
        if (!Array.isArray(list) || !Array.isArray(sources)) throw new Error('图层格式错误');
        if (!disposed) await installManagedLayers(list, sources);
        layerSyncError.value = '';
      } catch {
        layerSyncError.value = '同步失败，已保留当前图层。请检查登录状态和网络后重试。';
      } finally { refreshingLayers.value = false; }
    }
    function valid(value: any, min: number, max: number, fallback: number) {
      const n = Number(value);
      return value !== null && value !== '' && Number.isFinite(n) && n >= min && n <= max ? n : fallback;
    }
    // #ifdef H5
    let browser: ReturnType<typeof createMapView> | undefined;
    watch(scene, value => browser?.update(value));
    // #endif
    function startCanvas() {
      clearTimeout(renderTimer);
      mapError.value = '';
      // #ifdef APP-PLUS
      canvasKey.value++;
      renderTimer = setTimeout(() => {
        if (!disposed && !ready.value) onMapEvent({ type: 'error', error: '地图加载超时，可以重试或返回继续采集。' });
      }, 12000);
      // #endif
      // #ifdef H5
      try {
        browser?.dispose();
        browser = createMapView(L, document.getElementById('leaflet-map')!, onMapEvent);
        browser.update(scene.value);
        mapInstance.value = browser.map;
        onMapEvent({ type: 'ready' });
        nextTick(() => browser?.map.invalidateSize());
      } catch { onMapEvent({ type: 'error', error: '地图加载失败，请重试。' }); }
      // #endif
    }
    function retryMap() {
      if (ready.value) switchBasemap(currentBasemap.value);
      else startCanvas();
    }
    async function initMap() {
      try {
        const setting = await webgisApi.getDefaultMapSetting();
        if (disposed) return;
        if (!setting) configNotice.value = '未设置调查区域，当前显示默认视野。';
        defaultView = {
          latitude: valid(setting?.centerLatitude, -85, 85, 39.9),
          longitude: valid(setting?.centerLongitude, -180, 180, 116.4),
          scale: valid(setting?.zoomLevel, 1, 19, 10)
        };
        mapSettingName.value = setting?.name || '默认视野';
        const type = String(setting?.basemapType || '').toLowerCase();
        switchBasemap(/satellite|image/.test(type) ? 'satellite' : /terrain|topo/.test(type) ? 'terrain' : 'streets');
      } catch { configNotice.value = '地图配置未能同步，显示默认视野。'; }
      if (disposed) return;
      resetView();
      loading.value = false;
      startCanvas();
      void refreshManagedLayers();
      await nextTick();
      if (disposed) return;
      if (entryAction === 'import') openImport();
      if (entryAction === 'layers') showLayerPanel.value = true;
      if (entryAction === 'locate') locateUser();
    }
    onLoad(options => {
      entryAction = options?.action || '';
      // #ifdef H5 || APP-PLUS
      const kind = String(options?.surveyKind || '');
      if (surveyKinds.some(item => item.id === kind)) {
        surveyKind.value = kind; surveyRecordId.value = String(options?.recordId || '');
      }
      // #endif
    });
    onMounted(() => { nextTick(initMap); });
    onBeforeUnmount(() => {
      disposed = true;
      clearTimeout(renderTimer);
      layers.value.forEach(l => l.dispose?.());
      // #ifdef H5
      browser?.dispose();
      // #endif
    });
    return {
      topInset, loading, loadingText, layers, showLayerPanel, mapSettingName, userLocation,
      refreshingLayers, layerSyncError, refreshManagedLayers, mapCenter, onLayerToggle, locateUser,
      locating, locationStatus, coordinateSystem, mapError, configNotice, tileLoading, reducedTiles,
      basemaps, currentBasemap, switchBasemap, resetView, retryMap, goBack, ready, canvasKey,
      mapInstance, localLayers, openImport, onLocalLayerFocus, surveyKind, surveyRecordId,
      scene, onMapEvent, surveyPanel, drawSurvey, focusSurvey
    };
  }
});
</script>

<style scoped>
.managed-layer-header { display: flex; align-items: center; justify-content: space-between; gap: 12rpx; padding: 18rpx 24rpx; font-size: 24rpx; color: #426652; border-top: 1px solid #e4ece7; }
.managed-layer-header button { margin: 0; color: #2e7d32; background: #eff7f1; }
.map-root { position: relative; width: 100%; height: 100vh; height: 100dvh; background: #eef2f5; overflow: hidden; }

.map-topbar {
  position: absolute; top: 0; left: 0; right: 0; z-index: 1000;
  box-sizing: content-box; height: 96rpx; padding: var(--status-bar-height, 0px) 24rpx 0;
  /* WebView 74 supports var() and env(), but not CSS max(). */
  display: flex; align-items: center; justify-content: space-between;
  background: linear-gradient(180deg, rgba(255,255,255,0.98) 0%, rgba(255,255,255,0.9) 100%);
  box-shadow: 0 2rpx 8rpx rgba(0,0,0,0.06);
  backdrop-filter: blur(8rpx);
}
.topbar-title { font-size: 30rpx; font-weight: 800; color: #1e293b; flex: 1; white-space: nowrap; }
.back-btn { font-size: 52rpx; color: #244b39; width: 56rpx; flex-shrink: 0; }
.topbar-right { display: flex; align-items: center; gap: 16rpx; }
.topbar-badge { max-width: 140rpx; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; font-size: 20rpx; color: #2e7d32; background: #e8f5e9; padding: 6rpx 12rpx; border-radius: 999rpx; }
.topbar-btn {
  font-size: 24rpx; color: #fff; background: #2e7d32;
  padding: 10rpx 22rpx; border-radius: 999rpx; font-weight: 700;
  box-shadow: 0 4rpx 10rpx rgba(46,125,50,0.25);
}
.topbar-btn:active { opacity: 0.85; }
.topbar-btn { white-space: nowrap; }
.map-notice { position: absolute; top: calc(116rpx + var(--status-bar-height, 0px)); left: 24rpx; right: 24rpx; z-index: 998; background: rgba(255,255,255,.96); border: 1px solid #dbe8df; border-radius: 16rpx; padding: 16rpx 22rpx; font-size: 23rpx; color: #52655a; display: flex; align-items: center; gap: 20rpx; box-shadow: 0 4rpx 16rpx #1638250d; }
.map-notice.is-error { background: #fff8ec; color: #935414; border-color: #f3dfbd; }
.retry-action { color: #236344; font-weight: 700; white-space: nowrap; padding: 10rpx; margin-left: auto; }
.basemap-options { display: flex; gap: 12rpx; padding: 24rpx; }
.basemap-option { flex: 1; text-align: center; padding: 18rpx 0; border: 1px solid #e4eae5; border-radius: 12rpx; font-size: 24rpx; background: #f6f8f6; color: #52655a; }
.basemap-option.selected { background: #e7f2ea; border-color: #2e7d32; color: #236344; font-weight: 700; }
.layer-error { color: #a46520; font-size: 21rpx; margin-top: 6rpx; }
.fab-reset { position: absolute; right: 30rpx; bottom: calc(304rpx + env(safe-area-inset-bottom, 0px)); z-index: 999; width: 90rpx; height: 90rpx; border-radius: 22rpx; background: white; color: #2e7d32; display: flex; align-items: center; justify-content: center; font-size: 25rpx; box-shadow: 0 4rpx 18rpx #16382520; }
.fab-import { position: absolute; right: 30rpx; bottom: calc(408rpx + env(safe-area-inset-bottom, 0px)); z-index: 999; width: 90rpx; height: 90rpx; border-radius: 22rpx; background: #287d4c; color: white; display: flex; align-items: center; justify-content: center; font-size: 25rpx; box-shadow: 0 4rpx 18rpx #16382520; }
:deep(.leaflet-bottom) { bottom: calc(156rpx + env(safe-area-inset-bottom, 0px)); }
:deep(.leaflet-control-attribution) { max-width: 65vw; font-size: 9px; }

.map-canvas { position: absolute; top: 0; left: 0; width: 100%; height: 100%; z-index: 1; }

.harmony-map-tip {
  position: absolute; left: 30rpx; right: 30rpx; top: calc(244rpx + var(--status-bar-height, 0px)); z-index: 998;
  padding: 14rpx 20rpx; border-radius: 14rpx;
  background: rgba(255,255,255,0.92); color: #475569;
  font-size: 22rpx; line-height: 1.45;
  box-shadow: 0 4rpx 16rpx rgba(15,23,42,0.12);
}

.fab-layer {
  position: absolute; right: 30rpx; bottom: calc(200rpx + env(safe-area-inset-bottom, 0px)); z-index: 999;
  width: 90rpx; height: 90rpx; border-radius: 22rpx;
  background: #ffffff; color: #2e7d32;
  display: flex; align-items: center; justify-content: center;
  box-shadow: 0 6rpx 20rpx rgba(0,0,0,0.18);
  font-size: 25rpx; font-weight: 700;
}
.fab-layer:active { transform: scale(0.95); }
.fab-ic { line-height: 1; }

.layer-panel {
  position: absolute; right: 24rpx; top: calc(116rpx + var(--status-bar-height, 0px)); z-index: 1001;
  width: 600rpx; max-width: calc(100vw - 48rpx); max-height: 75vh;
  background: #fff; border-radius: 20rpx;
  box-shadow: 0 8rpx 30rpx rgba(0,0,0,0.15);
  overflow: hidden;
}
.layer-panel-header {
  display: flex; align-items: center; justify-content: space-between;
  padding: 20rpx 28rpx; border-bottom: 1px solid #eef2f5;
}
.panel-title { font-size: 28rpx; font-weight: 700; color: #1e293b; }
.panel-close { font-size: 40rpx; color: #94a3b8; line-height: 1; padding: 0 12rpx; }
.layer-list { height: 52vh; }
.layer-item {
  display: flex; align-items: center; justify-content: space-between;
  padding: 18rpx 28rpx; border-bottom: 1px solid #f5f7fa;
}
.layer-name { font-size: 26rpx; color: #334155; flex: 1; }
.layer-meta { flex: 1; display: flex; flex-direction: column; }
.layer-type { margin-top: 4rpx; color: #94a3b8; font-size: 19rpx; text-transform: uppercase; }
.empty-tip { padding: 40rpx; text-align: center; color: #94a3b8; font-size: 26rpx; }

.map-info {
  position: absolute; left: 24rpx; right: 24rpx; bottom: calc(24rpx + env(safe-area-inset-bottom, 0px)); z-index: 999;
  background: rgba(30, 41, 59, 0.85); color: #fff;
  padding: 16rpx 24rpx; border-radius: 16rpx;
  display: flex; flex-direction: column; align-items: flex-start; gap: 4rpx;
  font-size: 22rpx;
  backdrop-filter: blur(6rpx);
}
.info-txt { color: #fff; }
.info-detail { color: #c0d5c7; font-size: 20rpx; }

.loading-mask { pointer-events: none;
  position: absolute; top: 0; left: 0; right: 0; bottom: 0;
  background: rgba(255,255,255,0.9); z-index: 2000;
  display: flex; align-items: center; justify-content: center;
}
.loading-txt { font-size: 28rpx; color: #2e7d32; font-weight: 600; }
</style>
