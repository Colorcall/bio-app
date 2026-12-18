<template>
  <view class="species-detail-mask" @click.self="emit('close')">
    <view class="species-detail-sheet">
      <view class="sheet-heading"><view><text class="sheet-eyebrow">{{ kind === 'animal' ? '动物' : '植物' }}物种档案</text><text class="sheet-title">{{ record?.chineseName || initialName || '物种详情' }}</text></view><button class="sheet-close" @click="emit('close')">关闭 ×</button></view>
      <scroll-view scroll-y class="sheet-scroll">
        <view v-if="loading" class="detail-state">正在读取网页端同一份物种资料…</view>
        <view v-else-if="error" class="detail-state error"><text>{{ error }}</text><button @click="load">重新加载</button></view>
        <template v-else-if="record">
          <view class="identity-card"><text class="latin-name">{{ record.speciesNameLatin || '拉丁名未填写' }}</text><view class="badges"><text v-if="protection">{{ protection }}</text><text v-if="endangered" class="endangered">{{ endangered }}</text></view><text class="source-note">与网页管理端共用物种资料</text></view>
          <view class="section"><text class="section-title">基本信息</text><view class="info-grid"><view v-for="field in basicFields" :key="field.label" class="info-cell"><text class="field-label">{{ field.label }}</text><text>{{ valueText(field.value) }}</text></view></view></view>
          <view class="section"><text class="section-title">门纲目科属</text><view class="info-grid"><view v-for="field in taxonomyFields" :key="field.label" class="info-cell"><text class="field-label">{{ field.label }}</text><text>{{ valueText(field.value) }}</text></view></view><text v-if="taxonomy?.name" class="classification-entry">所属分类：{{ taxonomy.name }}</text><text v-if="taxonomyLoading" class="source-note">正在读取分类资料…</text><text v-if="taxonomyError" class="error taxonomy-retry" @click="loadTaxonomy">分类补充资料读取失败，点击重试</text></view>
          <view v-for="section in textSections" :key="section.label" class="section"><text class="section-title">{{ section.label }}</text><text class="paragraph" :class="{ 'not-filled': !hasValue(section.value) }">{{ valueText(section.value) }}</text></view>
          <view class="section"><view class="section-heading"><text class="section-title">图片资料</text><text>{{ photos.length }} 张 · 点击放大</text></view><view v-if="!photos.length" class="not-filled">后台暂未上传图片</view>
            <view class="photo-gallery"><view v-for="photo in photos" :key="photo.key" class="photo-card" @click="preview(photo.url)"><image v-if="!failedImages[photo.url]" :src="photo.url" mode="aspectFit" @error="failedImages[photo.url] = true" /><view v-else class="photo-error">图片暂时无法加载</view><text>{{ photo.name }}</text></view></view>
          </view>
          <view v-if="videos.length" class="section"><text class="section-title">视频资料</text><view v-for="(url, index) in videos" :key="url" class="video-card"><text>视频 {{ index + 1 }}</text><video :src="url" controls object-fit="contain" :autoplay="false" @error="failedVideos[url] = true" /><text v-if="failedVideos[url]" class="error">此视频暂时无法播放，请检查网络或视频格式。</text></view></view>
          <view class="section maintenance"><text class="section-title">资料记录</text><view v-for="field in recordFields" :key="field.label" class="maintenance-row"><text class="field-label">{{ field.label }}</text><text>{{ valueText(field.value) }}</text></view></view>
          <text class="footer-note">空白项目表示后台尚未填写，详情按当前账号可查看的数据展示。</text>
        </template>
      </scroll-view>
      <view v-if="record && !loading" class="edit-bar">
        <view class="edit-hint">
          <text>补充资料或图片</text>
          <text>管理端审核通过后更新</text>
        </view>
        <button @click="openEdit"><uni-icons type="compose" size="17" color="#ffffff" />编辑资料</button>
      </view>
    </view>
  </view>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue';
import { speciesRoute } from '@/utils/species-proposal';
import { speciesApi } from '@/api/bio/species';
import { formatFieldDate } from '@/utils/field-date';
import { levelLabel, mediaUrls, speciesPhotos, type SpeciesKind } from '@/utils/species-detail';
const props = defineProps<{ kind: SpeciesKind; id: number; initialName?: string }>();
const emit = defineEmits<{ (event: 'close'): void }>();
const record = ref<any>(null), taxonomy = ref<any>(null), loading = ref(false), error = ref('');
const taxonomyLoading = ref(false), taxonomyError = ref(false), failedImages = ref<Record<string, boolean>>({}), failedVideos = ref<Record<string, boolean>>({});
let generation = 0, closed = false;
const hasValue = (value: any) => value !== null && value !== undefined && String(value).trim() !== '';
const valueText = (value: any) => hasValue(value) ? String(value) : '后台未填写';
const protection = computed(() => levelLabel(record.value?.protectionLevel, props.kind));
const endangered = computed(() => levelLabel(record.value?.endangeredLevel, props.kind, true));
const basicFields = computed(() => [
  { label: '中文名称', value: record.value?.chineseName }, { label: '拉丁学名', value: record.value?.speciesNameLatin },
  { label: '别名', value: record.value?.alias }, { label: '保护级别', value: protection.value }, { label: '濒危等级', value: endangered.value }
]);
const taxonomyFields = computed(() => [
  { label: '门', value: record.value?.phylumName || taxonomy.value?.phylum },
  { label: '纲', value: record.value?.className || taxonomy.value?.clazz },
  { label: '目', value: record.value?.orderName || taxonomy.value?.orderName },
  { label: '科', value: record.value?.familyName || taxonomy.value?.family },
  { label: '属', value: record.value?.genusName || taxonomy.value?.genus }
]);
const textSections = computed(() => [
  { label: '形态特征', value: record.value?.morphology }, { label: '生境特征', value: record.value?.habitat },
  { label: '分布', value: record.value?.distributionDescription }, { label: '用途', value: record.value?.usageInfo },
  { label: '备注信息', value: record.value?.remark }, { label: '补充说明', value: record.value?.notes }
]);
const photos = computed(() => speciesPhotos(props.kind, record.value));
const videos = computed(() => mediaUrls(record.value?.videoUrls));
const recordFields = computed(() => [
  { label: '记录人员', value: record.value?.creatorName },
  { label: '记录时间', value: formatFieldDate(record.value?.recordTime ?? record.value?.recordTimeStr) },
  { label: '最近更新', value: formatFieldDate(record.value?.updateTime) },
  { label: '是否显示', value: record.value?.displayed === true ? '是' : record.value?.displayed === false ? '否' : '' }
]);
function openEdit() {
  uni.navigateTo({ url: speciesRoute(props.kind, props.id), success: () => emit('close') });
}
function preview(url: string) { uni.previewImage({ urls: [...new Set(photos.value.map(photo => photo.url))], current: url }); }
async function loadTaxonomy() {
  if (taxonomyLoading.value || !record.value?.genusId) return;
  const current = generation;
  taxonomyLoading.value = true; taxonomyError.value = false;
  try { const data = await speciesApi.getClassification(record.value.genusId); if (!closed && current === generation) taxonomy.value = data; }
  catch { if (!closed && current === generation) taxonomyError.value = true; }
  finally { if (!closed && current === generation) taxonomyLoading.value = false; }
}
async function load() {
  if (loading.value) return;
  const current = ++generation;
  loading.value = true; error.value = ''; record.value = null; taxonomy.value = null; taxonomyError.value = false;
  try {
    if (!Number.isSafeInteger(props.id) || props.id <= 0) throw new Error('物种编号无效，请返回列表重试。');
    const data = props.kind === 'animal' ? await speciesApi.getAnimal(props.id) : await speciesApi.getPlant(props.id);
    if (closed || current !== generation) return;
    if (!data) throw new Error('该物种不存在或当前账号无权查看。');
    record.value = data;
    // The detail endpoint does not always populate taxonomy names; resolve its linked classification.
    loadTaxonomy();
  } catch (e: any) { if (!closed && current === generation) error.value = e?.message || '详情读取失败，请联网后重试。'; }
  finally { if (!closed && current === generation) loading.value = false; }
}
onMounted(load);
onBeforeUnmount(() => { closed = true; generation++; });
</script>

<style scoped>
.species-detail-mask { position:fixed; inset:0; z-index:250; display:flex; align-items:flex-end; justify-content:center; padding:12px 12px 0; box-sizing:border-box; background:#14271d88; }
.species-detail-sheet { width:100%; max-width:760px; height:90vh; height:90dvh; border-radius:24px 24px 0 0; background:#f5f8f4; overflow:hidden; display:flex; flex-direction:column; color:#2b4536; }
.sheet-heading { display:flex; align-items:center; justify-content:space-between; gap:14px; padding:18px 20px; background:white; border-bottom:1px solid #e4ece2; flex-shrink:0; }.sheet-heading>view { min-width:0; }.sheet-eyebrow { display:block; color:#728370; font-size:12px; margin-bottom:6px; }.sheet-title { display:block; font-size:20px; font-weight:700; overflow-wrap:anywhere; }.sheet-close { flex-shrink:0; margin:0; padding:0 10px; line-height:36px; background:#eff5ec; color:#386447; font-size:13px; }.sheet-close::after { border:0; }
.sheet-scroll { flex:1; height:0; min-height:0; }.identity-card { padding:22px 20px 14px; }.latin-name { font-size:16px; font-style:italic; overflow-wrap:anywhere; }.badges { display:flex; flex-wrap:wrap; gap:8px; margin-top:12px; }.badges text { background:#e2efdf; color:#38683d; border-radius:8px; padding:5px 9px; font-size:12px; }.badges .endangered { background:#f7ebdb; color:#94622f; }.source-note { display:block; margin-top:12px; color:#8b9887; font-size:12px; }
.section { background:white; border:1px solid #e8eee4; border-radius:16px; padding:18px; margin:0 14px 14px; }.section-title { display:block; font-size:16px; font-weight:700; margin-bottom:16px; }.info-grid { display:grid; grid-template-columns:repeat(2,minmax(0,1fr)); gap:18px 16px; font-size:14px; }.info-cell { overflow-wrap:anywhere; }.field-label { display:block; color:#81917d; font-size:12px; margin-bottom:6px; }.classification-entry { display:block; font-size:13px; color:#597351; margin-top:16px; overflow-wrap:anywhere; }.paragraph { display:block; font-size:14px; line-height:1.9; white-space:pre-wrap; overflow-wrap:anywhere; }.not-filled { color:#9aa693; font-size:13px; }.section-heading { display:flex; flex-wrap:wrap; justify-content:space-between; gap:8px; }.section-heading>text:last-child { font-size:12px; color:#8a9782; }
.photo-gallery { display:grid; grid-template-columns:repeat(2,minmax(0,1fr)); gap:12px; }.photo-card { min-width:0; background:#f1f5ef; border-radius:12px; overflow:hidden; }.photo-card image { display:block; width:100%; height:155px; }.photo-card>text { display:block; font-size:12px; padding:10px; }.photo-error { height:155px; display:flex; align-items:center; justify-content:center; font-size:12px; color:#8c9786; }.video-card { margin-top:16px; font-size:13px; }.video-card>text { display:block; margin-bottom:8px; }.video-card video { width:100%; height:210px; background:#17251c; }.maintenance-row { display:flex; justify-content:space-between; gap:14px; font-size:13px; padding:8px 0; overflow-wrap:anywhere; }.detail-state { padding:60px 24px; text-align:center; color:#84937e; font-size:14px; }.detail-state>text { display:block; margin-bottom:16px; }.error { color:#b36345; font-size:12px; }.taxonomy-retry { display:block; margin-top:12px; }.footer-note { display:block; text-align:center; padding:8px 24px 28px; color:#909d89; font-size:12px; }
.edit-bar { display:flex; gap:12px; padding:12px 18px calc(12px + env(safe-area-inset-bottom)); border-top:1px solid #e2ebdf; align-items:center; background:white; flex-shrink:0; }
.edit-hint { flex:1; min-width:0; color:#35513e; font-size:14px; line-height:1.6; font-weight:600; }
.edit-hint text { display:block; }
.edit-hint text + text { font-size:12px; color:#718170; font-weight:400; }
.edit-bar button { display:flex; align-items:center; justify-content:center; gap:5px; margin:0; border-radius:11px; height:44px; padding:0 16px; background:#296441; color:#fff; font-size:15px; font-weight:600; }
.edit-bar button::after { border:0; }
@media(max-width:360px) { .species-detail-mask { padding-left:0; padding-right:0; }.section { margin-left:10px; margin-right:10px; padding:15px; }.photo-card image,.photo-error { height:135px; }.sheet-heading { padding:15px; } }
</style>
