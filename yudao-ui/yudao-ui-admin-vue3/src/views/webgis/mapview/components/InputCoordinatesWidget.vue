<script setup lang="ts">
import { ref } from 'vue';
import { ElMessage } from 'element-plus';
import { Location } from '@element-plus/icons-vue';

const props = defineProps<{
  map: __esri.Map;
  mapView: __esri.MapView;
  mapReady: boolean;
  loadModulePromise: (modules: string[]) => Promise<any[]>;
}>();

// UI state
const panelVisible = ref(false);
const inputLon = ref<string>('');
const inputLat = ref<string>('');
const inputSR = ref<number>(4326); // default WGS84

// Layer/graphics
let graphicsLayer: __esri.GraphicsLayer | null = null;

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

// Parse DMS or decimal input to decimal degrees
function parseCoordinate(value: string, isLat: boolean): number | null {
  if (!value) return null;
  const str = value.trim();
  // 1) Decimal degrees
  if (/^[+-]?\d+(?:\.\d+)?$/.test(str)) {
    const n = Number(str);
    return isFinite(n) ? n : null;
  }
  // 2) DMS with separators and optional hemisphere
  // Examples: 120°30'15.5"E, N30 15 10.2, -30 15 10
  const dmsRegex = /^(?:([NSEW])\s*)?(\d{1,3})[°\s]\s*(\d{1,2})(?:['\s]\s*(\d{1,2}(?:\.\d+)?))?\s*(?:([NSEW]))?$/i;
  const m = str.match(dmsRegex);
  if (m) {
    const hemi1 = m[1]?.toUpperCase();
    const deg = Number(m[2]);
    const min = Number(m[3]);
    const sec = m[4] !== undefined ? Number(m[4]) : 0;
    const hemi2 = m[5]?.toUpperCase();
    if (!isFinite(deg) || !isFinite(min) || !isFinite(sec)) return null;
    if (isLat && deg > 90) return null;
    if (!isLat && deg > 180) return null;
    const signH = hemi1 || hemi2 || '';
    let sign = 1;
    if ((isLat && (signH === 'S')) || (!isLat && (signH === 'W'))) sign = -1;
    const val = sign * (deg + min / 60 + sec / 3600);
    return val;
  }
  // 3) Compact DMS: e.g. E1203015.5 or 1203015.5W, or 303015S
  const compact = /^(?:([NSEW]))?(\d{2,3})(\d{2})(\d{2}(?:\.\d+)?)(?:([NSEW]))?$/i;
  const c = str.replace(/\s+/g, '').match(compact);
  if (c) {
    const hemi1 = c[1]?.toUpperCase();
    const deg = Number(c[2]);
    const min = Number(c[3]);
    const sec = Number(c[4]);
    const hemi2 = c[5]?.toUpperCase();
    if (!isFinite(deg) || !isFinite(min) || !isFinite(sec)) return null;
    if (isLat && deg > 90) return null;
    if (!isLat && deg > 180) return null;
    const signH = hemi1 || hemi2 || '';
    let sign = 1;
    if ((isLat && (signH === 'S')) || (!isLat && (signH === 'W'))) sign = -1;
    const val = sign * (deg + min / 60 + sec / 3600);
    return val;
  }
  return null;
}

const locateByInput = async () => {
  try {
    if (!props.mapReady || !props.mapView) {
      ElMessage.info('地图正在加载，请稍候');
      return;
    }
    // Try parse decimal or DMS for lon/lat
    const lonVal = parseCoordinate(inputLon.value, false);
    const latVal = parseCoordinate(inputLat.value, true);
    if (lonVal === null || latVal === null) {
      ElMessage.warning('请输入有效的经纬度（支持十进制度或DMS格式，如 120°30\'15\"E / 30°15\'10\"N）');
      return;
    }
    const sr = Number(inputSR.value);
    const [PointClass, webMercatorUtils] = await props.loadModulePromise([
      'esri/geometry/Point',
      'esri/geometry/support/webMercatorUtils'
    ]);
    let pt = new PointClass({ x: lonVal, y: latVal, spatialReference: { wkid: sr } });

    // Project to view SR if needed (handle common case 4326->WebMercator)
    const viewSR = props.mapView.spatialReference;
    if (sr === 4326 && viewSR && (viewSR.isWebMercator || viewSR.wkid === 3857)) {
      try {
        pt = webMercatorUtils.geographicToWebMercator(pt);
      } catch (e) {
        console.warn('[InputCoordinatesWidget] geographicToWebMercator failed, using original point');
      }
    }

    await drawPoint(pt);
    await props.mapView.goTo({ target: pt, zoom: Math.max(14, props.mapView.zoom || 10) });
    ElMessage.success('已定位到输入坐标');
  } catch (err) {
    console.error('[InputCoordinatesWidget] locateByInput error:', err);
    ElMessage.error('定位失败');
  }
};

const clearPoints = async () => {
  const layer = await ensureGraphicsLayer();
  layer.removeAll();
};
</script>

<template>
  <div class="input-coordinates-widget">
    <!-- Toolbar button opens panel -->
    <div class="button-container">
      <el-tooltip content="输入坐标定位" placement="right">
        <el-button
          class="control-button"
          type="primary"
          circle
          :disabled="!mapReady"
          @click="() => (panelVisible = true)"
        >
          <el-icon><Location /></el-icon>
        </el-button>
      </el-tooltip>
    </div>

    <!-- Panel -->
    <el-dialog v-model="panelVisible" title="输入坐标定位" width="380px" append-to-body>
      <div class="row">
        <el-text type="info">支持十进制度或DMS格式（度分秒）。例如：</el-text>
        <ul class="tips">
          <li>十进制度：120.123456, 30.123456</li>
          <li>DMS：120°30'15.5"E, 30°15'10.2"N</li>
          <li>紧凑DMS：E1203015.5, N301510.2 或 1203015.5E</li>
        </ul>
      </div>
      <el-form label-position="top" class="coord-form">
        <el-form-item label="坐标系 (WKID)">
          <el-select v-model="inputSR" placeholder="请选择">
            <el-option :value="4326" label="WGS84 (EPSG:4326)" />
            <el-option :value="3857" label="Web Mercator (EPSG:3857)" />
          </el-select>
        </el-form-item>
        <el-form-item label="经度 / X">
          <el-input v-model="inputLon" placeholder="如 120.123456 或 120°30'15.5&quot;E" />
        </el-form-item>
        <el-form-item label="纬度 / Y">
          <el-input v-model="inputLat" placeholder="如 30.123456 或 30°15'10.2&quot;N" />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="clearPoints">清除标记</el-button>
          <el-button type="primary" @click="locateByInput">定位</el-button>
        </div>
      </template>
    </el-dialog>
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
.coord-form { margin-top: 8px; }
.row { margin-bottom: 8px; }
.tips { margin: 6px 0 0 16px; padding: 0; }
.tips li { list-style: disc; }
</style>
