<template>
  <view class="page-root">
    <!-- 顶部 -->
    <view class="top-bar" style="background-image: url('/static/images/site_bg.png');">
      <view class="top-overlay"></view>
      <view class="top-content">
        <text class="top-title">📐 样方管理</text>
        <text class="top-sub">所属样地：{{ siteName || '--' }}（{{ siteCode }}）</text>
      </view>
    </view>

    <!-- 样方列表 -->
    <view v-if="referenceDate || referenceError || draftAvailable" class="local-reference">
      <text v-if="referenceDate">离线资料 · {{ formatFieldDate(referenceDate) }}</text>
      <text v-if="referenceError" @click="fetchList">{{ referenceError }} · 重试</text>
      <button v-if="draftAvailable" size="mini" @click="restoreDraft">继续填写草稿</button>
    </view>
    <scroll-view scroll-y class="list-scroll">
      <view v-if="loading" class="loading-box"><text>加载中...</text></view>
      <view v-else-if="list.length === 0" class="empty-box">
        <text class="empty-icon">📭</text>
        <text class="empty-text">该样地暂无已审核样方，请点击下方按钮提交</text>
      </view>
      <view v-else>
        <view class="quad-card" v-for="item in list" :key="item.id">
          <view class="card-header">
            <view class="card-title-row">
              <text class="type-tag" :class="'type-' + item.type">{{ getTypeName(item.type) }}</text>
              <text class="card-name">{{ item.name }}</text>
            </view>
            <text class="card-code">{{ item.code }}</text>
          </view>
          <view class="card-body">
            <view class="info-grid">
              <view class="info-cell">
                <text class="cell-label">长度</text>
                <text class="cell-val">{{ item.length }}m</text>
              </view>
              <view class="info-cell">
                <text class="cell-label">宽度</text>
                <text class="cell-val">{{ item.width }}m</text>
              </view>
              <view class="info-cell">
                <text class="cell-label">面积</text>
                <text class="cell-val">{{ item.area }}㎡</text>
              </view>
            </view>
            <view class="info-row" v-if="item.description">
              <text class="info-label">描述：</text>
              <text class="info-val">{{ item.description }}</text>
            </view>
          </view>
        </view>
      </view>
    </scroll-view>

    <!-- 新建按钮 -->
    <view class="fab-btn" @click="openModal">
      <text class="fab-icon">＋</text>
      <text class="fab-text">新建样方</text>
    </view>

    <!-- 新建弹窗 -->
    <view class="modal-mask" v-if="showModal" @click.self="closeModal">
      <view class="modal-box">
        <view class="modal-header">
          <text class="modal-title">新建样方</text>
          <text class="modal-close" @click="closeModal">✕</text>
        </view>
        <view class="modal-body">
          <FieldStatus :work="work" :busy="savingDraft || submitting" photo location reference="样地现场编号（可选）" @save="saveDraft" />
          <view v-if="!work.trial && standalone" class="form-item">
            <text class="form-label">关联样地 *</text>
            <picker v-if="sites.length" :range="sites" range-key="name" @change="pickSite">
              <view class="input-wrap">{{ siteName || '请选择已审核的样地' }}</view>
            </picker>
            <button v-else size="mini" @click="loadSites">加载样地 · 也可先存草稿</button>
          </view>
          <view class="form-item">
            <text class="form-label">样方类型 *</text>
            <view class="type-picker">
              <view class="type-opt" :class="{ active: form.type === 1 }" @click="form.type = 1">🌲 乔木</view>
              <view class="type-opt" :class="{ active: form.type === 2 }" @click="form.type = 2">🌿 灌木</view>
              <view class="type-opt" :class="{ active: form.type === 3 }" @click="form.type = 3">🌱 草本</view>
            </view>
          </view>
          <view class="form-item">
            <text class="form-label">样方名称 *</text>
            <view class="input-wrap"><FieldInput v-model="form.name" placeholder="如：北部乔木样方" /></view>
          </view>
          <view class="form-item">
            <text class="form-label">样方编码 *</text>
            <view class="input-wrap"><FieldInput v-model="form.code" placeholder="如：QD-001" /></view>
          </view>
          <view class="form-item">
            <text class="form-label">长度 (m) *</text>
            <view class="input-wrap"><FieldInput type="digit" v-model="form.length" placeholder="如：20" /></view>
          </view>
          <view class="form-item">
            <text class="form-label">宽度 (m) *</text>
            <view class="input-wrap"><FieldInput type="digit" v-model="form.width" placeholder="如：20" /></view>
          </view>
          <view class="form-item">
            <text class="form-label">面积 (㎡)</text>
            <view class="input-wrap"><input type="digit" :value="computedArea" placeholder="自动计算" disabled /></view>
          </view>
          <view class="form-item">
            <text class="form-label">描述</text>
            <view class="input-wrap textarea-wrap"><FieldInput multiline v-model="form.description" placeholder="样方位置/环境描述" /></view>
          </view>
        </view>
        <view class="modal-footer">
          <button class="btn-cancel" :disabled="submitting || savingDraft" @click="closeModal">取消</button>
          <button v-if="!work.trial" class="btn-cancel" :disabled="submitting || savingDraft" @click="handleCreate(true)">仅存手机</button>
          <button class="btn-submit" :loading="submitting" :disabled="submitting || savingDraft" @click="handleCreate(false)">{{ work.trial ? '保存试采' : '提交审核' }}</button>
        </view>
      </view>
    </view>
  </view>
</template>

<script lang="ts">
import { formatFieldDate } from '@/utils/field-date';
import { fieldNumber } from '@/utils/field-number';
import FieldInput from '@/components/FieldInput.vue';
import FieldStatus from '@/components/FieldStatus.vue';
import { siteReferences } from '@/utils/offline-reference';
import { defineComponent, ref, computed, onMounted } from 'vue';
import { notifyReviewSaved, saveForReview } from '@/utils/offline';
import { accountScope } from '@/utils/account-scope';
import { useSurveyDraft } from '@/utils/survey-draft';
import { quadratReferences } from '@/utils/offline-reference';

interface QuadratItem {
  id: number;
  name: string;
  code: string;
  type: number;
  length: number;
  width: number;
  area: number;
  siteId: number;
  description?: string;
}

export default defineComponent({
  name: 'PlantQuadrat',
  components: { FieldInput, FieldStatus },
  setup() {
    const loading = ref(false);
    const submitting = ref(false);
    const showModal = ref(false);
    const list = ref<QuadratItem[]>([]);
    const searchQuery = ref('');
    const siteId = ref(0);
    const siteName = ref('');
    const siteCode = ref('');

    const form = ref({
      type: 1, name: '', code: '', length: '', width: '', description: ''
    });

    const owner = accountScope();
    const page = getCurrentPages().slice(-1)[0] as any;
    const opts = page?.$page?.options || page?.options || {};
    const standalone = !Number(opts.siteId);
    const sites = ref<any[]>([]);
    const pickSite = (event: any) => {
      const chosen = sites.value[Number(event.detail.value)];
      if (!chosen) return;
      siteId.value = Number(chosen.id);
      siteName.value = chosen.name || '';
      siteCode.value = chosen.code || '';
    };
    const loadSites = async () => {
      if (!owner || accountScope() !== owner) return;
      try {
        const result = await siteReferences();
        if (owner === accountScope()) sites.value = result.data;
      } catch {
        uni.showToast({ title: '请先下载离线样地资料或联网重试', icon: 'none' });
      }
    };

    const referenceDate = ref(0), referenceError = ref('');
    const draft = useSurveyDraft(owner, () => 'plant:quadrat:' + siteId.value,
      () => standalone ? '/pages/plant/quadrat?newForm=1' : `/pages/plant/quadrat?siteId=${siteId.value}&siteName=${encodeURIComponent(siteName.value)}&siteCode=${encodeURIComponent(siteCode.value)}`,
      () => '植物样方 · ' + (form.value.name || '未命名样方'),
      () => ({ ...form.value, linkedSite: { id: siteId.value, name: siteName.value, code: siteCode.value } }),
      data => {
        const { linkedSite, ...restored } = data;
        if (standalone && linkedSite) {
          siteId.value = linkedSite.id;
          siteName.value = linkedSite.name;
          siteCode.value = linkedSite.code;
        }
        form.value = restored;
        showModal.value = true;
      });

    const filteredList = computed(() => {
      if (!searchQuery.value) return list.value;
      const q = searchQuery.value.toLowerCase();
      return list.value.filter(s =>
        (s.name?.toLowerCase().includes(q)) || 
        (s.code?.toLowerCase().includes(q))
      );
    });

    const computedArea = computed(() => {
      const l = Number(form.value.length);
      const w = Number(form.value.width);
      return l > 0 && w > 0 && Number.isFinite(l * w) ? (l * w).toFixed(1) : '';
    });

    const getTypeName = (type: number) => {
      return { 1: '乔木层', 2: '灌木层', 3: '草本层' }[type] || '未知';
    };

    const fetchList = async () => {
      if (!owner || accountScope() !== owner || !siteId.value) return;
      loading.value = true;
      try {
        const result = await quadratReferences(siteId.value);
        list.value = result.data as typeof list.value;
        referenceDate.value = result.savedAt;
        referenceError.value = '';
      } catch (e: any) {
        referenceError.value = e?.message || '资料未加载，请检查网络';
      } finally {
        loading.value = false;
      }
    };

    const closeModal = async () => {
      if (submitting.value || draft.saving.value) return;
      if (await draft.closeForm()) showModal.value = false;
    };
    const openModal = async () => {
      if (showModal.value || submitting.value || !await draft.closeForm()) return;
      form.value = { type: 1, name: '', code: '', length: '', width: '', description: '' };
      if (standalone) { siteId.value = 0; siteName.value = siteCode.value = ''; }
      await draft.initialize({ trial: opts.trial });
      showModal.value = true;
    };

    const handleCreate = async (local = false) => {
      if (submitting.value || draft.saving.value) return;
      if (draft.work.trial) return draft.save();
      if (!siteId.value || (standalone && !sites.value.some(site => Number(site.id) === siteId.value))) {
        uni.showToast({ title: '请先选择已审核的样地', icon: 'none' });
        return;
      }
      if (!form.value.name || !form.value.code || !form.value.length || !form.value.width) {
        uni.showToast({ title: '名称、编码、长宽必填', icon: 'none' });
        return;
      }
      let l: number, w: number;
      try {
        l = fieldNumber(form.value.length, 'length', '样方长度');
        w = fieldNumber(form.value.width, 'width', '样方宽度');
      } catch (error: any) {
        uni.showToast({ title: error.message, icon: 'none' });
        return;
      }
      if (!Number.isFinite(l * w) || l <= 0 || w <= 0) {
        uni.showToast({ title: '样方长宽必须为大于0的数字', icon: 'none' }); return;
      }
      const payload = {
        name: form.value.name,
        code: form.value.code,
        type: form.value.type,
        length: l,
        width: w,
        area: l * w,
        siteId: siteId.value,
        description: form.value.description || undefined
      };
      submitting.value = true;
      try {
        if (!await draft.beginSubmit(!local)) return;
        const offlineRecord = {
          module: 'plant' as const,
          apiType: 'quadrat',
          title: `植物样方 · ${payload.name}`,
          subtitle: `${siteName.value || siteCode.value} | ${payload.code}`,
          payload
        };
        notifyReviewSaved(await saveForReview(offlineRecord, owner, draft.clientRecordId.value, local, draft.files));
        if (await draft.finish() === false) return;
        showModal.value = false;
        if (opts.workId || opts.newForm) uni.navigateBack();
      } catch (e: any) {
        uni.showToast({ title: e?.message || '提交失败', icon: 'none' });
      } finally { submitting.value = false; }
    };

    onMounted(async () => {
      siteId.value = parseInt(opts.siteId) || 0;
      siteName.value = decodeURIComponent(opts.siteName || '');
      siteCode.value = decodeURIComponent(opts.siteCode || '');
      if (owner && standalone) void loadSites();
      if (owner && !standalone) void fetchList();
      await draft.initialize(opts);
      if (opts.newForm || opts.workId) showModal.value = true;
    });

    return { formatFieldDate, work: draft.work, closeModal, standalone, sites, pickSite, loadSites, referenceDate, referenceError, fetchList, draftAvailable: draft.available,
      savingDraft: draft.saving, saveDraft: draft.save, restoreDraft: draft.restore, loading, submitting, showModal, list, searchQuery, filteredList, siteName, siteCode, form, computedArea, getTypeName, openModal, handleCreate };
  }
});
</script>

<style scoped>
.local-reference { padding: 12rpx 24rpx; font-size: 24rpx; color: #47644f; }
.local-reference text { display: block; }
.local-reference button { margin: 8rpx 0; }

.page-root { display: flex; flex-direction: column; height: 100vh; background: #f7fbfa; }

/* 顶部 Banner */
.top-bar { 
  position: relative;
  height: 280rpx;
  background-size: cover;
  background-position: center;
  border-radius: 0 0 48rpx 48rpx;
  box-shadow: 0 10rpx 30rpx rgba(0,0,0,0.1);
  overflow: hidden;
}

.top-overlay {
  position: absolute;
  top: 0; left: 0; right: 0; bottom: 0;
  background: linear-gradient(to bottom, rgba(0,0,0,0.1) 0%, rgba(0,0,0,0.7) 100%);
  z-index: 1;
}

.top-content {
  position: relative;
  z-index: 2;
  padding: 60rpx 40rpx 0;
}

.top-title { 
  font-size: 44rpx; 
  font-weight: 800; 
  color: #fff; 
  display: block; 
  text-shadow: 0 4rpx 12rpx rgba(0,0,0,0.2);
}

.top-sub { 
  font-size: 24rpx; 
  color: rgba(255,255,255,0.9); 
  margin-top: 16rpx; 
  display: block; 
  font-weight: 500;
  line-height: 1.5;
}

.search-wrapper { display: flex; align-items: center; background: #fff; border-radius: 16rpx; padding: 18rpx 24rpx; margin: 24rpx; border: 1px solid #e0e0e0; box-shadow: 0 4rpx 12rpx rgba(0,0,0,0.03); }
.search-input { flex: 1; font-size: 26rpx; margin-left: 12rpx; background: transparent; outline: none; border: none; }

.list-scroll { flex: 1; padding: 0 24rpx 180rpx; }
.loading-box, .empty-box { display: flex; flex-direction: column; align-items: center; padding: 120rpx 0; color: #999; }
.empty-icon { font-size: 80rpx; }
.empty-text { font-size: 26rpx; margin-top: 20rpx; }

.quad-card { background: #fff; border-radius: 20rpx; margin-bottom: 20rpx; overflow: hidden; box-shadow: 0 4rpx 16rpx rgba(0,0,0,0.06); }
.card-header { display: flex; align-items: center; justify-content: space-between; padding: 22rpx 28rpx 10rpx; }
.card-title-row { display: flex; align-items: center; gap: 12rpx; }
.type-tag { font-size: 20rpx; padding: 4rpx 14rpx; border-radius: 8rpx; color: #fff; font-weight: 600; }
.type-1 { background: #c62828; }
.type-2 { background: #e65100; }
.type-3 { background: #2e7d32; }
.card-name { font-size: 28rpx; font-weight: 600; color: #333; }
.card-code { font-size: 22rpx; color: #888; }
.card-body { padding: 8rpx 28rpx 20rpx; }
.info-grid { display: flex; gap: 16rpx; margin-bottom: 12rpx; }
.info-cell { flex: 1; background: #f8f9fa; border-radius: 10rpx; padding: 12rpx; text-align: center; }
.cell-label { font-size: 20rpx; color: #999; display: block; }
.cell-val { font-size: 26rpx; font-weight: 600; color: #333; display: block; margin-top: 4rpx; }
.info-row { display: flex; margin-bottom: 6rpx; }
.info-label { font-size: 22rpx; color: #999; }
.info-val { font-size: 22rpx; color: #666; margin-left: 8rpx; }

.fab-btn { position: fixed; bottom: 60rpx; right: 32rpx; background: linear-gradient(135deg, #2e7d32, #43a047); color: #fff; display: flex; align-items: center; padding: 20rpx 36rpx; border-radius: 60rpx; box-shadow: 0 8rpx 24rpx rgba(46,125,50,0.35); z-index: 99; }
.fab-icon { font-size: 36rpx; margin-right: 10rpx; }
.fab-text { font-size: 28rpx; font-weight: 600; }

.modal-mask { position: fixed; top: 0; left: 0; right: 0; bottom: 0; background: rgba(0,0,0,0.5); z-index: 999; display: flex; align-items: flex-end; }
.modal-box { background: #fff; border-radius: 32rpx 32rpx 0 0; width: 100%; max-height: 85vh; display: flex; flex-direction: column; }
.modal-header { display: flex; justify-content: space-between; align-items: center; padding: 32rpx 32rpx 16rpx; }
.modal-title { font-size: 32rpx; font-weight: 700; color: #1b5e20; }
.modal-close { font-size: 36rpx; color: #999; padding: 10rpx; }
.modal-body { flex: 1; min-height: 0; padding: 0 32rpx 20rpx; overflow-y: auto; }
.modal-footer { display: flex; gap: 20rpx; padding: 20rpx 32rpx 40rpx; }
.btn-cancel { flex: 1; background: #f5f5f5; color: #666; border: none; border-radius: 16rpx; height: 84rpx; line-height: 84rpx; font-size: 28rpx; }
.btn-submit { flex: 1; background: linear-gradient(135deg, #2e7d32, #43a047); color: #fff; border: none; border-radius: 16rpx; height: 84rpx; line-height: 84rpx; font-size: 28rpx; font-weight: 600; }

.form-item { margin-bottom: 24rpx; }
.form-label { font-size: 24rpx; color: #555; margin-bottom: 8rpx; display: block; font-weight: 500; }
.input-wrap { background: #f8f9fa; border: 1px solid #e0e0e0; border-radius: 12rpx; padding: 18rpx 20rpx; font-size: 26rpx; }
.input-wrap input { width: 100%; font-size: 26rpx; background: transparent; border: none; }
.textarea-wrap { min-height: 140rpx; }
.textarea-wrap textarea { width: 100%; font-size: 26rpx; background: transparent; border: none; min-height: 120rpx; }

.type-picker { display: flex; gap: 16rpx; }
.type-opt { flex: 1; text-align: center; padding: 18rpx 0; border-radius: 12rpx; background: #f5f5f5; font-size: 26rpx; color: #666; border: 2px solid transparent; }
.type-opt.active { background: #e8f5e9; color: #1b5e20; border-color: #2e7d32; font-weight: 600; }
.modal-footer button { padding: 0 10rpx; min-width: 0; font-size: 26rpx; }
</style>
