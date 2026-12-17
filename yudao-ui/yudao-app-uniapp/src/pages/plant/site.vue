<template>
  <view class="page-root">
    <!-- 顶部标题栏 -->
    <view class="top-bar" style="background-image: url('/static/images/site_bg.png');">
      <view class="top-overlay"></view>
      <view class="top-content">
        <text class="top-title">📍 样地管理</text>
        <text class="top-sub">管理监测样地，建立后可进入创建样方</text>
      </view>
    </view>

    <!-- 搜索 -->
    <view class="search-wrapper">
      <uni-icons type="search" size="20" color="#999"></uni-icons>
      <input type="text" v-model="searchQuery" placeholder="搜索样地名称/编码" class="search-input" />
    </view>

    <!-- 样地列表 -->
    <view v-if="referenceDate || referenceError || draftAvailable" class="local-reference">
      <text v-if="referenceDate">离线资料 · {{ formatFieldDate(referenceDate) }}</text>
      <text v-if="referenceError" @click="fetchList">{{ referenceError }} · 重试</text>
      <button v-if="draftAvailable" size="mini" @click="restoreDraft">继续填写草稿</button>
    </view>
    <scroll-view scroll-y class="list-scroll">
      <view v-if="loading" class="loading-box"><text>加载中...</text></view>
      <view v-else-if="filteredList.length === 0" class="empty-box">
        <text class="empty-icon">📭</text>
        <text class="empty-text">暂无已审核样地，请点击下方按钮提交</text>
      </view>
      <view v-else>
        <view class="site-card" v-for="item in filteredList" :key="item.id" @click="goToQuadrat(item)">
          <view class="card-header">
            <view class="card-title-row">
              <text class="card-name">{{ item.name }}</text>
              <text class="card-code">{{ item.code }}</text>
            </view>
            <text class="card-arrow">▶</text>
          </view>
          <view class="card-body">
            <view class="info-row" v-if="item.placeName">
              <text class="info-label">地点</text>
              <text class="info-val">{{ item.placeName }}</text>
            </view>
            <view class="info-row" v-if="item.placeCode">
              <text class="info-label">样地编号</text>
              <text class="info-val">{{ item.placeCode }}</text>
            </view>
            <view class="info-row">
              <text class="info-label">经纬度</text>
              <text class="info-val">{{ item.longitude || '--' }}, {{ item.latitude || '--' }}</text>
            </view>
            <view class="info-row">
              <text class="info-label">海拔</text>
              <text class="info-val">{{ item.altitude ? item.altitude + ' m' : '--' }}</text>
            </view>
            <view class="info-row" v-if="item.description">
              <text class="info-label">描述</text>
              <text class="info-val desc-val">{{ item.description }}</text>
            </view>
          </view>
          <view class="card-footer">
            <text class="footer-hint">点击进入 → 管理样方</text>
          </view>
        </view>
      </view>
    </scroll-view>

    <!-- 新建按钮 -->
    <view class="fab-btn" @click="openModal">
      <text class="fab-icon">＋</text>
      <text class="fab-text">新建样地</text>
    </view>

    <!-- 新建弹窗 -->
    <view class="modal-mask" v-if="showModal" @click.self="closeModal">
      <view class="modal-box">
        <view class="modal-header">
          <text class="modal-title">新建样地</text>
          <text class="modal-close" @click="closeModal">✕</text>
        </view>
        <view class="modal-body">
          <FieldStatus :work="work" :busy="savingDraft || submitting" photo :has-position="!!(form.longitude && form.latitude)" @save="saveDraft" />
          <view class="form-item">
            <text class="form-label">名称 *</text>
            <view class="input-wrap"><FieldInput v-model="form.name" placeholder="如：苍山冷杉人工林样地" /></view>
          </view>
          <view class="form-item">
            <text class="form-label">编码 *</text>
            <view class="input-wrap"><FieldInput v-model="form.code" placeholder="如：SITE-001" /></view>
          </view>
          <view class="form-item">
            <text class="form-label">地点名称</text>
            <view class="input-wrap"><FieldInput v-model="form.placeName" placeholder="如：东北林业大学实验林场" /></view>
          </view>
          <view class="form-item">
            <text class="form-label">样地编号</text>
            <view class="input-wrap"><FieldInput v-model="form.placeCode" placeholder="如：STUDY-SITE-001" /></view>
          </view>
          <view class="form-item">
            <text class="form-label">经度</text>
            <view class="gps-row">
              <view class="input-wrap flex-1"><FieldInput type="digit" v-model="form.longitude" placeholder="经度" /></view>
              <button class="gps-btn" @click="fetchGps">{{ locating ? '取消' : gpsInfo || gpsStatus ? '重定位' : '定位' }}</button>
            </view>
            <text v-if="gpsInfo" class="location-info">{{ gpsInfo }}</text>
          </view>
          <view class="form-item">
            <text class="form-label">纬度</text>
            <view class="input-wrap"><FieldInput type="digit" v-model="form.latitude" placeholder="纬度" /></view>
          </view>
          <view class="form-item">
            <text class="form-label">海拔 (m)</text>
            <view class="input-wrap"><FieldInput type="digit" v-model="form.altitude" placeholder="海拔高度" /></view>
          </view>
          <view class="form-item">
            <text class="form-label">描述</text>
            <view class="input-wrap textarea-wrap"><FieldInput multiline v-model="form.description" placeholder="样地环境描述" /></view>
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
import { optionalNumber } from '@/utils/field-number';
import FieldInput from '@/components/FieldInput.vue';
import FieldStatus from '@/components/FieldStatus.vue';
import { positionNote, reviewPosition, useFieldLocation } from '@/utils/field-location';
import { defineComponent, ref, computed, onMounted } from 'vue';
import { notifyReviewSaved, saveForReview } from '@/utils/offline';
import { accountScope } from '@/utils/account-scope';
import { useSurveyDraft } from '@/utils/survey-draft';
import { siteReferences } from '@/utils/offline-reference';

interface SiteItem {
  id: number;
  name: string;
  code: string;
  placeName?: string;
  placeCode?: string;
  longitude?: number;
  latitude?: number;
  altitude?: number;
  description?: string;
}

export default defineComponent({
  name: 'PlantSite',
  components: { FieldInput, FieldStatus },
  setup() {
    const loading = ref(false);
    const submitting = ref(false);
    const searchQuery = ref('');
    const showModal = ref(false);
    const list = ref<SiteItem[]>([]);

    const form = ref({
      name: '', code: '', placeName: '', placeCode: '',
      longitude: '', latitude: '', altitude: '', description: ''
    });

    const owner = accountScope();
    const page = getCurrentPages().slice(-1)[0] as any;
    const opts = page?.$page?.options || page?.options || {};
    const gps = useFieldLocation();

    const referenceDate = ref(0), referenceError = ref('');
    const draft = useSurveyDraft(owner, () => 'plant:site',
      () => '/pages/plant/site',
      () => '植物样地 · ' + (form.value.name || '未命名样地'),
      () => form.value, data => { form.value = data; showModal.value = true; });

    const filteredList = computed(() => {
      if (!searchQuery.value) return list.value;
      const q = searchQuery.value.toLowerCase();
      return list.value.filter(s =>
        (s.name && s.name.toLowerCase().includes(q)) || 
        (s.code && s.code.toLowerCase().includes(q))
      );
    });

    const fetchList = async () => {
      if (!owner || owner !== accountScope()) return;
      loading.value = true;
      try {
        const result = await siteReferences();
        list.value = result.data as typeof list.value;
        referenceDate.value = result.savedAt;
        referenceError.value = '';
      } catch (e: any) {
        referenceError.value = e?.message || '资料未加载，请检查网络';
      } finally {
        loading.value = false;
      }
    };

    const gpsInfo = computed(() => positionNote(form.value, draft.work.note.fixes?.point));
    const fetchGps = () => {
      const version = draft.work.generation;
      gps.locate(fix => {
        if (version !== draft.work.generation || !draft.work.ready) return;
        form.value.longitude = fix.longitude.toFixed(6);
        form.value.latitude = fix.latitude.toFixed(6);
        if (fix.altitude !== undefined) form.value.altitude = Math.round(fix.altitude).toString();
        draft.work.note.fixes = { ...draft.work.note.fixes, point: fix };
      }, form.value);
    };

    const closeModal = async () => {
      if (submitting.value || draft.saving.value) return;
      gps.cancel();
      if (await draft.closeForm()) showModal.value = false;
    };
    const openModal = async () => {
      if (showModal.value || submitting.value || !await draft.closeForm()) return;
      form.value = { name: '', code: '', placeName: '', placeCode: '', longitude: '', latitude: '', altitude: '', description: '' };
      await draft.initialize({ trial: opts.trial });
      showModal.value = true;
    };

    const handleCreate = async (local = false) => {
      if (submitting.value || draft.saving.value) return;
      if (draft.work.trial) return draft.save();
      if (gps.locating.value) { uni.showToast({ title: '请先完成或取消定位', icon: 'none' }); return; }
      if (!form.value.name || !form.value.code) {
        uni.showToast({ title: '名称和编码必填', icon: 'none' });
        return;
      }
      let coordinates;
      try {
        coordinates = {
          longitude: optionalNumber(form.value.longitude, 'longitude', '经度'),
          latitude: optionalNumber(form.value.latitude, 'latitude', '纬度'),
          altitude: optionalNumber(form.value.altitude, 'altitude', '海拔')
        };
      } catch (error: any) {
        uni.showToast({ title: error.message, icon: 'none' });
        return;
      }
      const payload = {
        name: form.value.name,
        code: form.value.code,
        placeName: form.value.placeName || undefined,
        placeCode: form.value.placeCode || undefined,
        ...coordinates,
        description: form.value.description || undefined
      };
      submitting.value = true;
      try {
        if (!await draft.beginSubmit(!local)) return;
        const offlineRecord = {
          module: 'plant' as const,
          apiType: 'monitor-site',
          title: `植物样地 · ${payload.name}`,
          subtitle: `${payload.code}${payload.placeName ? ` | ${payload.placeName}` : ''}`,
          payload: reviewPosition(payload, 'plant', draft.work.note.fixes)
        };
        notifyReviewSaved(await saveForReview(offlineRecord, owner, draft.clientRecordId.value, local, draft.files));
        if (await draft.finish() === false) return;
        showModal.value = false;
        if (opts.workId || opts.newForm) uni.navigateBack();
      } catch (e: any) {
        uni.showToast({ title: e?.message || '提交失败', icon: 'none' });
      } finally { submitting.value = false; }
    };

    const goToQuadrat = (item: SiteItem) => {
      uni.navigateTo({
        url: `/pages/plant/quadrat?siteId=${item.id}&siteName=${encodeURIComponent(item.name)}&siteCode=${encodeURIComponent(item.code)}`
      });
    };

    onMounted(async () => {
      if (owner) void fetchList();
      await draft.initialize(opts);
      if (opts.newForm || opts.workId) showModal.value = true;
    });

    return { formatFieldDate, gpsInfo, gpsStatus: gps.status, work: draft.work, closeModal, openModal, locating: gps.locating, referenceDate, referenceError, fetchList, draftAvailable: draft.available,
      savingDraft: draft.saving, saveDraft: draft.save, restoreDraft: draft.restore, loading, submitting, searchQuery, showModal, list, filteredList, form, fetchGps, handleCreate, goToQuadrat };
  }
});
</script>

<style scoped>
.location-info {display:block;padding:12rpx 0;color:#526b60;font-size:24rpx;line-height:1.5;}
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

.site-card { background: #fff; border-radius: 20rpx; margin-bottom: 20rpx; overflow: hidden; box-shadow: 0 4rpx 16rpx rgba(0,0,0,0.06); }
.card-header { display: flex; align-items: center; justify-content: space-between; padding: 24rpx 28rpx 12rpx; }
.card-title-row { flex: 1; }
.card-name { font-size: 30rpx; font-weight: 600; color: #1b5e20; display: block; }
.card-code { font-size: 22rpx; color: #888; margin-top: 4rpx; display: block; }
.card-arrow { font-size: 24rpx; color: #2e7d32; }
.card-body { padding: 0 28rpx 16rpx; }
.info-row { display: flex; margin-bottom: 8rpx; }
.info-label { font-size: 22rpx; color: #999; width: 120rpx; flex-shrink: 0; }
.info-val { font-size: 22rpx; color: #333; flex: 1; }
.desc-val { color: #666; }
.card-footer { border-top: 1px solid #f0f0f0; padding: 14rpx 28rpx; text-align: center; }
.footer-hint { font-size: 22rpx; color: #2e7d32; }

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
.textarea-wrap { min-height: 160rpx; }
.textarea-wrap textarea { width: 100%; font-size: 26rpx; background: transparent; border: none; min-height: 140rpx; }
.gps-row { display: flex; gap: 16rpx; align-items: center; }
.flex-1 { flex: 1; }
.gps-btn { background: #e8f5e9; color: #2e7d32; border: 1px solid #a5d6a7; border-radius: 12rpx; font-size: 24rpx; padding: 0 24rpx; height: 68rpx; line-height: 68rpx; white-space: nowrap; }
.modal-footer button { padding: 0 10rpx; min-width: 0; font-size: 26rpx; }
</style>
