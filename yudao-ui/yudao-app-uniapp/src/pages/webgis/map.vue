<template>
  <view class="map-root">
    <!-- 顶部信息栏 -->
    <view class="map-topbar">
      <text class="topbar-title">🗺️ 野外 GIS</text>
      <view class="topbar-right">
        <view class="topbar-badge" v-if="mapSettingName">{{ mapSettingName }}</view>
        <view class="topbar-btn" @click="locateUser">📍 定位</view>
      </view>
    </view>

    <!-- 图层控制面板 -->
    <view class="layer-panel" v-if="showLayerPanel">
      <view class="layer-panel-header">
        <text class="panel-title">图层列表</text>
        <text class="panel-close" @click="showLayerPanel = false">×</text>
      </view>
      <scroll-view scroll-y class="layer-list">
        <view v-if="layers.length === 0" class="empty-tip">暂无图层</view>
        <view v-for="ly in layers" :key="ly.id" class="layer-item">
          <text class="layer-name">{{ ly.name }}</text>
          <switch :checked="!!ly._visible" @change="(e) => toggleLayer(ly, e.detail.value)" color="#2e7d32" style="transform: scale(0.7)" />
        </view>
      </scroll-view>
    </view>

    <!-- 地图容器 -->
    <view id="leaflet-map" class="map-canvas"></view>

    <!-- 悬浮按钮：图层切换 -->
    <view class="fab-layer" @click="showLayerPanel = !showLayerPanel">
      <text class="fab-ic">≡</text>
    </view>

    <!-- 底部信息条 -->
    <view class="map-info" v-if="userLocation">
      <text class="info-txt">📍 我的位置: {{ userLocation.lat.toFixed(6) }}, {{ userLocation.lng.toFixed(6) }}</text>
      <text class="info-txt" v-if="userLocation.accuracy">精度 ±{{ Math.round(userLocation.accuracy) }}m</text>
    </view>

    <view class="loading-mask" v-if="loading">
      <text class="loading-txt">{{ loadingText }}</text>
    </view>
  </view>
</template>

<script lang="ts">
import { defineComponent, ref, onMounted, onBeforeUnmount } from 'vue';
import { webgisApi } from '@/api/webgis/map';

// Leaflet CDN
const LEAFLET_CSS = 'https://unpkg.com/leaflet@1.9.4/dist/leaflet.css';
const LEAFLET_JS = 'https://unpkg.com/leaflet@1.9.4/dist/leaflet.js';

/** 动态加载 Leaflet 库（H5 环境） */
const loadLeaflet = (): Promise<any> => {
  return new Promise((resolve, reject) => {
    // @ts-ignore
    if (typeof window === 'undefined') return reject(new Error('非 H5 环境'));
    // @ts-ignore
    if (window.L) return resolve(window.L);
    // css
    if (!document.querySelector(`link[href="${LEAFLET_CSS}"]`)) {
      const link = document.createElement('link');
      link.rel = 'stylesheet';
      link.href = LEAFLET_CSS;
      document.head.appendChild(link);
    }
    // js
    const script = document.createElement('script');
    script.src = LEAFLET_JS;
    script.onload = () => resolve((window as any).L);
    script.onerror = () => reject(new Error('Leaflet 加载失败'));
    document.head.appendChild(script);
  });
};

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
const buildOverlayLayer = (L: any, ly: any, datasourceMap: Record<number, any>) => {
  const svc = (ly.serviceType || '').toLowerCase();
  const provider = (ly.providerType || '').toLowerCase();
  const ds = ly.datasourceId ? datasourceMap[ly.datasourceId] : null;
  const baseUrl = (ly.url || (ds && ds.url) || '').replace(/\/$/, '');
  if (!baseUrl) return null;

  try {
    // WMS 图层：GeoServer/ArcGIS Server 均支持
    if (svc === 'wms') {
      const wmsUrl = provider === 'geoserver' && !baseUrl.endsWith('/wms')
        ? `${baseUrl}/wms`
        : baseUrl;
      return L.tileLayer.wms(wmsUrl, {
        layers: ly.workspace ? `${ly.workspace}:${ly.layerName}` : ly.layerName,
        format: 'image/png',
        transparent: true,
        version: '1.1.1'
      });
    }
    // WMTS/Tile
    if (svc === 'wmts' || svc === 'tile' || svc === 'rest') {
      const url = baseUrl.includes('{z}') ? baseUrl : `${baseUrl}/tile/{z}/{y}/{x}`;
      return L.tileLayer(url, { maxZoom: 19 });
    }
    // GeoJSON / Vector 暂用空 layer 占位
    if (svc === 'geojson' || svc === 'vector' || svc === 'wfs') {
      return L.layerGroup(); // 占位，后续可拉取 features
    }
  } catch (e) {
    console.warn('构造图层失败', ly.name, e);
  }
  return null;
};

export default defineComponent({
  name: 'WebgisMap',
  setup() {
    const loading = ref(true);
    const loadingText = ref('加载地图中...');
    const layers = ref<any[]>([]);
    const showLayerPanel = ref(false);
    const mapSettingName = ref('');
    const userLocation = ref<{ lat: number; lng: number; accuracy?: number } | null>(null);

    let leafletMap: any = null;
    let userMarker: any = null;
    let accuracyCircle: any = null;
    let L: any = null;

    const initMap = async () => {
      try {
        loadingText.value = '加载 Leaflet 库...';
        L = await loadLeaflet();

        loadingText.value = '拉取地图配置...';
        // 拉取默认设置 + 图层列表 + 数据源列表（用于 URL 拼接）
        const [defaultSetting, layerList, dsList] = await Promise.all([
          webgisApi.getDefaultMapSetting().catch(() => null),
          webgisApi.getLayerList().catch(() => []),
          webgisApi.getDatasourceList().catch(() => [])
        ]);

        // 默认视野
        const center: [number, number] = defaultSetting
          ? [defaultSetting.centerLatitude || 39.9, defaultSetting.centerLongitude || 116.4]
          : [39.9, 116.4];
        const zoom = defaultSetting?.zoomLevel ?? 10;
        mapSettingName.value = defaultSetting?.name || '';

        leafletMap = L.map('leaflet-map', {
          center,
          zoom,
          zoomControl: true,
          attributionControl: false
        });

        // 底图
        buildBaseLayer(L, defaultSetting?.basemapType).addTo(leafletMap);

        // 数据源索引
        const dsMap: Record<number, any> = {};
        (Array.isArray(dsList) ? dsList : []).forEach((d: any) => { dsMap[d.id] = d; });

        // 叠加图层
        const list = Array.isArray(layerList) ? layerList : [];
        list.sort((a: any, b: any) => (a.order || 0) - (b.order || 0));
        layers.value = list.map((ly: any) => {
          const overlay = buildOverlayLayer(L, ly, dsMap);
          const visible = ly.visible !== false;
          if (overlay && visible) overlay.addTo(leafletMap);
          return { ...ly, _leaflet: overlay, _visible: visible };
        });

        loading.value = false;

        // 自动尝试定位
        setTimeout(locateUser, 500);
      } catch (e: any) {
        console.error(e);
        loadingText.value = '地图加载失败：' + (e?.message || '未知错误');
        setTimeout(() => { loading.value = false; }, 2500);
      }
    };

    /** 图层显隐切换 */
    const toggleLayer = (ly: any, visible: boolean) => {
      ly._visible = visible;
      if (!ly._leaflet || !leafletMap) return;
      if (visible) ly._leaflet.addTo(leafletMap);
      else leafletMap.removeLayer(ly._leaflet);
    };

    /** 定位用户当前位置 */
    const locateUser = () => {
      if (!leafletMap || !L) return;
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
            uni.showToast({ title: '定位失败: ' + (err.message || '权限被拒绝'), icon: 'none' });
            // 兜底使用 uni.getLocation
            uniLocationFallback();
          },
          { enableHighAccuracy: true, timeout: 8000, maximumAge: 60000 }
        );
      } else {
        uniLocationFallback();
      }
    };

    const uniLocationFallback = () => {
      uni.getLocation({
        type: 'gcj02',
        success: (res: any) => renderUserLocation(res.latitude, res.longitude, res.accuracy),
        fail: (e: any) => uni.showToast({ title: '定位失败: ' + (e.errMsg || ''), icon: 'none' })
      });
    };

    /** 在地图上绘制用户位置 marker + 精度圈 */
    const renderUserLocation = (lat: number, lng: number, accuracy?: number) => {
      userLocation.value = { lat, lng, accuracy };
      if (userMarker) leafletMap.removeLayer(userMarker);
      if (accuracyCircle) leafletMap.removeLayer(accuracyCircle);

      const html = `<div style="width:24rpx;height:24rpx;background:#4285F4;border:4rpx solid #fff;border-radius:50%;box-shadow:0 0 12rpx rgba(66,133,244,0.6);width:16px;height:16px;"></div>`;
      const icon = L.divIcon({ html, className: 'user-loc-icon', iconSize: [16, 16], iconAnchor: [8, 8] });
      userMarker = L.marker([lat, lng], { icon, zIndexOffset: 1000 }).addTo(leafletMap);
      userMarker.bindPopup('📍 我的位置<br>' + lat.toFixed(6) + ', ' + lng.toFixed(6));

      if (accuracy && accuracy > 0) {
        accuracyCircle = L.circle([lat, lng], {
          radius: accuracy,
          color: '#4285F4',
          weight: 1,
          fillColor: '#4285F4',
          fillOpacity: 0.12
        }).addTo(leafletMap);
      }
      leafletMap.setView([lat, lng], Math.max(leafletMap.getZoom(), 15), { animate: true });
    };

    onMounted(() => {
      // 等待 DOM 挂载后初始化
      setTimeout(initMap, 100);
    });

    onBeforeUnmount(() => {
      if (leafletMap) {
        leafletMap.remove();
        leafletMap = null;
      }
    });

    return {
      loading, loadingText, layers, showLayerPanel, mapSettingName, userLocation,
      toggleLayer, locateUser
    };
  }
});
</script>

<style scoped>
.map-root { position: relative; width: 100%; height: 100vh; background: #eef2f5; overflow: hidden; }

.map-topbar {
  position: absolute; top: 0; left: 0; right: 0; z-index: 1000;
  height: 96rpx; padding: 0 30rpx;
  display: flex; align-items: center; justify-content: space-between;
  background: linear-gradient(180deg, rgba(255,255,255,0.98) 0%, rgba(255,255,255,0.9) 100%);
  box-shadow: 0 2rpx 8rpx rgba(0,0,0,0.06);
  backdrop-filter: blur(8rpx);
}
.topbar-title { font-size: 32rpx; font-weight: 800; color: #1e293b; }
.topbar-right { display: flex; align-items: center; gap: 16rpx; }
.topbar-badge { font-size: 22rpx; color: #2e7d32; background: #e8f5e9; padding: 6rpx 16rpx; border-radius: 999rpx; }
.topbar-btn {
  font-size: 24rpx; color: #fff; background: #2e7d32;
  padding: 10rpx 22rpx; border-radius: 999rpx; font-weight: 700;
  box-shadow: 0 4rpx 10rpx rgba(46,125,50,0.25);
}
.topbar-btn:active { opacity: 0.85; }

.map-canvas { position: absolute; top: 0; left: 0; width: 100%; height: 100%; z-index: 1; }

.fab-layer {
  position: absolute; right: 30rpx; bottom: 200rpx; z-index: 999;
  width: 90rpx; height: 90rpx; border-radius: 50%;
  background: #ffffff; color: #2e7d32;
  display: flex; align-items: center; justify-content: center;
  box-shadow: 0 6rpx 20rpx rgba(0,0,0,0.18);
  font-size: 40rpx; font-weight: 700;
}
.fab-layer:active { transform: scale(0.95); }
.fab-ic { line-height: 1; }

.layer-panel {
  position: absolute; right: 30rpx; top: 120rpx; z-index: 1001;
  width: 480rpx; max-height: 60vh;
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
.layer-list { max-height: 500rpx; }
.layer-item {
  display: flex; align-items: center; justify-content: space-between;
  padding: 18rpx 28rpx; border-bottom: 1px solid #f5f7fa;
}
.layer-name { font-size: 26rpx; color: #334155; flex: 1; }
.empty-tip { padding: 40rpx; text-align: center; color: #94a3b8; font-size: 26rpx; }

.map-info {
  position: absolute; left: 30rpx; right: 30rpx; bottom: 40rpx; z-index: 999;
  background: rgba(30, 41, 59, 0.85); color: #fff;
  padding: 16rpx 24rpx; border-radius: 16rpx;
  display: flex; justify-content: space-between; align-items: center;
  font-size: 22rpx;
  backdrop-filter: blur(6rpx);
}
.info-txt { color: #fff; }

.loading-mask {
  position: absolute; top: 0; left: 0; right: 0; bottom: 0;
  background: rgba(255,255,255,0.9); z-index: 2000;
  display: flex; align-items: center; justify-content: center;
}
.loading-txt { font-size: 28rpx; color: #2e7d32; font-weight: 600; }
</style>
