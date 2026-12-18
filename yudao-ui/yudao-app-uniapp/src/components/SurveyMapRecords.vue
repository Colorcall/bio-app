<template>
  <view>
    <view v-if="panel" class="survey-panel">
      <view class="survey-heading"><text>调查记录位置</text><button class="close" aria-label="关闭调查点" @click="panel = false">×</button></view>
      <picker :range="surveyKinds.map(item => item.name)" :value="kindIndex" @change="changeKind"><view class="kind-select">{{ config.name }} <text>⌄</text></view></picker>
      <view class="survey-tools"><text>已加载 {{ records.length }} / {{ total }} 条</text><button size="mini" :disabled="loading" @click="load(true)">刷新</button><switch :checked="visible" @change="setVisibility" color="#28724c" style="transform:scale(.7)" /></view>
      <text class="source-note">仅显示本账号可查的正式记录。无有效坐标时不标点，坐标系以原资料为准。</text>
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
    <view v-if="selected && !obscured" class="survey-summary">
      <view class="summary-title"><text>{{ surveyRecordTitle(selected) }}</text><button class="close" aria-label="关闭调查详情" @click="clearSelection">×</button></view>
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
import type { SurveyDrawing } from '@/utils/map-view';
import { formatFieldDate } from '@/utils/field-date';
import { surveyPositions } from '@/utils/survey-location';
import { surveyKinds, surveyConfig, surveyRecordTitle, surveyRecordCode, surveyRecordDate, surveyRecordPerson, surveyDetailUrl, getSurveyRecord, getSurveyPage } from '@/api/webgis/survey-records';
const props = defineProps<{ open: boolean; obscured: boolean; initialKind?: string; recordId?: string }>();
const emit = defineEmits<{
  (e: 'update:open', value: boolean): void;
  (e: 'draw', items: SurveyDrawing[], visible: boolean): void;
  (e: 'focus', points: [number, number][]): void;
}>();
const panel = computed({
  get: () => props.open,
  set: (value: boolean) => emit('update:open', value)
});
const selected = ref<any>(null), kind = ref(props.initialKind || 'bird');
const records = ref<any[]>([]), total = ref(0), loading = ref(false), error = ref(''), visible = ref(true);
const config = computed(() => surveyConfig(kind.value));
const kindIndex = computed(() => surveyKinds.findIndex(item => item.id === kind.value));
const points = (record: any) => surveyPositions(kind.value, record);
const locatedCount = computed(() => records.value.filter(row => points(row).length).length);
let generation = 0, pageNo = 0, disposed = false, loaded = false;
function draw() {
  const items = records.value.map((record): SurveyDrawing => {
    const positions = points(record);
    return {
      id: String(record.id),
      points: positions.map(p => [p.lat, p.lng]),
      labels: positions.map(p => `${config.value.name} · ${surveyRecordCode(record)} · ${p.label}`),
      color: config.value.color
    };
  });
  emit('draw', items, visible.value);
}
function pick(id: string) {
  const record = records.value.find(row => String(row.id) === id);
  if (record) { selected.value = record; panel.value = false; }
}
function clearSelection() {
  if (!selected.value) return false;
  selected.value = null;
  return true;
}
defineExpose({ pick, clearSelection });
function focus(list: any[]) {
  const locations = list.flatMap(record => points(record).map(p => [p.lat, p.lng] as [number, number]));
  if (!locations.length) return;
  if (!visible.value) { visible.value = true; draw(); }
  panel.value = false;
  emit('focus', locations);
}
function select(record: any) { selected.value = record; panel.value = false; focus([record]); }
function fitAll() { clearSelection(); focus(records.value); }
function detail(record: any) { uni.navigateTo({ url: surveyDetailUrl(kind.value, record.id) }); }
function setVisibility(event: any) { visible.value = !!event.detail.value; draw(); }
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
  generation++; loading.value = false; kind.value = next.id; records.value = []; total.value = 0; pageNo = 0; selected.value = null; draw();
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
onBeforeUnmount(() => { disposed = true; generation++; });
</script>

<style scoped>
.survey-panel, .survey-summary {
  position: absolute; z-index: 3; width: var(--panel-width); max-width: 350px;
  max-height: calc(100% - var(--map-top) - var(--map-bottom) - 42px);
  padding: 10px 14px 14px; box-sizing: border-box;
  background: #fff; border-radius: 16px; box-shadow: 0 4px 26px #15392229;
  overflow-y: auto; color: #274c39; font-size: 13px;
}
.survey-panel { top: calc(var(--map-top) + var(--map-gap)); right: var(--panel-right); }
.survey-heading, .survey-tools, .row-actions, .summary-title, .kind-select {
  display: flex; align-items: center; justify-content: space-between; gap: 4px;
}
.survey-heading, .summary-title { font-size: 16px; font-weight: 700; }
.survey-heading .close, .summary-title .close {
  margin: -4px -8px -4px 0; flex: none; padding: 0;
  font-size: 23px; line-height: 36px; width: 36px; height: 36px; color: #365b45; background: none;
}
button::after { border: none; }
.kind-select { padding: 9px 12px; margin: 12px 0 5px; background: #edf4ee; border-radius: 9px; font-size: 14px; }
.survey-tools { color: #4e6956; font-size: 12px; }
.survey-tools button { flex: none; margin: 0; padding: 0 7px; font-size: 12px; background: #eff5ef; color: #27654b; }
.source-note { display: block; font-size: 12px; color: #687c6d; padding: 6px 0; line-height: 1.55; }
.survey-records { height: 29vh; max-height: 300px; }
.survey-row { border-bottom: 1px solid #eaf0ec; padding: 10px 0; font-size: 12px; color: #627969; }
.survey-row > text { display: block; overflow-wrap: anywhere; }
.survey-title { font-size: 14px; font-weight: 600; color: #2a4b3b; margin-bottom: 4px; }
.row-actions { color: #286949; margin-top: 7px; flex-wrap: wrap; }
.survey-error { color: #a54835; font-size: 12px; }
.survey-empty { text-align: center; padding: 20px; color: #697c6e; }
.fit-button, .survey-summary > button { font-size: 13px; background: #eff5ef; color: #27654b; margin-top: 10px; }
.survey-summary { right: var(--map-gap); bottom: calc(24px + var(--map-bottom)); max-height: 36%; }
.survey-summary > text { display: block; color: #587264; font-size: 12px; margin-top: 4px; overflow-wrap: anywhere; }
.survey-summary > button { color: #fff; background: #28724c; }
.summary-title text:first-child { overflow-wrap: anywhere; }
@media (max-height: 660px) {
  .survey-summary { left: 60px; right: var(--panel-right); width: auto; max-height: 42%; }
}
@media (max-height: 440px) and (orientation: landscape) {
  .survey-summary { max-width: calc(50% - 78px); }
}
</style>
