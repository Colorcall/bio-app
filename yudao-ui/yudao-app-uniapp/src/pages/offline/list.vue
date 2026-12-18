<template>
  <view class="offline-page">
    <view class="notice">
      <text class="heading">同步中心</text>
      <text>{{ auth.tenantName || ('调查机构 #' + auth.tenantId) }} · {{ auth.userInfo?.nickname || auth.userInfo?.username }}</text>
      <text>当前账号有 {{ records.length }} 条记录等待同步或确认。草稿和下载资料保存在本机。只有本人确认的记录才会在联网后尝试一次，须打开应用。</text>
      <view v-if="reconnectOwner === accountScope() && reconnectStatus && scheduled">
        <text class="warning">{{ reconnectStatus }}</text>
        <button size="mini" :disabled="busy" @click="wake">重新检查</button>
      </view>
      <text v-if="hasLegacy" class="warning">本机保留了旧版暂存，缺少账号及机构信息，请联系管理员核对归属。</text>
    </view>
    <DraftShelf v-if="accountScope()" ref="shelf" :locked="busy" />
    <view class="offline-card">
      <view class="card-top"><text class="title">离线资料</text>
        <button size="mini" class="primary" :disabled="busy || !!downloading" @click="download()">下载全部</button>
      </view>
      <view v-for="{ key, label } in referenceGroups" :key="key" class="compact-row">
        <view><text class="small-title">{{ label }}</text>
          <text class="saved-time">{{ downloaded[key] || '未下载' }}</text>
          <text v-if="downloadErrors[key]" class="warning">{{ downloadErrors[key] }}</text>
        </view>
        <button size="mini" :disabled="busy || !!downloading" @click="download(key)">{{ downloading === key ? '下载中…' : downloaded[key] ? '更新' : '下载' }}</button>
      </view>
    </view>
    <view v-if="drafts.length || plantDrafts.length" class="offline-card">
      <text class="title">旧版草稿 · {{ drafts.length + plantDrafts.length }} 份</text>
      <view v-for="draft in drafts" :key="draft.key" class="compact-row">
        <view><text class="small-title">{{ draft.title }}</text><text class="saved-time">{{ formatTime(draft.savedAt) }}</text></view>
        <button size="mini" @click="openDraft(draft.route)">继续填写</button>
      </view>
      <view v-for="draft in plantDrafts" :key="draft.key" class="compact-row">
        <view><text class="small-title">{{ ({ 1: '乔木', 2: '灌木', 3: '草本' }[draft.type] || '植物') + '监测' }}</text><text class="saved-time">{{ formatTime(draft.updatedAt) }}</text></view>
        <button size="mini" @click="resumePlant(draft)">继续填写</button>
      </view>
    </view>
    <view v-if="error" class="error"><text>{{ error }}</text><button size="mini" @click="load">重新读取</button></view>
    <view v-if="loading" class="empty">正在读取本地记录…</view>
    <view v-else-if="!error && !records.length" class="empty">暂无待同步记录</view>
    <view v-for="record in records" :key="record.localId" class="offline-card queued-record">
      <view class="card-top"><text class="title">{{ record.title }}</text><text class="badge">{{ recordStatus(record) }}</text></view>
      <text class="subtitle">{{ record.subtitle }}</text>
      <text class="saved-time">暂存于 {{ formatTime(record.createdAt) }}</text>
      <text v-if="record.lastAttempt" class="saved-time">上次尝试 {{ formatTime(record.lastAttempt) }}</text>
      <text v-if="progress?.localId === record.localId && progress.stage === 'submission'" class="saved-time">正在确认提交结果…</text>
      <text v-else-if="record.attachmentsTotal" class="saved-time">附件已上传 {{ progress?.localId === record.localId ? progress.uploaded : record.attachmentsUploaded }} / {{ record.attachmentsTotal }}</text>
      <text v-if="record.syncOnReconnect" class="saved-time">已确认联网后同步一次，可随时取消。</text>
      <text v-if="record.awaitingReceipt" class="warning">未收到确定回执，核验时只查询原记录。</text>
      <text v-if="record.error" class="warning">{{ record.error }}</text>
      <view class="actions">
        <button size="mini" :disabled="busy || !!editing" @click="expanded = expanded === record.localId ? '' : record.localId">{{ expanded === record.localId ? '收起' : '查看数据' }}</button>
        <button size="mini" :disabled="busy || !!editing || record.awaitingReceipt || record.syncOnReconnect" @click="edit(record)">修改</button>
        <button size="mini" class="danger" :disabled="busy || !!editing || record.awaitingReceipt || record.syncOnReconnect" @click="remove(record)">删除</button>
        <button v-if="!record.awaitingReceipt" size="mini" :disabled="busy || !!editing" @click="defer(record)">{{ record.syncOnReconnect ? '取消自动同步' : '联网后同步' }}</button>
        <button v-if="!record.syncOnReconnect" size="mini" class="primary" :disabled="busy || !!editing" @click="record.awaitingReceipt ? checkReceipt(record) : sync(record)">{{ record.awaitingReceipt ? '核验回执' : '同步审核' }}</button>
      </view>
      <view v-if="expanded === record.localId" class="record-fields">
        <template v-if="editing === record.localId">
          <view class="field">
            <text class="label">记录标题</text>
            <input v-model="draftTitle" class="record-title" :maxlength="-1" :disabled="busy" />
          </view>
          <view class="field">
            <text class="label">地点／日期摘要</text>
            <textarea v-model="draftSubtitle" class="record-summary" auto-height :maxlength="-1" :disabled="busy" />
          </view>
        </template>
        <view v-for="(field, index) in fieldsFor(record)" :key="index" class="field" :data-field-path="field.path.join('.')">
          <text class="label">{{ field.label }}</text>
          <template v-if="editing === record.localId">
            <switch v-if="field.kind === 'boolean'" :checked="field.value" @change="setBoolean(index, $event)" />
            <template v-else-if="field.kind === 'image'">
              <image v-if="field.value" :src="previewUrl(record, field, index)" mode="aspectFit" @error="imageFailed(record, field, index)" />
              <text v-if="failedImages[record.localId + ':' + index]" class="warning">原临时照片可能已失效，请重新选择照片。</text>
              <button size="mini" :disabled="busy" @click="choosePhoto(index, record.localId)">选择／替换照片</button>
            </template>
            <text v-else-if="field.kind === 'attachment' || field.kind === 'proof'">{{ field.kind === 'proof' ? field.value : '原录音已保留' }}</text>
            <textarea v-else v-model="draftFields[index].value" auto-height :maxlength="-1" :disabled="busy" />
          </template>
          <template v-else>
            <image v-if="field.kind === 'image' && field.value" :src="previewUrl(record, field, index)" mode="aspectFit" @error="imageFailed(record, field, index)" />
            <text v-if="field.kind === 'image' && failedImages[record.localId + ':' + index]" class="warning">照片无法预览，可通过“修改”重新选择。文字记录仍保留。</text>
            <button v-else-if="field.kind === 'attachment' && field.value" size="mini" @click="playAudio(record, field)">播放录音</button>
            <text v-else-if="field.kind !== 'image'">{{ displayValue(field.value) }}</text>
            <text v-else-if="!field.value">未填写</text>
          </template>
        </view>
        <view v-if="editing === record.localId" class="actions">
          <button :disabled="busy" @click="editing = ''">取消修改</button>
          <button class="primary save-local" :disabled="busy" :loading="busy" @click="save(record)">保存到本地</button>
        </view>
      </view>
    </view>
    <button v-if="eligible.length" class="primary sync-all" :disabled="busy || !!editing" :loading="busy" @click="sync()">同步可提交的 {{ eligible.length }} 条</button>
    <button class="view-submissions" @click="openSubmissions">查看已提交审核的数据</button>
  </view>
</template>

<script setup lang="ts">
import { ref, watch, computed, onMounted, onBeforeUnmount } from 'vue';
import DraftShelf from '@/components/DraftShelf.vue';
import { formatFieldDate } from '@/utils/field-date';
import { reconnectOwner, reconnectStatus, wake } from '@/utils/reconnect';
import { scheduleOnce, localPreview, verifyReceipt } from '@/utils/offline';
const shelf = ref<InstanceType<typeof DraftShelf>>();
import { onShow, onHide } from '@dcloudio/uni-app';
import { getOfflineRecords, hasUnassignedOfflineRecords, updateOfflineRecord, removeOfflineRecord, syncOfflineRecords, checkOnline, type OfflineRecord, type SyncProgress } from '@/utils/offline';
import { speciesRoute } from '@/utils/species-proposal';
import { offlineFields, setOfflineField, type OfflineField } from '@/utils/offline-fields';
import { useAuthStore } from '@/store/auth';
import { accountScope, assertAccountScope, requireAccountScope } from '@/utils/account-scope';
import { downloadReference, referenceGroups, referenceCount, readReference, type ReferenceKind } from '@/utils/offline-reference';
import { listSurveyDrafts } from '@/utils/survey-draft';
import { listPlantDrafts, type PlantDraft } from '@/utils/plant-draft';
const records = ref<OfflineRecord[]>([]), loading = ref(false), busy = ref(false), error = ref('');
const scheduled = computed(() => records.value.some(item => item.syncOnReconnect));
const eligible = computed(() => records.value.filter(r => !r.syncOnReconnect && !r.awaitingReceipt));
const expanded = ref(''), editing = ref(''), draftTitle = ref(''), draftSubtitle = ref('');
const draftFields = ref<OfflineField[]>([]), failedImages = ref<Record<string, boolean>>({});
const auth = useAuthStore();
const hasLegacy = ref(false);
const progress = ref<SyncProgress | null>(null);
const drafts = ref<ReturnType<typeof listSurveyDrafts>>([]), plantDrafts = ref<PlantDraft[]>([]);
const downloaded = ref<Partial<Record<ReferenceKind, string>>>({});
const downloadErrors = ref<Partial<Record<ReferenceKind, string>>>({});
const downloading = ref<ReferenceKind | ''>('');
const displayValue = (value: any) => value === null || value === undefined || value === '' ? '未填写' : typeof value === 'boolean' ? (value ? '是' : '否') : String(value);
const formatTime = (value: number) => formatFieldDate(value);
const confirm = (title: string, content: string) => new Promise<boolean>(resolve => uni.showModal({ title, content, confirmText: '确认', cancelText: '取消', success: result => resolve(!!result.confirm), fail: () => resolve(false) }));
const remoteFallback = ref<Record<string, boolean>>({});
function previewUrl(record: OfflineRecord, field: OfflineField, index: number) {
  return remoteFallback.value[record.localId + ':' + index] ? field.value : localPreview(record, field.value);
}
function imageFailed(record: OfflineRecord, field: OfflineField, index: number) {
  const key = record.localId + ':' + index;
  if (previewUrl(record, field, index) !== field.value) remoteFallback.value[key] = true;
  else failedImages.value[key] = true;
}
let player: ReturnType<typeof uni.createInnerAudioContext> | undefined;
function stopAudio() {
  player?.destroy();
  player = undefined;
}
function playAudio(record: OfflineRecord, field: OfflineField, remote = false) {
  stopAudio();
  const value = remote ? field.value : localPreview(record, field.value);
  if (!value || record.owner !== accountScope()) return;
  const audio = player = uni.createInnerAudioContext();
  audio.src = value;
  audio.onEnded(stopAudio);
  audio.onError(() => {
    if (audio !== player) return;
    stopAudio();
    if (value !== field.value) playAudio(record, field, true);
    else uni.showToast({ title: '录音暂时无法播放，原记录已保留', icon: 'none' });
  });
  audio.play();
}
onHide(stopAudio);
onBeforeUnmount(stopAudio);
async function checkReceipt(record: OfflineRecord) {
  if (busy.value || editing.value) return;
  busy.value = true;
  try {
    if (!await checkOnline()) throw new Error('请连接网络后再核验回执。');
    const result = await verifyReceipt(record, () => confirm('未查到回执，重试送审？',
      '将用原编号、原内容重试发送「' + record.title + '」。取消后仍在本机保留，稍后可再次核验。'));
    if (accountScope() !== record.owner) return;
    await load();
    if (result.status === 'missing') return;
    uni.showModal({ title: result.status === 'received' ? '已核验回执' : '重试已送达',
      content: (result.status === 'received' ? '服务器已收到原记录，回执 ID ' + result.receipt + '。未重复提交。' : '') +
        '可到“我的数据提交”查看审核状态。', showCancel: false });
  } catch (e: any) {
    if (record.owner !== accountScope()) return;
    await load();
    uni.showModal({ title: '回执待核对', showCancel: false,
      content: (e.message || '暂时无法核验，请稍后重试。') + '\n记录已保留，请勿重复新建。' });
  } finally { busy.value = false; }
}
async function load() {
  const owner = accountScope();
  if (!owner) return;
  void shelf.value?.refresh();
  loading.value = true; error.value = '';
  try {
    drafts.value = listSurveyDrafts();
    plantDrafts.value = listPlantDrafts();
    for (const { key } of referenceGroups) {
      const saved = readReference(key);
      downloaded.value[key] = saved ? `${referenceCount(saved.data)} · ${formatTime(saved.savedAt)}` : undefined;
    }
    const [queue, legacy] = await Promise.all([getOfflineRecords(), hasUnassignedOfflineRecords()]);
    if (owner !== accountScope()) return;
    if (!editing.value) { remoteFallback.value = {}; failedImages.value = {}; }
    records.value = queue;
    hasLegacy.value = legacy;
  }
  catch (e: any) { error.value = e.message || '本地记录读取失败'; }
  finally { loading.value = false; }
}
async function download(kind?: ReferenceKind) {
  if (downloading.value || busy.value) return;
  try {
    const owner = requireAccountScope();
    if (!await checkOnline()) throw new Error('请联网后下载离线资料');
    for (const { key } of referenceGroups.filter(group => !kind || group.key === kind)) {
      assertAccountScope(owner);
      downloading.value = key;
      downloadErrors.value[key] = '';
      try {
        const saved = await downloadReference(key, owner);
        downloaded.value[key] = `${referenceCount(saved.data)} · ${formatTime(saved.savedAt)}`;
      } catch (e: any) {
        assertAccountScope(owner);
        downloadErrors.value[key] = e?.message || '下载失败，可稍后重试';
      }
    }
  } catch (e: any) {
    uni.showToast({ title: e?.message || '下载未完成', icon: 'none' });
  } finally {
    downloading.value = '';
  }
}
const recordStatus = (record: OfflineRecord) => progress.value?.localId === record.localId ? '同步中'
  : record.awaitingReceipt ? '待确认提交' : record.status === 'failed' ? '同步失败' : '待同步';
const openDraft = (route: string) => uni.navigateTo({ url: route + (route.includes('?') ? '&' : '?') + 'resume=1' });
const resumePlant = (draft: PlantDraft) => uni.navigateTo({
  url: `/pages/plant/record?type=${draft.type}&draft=1${draft.editId ? '&id=' + draft.editId : ''}`
});
const fieldsFor = (record: OfflineRecord) => editing.value === record.localId ? draftFields.value : offlineFields(record.payload);
function edit(record: OfflineRecord) {
  if (record.apiType.startsWith('species-') && record.module !== 'environment') {
    const url = speciesRoute(record.module, record.payload.speciesId) + '&localId=' + encodeURIComponent(record.localId);
    uni.navigateTo({ url });
    return;
  }
  expanded.value = editing.value = record.localId;
  draftTitle.value = record.title; draftSubtitle.value = record.subtitle ?? '';
  draftFields.value = offlineFields(JSON.parse(JSON.stringify(record.payload)));
}
function choosePhoto(index: number, localId: string) {
  uni.chooseImage({ count: 1, sizeType: ['compressed'], success: result => {
    if (editing.value !== localId || !draftFields.value[index] || !result.tempFilePaths[0]) return;
    remoteFallback.value[localId + ':' + index] = false;
    draftFields.value[index].value = result.tempFilePaths[0];
    failedImages.value[localId + ':' + index] = false;
  } });
}
function setBoolean(index: number, event: any) { draftFields.value[index].value = !!event.detail.value; }
async function save(record: OfflineRecord) {
  if (busy.value) return;
  busy.value = true;
  try {
    if (!draftTitle.value.trim()) throw new Error('请填写记录标题');
    if (draftTitle.value.trim().length > 200) throw new Error('记录标题不能超过 200 个字符');
    if (draftSubtitle.value.length > 500) throw new Error('地点／日期摘要不能超过 500 个字符');
    const payload = JSON.parse(JSON.stringify(record.payload));
    draftFields.value.forEach(field => setOfflineField(payload, field, field.value));
    await updateOfflineRecord(record.localId, { title: draftTitle.value.trim(), subtitle: draftSubtitle.value, payload });
    editing.value = ''; await load();
    uni.showToast({ title: '修改已保存到本地，尚未上传', icon: 'none' });
  } catch (e: any) {
    uni.showModal({ title: '修改未保存', content: `${e.message || '本地空间不足'}。原暂存记录仍然保留。`, showCancel: false });
  } finally { busy.value = false; }
}
async function remove(record: OfflineRecord) {
  if (busy.value) return;
  busy.value = true;
  try {
    if (!await confirm('删除这条本地暂存？', `“${record.title}”尚未上传，删除后无法恢复。不会删除其他记录或管理端数据。`)) return;
    await removeOfflineRecord(record.localId); await load();
    uni.showToast({ title: '该条本地暂存已删除', icon: 'none' });
  } catch (e: any) { uni.showToast({ title: e.message || '删除失败', icon: 'none' }); }
  finally { busy.value = false; }
}
async function defer(record: OfflineRecord) {
  if (busy.value || editing.value || record.awaitingReceipt) return;
  busy.value = true;
  try {
    const enable = !record.syncOnReconnect;
    if (enable && !await confirm('联网后同步一次？',
      '将以当前账号提交「' + record.title + ' · ' + record.subtitle + '」。网络可用且应用在前台时会尝试一次，成功后从待同步列表移除。')) return;
    await scheduleOnce(record, enable);
    await load();
    uni.$emit('field:reconnect');
  } catch (e: any) { uni.showToast({ title: e.message || '请刷新后重试', icon: 'none' }); }
  finally { busy.value = false; }
}

async function sync(record?: OfflineRecord) {
  if (busy.value) return;
  busy.value = true;
  try {
    if (!auth.isLoggedIn) {
      uni.showModal({ title: '请先登录', content: '本地暂存仍然保留，登录后再同步。', showCancel: false, success: () => uni.navigateTo({ url: '/pages/login/login' }) });
      return;
    }
    const owner = requireAccountScope();
    const selected = record ? [record] : [...eligible.value];
    if (!selected.length || selected.some(item => item.owner !== owner)) return;
    if (!await checkOnline()) throw new Error('当前无网络，可逐条选择联网后同步');
    if (record?.awaitingReceipt) return;
    if (!await confirm('确认提交审核？', '将以当前账号“' + (auth.userInfo?.username || '已登录账号') +
        '”提交 ' + selected.length + ' 条记录，成功后从待同步列表移除。')) return;
    assertAccountScope(owner);
    const result = await syncOfflineRecords(selected.map(item => item.localId), update => {
      if (owner === accountScope()) progress.value = update;
    });
    await load();
    uni.showModal({ title: result.failed ? '仍有记录待同步' : '已提交审核', content: `成功 ${result.success} 条，失败 ${result.failed} 条。${result.errors.length ? '\n' + result.errors.slice(0, 3).join('\n') : '\n可到“我的数据提交”查看审核状态。'}`, showCancel: false });
  } catch (e: any) { uni.showModal({ title: '同步未完成', content: `${e.message || '同步失败'}，未成功的记录仍保存在本地。`, showCancel: false }); }
  finally { busy.value = false; progress.value = null; }
}
const openSubmissions = () => uni.navigateTo({ url: '/pages/submission/list' });
onShow(load);
onMounted(() => uni.$on('field:synced', load));
onBeforeUnmount(() => uni.$off('field:synced', load));
watch(accountScope, () => {
  stopAudio();
  remoteFallback.value = {};
  records.value = []; drafts.value = []; plantDrafts.value = [];
  downloaded.value = {}; downloadErrors.value = {}; hasLegacy.value = false;
  expanded.value = ''; editing.value = ''; draftTitle.value = ''; draftSubtitle.value = '';
  draftFields.value = []; failedImages.value = {}; progress.value = null;
  void load();
});
</script>

<style scoped>
.offline-page { min-height: 100vh; padding: 28rpx 24rpx 70rpx; box-sizing: border-box; background: #f4f8f6; }
.notice,.offline-card { padding: 26rpx; border-radius: 22rpx; background: #fff; margin-bottom: 24rpx; }
.notice { background: #e8f3ec; color: #3c6550; }
.notice text,.subtitle,.saved-time { display: block; font-size: 24rpx; margin-bottom: 10rpx; }
.heading { font-weight: 800; font-size: 32rpx !important; }
.card-top { display: flex; gap: 16rpx; justify-content: space-between; margin-bottom: 14rpx; }
.title { font-size: 28rpx; font-weight: 700; overflow-wrap: anywhere; }
.badge { white-space: nowrap; color: #9b671c; font-size: 22rpx; }
.compact-row { display: flex; align-items: center; justify-content: space-between; gap: 12rpx; padding: 12rpx 0; border-top: 1rpx solid #edf1ef; }
.compact-row button,.card-top button { flex-shrink: 0; margin: 0; }
.small-title { display: block; font-size: 25rpx; color: #2a4836; }
.subtitle,.saved-time { color: #718377; }.saved-time { font-size: 22rpx; }
.actions { display: flex; flex-wrap: wrap; gap: 12rpx; margin-top: 20rpx; }
.actions button { margin: 0; font-size: 24rpx; }.primary { background: #2e714e; color: #fff; }.danger,.error { color: #b33939; }
.field { padding: 18rpx 0; border-bottom: 1rpx solid #edf1ef; overflow-wrap: anywhere; font-size: 26rpx; }
.label { display: block; color: #637b6c; font-size: 23rpx; margin-bottom: 10rpx; }
.field input,.field textarea { background: #f5f8f6; padding: 16rpx; border-radius: 10rpx; width: 100%; box-sizing: border-box; font-size: 26rpx; }
.field .record-title { height: 84rpx; min-height: 40px; padding: 0 16rpx; }
.field .record-summary { min-height: 80rpx; }
.field image { width: 100%; height: 240rpx; display: block; }.warning { color: #a86120; font-size: 23rpx; }
.empty { padding: 80rpx 0; text-align: center; color: #829389; }.sync-all,.view-submissions { margin-top: 22rpx; font-size: 27rpx; }
</style>
