<template>
  <view class="map-root" @touchmove="markInteraction" :class="{ embedded, 'has-position': showPosition && !panel }">
    <view v-if="!embedded" class="map-topbar">
      <button class="back-btn" aria-label="返回" @click="goBack"><uni-icons type="left" size="22" color="#244b39" /></button>
      <text class="topbar-title">野外调查地图</text>
    </view>

    <!-- The tab and direct survey links share a single renderer and the same tools. -->
    <!-- #ifdef APP-PLUS -->
    <NativeMapCanvas v-if="!loading" :key="canvasKey" :scene="scene" @event="onMapEvent" />
    <!-- #endif -->
    <!-- #ifdef H5 -->
    <view :id="canvasId" class="map-canvas" @mousedown="markInteraction" @wheel="markInteraction"></view>
    <!-- #endif -->
    <!-- #ifdef APP-HARMONY || MP-WEIXIN -->
    <map class="map-canvas" :latitude="mapCenter.latitude" :longitude="mapCenter.longitude"
      :scale="mapCenter.scale" :show-location="false" />
    <!-- #endif -->

    <view v-if="!panel && (mapSettingName || loading || mapError || reducedTiles || configNotice || tileLoading)" class="map-status">
      <view v-if="mapSettingName" class="map-name">
        <uni-icons type="map" size="16" color="#37724e" />
        <text>{{ mapSettingName }}</text>
      </view>
      <view v-if="loading || mapError || configNotice || tileLoading || reducedTiles"
        class="map-notice" :class="{ 'is-error': mapError }" role="status">
        <text>{{ loading ? '正在准备地图…' : mapError || (tileLoading ? '正在加载底图…' : reducedTiles ? '高清底图暂不可用，已放大显示可用底图。' : configNotice) }}</text>
        <button v-if="mapError || reducedTiles" class="retry-action" @click="retryMap">重试</button>
      </view>
    </view>

    <view class="map-tools" role="group" aria-label="地图工具">
      <view class="map-toolbox">
        <button class="map-tool fab-layer" :class="{ active: panel === 'layers' }" :aria-expanded="panel === 'layers'"
          aria-label="图层管理" title="图层管理" @click="togglePanel('layers')">
          <view class="layer-symbol" aria-hidden="true"><view /><view /><view /></view>
          <text>图层</text>
        </button>
        <!-- #ifdef H5 -->
        <button class="map-tool fab-import" :disabled="!mapInstance" aria-label="导入 SHP/KML" title="导入 SHP/KML" @click="openImport">
          <uni-icons type="upload" size="21" color="#276348" />
          <text>导入</text>
          <text class="formats">SHP/KML</text>
        </button>
        <!-- #endif -->
        <!-- #ifdef H5 || APP-PLUS -->
        <button class="map-tool survey-toggle" :class="{ active: panel === 'survey' }" :disabled="!ready"
          :aria-expanded="panel === 'survey'" aria-label="调查点" @click="togglePanel('survey')">
          <uni-icons type="flag" size="21" color="#276348" />
          <text>调查点</text>
        </button>
        <!-- #endif -->
        <button class="map-tool fab-reset" aria-label="复位" title="恢复地图范围" @click="resetView">
          <uni-icons type="refreshempty" size="22" color="#276348" />
          <text>复位</text>
        </button>
      </view>
      <button class="map-tool fab-locate" :class="{ locating }" :aria-label="locating ? '取消定位' : '用户定位'"
        :title="locating ? '取消定位' : '用户定位'" @click="locateUser">
        <uni-icons :type="locating ? 'closeempty' : 'location-filled'" size="22" color="#ffffff" />
        <text>{{ locating ? '取消' : '定位' }}</text>
      </button>
    </view>

    <!-- Remain mounted while closed so imported features stay on the map. -->
    <view class="layer-panel" v-show="panel === 'layers'">
      <view class="layer-panel-header">
        <text class="panel-title">图层管理</text>
        <button class="panel-close" aria-label="关闭图层管理" @click="panel = ''">×</button>
      </view>
      <scroll-view scroll-y class="layer-list">
        <!-- #ifdef H5 || APP-PLUS -->
        <view class="basemap-options">
          <button v-for="item in basemaps" :key="item.id" class="basemap-option"
            :class="{ selected: currentBasemap === item.id }" :aria-pressed="currentBasemap === item.id"
            @click="switchBasemap(item.id)">{{ item.name }}</button>
        </view>
        <!-- #endif -->
        <!-- #ifdef APP-HARMONY || MP-WEIXIN -->
        <view class="empty-tip">当前使用系统地图，暂不支持叠加业务图层。</view>
        <!-- #endif -->
        <!-- #ifdef H5 -->
        <LocalMapLayers v-if="mapInstance" ref="localLayers" :map="mapInstance" :auto-fit="!surveyRecordId" @imported="onLocalLayerFocus" />
        <!-- #endif -->
        <view class="managed-layer-header">
          <text>管理端图层 · {{ layers.length }}</text>
          <button size="mini" :aria-busy="refreshingLayers" :loading="refreshingLayers" :disabled="refreshingLayers || loading" @click="refreshManagedLayers">刷新</button>
        </view>
        <view v-if="layers.some(layer => layer._disconnected)" class="preview-note">本机预览未连接远程 GeoServer。可使用底图和本地导入的图层。</view>
        <view v-if="layerSyncError" class="layer-error sync-error">{{ layerSyncError }}</view>
        <view v-if="layers.length === 0 && !layerSyncError" class="empty-tip">当前机构还没有业务图层。管理端添加后，点「刷新」即可同步。</view>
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

    <!-- #ifdef H5 || APP-PLUS -->
    <SurveyMapRecords v-if="ready" ref="surveyPanel" :open="panel === 'survey'" :obscured="!!panel"
      :initial-kind="surveyKind" :record-id="surveyRecordId" @update:open="showSurvey"
      @draw="drawSurvey" @focus="focusSurvey" />
    <!-- #endif -->
    <view v-if="showPosition && !panel" class="map-info" role="status">
      <view class="position-copy">
        <text v-if="userLocation && !locating" class="info-txt">{{ freshPosition ? '' : '上次定位 · ' }}经度 {{ userLocation.lng.toFixed(6) }} · 纬度 {{ userLocation.lat.toFixed(6) }}</text>
        <text class="info-detail">{{ userLocation && !locating ? coordinateSystem + ' · ' : '' }}{{ locationStatus }}</text>
      </view>
      <button v-if="!locating" class="position-close" aria-label="隐藏定位信息" @click="showPosition = false">×</button>
    </view>
  </view>
</template>

<script lang="ts">
import { defineComponent, computed, ref, shallowRef, reactive, markRaw, nextTick, watch, onMounted, onBeforeUnmount } from 'vue';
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
  name: 'FieldMap',
  props: {
    embedded: Boolean,
    entryAction: { type: String, default: '' },
    surveyKind: { type: String, default: '' },
    surveyRecordId: { type: String, default: '' }
  },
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
  setup(props) {
    const canvasId = props.embedded ? 'leaflet-tab-map' : 'leaflet-map';
    const mapInstance = shallowRef<any>(null);
    const localLayers = ref<any>(null), surveyPanel = ref<any>(null);
    const surveyKind = ref(''), surveyRecordId = ref('');
    // #ifdef H5 || APP-PLUS
    if (surveyKinds.some(item => item.id === props.surveyKind)) {
      surveyKind.value = props.surveyKind;
      surveyRecordId.value = props.surveyRecordId;
    }
    // #endif
    const panel = ref<'' | 'layers' | 'survey'>('');
    const showPosition = ref(false), freshPosition = ref(false);
    let disposed = false, revision = 0;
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
    const loading = ref(true);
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

    function togglePanel(next: 'layers' | 'survey') {
      panel.value = panel.value === next ? '' : next;
    }
    function showSurvey(open: boolean) {
      if (open) panel.value = 'survey';
      else if (panel.value === 'survey') panel.value = '';
    }
    function dismissPanel(): boolean {
      if (localLayers.value?.dismiss()) return true;
      if (panel.value) { panel.value = ''; return true; }
      if (surveyPanel.value?.clearSelection()) return true;
      if (showPosition.value && !locating.value) { showPosition.value = false; return true; }
      return false;
    }
    function clearTools() {
      panel.value = '';
      surveyPanel.value?.clearSelection();
      if (!locating.value) showPosition.value = false;
    }
    function drawSurvey(items: SurveyDrawing[], visible: boolean) {
      surveys.value = { items, visible, version: nextRevision() };
    }
    function focusSurvey(points: [number, number][]) {
      showPosition.value = false;
      view.value = { points, version: nextRevision() };
    }
    function switchBasemap(type: string) {
      currentBasemap.value = type;
      baseVersion.value++;
      mapError.value = '';
    }
    function resetView() {
      clearTools();
      if (localLayers.value?.fitAll()) return;
      mapCenter.value = { ...defaultView };
      view.value = { points: [[defaultView.latitude, defaultView.longitude]], zoom: defaultView.scale, version: nextRevision() };
    }
    const goBack = () => uni.navigateBack({ fail: () => uni.reLaunch({ url: '/pages/index/index' }) });
    const openImport = () => {
      clearTools();
      localLayers.value?.chooseFile();
    };
    const onLocalLayerFocus = () => { clearTools(); configNotice.value = ''; };
    const locateUser = () => {
      clearTools();
      showPosition.value = true;
      freshPosition.value = false;
      locate(fix => {
        if (disposed) return;
        clearTools();
        showPosition.value = true;
        freshPosition.value = true;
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
        if (event.type === 'error') tileLoading.value = false;
      } else if (event.type === 'tiles') {
        tileLoading.value = !!event.loading;
        reducedTiles.value = !!event.reduced;
        mapError.value = event.error || '';
      } else if (event.type === 'overlay') {
        const ly = layers.value.find(row => String(row.id) === event.id);
        if (ly && ly._error !== (event.error || '')) ly._error = event.error || '';
      } else if (event.type === 'select') {
        panel.value = '';
        showPosition.value = false;
        surveyPanel.value?.pick(event.id);
      }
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
          else if (!layer._disconnected) layer._error = '服务地址缺失或图层类型暂不支持';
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
    let resize: ResizeObserver | undefined;
    const onKey = (event: KeyboardEvent) => {
      if (event.key === 'Escape' && dismissPanel()) event.preventDefault();
    };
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
        resize?.disconnect();
        browser?.dispose();
        const host = document.getElementById(canvasId)!;
        browser = createMapView(L, host, onMapEvent);
        if (typeof ResizeObserver !== 'undefined') {
          resize = new ResizeObserver(() => browser?.map.invalidateSize({ pan: false }));
          resize.observe(host);
        }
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
    // Draw even on a slow settings connection. A late response must not move a
    // map that the user has already panned, located or fitted to a record.
    let settingsTimer: ReturnType<typeof setTimeout> | undefined;
    let interacted = false;
    function markInteraction() { if (!loading.value) interacted = true; }
    async function revealMap() {
      if (disposed || !loading.value) return;
      loading.value = false;
      startCanvas();
      void refreshManagedLayers();
      await nextTick();
      if (disposed) return;
      if (props.entryAction === 'import') openImport();
      if (props.entryAction === 'layers') panel.value = 'layers';
      if (props.entryAction === 'locate') locateUser();
    }
    async function initMap() {
      if (disposed) return;
      settingsTimer = setTimeout(() => void revealMap(), 800);
      try {
        const setting = await webgisApi.getDefaultMapSetting();
        if (disposed) return;
        if (!setting) configNotice.value = '未设置调查区域，当前显示默认视野。';
        defaultView = {
          latitude: valid(setting?.centerLatitude, -85, 85, 39.9),
          longitude: valid(setting?.centerLongitude, -180, 180, 116.4),
          scale: valid(setting?.zoomLevel, 1, 19, 10)
        };
        mapSettingName.value = setting?.name || '';
        const type = String(setting?.basemapType || '').toLowerCase();
        if (!baseVersion.value) switchBasemap(/satellite|image/.test(type) ? 'satellite' : /terrain|topo/.test(type) ? 'terrain' : 'streets');
        if (!interacted && !view.value.version && !userLocation.value && !localLayers.value?.fitAll()) {
          mapCenter.value = { ...defaultView };
          view.value = { points: [[defaultView.latitude, defaultView.longitude]], zoom: defaultView.scale, version: nextRevision() };
        }
      } catch { configNotice.value = '地图配置未能同步，显示默认视野。'; }
      clearTimeout(settingsTimer);
      void revealMap();
    }
    onMounted(() => {
      // #ifdef H5
      document.addEventListener('keydown', onKey);
      // #endif
      nextTick(initMap);
    });
    onBeforeUnmount(() => {
      disposed = true;
      clearTimeout(settingsTimer);
      clearTimeout(renderTimer);
      layers.value.forEach(l => l.dispose?.());
      // #ifdef H5
      document.removeEventListener('keydown', onKey);
      resize?.disconnect();
      browser?.dispose();
      // #endif
    });
    return {
      canvasId, loading, layers, panel, mapSettingName, userLocation, showPosition, freshPosition,
      markInteraction, togglePanel, dismissPanel, showSurvey,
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
.map-root {
  --map-top: calc(48px + var(--status-bar-height, 0px));
  --map-bottom: env(safe-area-inset-bottom, 0px);
  --map-gap: 12px;
  --rail-width: 56px;
  --tool-edge: calc(var(--map-gap) + env(safe-area-inset-right, 0px));
  --panel-right: calc(var(--rail-width) + var(--map-gap) + var(--tool-edge));
  --panel-width: calc(100% - var(--panel-right) - var(--map-gap));
  --tool-shadow: 0 2px 12px #18342524, 0 0 0 1px #1834250d;
  position: relative;
  width: 100%;
  height: 100vh;
  height: 100dvh;
  background: #e9efe9;
  color: #193f30;
  overflow: hidden;
  isolation: isolate;
}
.map-root.embedded { --map-top: 0px; --map-bottom: 0px; height: 100%; }
.map-root button { display: flex; align-items: center; justify-content: center; margin: 0; padding: 0; line-height: 1.25; background: none; border-radius: 0; font-size: inherit; color: inherit; }
.map-root button::after { border: none; }
.map-root button[disabled] { opacity: .5; }
.map-root button:focus-visible { outline: 2px solid #246745; outline-offset: -3px; }
.map-canvas { position: absolute; top: 0; left: 0; width: 100%; height: 100%; z-index: 1; }
.map-topbar {
  position: absolute; top: 0; left: 0; right: 0; z-index: 5;
  height: 48px; padding-top: var(--status-bar-height, 0px); box-sizing: content-box;
  display: flex; align-items: center; justify-content: center; background: #fff;
  box-shadow: 0 1px 6px #18342515;
}
.topbar-title { font-size: 16px; font-weight: 700; }
.map-topbar .back-btn { position: absolute; bottom: 0; left: 0; width: 48px; height: 48px; }
.map-tools {
  position: absolute; right: var(--tool-edge); top: calc(var(--map-top) + var(--map-gap));
  z-index: 4; width: var(--rail-width); display: flex; flex-direction: column;
  max-height: calc(100% - var(--map-top) - var(--map-bottom) - var(--map-gap) - var(--map-gap) - 17px);
}
.map-toolbox, .map-tools .fab-locate {
  flex: none; box-shadow: var(--tool-shadow); border-radius: 15px; background: #fff; overflow: hidden;
}
.map-tools .map-tool {
  position: relative; width: 100%; min-height: 55px; padding: 7px 1px;
  font-size: 12px; font-weight: 600; display: flex; align-items: center; justify-content: center;
  flex-direction: column; gap: 2px; line-height: 1.25; white-space: nowrap; color: #214f39;
}
.map-tool :deep(.uni-icons) { display: block; line-height: 1.06; }
.map-toolbox .map-tool + .map-tool::before {
  content: ''; position: absolute; top: 0; left: 9px; right: 9px; border-top: 1px solid #e5ece6;
}
.map-tools .formats { color: #527260; font-size: 9px; font-weight: 500; }
.map-toolbox .map-tool.active, .map-toolbox .map-tool:active { background: #dcefe1; }
.map-tools .fab-locate { margin-top: 12px; color: #fff; background: #226445; }
.map-tools .fab-locate:active, .map-tools .fab-locate.locating { background: #174b34; }
.layer-symbol { height: 22px; width: 22px; position: relative; }
.layer-symbol > view {
  width: 13px; height: 13px; position: absolute; left: 4.5px; top: 7px;
  transform: scaleY(.58) rotate(45deg); box-sizing: border-box; border: 2px solid #276348;
  border-top: none; border-left: none; border-radius: 2px;
}
.layer-symbol > view:nth-child(2) { top: 3px; }
.layer-symbol > view:last-child { top: -1px; background: #dbecdf; border: 2px solid #276348; }
.map-status {
  position: absolute; left: var(--map-gap); top: calc(var(--map-top) + var(--map-gap));
  z-index: 2; width: var(--panel-width); max-width: 320px; pointer-events: none;
  display: flex; flex-direction: column; align-items: flex-start; gap: 7px;
}
.map-name, .map-notice {
  display: flex; align-items: center; gap: 6px; max-width: 100%; box-sizing: border-box;
  border-radius: 11px; padding: 8px 11px; background: #fffffff5; box-shadow: var(--tool-shadow);
  font-size: 13px; line-height: 1.4; font-weight: 600;
}
.map-name > text { min-width: 0; white-space: nowrap; text-overflow: ellipsis; overflow: hidden; }
.map-notice { font-size: 12px; font-weight: 400; color: #3f624e; }
.map-notice.is-error { background: #fff7e9; color: #8a5112; }
.map-notice .retry-action { pointer-events: auto; color: #216244; font-weight: 700; white-space: nowrap; padding: 5px; flex: none; }
.layer-panel {
  position: absolute; right: var(--panel-right); top: calc(var(--map-top) + var(--map-gap)); z-index: 3;
  width: var(--panel-width); max-width: 350px; max-height: calc(100% - var(--map-top) - var(--map-bottom) - 42px);
  background: #fff; border-radius: 16px; box-shadow: 0 4px 26px #15392229;
  display: flex; flex-direction: column; overflow: hidden;
}
.layer-panel-header, .managed-layer-header, .layer-item {
  display: flex; align-items: center; justify-content: space-between; gap: 8px;
  padding: 10px 14px; border-top: 1px solid #e7eee8;
}
.layer-panel-header { flex: none; border: none; border-bottom: 1px solid #e7eee8; padding: 6px 6px 6px 14px; }
.panel-title { font-size: 16px; font-weight: 700; }
.layer-panel .panel-close, .map-info .position-close { flex: none; font-size: 23px; width: 36px; height: 36px; }
.layer-list { flex: 0 1 auto; min-height: 0; max-height: 59vh; }
.basemap-options { display: flex; gap: 6px; padding: 12px; }
.basemap-options .basemap-option { flex: 1; border: 1px solid #e0e9e0; border-radius: 9px; font-size: 13px; height: 38px; color: #52665b; background: #f7faf7; }
.basemap-options .basemap-option.selected { background: #e8f4ea; border-color: #3a8559; color: #226344; font-weight: 700; }
.managed-layer-header { font-weight: 700; font-size: 13px; color: #254737; }
.managed-layer-header button { font-size: 12px; flex: none; padding: 7px 10px; border-radius: 9px; background: #ecf5ee; color: #246644; }
.layer-error, .empty-tip { font-size: 12px; line-height: 1.5; color: #865525; overflow-wrap: anywhere; }
.sync-error, .empty-tip { padding: 10px 14px 18px; }
.preview-note { padding: 0 14px 12px; color: #58705f; line-height: 1.55; font-size: 12px; }
.empty-tip { color: #65796b; }
.layer-name { font-size: 14px; color: #294a3b; }
.layer-meta { flex: 1; min-width: 0; display: flex; flex-direction: column; overflow-wrap: anywhere; }
.layer-type { color: #6b7c71; font-size: 11px; text-transform: uppercase; }
.map-info {
  position: absolute; left: var(--map-gap); bottom: calc(24px + var(--map-bottom)); z-index: 2;
  width: var(--panel-width); max-width: 336px; padding: 10px 6px 10px 12px;
  border-radius: 12px; background: #15382df2; color: #fff;
  box-sizing: border-box; display: flex; align-items: center; gap: 4px; box-shadow: var(--tool-shadow);
}
.position-copy { min-width: 0; flex: 1; line-height: 1.55; font-size: 12px; overflow-wrap: anywhere; }
.info-txt { font-weight: 600; display: block; }
.info-detail { color: #e2f2e8; }
:deep(.leaflet-bottom) { bottom: var(--map-bottom); }
:deep(.leaflet-bottom.leaflet-left) { bottom: calc(18px + var(--map-bottom)); }
.has-position :deep(.leaflet-bottom.leaflet-left) { bottom: calc(120px + var(--map-bottom)); }
:deep(.leaflet-control-zoom) { border: none; border-radius: 11px; overflow: hidden; box-shadow: var(--tool-shadow); }
:deep(.leaflet-control-zoom a) { width: 37px; height: 37px; line-height: 37px; color: #265b40; font-size: 21px; }
:deep(.leaflet-control-attribution) { font-size: 9px; }
@media (max-height: 540px) {
  .map-root { --map-gap: 8px; --rail-width: 50px; }
  .map-tools .map-tool { min-height: 42px; padding: 4px 0; font-size: 11px; }
  .map-tools .fab-locate { margin-top: 8px; }
  .map-tools .formats { display: none; }
  .map-info { left: 60px; max-width: calc(100% - 60px - var(--panel-right)); padding: 5px 7px; }
  .layer-list { max-height: 70vh; }
  .has-position :deep(.leaflet-bottom.leaflet-left) { bottom: calc(18px + var(--map-bottom)); }
}
@media (max-height: 365px) {
  .map-tools .map-tool { min-height: 36px; }
  .map-tools .map-tool :deep(.uni-icons), .map-tools .layer-symbol { display: none; }
}
</style>
