<template>
  <scroll-view scroll-y class="page">
    <view class="hero" :style="{ background: `linear-gradient(135deg, ${config.color}, ${config.color}bb)` }">
      <text class="hero-icon">{{ config.icon }}</text>
      <view class="hero-meta">
        <text class="hero-title">{{ isEdit ? '编辑' : '新增' }}{{ config.title }}</text>
        <text class="hero-desc">数据字段与管理端保持一致</text>
      </view>
    </view>

    <view class="form-card">
      <view v-for="field in config.fields" :key="field.key" class="form-item" :class="{ hidden: field.type === 'location' && kind !== 'station' }">
        <text class="label">{{ field.label }}<text v-if="field.required" class="required"> *</text></text>

        <input
          v-if="field.type === 'input' || field.type === 'number'"
          v-model="form[field.key]"
          class="input"
          :type="field.type === 'number' ? 'digit' : 'text'"
          :placeholder="field.placeholder || `请输入${field.label}`"
        />
        <textarea
          v-else-if="field.type === 'textarea'"
          v-model="form[field.key]"
          class="textarea"
          :placeholder="field.placeholder || `请输入${field.label}`"
        />
        <picker v-else-if="field.type === 'date'" mode="date" :value="dateValue(form[field.key])" @change="setDate(field.key, $event)">
          <view class="input picker">{{ dateValue(form[field.key]) || `请选择${field.label}` }}<uni-icons type="calendar" size="17" color="#82918a" /></view>
        </picker>
        <picker v-else-if="field.type === 'select'" :range="field.options || []" range-key="label" :value="selectIndex(field)" @change="setSelect(field, $event)">
          <view class="input picker">{{ selectLabel(field) || `请选择${field.label}` }}<uni-icons type="down" size="16" color="#82918a" /></view>
        </picker>
        <view v-else-if="field.type === 'location'" class="location-button" @click="locate">
          <uni-icons type="location-filled" size="18" color="#2e7d32" />
          <text>{{ locating ? '正在定位...' : '获取当前位置并填写经纬度' }}</text>
        </view>
      </view>
    </view>

    <view class="submit-wrap">
      <view class="draft-actions">
        <button size="mini" :disabled="submitting || completed || savingDraft" @click="saveDraft">保存草稿</button>
        <button v-if="draftAvailable" size="mini" :disabled="submitting || savingDraft" @click="restoreDraft">继续填写</button>
      </view>
      <button class="submit" :style="{ backgroundColor: config.color }" :loading="submitting" :disabled="submitting || completed || savingDraft" @click="submit">
        {{ isEdit ? '保存修改' : '提交数据' }}
      </button>
      <text v-if="!isEdit" class="offline-tip">无网络时将安全保存到本机，联网后可在首页同步。</text>
    </view>
  </scroll-view>
</template>

<script lang="ts">
import { computed, defineComponent, onMounted, reactive, ref } from 'vue';
import { environmentApi, type EnvironmentKind } from '@/api/environment';
import { checkOnline, notifyReviewSaved, saveForReview } from '@/utils/offline';
import { accountScope, assertAccountScope } from '@/utils/account-scope';
import { useSurveyDraft } from '@/utils/survey-draft';
import { environmentConfigs, isEnvironmentKind, type EnvironmentField } from './form-config';

export default defineComponent({
  name: 'EnvironmentRecord',
  setup() {
    const kind = ref<EnvironmentKind>('meteorology');
    const recordId = ref<number | null>(null);
    const isEdit = computed(() => !!recordId.value);
    const form = reactive<Record<string, any>>({});
    const submitting = ref(false);
    const locating = ref(false);
    const completed = ref(false);
    const owner = accountScope();
    const config = computed(() => environmentConfigs[kind.value]);
    const draft = useSurveyDraft(owner, () => `environment:${kind.value}:${recordId.value || 'new'}`,
      () => `/pages/environment/record?type=${kind.value}${recordId.value ? '&id=' + recordId.value : ''}`,
      () => config.value.title, () => ({ ...form }), data => Object.assign(form, data));

    const today = () => {
      const d = new Date();
      const pad = (n: number) => String(n).padStart(2, '0');
      return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
    };

    const initializeForm = () => {
      Object.keys(form).forEach((key) => delete form[key]);
      config.value.fields.forEach((field) => { form[field.key] = ''; });
      if (kind.value === 'station') {
        form.status = 1;
        form.usageDate = today();
      } else {
        form.recordDate = today();
      }
    };

    const dateValue = (value: any) => value ? String(value).substring(0, 10) : '';
    const setDate = (key: string, event: any) => { form[key] = event.detail.value; };
    const selectIndex = (field: EnvironmentField) => Math.max(0, (field.options || []).findIndex((item) => String(item.value) === String(form[field.key])));
    const selectLabel = (field: EnvironmentField) => (field.options || []).find((item) => String(item.value) === String(form[field.key]))?.label || '';
    const setSelect = (field: EnvironmentField, event: any) => {
      const item = (field.options || [])[Number(event.detail.value)];
      if (item) form[field.key] = item.value;
    };

    const locate = () => {
      locating.value = true;
      uni.getLocation({
        type: 'wgs84',
        success: (res: any) => {
          form.longitude = Number(res.longitude).toFixed(6);
          form.latitude = Number(res.latitude).toFixed(6);
          uni.showToast({ title: '定位成功', icon: 'success' });
        },
        fail: () => uni.showToast({ title: '定位失败，请检查权限', icon: 'none' }),
        complete: () => { locating.value = false; }
      });
    };

    const loadRecord = async () => {
      if (!recordId.value) return;
      uni.showLoading({ title: '加载中...' });
      try {
        const data: any = await environmentApi.get(kind.value, recordId.value);
        Object.assign(form, data || {});
      } finally {
        uni.hideLoading();
      }
    };

    const buildPayload = () => {
      const payload: Record<string, any> = {};
      config.value.fields.forEach((field) => {
        if (field.type === 'location') return;
        const value = form[field.key];
        if (value === '' || value === null || value === undefined) return;
        payload[field.key] = field.type === 'number' ? Number(value) : value;
      });
      if (kind.value !== 'station' && payload.recordDate) payload.recordDate = `${dateValue(payload.recordDate)} 00:00:00`;
      if (recordId.value) payload.id = recordId.value;
      return payload;
    };

    const validate = () => {
      const missing = config.value.fields.find((field) => field.required && (form[field.key] === '' || form[field.key] === null || form[field.key] === undefined));
      if (missing) {
        uni.showToast({ title: `请填写${missing.label}`, icon: 'none' });
        return false;
      }
      if (kind.value === 'water-quality') {
        const metrics = config.value.fields.filter((field) => field.type === 'number').map((field) => field.key);
        if (!metrics.some((key) => form[key] !== '' && form[key] !== null && form[key] !== undefined)) {
          uni.showToast({ title: '请至少填写一个水质指标', icon: 'none' });
          return false;
        }
      }
      return true;
    };

    const submit = async () => {
      if (submitting.value || completed.value || draft.saving.value || !validate()) return;
      const payload = buildPayload();
      submitting.value = true;
      try {
        assertAccountScope(owner);
        if (isEdit.value) {
          if (!await checkOnline()) throw new Error('修改已有数据需要联网');
          assertAccountScope(owner);
          await environmentApi.update(kind.value, payload);
          uni.showToast({ title: '修改成功', icon: 'success' });
        } else {
          notifyReviewSaved(await saveForReview({
            module: 'environment', apiType: kind.value, title: config.value.title,
            subtitle: payload.stationName || payload.name || dateValue(payload.recordDate || payload.usageDate),
            payload
          }, owner, draft.clientRecordId.value));
        }
        draft.clearUsedDraft();
        completed.value = true;
        setTimeout(() => uni.navigateBack(), 1000);
      } catch (e: any) {
        uni.showModal({ title: '尚未保存，请勿关闭表单', content: e?.message || '请检查本机存储空间', showCancel: false });
      } finally {
        submitting.value = false;
      }
    };

    onMounted(async () => {
      const pages = getCurrentPages();
      const page = pages[pages.length - 1] as any;
      const options = page?.$page?.options || page?.options || {};
      const routeKind = String(options.type || '');
      if (isEnvironmentKind(routeKind)) kind.value = routeKind;
      recordId.value = options.id ? Number(options.id) : null;
      initializeForm();
      uni.setNavigationBarTitle({ title: `${isEdit.value ? '编辑' : '新增'}${config.value.title}` });
      try { await loadRecord(); } finally { draft.initialize(options.resume === '1'); }
    });

    return {
      kind, config, form, isEdit, submitting, locating, completed,
      draftAvailable: draft.available, savingDraft: draft.saving, saveDraft: draft.save, restoreDraft: draft.restore,
      dateValue, setDate, selectIndex, selectLabel, setSelect, locate, submit
    };
  }
});
</script>

<style scoped>
.draft-actions { display: flex; justify-content: flex-end; gap: 12rpx; margin-bottom: 14rpx; }
.draft-actions button { margin: 0; color: #286142; }

.page { min-height: 100vh; background: #f4f8f6; }
.hero { margin: 24rpx; padding: 34rpx; border-radius: 26rpx; display: flex; align-items: center; color: #fff; box-shadow: 0 10rpx 28rpx rgba(36, 74, 55, 0.16); }
.hero-icon { font-size: 58rpx; }
.hero-meta { margin-left: 24rpx; display: flex; flex-direction: column; }
.hero-title { font-size: 36rpx; font-weight: 800; }
.hero-desc { margin-top: 8rpx; font-size: 22rpx; opacity: .86; }
.form-card { margin: 0 24rpx; padding: 28rpx; background: #fff; border-radius: 24rpx; }
.form-item { margin-bottom: 28rpx; }
.form-item:last-child { margin-bottom: 0; }
.form-item.hidden { display: none; }
.label { display: block; margin-bottom: 12rpx; color: #35483f; font-size: 25rpx; font-weight: 700; }
.required { color: #e53935; }
.input, .textarea { width: 100%; box-sizing: border-box; background: #f6f8f7; border: 1rpx solid #e2e9e5; border-radius: 15rpx; color: #2f4037; font-size: 26rpx; }
.input { height: 82rpx; padding: 0 22rpx; }
.textarea { height: 160rpx; padding: 20rpx 22rpx; }
.picker { display: flex; align-items: center; justify-content: space-between; line-height: 82rpx; }
.location-button { height: 82rpx; display: flex; align-items: center; justify-content: center; gap: 10rpx; border: 1rpx dashed #71a984; border-radius: 15rpx; background: #edf8f0; color: #2e7d32; font-size: 25rpx; font-weight: 700; }
.submit-wrap { padding: 34rpx 24rpx 80rpx; }
.submit { height: 94rpx; line-height: 94rpx; border: none; border-radius: 24rpx; color: #fff; font-size: 30rpx; font-weight: 800; box-shadow: 0 9rpx 24rpx rgba(35, 83, 58, .2); }
.offline-tip { display: block; margin-top: 18rpx; text-align: center; color: #849189; font-size: 21rpx; }
</style>
