<template>
  <view>
    <view class="survey-toggle" @click="panel = !panel">调查点</view>
    <view v-if="panel" class="survey-panel">
      <view class="survey-heading"><text>调查记录位置</text><text class="close" @click="panel = false">×</text></view>
      <picker :range="surveyKinds.map(item => item.name)" :value="kindIndex" @change="changeKind"><view class="kind-select">{{ config.name }} <text>⌄</text></view></picker>
      <view class="survey-tools"><text>当前加载 {{ records.length }} / {{ total }} 条</text><button size="mini" :disabled="loading" @click="load(true)">刷新</button><switch :checked="visible" @change="setVisibility" color="#28724c" style="transform:scale(.7)" /></view>
      <text class="source-note">只显示当前账号可查询的正式记录；无有效坐标的记录不会落点。历史坐标系以原资料为准。</text>
      <view v-if="error" class="survey-error">{{ error }}<text @click="load(true)"> 重试</text></view>
      <scroll-view scroll-y class="survey-records">
        <view v-for="record in records" :key="record.id" class="survey-row" @click="select(record)">
          <text class="survey-title">{{ surveyRecordTitle(record) }}</text><text>{{ surveyRecordCode(record) }} · {{ formatFieldDate(surveyRecordDate(record)) || '日期未填写' }}</text>
          <view class="row-actions"><text>{{ points(record).length ? `${points(record).length} 个位置 · 点击定位` : '未记录有效坐标' }}</text><text @click.stop="detail(record)">查看详情 ›</text></view>
        </view>
        <view v-if="!records.length && !loading && !error" class="survey-empty">当前分类没有记录</view>
        <button v-if="records.length < total" :disabled="loading" @click="load(false)">{{ loading ? '加载中…' : '加载更多' }}</button>
      </scroll-view>
      <text v-if="loading" class="source-note">正在读取调查记录…</text>
      <button v-if="locatedCount" class="fit-button" @click="fitAll">查看已加载点位范围</button>
    </view>
    <view v-if="selected" class="survey-summary">
      <view class="summary-title"><text>{{ surveyRecordTitle(selected) }}</text><text @click="selected = null">×</text></view>
      <text>{{ config.name }} · {{ surveyRecordCode(selected) }}</text>
      <text>{{ formatFieldDate(surveyRecordDate(selected)) || '日期未填写' }} {{ surveyRecordPerson(selected) }}</text>
      <text v-for="point in points(selected)" :key="point.label">{{ point.label }}：{{ point.lng.toFixed(6) }}, {{ point.lat.toFixed(6) }}</text>
      <text v-if="!points(selected).length" class="survey-error">未记录有效坐标，未在地图生成位置。</text>
      <button @click="detail(selected)">查看调查详情</button>
    </view>
  </view>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue';
import L from 'leaflet';
import { formatFieldDate } from '@/utils/field-date';
import { surveyPositions } from '@/utils/survey-location';
import { surveyKinds, surveyConfig, surveyRecordTitle, surveyRecordCode, surveyRecordDate, surveyRecordPerson, surveyDetailUrl, getSurveyRecord, getSurveyPage } from '@/api/webgis/survey-records';
const props = defineProps<{ map: L.Map; initialKind?: string; recordId?: string }>();
const panel = ref(false), selected = ref<any>(null), kind = ref(props.initialKind || 'bird');
const records = ref<any[]>([]), total = ref(0), loading = ref(false), error = ref(''), visible = ref(true);
const config = computed(() => surveyConfig(kind.value));
const kindIndex = computed(() => surveyKinds.findIndex(item => item.id === kind.value));
const points = (record: any) => surveyPositions(kind.value, record);
const locatedCount = computed(() => records.value.filter(row => points(row).length).length);
const escapeText = (text: string) => text.replace(/[&<>"']/g, value => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[value]!));
const group = L.featureGroup().addTo(props.map);
let generation = 0, pageNo = 0, disposed = false, loaded = false;
function draw() {
  group.clearLayers();
  for (const record of records.value) {
    const locations = points(record), line: L.LatLngTuple[] = [];
    for (const point of locations) {
      const latlng: L.LatLngTuple = [point.lat, point.lng]; line.push(latlng);
      // SVG circle markers avoid external marker assets and untrusted HTML.
      const marker = L.circleMarker(latlng, { className: 'survey-point', radius: 8, color: '#fff', weight: 2, fillColor: config.value.color, fillOpacity: .95 });
      marker.bindTooltip(escapeText(`${config.value.name} · ${surveyRecordCode(record)} · ${point.label}`), { direction: 'top' });
      marker.on('click', () => { selected.value = record; panel.value = false; });
      marker.addTo(group);
    }
    if (line.length > 1) L.polyline(line, { className: 'survey-line', color: config.value.color, weight: 3 }).on('click', () => { selected.value = record; panel.value = false; }).addTo(group);
  }
}
function select(record: any) {
  selected.value = record;
  const locations = points(record);
  if (!locations.length) return;
  visible.value = true; if (!props.map.hasLayer(group)) group.addTo(props.map);
  props.map.fitBounds(L.latLngBounds(locations.map(p => [p.lat, p.lng] as L.LatLngTuple)), { padding: [45, 130], maxZoom: 16 });
  panel.value = false;
}
function fitAll() { const bounds = group.getBounds(); if (bounds.isValid()) { panel.value = false; visible.value = true; if (!props.map.hasLayer(group)) group.addTo(props.map); props.map.fitBounds(bounds, { padding: [35, 130], maxZoom: 16 }); } }
function detail(record: any) { uni.navigateTo({ url: surveyDetailUrl(kind.value, record.id) }); }
function setVisibility(event: any) { visible.value = !!event.detail.value; if (visible.value) group.addTo(props.map); else group.remove(); }
async function load(reset: boolean) {
  if (loading.value || disposed) return;
  const current = ++generation, requestedKind = kind.value, page = reset ? 1 : pageNo + 1;
  loading.value = true; error.value = '';
  try {
    const result = await getSurveyPage(requestedKind, page);
    if (disposed || current !== generation) return;
    const next = Array.isArray(result.list) ? result.list : [];
    records.value = reset ? next : [...records.value, ...next.filter(row => !records.value.some(old => String(old.id) === String(row.id)))];
    total.value = Number(result.total || 0); pageNo = page; loaded = true; draw();
    if (selected.value) selected.value = records.value.find(row => String(row.id) === String(selected.value.id)) || null;
  } catch (e: any) { if (!disposed && current === generation) error.value = e?.message || '调查数据读取失败，原点位仍保留。'; }
  finally { if (!disposed && current === generation) loading.value = false; }
}
async function changeKind(event: any) {
  const next = surveyKinds[Number(event.detail.value)]; if (!next || next.id === kind.value) return;
  generation++; loading.value = false; kind.value = next.id; records.value = []; total.value = 0; pageNo = 0; selected.value = null; group.clearLayers();
  await load(true);
}
onMounted(async () => {
  if (props.recordId && props.initialKind) {
    loading.value = true;
    try { const record = await getSurveyRecord(kind.value, props.recordId); if (!disposed) { records.value = [record]; total.value = 1; draw(); select(record); } }
    catch (e: any) { if (!disposed) { panel.value = true; error.value = e?.message || '记录读取失败'; } }
    finally { if (!disposed) loading.value = false; }
  }
});
// Loading is user initiated, avoiding unauthorized requests for unrelated types.
watch(panel, value => { if (value && !loaded && !props.recordId) load(true); });
onBeforeUnmount(() => { disposed = true; generation++; group.clearLayers(); group.remove(); });
</script>

<style scoped>
.survey-toggle { position:absolute; right:30rpx; bottom:calc(530rpx + env(safe-area-inset-bottom,0px)); z-index:1000; background:#fff; color:#27654b; border-radius:22rpx; padding:22rpx 14rpx; font-size:23rpx; box-shadow:0 4rpx 18rpx #0002; }
.survey-panel { position:absolute; z-index:1003; left:24rpx; right:24rpx; top:calc(116rpx + env(safe-area-inset-top,0px)); max-height:72vh; background:#fff; border-radius:22rpx; padding:24rpx; box-shadow:0 8rpx 30rpx #0002; }
.survey-heading,.survey-tools,.row-actions,.summary-title { display:flex; align-items:center; justify-content:space-between; gap:12rpx; }
.survey-heading,.summary-title { font-size:29rpx; font-weight:700; color:#244d3d; }.close { font-size:38rpx; }.kind-select { display:flex; justify-content:space-between; padding:20rpx; margin:20rpx 0 8rpx; background:#edf4ee; border-radius:12rpx; font-size:27rpx; }
.survey-tools { font-size:22rpx; color:#657a6c; }.survey-tools button { margin:0; font-size:23rpx; }.source-note { display:block; font-size:22rpx; color:#77877a; line-height:1.6; padding:12rpx 0; }
.survey-records { height:30vh; }.survey-row { border-bottom:1px solid #eaf0ec; padding:20rpx 0; font-size:22rpx; color:#748177; }.survey-row>text { display:block; overflow-wrap:anywhere; }.survey-title { font-size:27rpx; color:#2a4b3b; margin-bottom:8rpx; }.row-actions { color:#337453; margin-top:14rpx; }.survey-error { color:#a54835; font-size:23rpx; }.survey-empty { text-align:center; padding:40rpx; color:#87948a; }.fit-button { font-size:24rpx; background:#eff5ef; color:#27654b; margin-top:18rpx; }
.survey-summary { position:absolute; z-index:1002; left:24rpx; right:142rpx; bottom:calc(155rpx + env(safe-area-inset-bottom,0px)); background:white; border-radius:20rpx; padding:24rpx; box-shadow:0 5rpx 24rpx #0002; max-height:35vh; overflow:auto; }.survey-summary>text { display:block; color:#677b6b; font-size:22rpx; margin-top:10rpx; overflow-wrap:anywhere; }.survey-summary button { font-size:24rpx; color:#fff; background:#28724c; margin-top:18rpx; }.summary-title text:first-child { overflow-wrap:anywhere; }
</style>
