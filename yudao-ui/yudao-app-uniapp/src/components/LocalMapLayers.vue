<template>
  <view class="local-section">
    <view class="local-heading"><text>本地图层 · {{ localLayers.length }}</text><text class="local-link" @click="chooseFile">＋ 导入</text></view>
    <text class="local-caption">SHP.zip / KML · 仅在本设备查看</text>
    <text v-if="storageNotice" class="local-warning">{{ storageNotice }}</text>
    <view v-if="!localLayers.length" class="local-empty">导入文件，即可在地图查看点、线、面和属性。</view>
    <view v-for="layer in localLayers" :key="layer.id" class="local-row">
      <view class="local-row-heading">
        <view class="layer-dot" :style="{ background: layer.color }" />
        <text class="local-name">{{ layer.name }}</text>
        <switch :checked="layer.visible" color="#2e7d32" style="transform:scale(.7)" @change="onToggle(layer, $event)" />
      </view>
      <text class="local-caption">{{ layer.format }} · {{ layer.types }} · {{ layer.count }} 个要素{{ layer.saved ? ' · 已保存' : ' · 本次会话' }}</text>
      <view class="local-actions"><text @click="fitLayer(layer.id)">定位到图层</text><text @click="inspectLayer(layer)">查看属性</text><text class="remove-link" @click="remove(layer)">移除</text></view>
    </view>
  </view>

  <Teleport to="body">
    <view v-if="showImport" class="spatial-overlay" @click.self="closeImport">
      <view class="spatial-dialog">
        <view class="dialog-heading"><text>导入空间数据</text><button class="close-button" :disabled="committing" @click="closeImport">×</button></view>
        <scroll-view scroll-y class="dialog-scroll">
          <text class="dialog-subtitle">选择 SHP ZIP 压缩包或 KML 文件，每个文件不超过 20 MB。</text>
          <button class="choose-file" :disabled="busy" @click="selectFile">{{ busy ? '正在解析…' : '选择文件' }}</button>
          <text v-if="fileName" class="filename">{{ fileName }}</text>
          <text v-if="importError" class="import-error" role="alert">{{ importError }}</text>
          <template v-if="candidates.length">
            <view class="preview-label">空间预览 <text>显示坐标：WGS84</text></view>
            <div ref="previewElement" class="spatial-preview" />
            <view v-for="(dataset, index) in candidates" :key="index" class="dataset-card">
              <view class="dataset-title"><checkbox :checked="selected.includes(index)" color="#2e7d32" @click="selectDataset(index)" /><text>{{ dataset.name }}</text></view>
              <text>{{ dataset.format }} · {{ dataset.types }} · {{ dataset.count }} 个要素</text>
              <text>原坐标系：{{ dataset.sourceCrs }}</text>
              <text>字段：{{ dataset.fields.join('、') || '无属性字段' }}</text>
              <text v-if="dataset.warning" class="local-warning">{{ dataset.warning }}</text>
            </view>
            <text class="dialog-subtitle">确认后自动定位到导入数据。图层保存在当前账号的本机浏览器中，清理浏览器数据后需重新导入。</text>
          </template>
        </scroll-view>
        <view class="dialog-footer"><button :disabled="committing" @click="closeImport">取消</button><button class="primary-button confirm-import" :disabled="busy || !selected.length" @click="confirmImport">{{ busy ? '处理中…' : '导入地图' }}</button></view>
      </view>
    </view>
    <view v-if="attributeLayer" class="spatial-overlay" @click.self="attributeLayer = null">
      <view class="spatial-dialog attribute-dialog">
        <view class="dialog-heading"><text>{{ attributeLayer.name }} · 属性</text><button class="close-button" @click="attributeLayer = null">×</button></view>
        <view class="feature-pager"><button :disabled="featureIndex === 0" @click="featureIndex--">上一条</button><text>{{ featureIndex + 1 }} / {{ attributeLayer.count }}</text><button :disabled="featureIndex >= attributeLayer.count - 1" @click="featureIndex++">下一条</button></view>
        <scroll-view scroll-y class="dialog-scroll">
          <text class="dialog-subtitle">空间类型：{{ currentFeature?.geometry?.type }}</text>
          <view v-if="!attributeRows.length" class="local-empty">该要素没有属性字段。</view>
          <view v-for="row in attributeRows" :key="row.key" class="attribute-row"><text class="attribute-key">{{ row.key }}</text><text class="attribute-value">{{ row.value }}</text></view>
        </scroll-view>
        <view class="dialog-footer"><button class="primary-button" @click="fitFeature">定位此要素</button></view>
      </view>
    </view>
  </Teleport>
</template>

<script setup lang="ts">
import { computed, markRaw, nextTick, onBeforeUnmount, onMounted, ref } from 'vue';
import L from 'leaflet';
import { useAuthStore } from '@/store/auth';
import { readLocalLayers, writeLocalLayer, type SavedMapLayer } from '@/utils/local-map-store';
import type { SpatialDataset } from '@/utils/spatial-import';

const props = defineProps<{ map: L.Map; autoFit?: boolean }>();
const emit = defineEmits<{ (event: 'imported'): void }>();
type LocalLayer = SavedMapLayer & { saved: boolean };
const auth = useAuthStore();
const owner = auth.userInfo?.id ? `${auth.tenantId}:${auth.userInfo.id}` : '';
const localLayers = ref<LocalLayer[]>([]);
const viewers = new Map<string, L.GeoJSON>();
const showImport = ref(false), busy = ref(false), importError = ref(''), fileName = ref(''), storageNotice = ref('');
const committing = ref(false);
const candidates = ref<SpatialDataset[]>([]), selected = ref<number[]>([]);
const previewElement = ref<HTMLElement>();
const attributeLayer = ref<LocalLayer | null>(null), featureIndex = ref(0);
const currentFeature = computed(() => attributeLayer.value?.data.features[featureIndex.value]);
const attributeRows = computed(() => Object.entries(currentFeature.value?.properties || {}).map(([key, value]) => ({
  key, value: (value === null || value === undefined ? '—' : typeof value === 'object' ? JSON.stringify(value) : String(value)).slice(0, 8000)
})));
let input: HTMLInputElement | undefined, preview: L.Map | undefined, previewVectors: L.FeatureGroup | undefined;
let disposed = false, generation = 0;
const colors = ['#268354', '#3478c7', '#d18127', '#8b5bb5', '#138b90'];

const draw = (dataset: SpatialDataset, color: string) => L.geoJSON(dataset.data, {
  style: () => ({ color, weight: 3, fillColor: color, fillOpacity: .18 }),
  pointToLayer: (_feature, latlng) => L.circleMarker(latlng, { radius: 7, color: '#fff', weight: 2, fillColor: color, fillOpacity: 1 })
});
const boundsView = (bounds: L.LatLngBounds) => {
  if (bounds.isValid()) props.map.fitBounds(bounds, { paddingTopLeft: [28, 112], paddingBottomRight: [70, 110], maxZoom: 17, animate: false });
};
const attach = (layer: LocalLayer) => {
  const viewer = draw(layer, layer.color);
  let index = 0;
  viewer.eachLayer(shape => {
    const featurePosition = index++;
    shape.on('click', () => { attributeLayer.value = layer; featureIndex.value = featurePosition; });
  });
  viewers.set(layer.id, viewer);
  if (layer.visible) viewer.addTo(props.map);
};
const fitLayer = (id: string) => { const viewer = viewers.get(id); if (viewer) boundsView(viewer.getBounds()); emit('imported'); };
const fitAll = () => {
  const bounds = L.latLngBounds([]);
  localLayers.value.filter(layer => layer.visible).forEach(layer => { const viewer = viewers.get(layer.id); if (viewer) bounds.extend(viewer.getBounds()); });
  if (bounds.isValid()) { boundsView(bounds); return true; }
  return false;
};
const persist = async (layer: LocalLayer) => {
  if (!owner) { layer.saved = false; return; }
  try { await writeLocalLayer(layer); layer.saved = true; }
  catch { layer.saved = false; storageNotice.value = '本地保存失败，当前仍可查看；离开页面后请重新导入。'; }
};
const toggle = async (layer: LocalLayer, visible: boolean) => {
  layer.visible = visible;
  const viewer = viewers.get(layer.id);
  if (viewer) { if (visible) viewer.addTo(props.map); else props.map.removeLayer(viewer); }
  await persist(layer);
};
const onToggle = (layer: LocalLayer, event: any) => toggle(layer, !!event.detail.value);
const remove = (layer: LocalLayer) => uni.showModal({
  title: '移除本地图层', content: `移除“${layer.name}”？原始文件保留，可再次导入。`,
  success: async result => {
    if (!result.confirm || disposed) return;
    try { if (layer.owner) await writeLocalLayer(layer.id); }
    catch { storageNotice.value = '移除失败，请重试。'; return; }
    const viewer = viewers.get(layer.id);
    if (viewer) { props.map.removeLayer(viewer); viewer.off(); viewers.delete(layer.id); }
    localLayers.value = localLayers.value.filter(item => item.id !== layer.id);
  }
});
const inspectLayer = (layer: LocalLayer) => { attributeLayer.value = layer; featureIndex.value = 0; };
const fitFeature = () => {
  if (!currentFeature.value) return;
  const viewer = L.geoJSON(currentFeature.value);
  boundsView(viewer.getBounds()); attributeLayer.value = null; emit('imported');
};
const clearPreview = () => { preview?.remove(); preview = undefined; previewVectors = undefined; };
const closeImport = () => { if (committing.value) return; generation++; clearPreview(); showImport.value = false; candidates.value = []; selected.value = []; busy.value = false; fileName.value = ''; importError.value = ''; };
const chooseFile = () => { showImport.value = true; importError.value = ''; };
const selectFile = () => { if (!busy.value && input) { input.value = ''; input.click(); } };
const updatePreview = async () => {
  await nextTick();
  if (!previewElement.value || !showImport.value || disposed) return;
  if (!preview) preview = L.map(previewElement.value, { attributionControl: false, zoomControl: false, zoomAnimation: false });
  if (previewVectors) preview.removeLayer(previewVectors);
  previewVectors = L.featureGroup(selected.value.map(index => draw(candidates.value[index], colors[index % colors.length]))).addTo(preview);
  preview.invalidateSize();
  const bounds = previewVectors.getBounds();
  if (bounds.isValid()) preview.fitBounds(bounds, { padding: [22, 22], maxZoom: 15, animate: false });
};
const selectDataset = (index: number) => { selected.value = selected.value.includes(index) ? selected.value.filter(item => item !== index) : [...selected.value, index]; updatePreview(); };
const handleFile = async () => {
  const file = input?.files?.[0];
  if (!file) return;
  const revision = ++generation;
  clearPreview(); candidates.value = []; selected.value = []; importError.value = ''; fileName.value = file.name; busy.value = true;
  try {
    const { parseSpatialFile } = await import('@/utils/spatial-import');
    const datasets = await parseSpatialFile(file);
    if (disposed || revision !== generation) return;
    candidates.value = datasets.map(dataset => markRaw(dataset));
    selected.value = datasets.map((_, index) => index);
    await updatePreview();
  } catch (error) {
    if (revision === generation && !disposed) importError.value = error instanceof Error ? `无法导入：${error.message}` : '文件解析失败，请检查文件是否完整。';
  } finally { if (revision === generation) busy.value = false; }
};
const confirmImport = async () => {
  if (busy.value || !selected.value.length) return;
  if (localLayers.value.length + selected.value.length > 20) { importError.value = '最多保留 20 个本地图层，请先移除不需要的图层。'; return; }
  busy.value = true;
  committing.value = true;
  const bounds = L.latLngBounds([]);
  try {
    for (const index of selected.value) {
      const layer: LocalLayer = { ...candidates.value[index], id: `${owner}:${Date.now()}:${Math.random().toString(36).slice(2)}`, owner, visible: true, color: colors[localLayers.value.length % colors.length], saved: false };
      attach(layer); localLayers.value.push(layer);
      bounds.extend(viewers.get(layer.id)!.getBounds());
      await persist(localLayers.value[localLayers.value.length - 1]);
      if (disposed) return;
    }
    boundsView(bounds); committing.value = false; closeImport(); emit('imported');
    uni.showToast({ title: '已导入地图', icon: 'success' });
  } catch { importError.value = '图层显示失败，请重新选择文件后重试。'; }
  finally { busy.value = false; committing.value = false; }
};
onMounted(async () => {
  input = document.createElement('input'); input.type = 'file'; input.accept = '.zip,.kml'; input.style.display = 'none';
  input.addEventListener('change', handleFile); document.body.appendChild(input);
  if (!owner) { storageNotice.value = '当前账号信息不可用，导入图层仅在本次地图会话保留。'; return; }
  try {
    const saved = await readLocalLayers(owner);
    if (disposed) return;
    for (const item of saved) { const layer = { ...item, data: markRaw(item.data), saved: true }; attach(layer); localLayers.value.push(layer); }
    if (saved.length && props.autoFit !== false) fitAll();
  } catch { storageNotice.value = '本地图层读取失败，可重新导入文件。'; }
});
onBeforeUnmount(() => { disposed = true; generation++; clearPreview(); input?.remove(); viewers.forEach(viewer => { viewer.remove(); viewer.off(); }); viewers.clear(); });
function dismiss() {
  if (showImport.value) { closeImport(); return true; }
  if (attributeLayer.value) { attributeLayer.value = null; return true; }
  return false;
}
defineExpose({ chooseFile, fitAll, dismiss });
</script>

<style scoped>
.local-section { padding: 12px 14px; border-top: 1px solid #e7eee8; }
.local-heading,.local-row-heading,.local-actions { display: flex; align-items: center; gap: 5px; }
.local-heading { justify-content: space-between; font-weight: 700; font-size: 13px; color: #254737; }
.local-link,.local-actions { color: #26784b; font-size: 12px; }
.local-caption { display: block; color: #607367; font-size: 12px; margin-top: 4px; }
.local-empty { color: #65796b; font-size: 12px; padding: 12px 0; }
.local-warning { display: block; color: #a16a22; font-size: 11px; margin: 5px 0; }
.local-row { border-top: 1px solid #edf1ee; padding: 9px 0; margin-top: 6px; }
.local-name { flex: 1; min-width: 0; overflow-wrap: anywhere; color: #284437; font-size: 12px; }
.layer-dot { width: 8px; height: 8px; border-radius: 50%; flex-shrink: 0; }
.local-actions { justify-content: space-between; flex-wrap: wrap; margin-top: 10px; }
.local-actions text { padding: 4px 0; }
.remove-link { color: #b45c4b; }
.spatial-overlay { position: fixed; inset: 0; z-index: 3000; display: flex; align-items: center; justify-content: center; padding: 14px; box-sizing: border-box; background: #152b2480; }
.spatial-dialog { width: 100%; max-width: 480px; max-height: 90vh; max-height: 90dvh; background: #fff; border-radius: 20px; display: flex; flex-direction: column; overflow: hidden; box-shadow: 0 16px 60px #12342830; color: #294337; }
.dialog-heading { display: flex; align-items: center; justify-content: space-between; gap: 12px; padding: 16px 20px; font-size: 18px; font-weight: 700; border-bottom: 1px solid #edf1ee; }
.dialog-heading>text { min-width: 0; overflow-wrap: anywhere; }
.dialog-scroll { flex: 1; min-height: 0; max-height: 62vh; padding: 16px 20px; box-sizing: border-box; }
.dialog-subtitle { display: block; font-size: 13px; color: #728078; line-height: 1.7; margin-bottom: 12px; }
.close-button { margin: 0; padding: 0 8px; background: transparent; font-size: 25px; line-height: 30px; color: #75837a; flex-shrink: 0; }
button::after { border: none; }
.choose-file { font-size: 14px; color: #23734a; background: #edf6ef; border: 1px dashed #abcbb5; border-radius: 10px; }
.filename { display: block; font-size: 13px; overflow-wrap: anywhere; margin: 12px 0; }
.import-error { display: block; background: #fff2eb; padding: 12px; color: #a4472c; font-size: 13px; border-radius: 8px; margin-top: 12px; overflow-wrap: anywhere; }
.preview-label { font-size: 14px; display: flex; justify-content: space-between; margin: 16px 0 8px; }
.preview-label text { font-size: 12px; color: #7c8b82; }
.spatial-preview { height: 150px; width: 100%; border-radius: 10px; background: #f0f5f1; border: 1px solid #dce7df; }
.dataset-card { background: #f7f9f7; border: 1px solid #e4eae5; border-radius: 10px; padding: 12px; margin: 12px 0; }
.dataset-card>text { display: block; font-size: 12px; margin: 6px 0; overflow-wrap: anywhere; }
.dataset-title { display: flex; align-items: center; gap: 6px; font-size: 14px; font-weight: 600; overflow-wrap: anywhere; }
.dialog-footer { display: flex; gap: 12px; border-top: 1px solid #edf1ee; padding: 14px 20px; }
.dialog-footer button { flex: 1; font-size: 14px; border-radius: 10px; background: #f1f4f1; }
.dialog-footer .primary-button { background: #287d4c; color: #fff; }
.dialog-footer button[disabled] { opacity: .45; }
.feature-pager { display: flex; align-items: center; justify-content: space-between; padding: 12px 20px; font-size: 13px; }
.feature-pager button { font-size: 12px; margin: 0; background: #edf5ef; }
.attribute-row { display: grid; grid-template-columns: 35% 65%; border-bottom: 1px solid #e8eee9; padding: 12px 0; font-size: 13px; }
.attribute-key { color: #78847c; padding-right: 12px; overflow-wrap: anywhere; }
.attribute-value { white-space: pre-wrap; overflow-wrap: anywhere; }
</style>
