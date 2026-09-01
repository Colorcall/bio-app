<script setup lang="ts">
import { ref, onUnmounted } from 'vue';
import { ElMessage } from 'element-plus';
import { Location, Position, Aim } from '@element-plus/icons-vue';

const props = defineProps<{
  map: __esri.Map;
  mapView: __esri.MapView;
  mapReady: boolean;
  loadModulePromise: (modules: string[]) => Promise<any[]>;
}>();

// UI state
const panelVisible = ref(false);
const clickModeActive = ref(false);
const inputLon = ref<string>('');
const inputLat = ref<string>('');
const inputSR = ref<number>(4326); // default WGS84
const clickHandle = ref<any>(null);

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
  // simple marker symbol
  const symbol = {
    type: 'simple-marker',
    style: 'circle',
    color: [255, 0, 0, 0.9],
    size: 10,
    outline: { color: [255, 255, 255, 1], width: 2 }
  } as any;
  const g = new GraphicClass({ geometry: point, symbol });
  // clear previous if any to keep only one point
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

    // Convert to geographic for display
    let geo = point;
    if (point.spatialReference && !point.spatialReference.isWGS84) {
      if (webMercatorUtils && webMercatorUtils.webMercatorToGeographic) {
        try {
          geo = webMercatorUtils.webMercatorToGeographic(point);
        } catch (e) {
          console.warn('[CoordinateWidget] Projection to geographic failed, using original point');
        }
      }
    }
    const lon = (geo as any).longitude ?? (geo as any).x;
    const lat = (geo as any).latitude ?? (geo as any).y;
    if (typeof lon === 'number' && typeof lat === 'number') {
      inputLon.value = lon.toFixed(6);
      inputLat.value = lat.toFixed(6);
      inputSR.value = 4326;
      panelVisible.value = true;
      await drawPoint(point);
      ElMessage.success(`坐标：${lon.toFixed(6)}, ${lat.toFixed(6)} (WGS84)`);
    }
  } catch (err: any) {
    console.error('[CoordinateWidget] handleMapClick error:', err);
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

const locateByInput = async () => {
  try {
    if (!props.mapReady || !props.mapView) {
      ElMessage.info('地图正在加载，请稍候');
      return;
    }
    const lon = Number(inputLon.value);
    const lat = Number(inputLat.value);
    const sr = Number(inputSR.value);
    if (!isFinite(lon) || !isFinite(lat)) {
      ElMessage.warning('请输入有效的经纬度坐标');
      return;
    }
    const [PointClass, webMercatorUtils] = await props.loadModulePromise([
      'esri/geometry/Point',
      'esri/geometry/support/webMercatorUtils'
    ]);
    let pt = new PointClass({ x: lon, y: lat, spatialReference: { wkid: sr } });

    // Project to view SR if needed (handle common case 4326->WebMercator)
    let viewSR = props.mapView.spatialReference;
    if (sr === 4326 && viewSR && (viewSR.isWebMercator || viewSR.wkid === 3857)) {
      try {
        pt = webMercatorUtils.geographicToWebMercator(pt);
      } catch (e) {
        console.warn('[CoordinateWidget] geographicToWebMercator failed, using original point');
      }
    }

    await drawPoint(pt);
    await props.mapView.goTo({ target: pt, zoom: Math.max(14, props.mapView.zoom || 10) });
    ElMessage.success('已定位到输入坐标');
  } catch (err: any) {
    console.error('[CoordinateWidget] locateByInput error:', err);
    ElMessage.error('定位失败');
  }
};

const clearPoints = async () => {
  const layer = await ensureGraphicsLayer();
  layer.removeAll();
};

onUnmounted(() => {
  if (clickHandle.value) {
    clickHandle.value.remove();
    clickHandle.value = null;
  }
});
</script>

<template>
  <div class="coordinate-widget">
    <!-- Toolbar button -->
    <div class="button-container">
      <el-tooltip content="坐标工具" placement="right">
        <el-button
          class="control-button"
          type="primary"
          circle
          :disabled="!mapReady"
          :class="{ 'tool-active': clickModeActive }"
          @click="() => { panelVisible = true; toggleClickMode(true); }"
        >
          <el-icon><Aim /></el-icon>
        </el-button>
      </el-tooltip>
    </div>

    <!-- Panel -->
    <el-dialog v-model="panelVisible" title="坐标工具" width="360px" append-to-body>
      <div class="row">
        <el-text type="info">功能1：点击地图获取坐标；功能2：输入坐标定位并标点</el-text>
      </div>
      <el-form label-position="top" class="coord-form">
        <el-form-item label="坐标系 (WKID)">
          <el-select v-model="inputSR" placeholder="请选择">
            <el-option :value="4326" label="WGS84 (EPSG:4326)" />
            <el-option :value="3857" label="Web Mercator (EPSG:3857)" />
          </el-select>
        </el-form-item>
        <el-form-item label="经度 / X">
          <el-input v-model="inputLon" placeholder="如 120.123456" />
        </el-form-item>
        <el-form-item label="纬度 / Y">
          <el-input v-model="inputLat" placeholder="如 30.123456" />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="clearPoints">清除标记</el-button>
          <el-button @click="() => toggleClickMode(!clickModeActive)">
            {{ clickModeActive ? '关闭取坐标' : '开启取坐标' }}
          </el-button>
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
.tool-active {
  background-color: #409eff;
  color: white;
  border-color: #409eff;
  box-shadow: 0 0 10px rgba(64, 158, 255, 0.5);
}
.coord-form {
  margin-top: 8px;
}
.row { margin-bottom: 8px; }
</style>
