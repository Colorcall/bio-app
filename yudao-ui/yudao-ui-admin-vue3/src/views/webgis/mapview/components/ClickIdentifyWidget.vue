<script setup lang="ts">
import { ref, onUnmounted } from 'vue';
import { ElMessage } from 'element-plus';
import { Aim } from '@element-plus/icons-vue';

const props = defineProps<{
  map: __esri.Map;
  mapView: __esri.MapView;
  mapReady: boolean;
  loadModulePromise: (modules: string[]) => Promise<any[]>;
}>();

// UI state
const clickModeActive = ref(false);
const clickHandle = ref<any>(null);

// Layer/graphics
let graphicsLayer: __esri.GraphicsLayer | null = null;

// Helpers: decimal degrees -> DMS strings
function toDMSParts(value: number) {
  const sign = value < 0 ? -1 : 1;
  const abs = Math.abs(value);
  const d = Math.floor(abs);
  const mFloat = (abs - d) * 60;
  const m = Math.floor(mFloat);
  const s = (mFloat - m) * 60;
  return { sign, d, m, s };
}

function toDMSLabel(value: number, isLat: boolean) {
  const { sign, d, m, s } = toDMSParts(value);
  const hemi = isLat ? (sign < 0 ? 'S' : 'N') : (sign < 0 ? 'W' : 'E');
  return `${d}°${m}'${s.toFixed(2)}"${hemi}`;
}

function toCompactDMS(value: number, isLat: boolean) {
  const { sign, d, m, s } = toDMSParts(value);
  const hemi = isLat ? (sign < 0 ? 'S' : 'N') : (sign < 0 ? 'W' : 'E');
  const dPad = isLat ? String(d).padStart(2, '0') : String(d).padStart(3, '0');
  const mPad = String(m).padStart(2, '0');
  // Keep one decimal for seconds if needed
  const sVal = Math.round(s * 10) / 10;
  const sPad = (sVal < 10 ? `0${sVal.toFixed(1)}` : sVal.toFixed(1));
  return `${hemi}${dPad}${mPad}${sPad}`;
}

const getTenantId = () => localStorage.getItem('tenantId') || '1';

const ensureGraphicsLayer = async () => {
  const layerId = `coordinate-points-layer-tenant-${getTenantId()}`;
  if (graphicsLayer && (graphicsLayer as any).id === layerId) return graphicsLayer;
  const [GraphicsLayerClass] = await props.loadModulePromise(['esri/layers/GraphicsLayer']);
  let layer = props.map.findLayerById(layerId) as __esri.GraphicsLayer | null;
  if (!layer) {
    layer = new GraphicsLayerClass({ id: layerId, title: '坐标点图层', listMode: 'show' });
    props.map.add(layer);
  }
  graphicsLayer = layer;
  return graphicsLayer;
};

const drawPoint = async (point: __esri.Point) => {
  const [GraphicClass] = await props.loadModulePromise(['esri/Graphic']);
  const layer = await ensureGraphicsLayer();
  const symbol = {
    type: 'simple-marker',
    style: 'circle',
    color: [255, 0, 0, 0.9],
    size: 10,
    outline: { color: [255, 255, 255, 1], width: 2 }
  } as any;
  const g = new GraphicClass({ geometry: point, symbol });
  layer.removeAll();
  layer.add(g);
};

const handleMapClick = async (event: any) => {
  try {
    const [webMercatorUtils] = await props.loadModulePromise([
      'esri/geometry/support/webMercatorUtils'
    ]);
    let point = event.mapPoint as __esri.Point;
    if (!point) return;

    let geo = point;
    if (point.spatialReference && !point.spatialReference.isWGS84) {
      if (webMercatorUtils && webMercatorUtils.webMercatorToGeographic) {
        try {
          geo = webMercatorUtils.webMercatorToGeographic(point);
        } catch (e) {
          console.warn('[ClickIdentifyWidget] Projection to geographic failed');
        }
      }
    }
    const lon = (geo as any).longitude ?? (geo as any).x;
    const lat = (geo as any).latitude ?? (geo as any).y;
    if (typeof lon === 'number' && typeof lat === 'number') {
      await drawPoint(point);
      const dmsLon = toDMSLabel(lon, false);
      const dmsLat = toDMSLabel(lat, true);
      const ddmmssLon = toCompactDMS(lon, false);
      const ddmmssLat = toCompactDMS(lat, true);
      ElMessage.success(`坐标：${lon.toFixed(6)}, ${lat.toFixed(6)} (WGS84) | DMS：${dmsLon}, ${dmsLat} | ddmmss：${ddmmssLon}, ${ddmmssLat}`);
    }
  } catch (err) {
    console.error('[ClickIdentifyWidget] handleMapClick error:', err);
    ElMessage.error('获取坐标失败');
  }
};

const toggleClickMode = (active?: boolean) => {
  const next = active !== undefined ? active : !clickModeActive.value;
  if (!props.mapReady || !props.mapView) {
    ElMessage.info('地图正在加载，请稍候');
    clickModeActive.value = false;
    return;
  }
  // clear existing
  if (clickHandle.value) {
    clickHandle.value.remove();
    clickHandle.value = null;
  }
  clickModeActive.value = next;
  if (next) {
    clickHandle.value = props.mapView.on('click', handleMapClick);
    ElMessage.success('点击地图任意位置以获取坐标');
  } else {
    ElMessage.info('已关闭点击取坐标');
  }
};

onUnmounted(() => {
  if (clickHandle.value) {
    clickHandle.value.remove();
    clickHandle.value = null;
  }
});
</script>

<template>
  <div class="click-identify-widget">
    <div class="button-container">
      <el-tooltip :content="clickModeActive ? '关闭取坐标' : '开启取坐标'" placement="right">
        <el-button
          class="control-button"
          type="primary"
          circle
          :disabled="!mapReady"
          :class="{ 'tool-active': clickModeActive }"
          @click="() => toggleClickMode()"
        >
          <el-icon><Aim /></el-icon>
        </el-button>
      </el-tooltip>
    </div>
  </div>
</template>

<style scoped>
.button-container {
  margin-bottom: 5px;
  width: 40px !important;
  height: 40px !important;
  display: flex;
  justify-content: center;
  align-items: center;
}
.control-button {
  font-size: 16px !important;
  width: 40px !important;
  height: 40px !important;
  min-width: 40px !important;
  min-height: 40px !important;
  max-width: 40px !important;
  max-height: 40px !important;
  padding: 0 !important;
  margin: 0 !important;
  border-radius: 50% !important;
  display: flex !important;
  justify-content: center !important;
  align-items: center !important;
  box-sizing: border-box !important;
}
.tool-active {
  background-color: #409eff;
  color: white;
  border-color: #409eff;
  box-shadow: 0 0 10px rgba(64, 158, 255, 0.5);
}
</style>
