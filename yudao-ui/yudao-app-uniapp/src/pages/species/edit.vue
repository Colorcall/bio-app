<template>
  <view class="species-editor">
    <view v-if="busy" class="message-panel">正在读取物种资料…</view>
    <view v-else-if="failure" class="message-panel">
      <text>{{ failure }}</text>
      <button @click="load">重新加载</button>
    </view>
    <view v-else-if="result" class="message-panel receipt">
      <view class="receipt-icon"><uni-icons :type="sent ? 'checkmarkempty' : 'folder-add'" color="#236743" size="36" /></view>
      <text class="receipt-title">{{ sent ? '已提交，等待人工审核' : '已保存到同步中心' }}</text>
      <text class="receipt-name">{{ form.values.chineseName }}</text>
      <text>{{ result }}</text>
      <button class="primary" @click="viewResult">{{ sent ? '查看我的提交' : '前往同步中心' }}</button>
      <button class="secondary" @click="back">返回</button>
    </view>
    <template v-else>
      <scroll-view class="body" scroll-y>
        <view class="inner">
          <view class="review-hint">
            <uni-icons type="info" color="#306b48" size="18" />
            <text class="review-copy">{{ id ? '审核通过后才会更新正式档案，已有图片全部保留。' : '审核通过后才会加入' + kindName + '名录。请先确认物种未被收录。' }}</text>
          </view>
          <view v-if="queue?.error" class="hint-error">{{ queue.error }}</view>
          <view class="card">
            <view class="heading"><text>基本信息</text><text class="small">* 为必填项</text></view>
            <view v-for="field in textFields" :key="field.key" class="field">
              <view class="label">
                {{ field.label }}<text v-if="field.key !== 'alias'" class="star"> *</text>
              </view>
              <input v-model="form.values[field.key]" :aria-label="field.label" :maxlength="field.max"
                :placeholder="field.key === 'alias' ? '其他名称（选填）' : '请输入' + field.label"
                :class="{ latin: field.key === 'speciesNameLatin' }" :disabled="submitting" />
            </view>
            <view class="field">
              <view class="label">所属分类<text class="star"> *</text></view>
              <button class="control" @click="openGenera" :disabled="submitting">
                <text :class="{ muted: !form.genus }">{{ form.genus?.name || '搜索并选择属' }}</text>
                <uni-icons type="right" size="16" color="#87948a" />
              </button>
              <text v-if="form.genus?.path" class="path">{{ form.genus.path }}</text>
              <view v-if="!id && !form.genus" class="suggest">
                <button class="manual-toggle" :disabled="submitting" @click="toggleManual">
                  {{ manual ? '取消手填' : '找不到对应的属？手填属名' }}
                </button>
                <template v-if="manual">
                  <input v-model="form.suggestedGenus" aria-label="手填属名" :maxlength="100"
                    placeholder="填写中文属名或拉丁属名" :disabled="submitting" />
                  <text class="path">请填写准确的属名，审核员确认对应分类后才能入库。</text>
                </template>
              </view>
            </view>
          </view>
          <view class="card">
            <view class="heading"><text>图片资料</text><text class="small">已添加 {{ form.addedPhotos.length }}/12</text></view>
            <view v-if="oldPhotos.length" class="old-photos">
              <text class="caption">原有 {{ oldPhotos.length }} 张 · 全部保留</text>
              <scroll-view scroll-x class="old-row">
                <view v-for="photo in oldPhotos" :key="photo.key" class="original" @click="preview(photo.url, true)">
                  <image :src="photo.url" mode="aspectFill" />
                  <text>{{ photo.name }}</text>
                </view>
              </scroll-view>
            </view>
            <text class="caption">支持拍照或从相册选择。单张不超过 8 MB，支持 JPG、PNG。</text>
            <view class="grid">
              <view v-for="(photo, index) in form.addedPhotos" :key="index" class="photo">
                <image :src="localImage(photo.imageUrl)" mode="aspectFill" @click="preview(localImage(photo.imageUrl), false)" />
                <button class="remove" :aria-label="'移除第' + (index+1) + '张新增图片'" @click="removePhoto(index)" :disabled="submitting">×</button>
                <picker :disabled="submitting" :range="partNames" :value="partIndex(photo.part)" @change="setPart(index, $event)">
                  <view class="part-select">{{ partNames[partIndex(photo.part)] }} <uni-icons type="bottom" color="#286140" size="12" /></view>
                </picker>
              </view>
              <button v-if="form.addedPhotos.length < 12" class="add-photo" :disabled="submitting" @click="choosePhotos">
                <uni-icons type="camera" color="#296441" size="27" />
                添加图片
              </button>
            </view>
            <text v-if="form.addedPhotos.length" class="caption">点击图片下方的名称可调整部位，点图片可预览。</text>
          </view>
          <view class="card">
            <view class="heading"><text>保护与濒危等级</text><text class="small">选填</text></view>
            <view v-for="level in levelFields" :key="level.key" class="field">
              <view class="label">{{ level.label }}</view>
              <button class="control" :disabled="submitting" @click="openLevels(level)">
                <text :class="{ muted: !form.values[level.key] }">{{ levelLabel(form.values[level.key], kind, level.key === 'endangeredLevel') || '请选择' }}</text>
                <uni-icons type="right" color="#87948a" size="16" />
              </button>
            </view>
          </view>
          <view class="card">
            <view class="heading"><text>物种描述</text><text class="small">选填</text></view>
            <view v-for="field in descriptionFields" :key="field.key" class="field">
              <view class="label">{{ field.label }}</view>
              <textarea v-model="form.values[field.key]" :aria-label="field.label" :maxlength="field.max"
                :placeholder="'请填写' + field.label" :disabled="submitting" auto-height />
            </view>
          </view>
        </view>
      </scroll-view>
      <view class="footer">
        <view class="footer-inner">
          <text :class="['save-status', { problem: work.failed || !!issue }]">
            {{ issue || (queue ? '仅修改本机记录，保存后请在同步中心送审。' : work.status) }}
          </text>
          <view class="actions">
            <button v-if="!queue" class="secondary" :disabled="submitting || saving" @click="saveDraft">保存草稿</button>
            <button class="primary" :disabled="submitting || saving" :loading="submitting" @click="submit">
              {{ queue ? '保存本机修改' : submitting ? '正在提交…' : '提交审核' }}
            </button>
          </view>
        </view>
      </view>
    </template>

    <view v-if="overlay" class="shade" @click.self="overlay = ''">
      <view class="sheet">
        <view class="heading">
          <text>{{ overlay === 'genus' ? '选择' + kindName + '所属的属' : activeLevel.label }}</text>
          <button class="close" @click="overlay = ''">关闭</button>
        </view>
        <template v-if="overlay === 'genus'">
          <view class="search">
            <uni-icons type="search" color="#728476" size="18" />
            <input v-model="query" :maxlength="100" placeholder="搜索属名、科名或拉丁名" confirm-type="search" @input="scheduleSearch" @confirm="search" />
            <button v-if="query" class="close" @click="clearSearch">清空</button>
          </view>
          <scroll-view scroll-y class="genus-list">
            <view v-if="searching" class="feedback">正在查询分类…</view>
            <view v-else-if="searchError" class="feedback">
              <text>{{ searchError }}</text><button @click="search">重试</button>
            </view>
            <view v-else-if="!genera.length" class="feedback">
              暂无匹配的属，请换个名称搜索。
              <button v-if="!id" class="manual-toggle" @click="suggestQuery">手填属名，交给管理端核对</button>
            </view>
            <template v-else>
              <button v-for="item in genera.slice(0, 50)" :key="item.id"
                class="genus" :class="{ selected: form.genus?.id === item.id }" @click="chooseGenus(item)">
                <view class="genus-name">
                  <text>{{ item.name }}</text><text class="latin">{{ item.latin }}</text>
                  <uni-icons v-if="form.genus?.id === item.id" type="checkmarkempty" color="#19663b" size="19" />
                </view>
                <text class="path">{{ item.path }}</text>
              </button>
              <text v-if="genera.length > 50" class="feedback">仅显示前 50 个结果，请输入更完整的名称。</text>
            </template>
          </scroll-view>
        </template>
        <template v-else>
          <text class="caption">支持多选。取消全部选项可清空该项。</text>
          <scroll-view scroll-y class="levels">
            <button v-for="option in levelChoices(kind, activeLevel.key)" :key="option.code"
              class="level" :class="{ selected: checked.includes(option.code) }" @click="toggleLevel(option.code)">
              <text>{{ option.label }}</text>
              <uni-icons :type="checked.includes(option.code) ? 'checkbox-filled' : 'circle'" color="#296441" size="21" />
            </button>
          </scroll-view>
          <button class="primary" @click="saveLevels">确定</button>
        </template>
      </view>
    </view>
  </view>
</template>

<script setup lang="ts">
import { computed, ref, onBeforeUnmount } from 'vue';
import { onBackPress, onLoad } from '@dcloudio/uni-app';
import { speciesApi } from '@/api/bio/species';
import { accountScope, assertAccountScope } from '@/utils/account-scope';
import { useSurveyDraft } from '@/utils/survey-draft';
import { getOfflineRecords, localPreview, saveForReview, updateOfflineRecord, type OfflineRecord } from '@/utils/offline';
import { animalImages, plantImages, speciesPhotos, levelLabel, type SpeciesKind } from '@/utils/species-detail';
import {
  emptyForm, textFields, descriptionFields, levelFields, levelChoices, speciesRequest, speciesRoute,
  type SpeciesForm, type SpeciesSource, type GenusChoice
} from '@/utils/species-proposal';

const owner = accountScope();
const kind = ref<SpeciesKind>('animal');
const id = ref<number>();
const kindName = computed(() => kind.value === 'animal' ? '动物' : '植物');
const title = computed(() => (id.value ? '编辑' : '新增') + kindName.value + (id.value ? '资料' : ''));
const form = ref<SpeciesForm>(emptyForm());
const manual = ref(false);
const original = ref<SpeciesSource>();
const queue = ref<OfflineRecord>();
const busy = ref(true), submitting = ref(false), sent = ref(false);
const failure = ref(''), issue = ref(''), result = ref('');
const overlay = ref<'' | 'genus' | 'levels'>('');
const query = ref(''), searchError = ref(''), searching = ref(false);
const genera = ref<GenusChoice[]>([]);
const activeLevel = ref(levelFields[0]), checked = ref<string[]>([]);
const parts = computed(() => kind.value === 'animal' ? animalImages : plantImages);
const partNames = computed(() => parts.value.map(entry => entry[1]));
const oldPhotos = computed(() => speciesPhotos(kind.value, original.value));
let params: Record<string, any> = {};
let timer: ReturnType<typeof setTimeout> | undefined;
let searchRevision = 0, closed = false;

const draft = useSurveyDraft(
  owner, () => 'species-' + kind.value + '-' + (id.value || 'new'),
  () => speciesRoute(kind.value, id.value), () => title.value,
  () => ({ form: form.value, original: original.value }),
  data => { form.value = data.form; original.value = data.original; },
  undefined, () => submitting.value
);
const { work, saving } = draft;

async function load() {
  failure.value = '';
  busy.value = true;
  try {
    assertAccountScope(owner);
    if (!['animal', 'plant'].includes(params.kind)) throw new Error('请从动物或植物名录进入。');
    kind.value = params.kind;
    id.value = params.id === undefined ? undefined : Number(params.id);
    if (id.value !== undefined && (!Number.isSafeInteger(id.value) || id.value <= 0))
      throw new Error('物种编号无效，请从名录重新打开。');
    uni.setNavigationBarTitle({ title: title.value });
    if (params.localId) {
      const row = (await getOfflineRecords()).find(item => item.localId === params.localId);
      if (!row || row.module !== kind.value || row.payload.speciesId !== id.value ||
          row.apiType !== (id.value ? 'species-update' : 'species-create') || row.awaitingReceipt || row.syncOnReconnect)
        throw new Error('本机记录已变化，请返回同步中心重新核对。');
      const path = row.subtitle.split(' · ').slice(1).join(' · ');
      form.value = emptyForm(row.payload, path);
      queue.value = row;
      if (id.value) {
        const current = await speciesApi.source(kind.value, id.value);
        if (current.baseVersion !== row.payload.baseVersion)
          throw new Error('正式物种档案已更新。原稿仍在同步中心，请对照后从最新档案重新提交。');
        original.value = current;
      }
    } else {
      if (!params.workId && id.value) {
        original.value = await speciesApi.source(kind.value, id.value);
        form.value = emptyForm(original.value);
      }
      if (closed) return;
      await draft.initialize(params);
      if (!work.ready) throw new Error(work.status);
      if (original.value?.speciesId !== id.value) throw new Error('当前草稿不属于这份档案。');
    }
    manual.value = !!form.value.suggestedGenus;
    assertAccountScope(owner);
  } catch (e: any) {
    failure.value = e?.message || '资料读取失败，请联网后重试。';
  } finally { busy.value = false; }
}
onLoad(options => { params = options || {}; void load(); });
onBackPress(() => {
  if (!overlay.value) return false;
  overlay.value = '';
  return true;
});
onBeforeUnmount(() => { closed = true; clearTimeout(timer); searchRevision++; });

function openGenera() {
  overlay.value = 'genus';
  clearSearch();
}
function clearSearch() {
  query.value = '';
  void search();
}
function scheduleSearch() {
  clearTimeout(timer);
  searchRevision++;
  searching.value = true;
  timer = setTimeout(search, 260);
}
async function search() {
  clearTimeout(timer);
  const run = ++searchRevision;
  searching.value = true;
  searchError.value = '';
  try {
    assertAccountScope(owner);
    const list = await speciesApi.genera(kind.value, query.value.trim());
    assertAccountScope(owner);
    if (run === searchRevision) genera.value = list;
  } catch (e: any) {
    if (run === searchRevision) searchError.value = e?.message || '读取分类失败，请联网重试。';
  } finally { if (run === searchRevision) searching.value = false; }
}
function toggleManual() {
  manual.value = !manual.value;
  if (!manual.value) form.value.suggestedGenus = '';
  issue.value = '';
}
function suggestQuery() {
  form.value.genus = null;
  form.value.suggestedGenus = query.value.trim();
  manual.value = true;
  overlay.value = '';
  issue.value = '';
}
function chooseGenus(item: GenusChoice) {
  manual.value = false;
  form.value.suggestedGenus = '';
  form.value.genus = item;
  overlay.value = '';
  issue.value = '';
}
function openLevels(level: { key: string; label: string }) {
  activeLevel.value = level;
  checked.value = form.value.values[level.key].split(/[,，]/).filter(Boolean);
  overlay.value = 'levels';
}
function toggleLevel(code: string) {
  const index = checked.value.indexOf(code);
  if (index < 0) checked.value.push(code);
  else checked.value.splice(index, 1);
}
function saveLevels() {
  const ids = levelChoices(kind.value, activeLevel.value.key).map(item => item.code);
  form.value.values[activeLevel.value.key] = ids.filter(code => checked.value.includes(code)).join(',');
  overlay.value = '';
}
const partIndex = (key: string) => Math.max(0, parts.value.findIndex(item => item[0] === key));
function setPart(index: number, event: any) {
  const part = parts.value[Number(event.detail.value)];
  if (part && form.value.addedPhotos[index]) form.value.addedPhotos[index].part = part[0];
}
function removePhoto(index: number) {
  form.value.addedPhotos.splice(index, 1);
  issue.value = '';
}
const localImage = (url: string) => queue.value ? localPreview(queue.value, url) : url;
function preview(url: string, old: boolean) {
  const urls = old ? oldPhotos.value.map(item => item.url) : form.value.addedPhotos.map(item => localImage(item.imageUrl));
  uni.previewImage({ urls, current: url });
}
function choosePhotos() {
  if (submitting.value || closed) return;
  issue.value = '';
  uni.chooseImage({
    count: Math.min(9, 12 - form.value.addedPhotos.length),
    sizeType: ['compressed'], sourceType: ['album', 'camera'],
    success: res => {
      if (closed || submitting.value || owner !== accountScope() || result.value) return;
      const paths = Array.isArray(res.tempFilePaths) ? res.tempFilePaths : [res.tempFilePaths];
      const files = Array.isArray(res.tempFiles) ? res.tempFiles : [res.tempFiles];
      for (const [index, path] of paths.entries()) {
        if (!path) continue;
        if (form.value.addedPhotos.length >= 12) { issue.value = '每次最多添加 12 张图片。'; break; }
        if (Number(files[index]?.size) > 8 * 1024 * 1024) { issue.value = '有图片超过 8 MB，请压缩后再添加。'; continue; }
        const type = (files[index] as any)?.type;
        if (type && !['image/jpeg', 'image/png', 'image/jpg'].includes(type)) {
          issue.value = '有图片格式不支持，请改用 JPG 或 PNG。'; continue;
        }
        const slot = parts.value.find(([key]) =>
          form.value.addedPhotos.filter(item => item.part === key).length +
          oldPhotos.value.filter(item => item.key.startsWith(key + '-')).length < 5
        );
        if (!slot) { issue.value = '图片栏位已满。'; break; }
        form.value.addedPhotos.push({ part: slot[0], imageUrl: path });
      }
    },
    fail: err => { if (!/cancel/i.test(err.errMsg || '')) issue.value = '未能读取图片，请检查相机或相册权限。'; }
  });
}
function saveDraft() {
  issue.value = '';
  return draft.save();
}
async function submit() {
  if (submitting.value || saving.value || closed || result.value) return;
  issue.value = '';
  submitting.value = true;
  try {
    assertAccountScope(owner);
    if (id.value !== original.value?.speciesId) throw new Error('档案未加载完整，请返回名录重试。');
    const input = speciesRequest(kind.value, form.value, original.value);
    if (queue.value) {
      await updateOfflineRecord(queue.value.localId, input, queue.value.revision || 0);
      uni.showToast({ title: '本机记录已更新，请同步审核', icon: 'none' });
      submitting.value = false;
      uni.navigateBack();
      return;
    }
    if (!await draft.beginSubmit()) return;
    const clientId = draft.clientRecordId.value;
    const state = await saveForReview(input, owner, clientId, false, draft.files);
    if (await draft.finish() === false || closed) return;
    sent.value = state === 'submitted';
    if (sent.value) {
      result.value = '可在「我的提交」查看进度和审核意见。通过后才会更新名录。';
      uni.$emit('field:synced');
    } else {
      result.value = '尚未送审。联网后请到同步中心核对并提交。';
      if (state === 'failed') {
        const row = (await getOfflineRecords()).find(item => item.localId === clientId);
        result.value = (row?.error || '提交未完成。') +
          (row?.awaitingReceipt ? ' 请先核验回执，避免重复提交。' : ' 可到同步中心修改后重试。');
      }
    }
  } catch (e: any) {
    issue.value = e?.message || '提交未完成，请保留当前页面重试。';
  } finally { submitting.value = false; }
}
function viewResult() {
  uni.redirectTo({ url: sent.value ? '/pages/submission/list' : '/pages/offline/list' });
}
function back() {
  if (getCurrentPages().length > 1) uni.navigateBack();
  else uni.reLaunch({ url: '/pages/index/index' });
}
</script>

<style scoped>
.species-editor {
  --forest: #245e3e;
  --line: #dce7dc;
  display: flex; flex-direction: column;
  height: calc(100vh - var(--window-top, 0px));
  height: calc(100dvh - var(--window-top, 0px));
  color: #203c2b;
  background: #f2f6f1;
  font-size: 14px;
  line-height: 1.6;
}
.body { flex: 1; min-height: 0; height: 0; }
.inner, .footer-inner { width: 100%; max-width: 760px; margin: 0 auto; box-sizing: border-box; }
.inner { padding: 14px; }
.review-hint { display: flex; gap: 8px; align-items: flex-start; color: #396046; font-size: 13px; margin: 0 2px 14px; }
.review-copy { flex: 1; min-width: 0; }
.card { background: #fff; margin-bottom: 14px; padding: 17px; border: 1px solid #e1ebde; border-radius: 16px; }
.heading, .level, .control, .part-select, .genus-name, .search, .actions { display: flex; align-items: center; gap: 10px; }
.heading, .level, .control { justify-content: space-between; }
.heading { font-size: 17px; font-weight: 700; color: #224831; line-height: 1.5; margin-bottom: 12px; }
.small, .caption, .path, .save-status { font-size: 12px; font-weight: 400; color: #617867; line-height: 1.6; }
.caption, .path, .save-status { display: block; overflow-wrap: anywhere; }
.suggest { margin-top: 6px; }
.manual-toggle { padding: 6px 0; line-height: 1.7; font-size: 13px; color: var(--forest); text-align: left; font-weight: 600; }
.feedback .manual-toggle { text-align: center; margin-top: 8px; }
.path { margin-top: 6px; }
.field + .field { margin-top: 14px; }
.label { font-size: 14px; font-weight: 550; margin-bottom: 6px; }
.star, .problem, .hint-error { color: #a24426; }
.hint-error { margin: 0 0 12px; }
button { padding: 0; margin: 0; border: 0; color: inherit; line-height: 1.5; font-size: inherit; border-radius: 0; background: transparent; }
button::after { border: 0; }
button[disabled] { opacity: .6; }
.field input, .field textarea, .control, .search {
  width: 100%; box-sizing: border-box; background: #fbfcfa; border: 1px solid var(--line);
  border-radius: 10px; font-size: 15px; min-height: 44px; padding: 10px 12px; text-align: left; overflow-wrap: anywhere;
}
.field input, .search { height: 44px; }
.field textarea { min-height: 80px; }
.field input:focus-within, .field textarea:focus-within { border-color: #519567; background: #fff; }
.latin { font-style: italic; }
.muted { color: #808e83; }
.old-row { white-space: nowrap; margin: 7px 0 10px; }
.original { display: inline-flex; flex-direction: column; text-align: center; font-size: 12px; margin-right: 9px; color: #48634f; }
.original image { height: 68px; width: 72px; border-radius: 10px; margin-bottom: 3px; background: #edf2eb; }
.grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(92px, 1fr)); gap: 10px; margin: 12px 0 4px; }
.photo { position: relative; background: #f1f6ee; border-radius: 12px; overflow: hidden; min-width: 0; }
.photo image { width: 100%; height: 112px; display: block; background: #eaeee6; }
.part-select { padding: 9px 2px; font-size: 13px; color: var(--forest); justify-content: center; gap: 4px; }
.remove { display: flex; justify-content: center; align-items: center; position: absolute; right: 5px; top: 5px; color: white; background: #193322db; width: 30px; height: 30px; border-radius: 50%; font-size: 22px; }
.add-photo { display: flex; flex-direction: column; justify-content: center; align-items: center; background: #f3f8f0; color: var(--forest); min-height: 106px; border: 1px dashed #83a688; border-radius: 12px; gap: 5px; font-size: 14px; font-weight: 550; }
.footer { flex-shrink: 0; background: white; border-top: 1px solid var(--line); padding: 9px 16px calc(12px + env(safe-area-inset-bottom)); }
.save-status { margin: 0 0 8px; text-align: center; }
.actions .secondary { flex: 1; }
.actions .primary { flex: 1.7; }
.primary, .secondary { display: flex; min-height: 46px; align-items: center; justify-content: center; font-size: 15px; font-weight: 650; padding: 0 12px; border-radius: 12px; }
.primary { background: var(--forest); color: white; }
.secondary { background: #ebf3e9; color: var(--forest); }
.shade { position: fixed; inset: 0; display: flex; align-items: flex-end; justify-content: center; z-index: 300; background: #0f251b77; }
.sheet { background: white; border-radius: 20px 20px 0 0; box-sizing: border-box; padding: 16px 18px calc(18px + env(safe-area-inset-bottom)); width: 100%; max-width: 730px; max-height: 85vh; }
.search input { flex: 1; min-width: 0; font-size: 14px; }
.close { color: var(--forest); padding: 7px; font-size: 14px; font-weight: 500; }
.genus-list { height: 49vh; margin-top: 10px; }
.genus, .level { border-bottom: 1px solid #edf1eb; padding: 12px 8px; text-align: left; overflow-wrap: anywhere; }
.genus-name { font-size: 15px; font-weight: 650; }
.genus-name .latin { font-size: 13px; flex: 1; color: #607964; font-weight: 400; }
.selected { color: var(--forest); background: #eff6ed; border-radius: 8px; }
.levels { max-height: 49vh; margin: 10px 0; }
.feedback { display: block; font-size: 14px; color: #6c806e; padding: 18px 10px; text-align: center; }
.message-panel { margin: 30px auto; max-width: 460px; padding: 26px; display: flex; flex-direction: column; text-align: center; gap: 14px; color: #627a69; overflow-wrap: anywhere; }
.message-panel button, .feedback button { font-weight: 600; }
.receipt-icon { margin: 0 auto 5px; display: flex; align-items: center; justify-content: center; width: 72px; height: 72px; border-radius: 50%; background: #e0eddc; }
.receipt-title { font-size: 21px; font-weight: 700; color: var(--forest); }
.receipt-name { color: #24452f; font-size: 17px; font-weight: 600; }
.receipt .primary { margin-top: 12px; }
@media (min-width: 620px) {
  .card { padding: 22px; }
  .inner { padding: 20px 16px; }
}
</style>
