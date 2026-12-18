<template>
  <view class="survey-detail-page">
    <view v-if="loading" class="state">正在读取调查详情…</view>
    <view v-else-if="error" class="state error"><text>{{ error }}</text><button @click="load">重新读取</button></view>
    <template v-else-if="record">
      <view class="detail-card title-card"><text class="kind">{{ title }}</text><text class="record-title">{{ surveyRecordTitle(record) }}</text><text>{{ surveyRecordCode(record) }}</text><text>{{ formatFieldDate(surveyRecordDate(record)) || '日期未填写' }} {{ surveyRecordPerson(record) }}</text></view>
      <view class="detail-card"><text class="section-title">调查位置</text>
        <view v-for="point in points" :key="point.label" class="position-row"><text>{{ point.label }}</text><text>{{ point.lng.toFixed(6) }}, {{ point.lat.toFixed(6) }}</text></view>
        <text v-if="!points.length" class="hint">未记录有效坐标，地图不会生成位置。</text>
        <text v-else class="hint">坐标来自此记录。历史坐标系请以原资料为准；植物记录位置可能继承样地资料。</text>
        <button v-if="points.length" class="map-link" @click="openMap">在地图查看位置</button>
      </view>
      <view class="detail-card"><text class="section-title">记录资料</text>
        <view v-for="field in fields" :key="field.path.join('.')" class="detail-field"><text class="field-label">{{ field.label }}</text>
          <image v-if="isImage(field)" :src="String(field.value)" mode="widthFix" @click="preview(String(field.value))" @error="failedImages[String(field.value)] = true" />
          <text v-else-if="failedImages[String(field.value)]" class="error">附件暂时无法显示，请联网后重试。</text>
          <text v-else>{{ display(field.value, field.path) }}</text>
        </view>
      </view>
      <view v-if="childrenLoading" class="state">正在读取物种与调查明细…</view>
      <view v-for="section in children" :key="section.name" class="detail-card">
        <text class="section-title">{{ section.name }}</text><text v-if="section.error" class="error" @click="loadChildren">{{ section.error }} · 点击重试</text>
        <text v-else-if="!section.rows?.length" class="hint">未记录此类明细</text>
        <view v-for="(row, index) in section.rows" :key="row.id || index" class="child-record"><text class="child-title">第 {{ index + 1 }} 条</text>
          <view v-for="field in readableFields(row)" :key="field.path.join('.')" class="detail-field"><text class="field-label">{{ field.label }}</text><image v-if="isImage(field)" :src="String(field.value)" mode="widthFix" @click="preview(String(field.value))" @error="failedImages[String(field.value)] = true" /><text v-else>{{ display(field.value, field.path) }}</text></view>
        </view>
      </view>
      <text class="source-footer">来自当前账号可访问的后台正式记录</text>
    </template>
  </view>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue';
import { onLoad } from '@dcloudio/uni-app';
import { getSurveyRecord, getSurveyChildren, surveyConfig, surveyMapUrl, surveyRecordTitle, surveyRecordDate, surveyRecordCode, surveyRecordPerson } from '@/api/webgis/survey-records';
import { surveyPositions } from '@/utils/survey-location';
import { offlineFields, type OfflineField } from '@/utils/offline-fields';
import { formatFieldDate } from '@/utils/field-date';
const kind = ref(''), id = ref(''), title = ref(''), record = ref<any>(null), loading = ref(false), error = ref('');
const children = ref<Array<{ name: string; rows: any[]; error: string }>>([]), childrenLoading = ref(false), failedImages = ref<Record<string, boolean>>({});
const points = computed(() => surveyPositions(kind.value, record.value));
const hidden = new Set(['id','tenantId','creator','updater','deleted','createTime','updateTime','monitorData']);
function readableFields(value: any) {
  const cleaned = Object.fromEntries(Object.entries(value || {}).filter(([key]) => !hidden.has(key)));
  return offlineFields(cleaned).filter(field => !hidden.has(String(field.path[field.path.length - 1])) && field.value !== null && field.value !== undefined && field.value !== '');
}
const fields = computed(() => readableFields(record.value));
function display(value: any, path: (string | number)[]) {
  if (typeof value === 'boolean') return value ? '是' : '否';
  if (/date|Time$/i.test(String(path[path.length - 1])) && !/startTime|endTime/i.test(String(path[path.length - 1]))) return formatFieldDate(value) || String(value);
  return String(value);
}
function isImage(field: OfflineField) { return !failedImages.value[String(field.value)] && typeof field.value === 'string' && (/\.(png|jpe?g|webp|gif)(?:\?|$)/i.test(field.value) || field.value.startsWith('data:image/')); }
function preview(url: string) { uni.previewImage({ urls: [url], current: url }); }
function openMap() { uni.navigateTo({ url: surveyMapUrl(kind.value, id.value) }); }
async function loadChildren() {
  childrenLoading.value = true;
  try { children.value = await getSurveyChildren(kind.value, id.value); }
  finally { childrenLoading.value = false; }
}
async function load() {
  if (loading.value) return;
  loading.value = true; error.value = ''; record.value = null; children.value = [];
  try { title.value = surveyConfig(kind.value).name; record.value = await getSurveyRecord(kind.value, id.value); await loadChildren(); }
  catch (e: any) { error.value = e?.message || '读取失败，请检查网络或账号权限。'; }
  finally { loading.value = false; }
}
onLoad(options => { kind.value = String(options?.kind || ''); id.value = String(options?.id || ''); load(); });
</script>

<style scoped>
.survey-detail-page { min-height:100vh; background:#f3f7f3; padding:24rpx; box-sizing:border-box; }.detail-card { background:white; border-radius:20rpx; padding:28rpx; margin-bottom:22rpx; }.title-card>text { display:block; margin-bottom:12rpx; font-size:24rpx; color:#708276; }.title-card .record-title { font-size:36rpx; color:#254e3b; font-weight:700; }.title-card .kind { color:#33754f; }.section-title { font-size:29rpx; font-weight:700; color:#28523f; display:block; margin-bottom:20rpx; }.detail-field { padding:18rpx 0; border-bottom:1px solid #edf2ed; font-size:27rpx; overflow-wrap:anywhere; }.field-label { display:block; font-size:23rpx; color:#78887c; margin-bottom:8rpx; }.detail-field image { width:100%; border-radius:12rpx; margin:12rpx 0; }.position-row { display:flex; flex-direction:column; gap:8rpx; font-size:26rpx; margin-bottom:16rpx; }.hint { color:#7c8b80; font-size:24rpx; display:block; line-height:1.7; }.map-link { background:#2a724e; color:#fff; font-size:27rpx; margin-top:24rpx; }.child-record { background:#f8faf7; padding:20rpx; border-radius:14rpx; margin-top:20rpx; }.child-title { font-size:25rpx; color:#57735b; }.state { padding:70rpx 24rpx; color:#738578; text-align:center; }.state>text { display:block; }.error { color:#ac4c3e; font-size:25rpx; }.source-footer { display:block; padding:20rpx; color:#839184; font-size:22rpx; text-align:center; }
</style>
