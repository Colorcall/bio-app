<template>
  <view class="map-root">
    <!-- 顶部信息栏 -->
    <view class="map-topbar">
      <view class="back-btn" @click="goBack">‹</view>
      <text class="topbar-title">野外调查地图</text>
      <view class="topbar-right">
        <view class="topbar-badge" v-if="mapSettingName">{{ mapSettingName }}</view>
        <view class="topbar-btn" @click="locateUser">{{ locating ? '定位中…' : '定位' }}</view>
      </view>
    </view>

    <!-- 图层控制面板 -->
    <view class="layer-panel" v-show="showLayerPanel">
      <view class="layer-panel-header">
        <text class="panel-title">图层管理</text>
        <text class="panel-close" @click="showLayerPanel = false">×</text>
      </view>
      <!-- #ifndef APP-HARMONY -->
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
    <!-- #ifndef APP-HARMONY -->
    <view id="leaflet-map" class="map-canvas"></view>
    <!-- #endif -->
    <!-- #ifdef APP-HARMONY -->
    <map
      class="map-canvas"
      :latitude="mapCenter.latitude"
      :longitude="mapCenter.longitude"
      :scale="mapCenter.scale"
      :show-location="true"
    />
    <view class="harmony-map-tip">
      <text>鸿蒙版使用系统地图，暂不支持叠加业务图层。</text>
    </view>
    <!-- #endif -->

    <!-- 悬浮按钮：图层切换 -->
    <view class="fab-layer" @click="showLayerPanel = !showLayerPanel">
      <text class="fab-ic">图层</text>
    </view>
    <view class="fab-reset" @click="resetView">复位</view>
    <!-- #ifndef APP-HARMONY -->
    <SurveyMapRecords v-if="mapInstance" :map="mapInstance" :initial-kind="surveyKind" :record-id="surveyRecordId" />
    <!-- #endif -->
    <!-- #ifdef H5 -->
    <view class="fab-import" @click="openImport">导入</view>
    <!-- #endif -->
    <view v-if="!loading && (mapError || configNotice || tileLoading)" class="map-notice" :class="{ 'is-error': mapError }">
      <text>{{ mapError || (tileLoading ? '正在加载底图…' : configNotice) }}</text>
      <text v-if="mapError" class="retry-action" @click="retryMap">重试</text>
    </view>

    <!-- 底部信息条 -->
    <view class="map-info">
      <template v-if="userLocation">
        <text class="info-txt">经度 {{ userLocation.lng.toFixed(6) }} · 纬度 {{ userLocation.lat.toFixed(6) }}</text>
        <text class="info-detail">{{ coordinateSystem }}<template v-if="userLocation.accuracy"> · 精度约 {{ Math.round(userLocation.accuracy) }} 米</template></text>
      </template>
      <text v-else class="info-txt">{{ locationError || '点击右上角「定位」，查看当前位置' }}</text>
    </view>

    <view class="loading-mask" v-if="loading">
      <text class="loading-txt">{{ loadingText }}</text>
    </view>
  </view>
</template>

<script lang="ts">
import { defineComponent, ref, nextTick, markRaw, onMounted, onBeforeUnmount } from 'vue';
import { webgisApi } from '@/api/webgis/map';
import { onLoad } from '@dcloudio/uni-app';
import { buildAdminApiUrl } from '@/config';
import { useAuthStore } from '@/store/auth';
// #ifdef H5
import LocalMapLayers from '@/components/LocalMapLayers.vue';
// #endif

// #ifndef APP-HARMONY
import Leaflet from 'leaflet';
import SurveyMapRecords from '@/components/SurveyMapRecords.vue';
import { surveyKinds } from '@/api/webgis/survey-records';
import 'leaflet/dist/leaflet.css';

/** Leaflet 随 App 一起打包，避免现场网络无法访问 CDN 时地图一直卡在加载状态。 */
const loadLeaflet = async (): Promise<any> => Leaflet;

/** 底图 URL 映射，与管理端 map-setting basemapType 对齐 */
const buildBaseLayer = (L: any, basemapType?: string) => {
  const type = (basemapType || 'streets').toLowerCase();
  if (type.includes('satellite') || type.includes('image')) {
    // Esri 世界影像（免 Key）
    return L.tileLayer(
      'https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}',
      { maxZoom: 19, attribution: 'Tiles © Esri' }
    );
  }
  if (type.includes('terrain') || type.includes('topo')) {
    return L.tileLayer(
      'https://server.arcgisonline.com/ArcGIS/rest/services/World_Topo_Map/MapServer/tile/{z}/{y}/{x}',
      { maxZoom: 19, attribution: 'Tiles © Esri' }
    );
  }
  // 默认街道图 OSM
  return L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
    maxZoom: 19,
    attribution: '© OpenStreetMap contributors'
  });
};

/** 根据后端 Layer + 数据源，构造 leaflet 图层 */
const buildOverlayLayer = async (L: any, ly: any, datasourceMap: Record<number, any>, onError: () => void) => {
  const svc = (ly.serviceType || '').toLowerCase();
  const provider = (ly.providerType || '').toLowerCase();
  const ds = ly.datasourceId ? datasourceMap[ly.datasourceId] : null;
  const baseUrl = (ly.url || (ds && ds.url) || '').replace(/\/$/, '');
  const qualifiedName = ly.layerName?.includes(':') || !ly.workspace ? ly.layerName : `${ly.workspace}:${ly.layerName}`;
  // 与管理端共用代理：手机不需要能直连 GeoServer，也不读取数据源密码。
  if ((provider === 'geoserver' || ds?.type?.toLowerCase() === 'geoserver') && qualifiedName) {
    if (svc === 'wms') {
      const credential = await webgisApi.createTileTicket(ly.id, ly.datasourceId);
      const overlay = L.tileLayer.wms(buildAdminApiUrl('/webgis/geoserver/wms'), {
        layers: qualifiedName, layerId: ly.id, datasourceId: ly.datasourceId,
        ticket: credential.ticket, format: 'image/png', transparent: true,
        version: '1.1.0', uppercase: true, crs: L.CRS.EPSG3857
      });
      let closed = false;
      let timer: ReturnType<typeof setTimeout>;
      const schedule = (seconds: number) => {
        timer = setTimeout(async () => {
          try {
            const next = await webgisApi.createTileTicket(ly.id, ly.datasourceId);
            if (closed) return;
            overlay.setParams({ ticket: next.ticket });
            schedule(next.expiresInSeconds);
          } catch {
            if (!closed) { onError(); schedule(30); }
          }
        }, Math.max(5, Number(seconds || 60) * 0.8) * 1000);
      };
      overlay._dispose = () => { closed = true; clearTimeout(timer); };
      schedule(credential.expiresInSeconds);
      return overlay;
    }
    if (svc === 'wfs') {
      const auth = useAuthStore();
      const headers: Record<string, string> = {};
      if (auth.token) headers.Authorization = `Bearer ${auth.token}`;
      if (auth.tenantId) headers['tenant-id'] = String(auth.tenantId);
      const params = `service=WFS&version=1.0.0&request=GetFeature&typeName=${encodeURIComponent(qualifiedName)}&outputFormat=application%2Fjson&srsName=EPSG%3A4326&layerId=${ly.id}${ly.datasourceId ? `&datasourceId=${ly.datasourceId}` : ''}`;
      const response = await fetch(`${buildAdminApiUrl('/webgis/geoserver/wfs')}?${params}`, { headers });
      if (!response.ok) throw new Error('地图数据请求失败');
      const data = await response.json();
      if (!data.type || data.code) throw new Error('地图服务未返回空间数据');
      return L.geoJSON(data);
    }
  }
  if (!baseUrl) return null;

  try {
    // WMS 图层：GeoServer/ArcGIS Server 均支持
    if (svc === 'wms') {
      if (!ly.layerName) return null;
      const wmsUrl = provider === 'geoserver' && !baseUrl.endsWith('/wms')
        ? `${baseUrl}/wms`
        : baseUrl;
      return L.tileLayer.wms(wmsUrl, {
        layers: qualifiedName,
        format: 'image/png',
        transparent: true,
        version: '1.1.1'
      });
    }
    // ArcGIS FeatureServer 矢量图层
    if (provider.includes('arcgis') && baseUrl.toLowerCase().includes('featureserver')) {
      const group = L.layerGroup();
      const queryUrl = `${baseUrl}/query?where=1%3D1&outFields=*&returnGeometry=true&f=geojson`;
      fetch(queryUrl)
        .then((response) => {
          if (!response.ok) throw new Error(`HTTP ${response.status}`);
          return response.json();
        })
        .then((geojson) => L.geoJSON(geojson).addTo(group))
        .catch(onError);
      return group;
    }
    // WMTS/Tile
    if (svc === 'wmts' || svc === 'tile' || svc === 'rest') {
      if (svc === 'wmts' && !baseUrl.includes('{z}')) return null;
      const url = baseUrl.includes('{z}') ? baseUrl : `${baseUrl}/tile/{z}/{y}/{x}`;
      return L.tileLayer(url, { maxZoom: 19 });
    }
    // GeoJSON / WFS 矢量图层
    if (svc === 'geojson' || svc === 'vector' || svc === 'wfs') {
      const group = L.layerGroup();
      const typeName = qualifiedName;
      const sourceUrl = svc === 'wfs'
        ? `${baseUrl.endsWith('/wfs') ? baseUrl : `${baseUrl}/wfs`}?service=WFS&version=1.0.0&request=GetFeature&typeName=${encodeURIComponent(typeName || '')}&outputFormat=application%2Fjson`
        : baseUrl;
      fetch(sourceUrl)
        .then((response) => {
          if (!response.ok) throw new Error(`HTTP ${response.status}`);
          return response.json();
        })
        .then((geojson) => L.geoJSON(geojson).addTo(group))
        .catch(onError);
      return group;
    }
  } catch (e) {
    console.warn('构造图层失败', ly.name, e);
  }
  return null;
};
// #endif

export default defineComponent({
  name: 'WebgisMap',
  components: {
    // #ifndef APP-HARMONY
    SurveyMapRecords,
    // #endif
    // #ifdef H5
    LocalMapLayers
    // #endif
  },
  setup() {
    const mapInstance = ref<any>(null);
    const localLayers = ref<any>(null);
    let entryAction = '';
    const surveyKind = ref(''), surveyRecordId = ref('');
    onLoad((options) => {
      entryAction = options?.action || '';
      // #ifndef APP-HARMONY
      const kind = String(options?.surveyKind || '');
      if (surveyKinds.some(item => item.id === kind)) {
        surveyKind.value = kind; surveyRecordId.value = String(options?.recordId || '');
      }
      // #endif
    });
    const openImport = () => { localLayers.value?.chooseFile(); };
    const onLocalLayerFocus = () => { showLayerPanel.value = false; configNotice.value = ''; };
    const loading = ref(true);
    const loadingText = ref('加载地图中...');
    const layers = ref<any[]>([]);
    const refreshingLayers = ref(false);
    const layerSyncError = ref('');
    const showLayerPanel = ref(false);
    const mapSettingName = ref('');
    const mapError = ref('');
    const configNotice = ref('');
    const tileLoading = ref(false);
    const locating = ref(false);
    const locationError = ref('');
    const currentBasemap = ref('streets');
    const basemaps = [{ id: 'streets', name: '街道' }, { id: 'satellite', name: '影像' }, { id: 'terrain', name: '地形' }];
    let coordinateSystem = 'WGS84';
    // #ifdef APP-HARMONY
    coordinateSystem = 'GCJ-02';
    // #endif
    const userLocation = ref<{ lat: number; lng: number; accuracy?: number } | null>(null);
    const mapCenter = ref({ latitude: 39.9, longitude: 116.4, scale: 10 });

    let leafletMap: any = null;
    let userMarker: any = null;
    let accuracyCircle: any = null;
    let L: any = null;
    let baseLayer: any = null;
    let tileTimer: ReturnType<typeof setTimeout> | undefined;
    let disposed = false;
    let defaultView = { latitude: 39.9, longitude: 116.4, scale: 10 };
    const validNumber = (value: any, min: number, max: number, fallback: number) => {
      if (value === null || value === undefined || value === '') return fallback;
      const number = Number(value);
      return Number.isFinite(number) && number >= min && number <= max ? number : fallback;
    };
    const switchBasemap = (type: string) => {
      // #ifndef APP-HARMONY
      if (!leafletMap || !L) return;
      clearTimeout(tileTimer);
      // Leaflet 的 remove 事件负责解绑地图监听，必须先移除再清理事件。
      if (baseLayer) { leafletMap.removeLayer(baseLayer); baseLayer.off(); }
      currentBasemap.value = type;
      mapError.value = '';
      tileLoading.value = true;
      let loaded = 0;
      let failed = 0;
      baseLayer = buildBaseLayer(L, type);
      baseLayer.on('loading', () => {
        loaded = 0;
        failed = 0;
        tileLoading.value = true;
        clearTimeout(tileTimer);
        tileTimer = setTimeout(() => {
          tileLoading.value = false;
          mapError.value = '底图加载超时，请检查网络、重试或切换底图。';
        }, 15000);
      });
      baseLayer.on('tileload', () => { loaded++; });
      baseLayer.on('tileerror', () => { failed++; });
      baseLayer.on('load', () => {
        clearTimeout(tileTimer);
        tileLoading.value = false;
        mapError.value = failed > 0 ? (loaded ? '部分地图未能加载，请重试或切换底图。' : '底图加载失败，请检查网络、重试或切换底图。') : '';
      });
      baseLayer.addTo(leafletMap);
      // #endif
    };
    const resetView = () => {
      if (localLayers.value?.fitAll()) return;
      mapCenter.value = { ...defaultView };
      leafletMap?.setView([defaultView.latitude, defaultView.longitude], defaultView.scale);
    };
    const goBack = () => {
      uni.navigateBack({ fail: () => uni.reLaunch({ url: '/pages/index/index' }) });
    };
    const retryMap = () => {
      if (leafletMap) switchBasemap(currentBasemap.value);
      else initMap();
    };

    const releaseManagedLayer = (ly: any) => {
      ly._leaflet?._dispose?.();
      if (ly._leaflet && leafletMap?.hasLayer(ly._leaflet)) leafletMap.removeLayer(ly._leaflet);
      ly._leaflet?.off();
    };

    const installManagedLayers = async (list: any[], dsList: any[]) => {
      // 仅替换后台图层，保留用户本地导入、当前位置、底图和当前视野。
      const dsMap: Record<number, any> = {};
      dsList.forEach((d: any) => { dsMap[d.id] = d; });
      const visible = new Map(layers.value.map((ly: any) => [ly.id, ly._visible]));
      const next = [...list].sort((a, b) => (a.sort ?? a.order ?? 0) - (b.sort ?? b.order ?? 0))
        .map(ly => ({ ...ly, _leaflet: null as any, _visible: false, _error: '', _unsupported: false }));
      await Promise.all(next.map(async ly => {
        const onError = () => { if (!disposed) ly._error = '图层加载失败，请检查地图服务后刷新重试'; };
        // #ifdef APP-HARMONY
        ly._unsupported = true;
        ly._error = '系统地图暂不支持此图层';
        // #endif
        // #ifndef APP-HARMONY
        try {
          const overlay = await buildOverlayLayer(L, ly, dsMap, onError);
          ly._unsupported = !overlay;
          ly._error = overlay ? '' : '服务地址缺失或图层类型暂不支持';
          ly._leaflet = overlay ? markRaw(overlay) : null;
          ly._visible = !!overlay && (visible.has(ly.id) ? !!visible.get(ly.id) : ly.visible !== false && ly.visible !== 0);
          overlay?.on('tileerror', onError);
          overlay?.on('tileload', () => { if (!disposed) ly._error = ''; });
        } catch { ly._unsupported = true; onError(); }
        // #endif
      }));
      if (disposed) { next.forEach(releaseManagedLayer); return; }
      layers.value.forEach(releaseManagedLayer);
      layers.value = next;
      next.forEach(ly => { if (ly._visible) ly._leaflet.addTo(leafletMap); });
    };

    const refreshManagedLayers = async () => {
      if (refreshingLayers.value || loading.value || disposed) return;
      refreshingLayers.value = true;
      layerSyncError.value = '';
      try {
        const [list, sources] = await Promise.all([webgisApi.getLayerList(), webgisApi.getDatasourceList()]);
        if (!disposed) await installManagedLayers(Array.isArray(list) ? list : [], Array.isArray(sources) ? sources : []);
      } catch {
        layerSyncError.value = '同步失败，已保留当前图层。请检查登录状态和网络后重试。';
      } finally { refreshingLayers.value = false; }
    };

    const initMap = async () => {
      loading.value = true;
      mapError.value = '';
      configNotice.value = '';
      try {
        loadingText.value = '正在同步地图配置…';
        const results = await Promise.allSettled([
          webgisApi.getDefaultMapSetting(), webgisApi.getLayerList(), webgisApi.getDatasourceList()
        ]);
        if (disposed) return;
        const [defaultSetting, layerList, dsList] = results.map(result => result.status === 'fulfilled' ? result.value : null);
        const configFailed = results.some(result => result.status === 'rejected');
        layerSyncError.value = results[1].status === 'rejected' || results[2].status === 'rejected' ? '管理端图层同步失败，请点击刷新重试。' : '';
        configNotice.value = configFailed ? '部分地图配置同步失败，请重新进入页面重试。' : (!defaultSetting ? '尚未设置调查区域，当前显示默认视野。可点击定位。' : '');
        defaultView = {
          latitude: validNumber(defaultSetting?.centerLatitude, -85, 85, 39.9),
          longitude: validNumber(defaultSetting?.centerLongitude, -180, 180, 116.4),
          scale: validNumber(defaultSetting?.zoomLevel, 1, 19, 10)
        };
        mapCenter.value = { ...defaultView };
        mapSettingName.value = defaultSetting?.name || '默认视野';
        // #ifdef APP-HARMONY
        {
          layers.value = (Array.isArray(layerList) ? layerList : []).map((ly: any) => ({
            ...ly,
            _visible: false,
            _unsupported: true,
            _error: '系统地图暂不支持此图层'
          }));
          loading.value = false;
          return;
        }
        // #endif

        // #ifndef APP-HARMONY
        {
          loadingText.value = '加载 Leaflet 库...';
          L = await loadLeaflet();
          if (disposed) return;
        const center: [number, number] = [defaultView.latitude, defaultView.longitude];
        const zoom = defaultView.scale;
        if (leafletMap) leafletMap.remove();

        leafletMap = L.map('leaflet-map', {
          center,
          zoom,
          zoomControl: true,
          zoomAnimation: false,
          attributionControl: true
        });
        leafletMap.zoomControl.setPosition('bottomleft');
        mapInstance.value = markRaw(leafletMap);
        L.control.scale({ imperial: false, position: 'bottomleft' }).addTo(leafletMap);

        // 底图
        const basemapType = String(defaultSetting?.basemapType || 'streets').toLowerCase();
        switchBasemap(/satellite|image/.test(basemapType) ? 'satellite' : /terrain|topo/.test(basemapType) ? 'terrain' : 'streets');

        await installManagedLayers(Array.isArray(layerList) ? layerList : [], Array.isArray(dsList) ? dsList : []);

        loading.value = false;
        await nextTick();
        if (!disposed) leafletMap.invalidateSize();
        if (!disposed) {
          if (entryAction === 'import') openImport();
          else if (entryAction === 'layers') showLayerPanel.value = true;
          else if (entryAction === 'locate') locateUser();
          entryAction = '';
        }
        }
        // #endif
      } catch (e: any) {
        console.error(e);
        mapError.value = '地图初始化失败，请点击重试。';
        if (leafletMap) { leafletMap.remove(); leafletMap = null; }
        mapInstance.value = null;
      } finally {
        loading.value = false;
      }
    };

    /** 图层显隐切换 */
    const toggleLayer = (ly: any, visible: boolean) => {
      if (ly._unsupported) return;
      // #ifdef APP-HARMONY
      return;
      // #endif
      // #ifndef APP-HARMONY
      if (!ly._leaflet || !leafletMap) return;
      ly._visible = visible;
      if (visible) ly._leaflet.addTo(leafletMap);
      else leafletMap.removeLayer(ly._leaflet);
      // #endif
    };

    const onLayerToggle = (ly: any, event: any) => {
      toggleLayer(ly, !!event.detail.value);
    };

    /** 定位用户当前位置 */
    const locateUser = () => {
      if (locating.value || loading.value) return;
      locating.value = true;
      locationError.value = '';
      // #ifdef APP-HARMONY
      uniLocationFallback();
      return;
      // #endif

      // #ifndef APP-HARMONY
      if (!leafletMap || !L) { locating.value = false; return; }
      // H5 优先使用 navigator.geolocation（WGS84），其他端用 uni.getLocation
      // @ts-ignore
      if (typeof navigator !== 'undefined' && navigator.geolocation) {
        // @ts-ignore
        navigator.geolocation.getCurrentPosition(
          (pos: any) => {
            const { latitude, longitude, accuracy } = pos.coords;
            renderUserLocation(latitude, longitude, accuracy);
          },
          (err: any) => {
            reportLocationError(err.code === 1 ? '未获得定位权限，请在浏览器设置中允许位置访问后重试。' : err.code === 3 ? '定位超时，请到信号较好的位置重试。' : '暂时无法获取位置，请检查设备定位服务。');
          },
          { enableHighAccuracy: true, timeout: 8000, maximumAge: 60000 }
        );
      } else {
        uniLocationFallback();
      }
      // #endif
    };

    const uniLocationFallback = () => {
      let locationType: 'wgs84' | 'gcj02' = 'wgs84';
      // #ifdef APP-HARMONY
      locationType = 'gcj02';
      // #endif
      uni.getLocation({
        type: locationType,
        success: (res: any) => renderUserLocation(res.latitude, res.longitude, res.accuracy),
        fail: () => reportLocationError('定位失败，请检查位置权限和设备定位服务后重试。')
      });
    };
    const reportLocationError = (message: string) => {
      if (disposed) return;
      locating.value = false;
      locationError.value = message;
      uni.showToast({ title: message, icon: 'none' });
    };

    /** 在地图上绘制用户位置 marker + 精度圈 */
    const renderUserLocation = (lat: number, lng: number, accuracy?: number) => {
      if (disposed) return;
      locating.value = false;
      if (!Number.isFinite(lat) || !Number.isFinite(lng) || Math.abs(lat) > 90 || Math.abs(lng) > 180) {
        reportLocationError('设备返回了无效的位置，请重新定位。');
        return;
      }
      accuracy = Number.isFinite(accuracy) && accuracy! >= 0 ? accuracy : undefined;
      userLocation.value = { lat, lng, accuracy };
      // #ifdef APP-HARMONY
      mapCenter.value = { latitude: lat, longitude: lng, scale: 16 };
      return;
      // #endif

      // #ifndef APP-HARMONY
      if (!leafletMap || !L) return;
      if (userMarker) leafletMap.removeLayer(userMarker);
      if (accuracyCircle) leafletMap.removeLayer(accuracyCircle);

      const html = `<div style="box-sizing:border-box;width:20px;height:20px;background:#2878ed;border:3px solid #fff;border-radius:50%;box-shadow:0 0 8px #2878ed80;"></div>`;
      const icon = L.divIcon({ html, className: 'user-loc-icon', iconSize: [20, 20], iconAnchor: [10, 10] });
      userMarker = L.marker([lat, lng], { icon, zIndexOffset: 1000 }).addTo(leafletMap);
      userMarker.bindPopup('📍 我的位置<br>' + lat.toFixed(6) + ', ' + lng.toFixed(6));

      const accuracyRadius = accuracy ?? 0;
      if (accuracyRadius > 0) {
        accuracyCircle = L.circle([lat, lng], {
          radius: accuracyRadius,
          color: '#4285F4',
          weight: 1,
          fillColor: '#4285F4',
          fillOpacity: 0.12
        }).addTo(leafletMap);
      }
      leafletMap.setView([lat, lng], Math.max(leafletMap.getZoom(), 15), { animate: false });
      // #endif
    };

    onMounted(() => {
      nextTick(initMap);
    });

    onBeforeUnmount(() => {
      disposed = true;
      clearTimeout(tileTimer);
      layers.value.forEach(releaseManagedLayer);
      // #ifndef APP-HARMONY
      if (leafletMap) {
        leafletMap.remove();
        leafletMap = null;
      }
      baseLayer?.off();
      // #endif
    });

    return {
      loading, loadingText, layers, showLayerPanel, mapSettingName, userLocation,
      refreshingLayers, layerSyncError, refreshManagedLayers,
      mapCenter, onLayerToggle, locateUser,
      locating, locationError, coordinateSystem, mapError, configNotice, tileLoading,
      basemaps, currentBasemap, switchBasemap, resetView, retryMap, goBack,
      mapInstance, localLayers, openImport, onLocalLayerFocus, surveyKind, surveyRecordId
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
  height: 96rpx; padding: env(safe-area-inset-top, 0px) 24rpx 0;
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
.map-notice { position: absolute; top: calc(116rpx + env(safe-area-inset-top, 0px)); left: 24rpx; right: 24rpx; z-index: 998; background: rgba(255,255,255,.96); border: 1px solid #dbe8df; border-radius: 16rpx; padding: 16rpx 22rpx; font-size: 23rpx; color: #52655a; display: flex; align-items: center; gap: 20rpx; box-shadow: 0 4rpx 16rpx #1638250d; }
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
  position: absolute; left: 30rpx; right: 30rpx; top: calc(244rpx + env(safe-area-inset-top, 0px)); z-index: 998;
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
  position: absolute; right: 24rpx; top: calc(116rpx + env(safe-area-inset-top, 0px)); z-index: 1001;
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

.loading-mask {
  position: absolute; top: 0; left: 0; right: 0; bottom: 0;
  background: rgba(255,255,255,0.9); z-index: 2000;
  display: flex; align-items: center; justify-content: center;
}
.loading-txt { font-size: 28rpx; color: #2e7d32; font-weight: 600; }
</style>
