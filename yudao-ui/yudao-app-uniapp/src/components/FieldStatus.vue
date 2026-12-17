<template>
  <view class="field-safe" :class="{ warn: work.failed }">
    <view class="summary">
      <view class="text">
        <text class="kicker"
          >{{ work.trial ? '离线试采 · 仅本机' : work.imported ? '已导入试采' : '本机草稿' }} ·
          {{ connected ? '网络已连接' : '离线可填写' }}</text
        >
        <text class="detail">{{ work.status }}</text>
      </view>
      <button class="act" :disabled="!work.ready || busy || locating" @click="$emit('save')">
        {{ work.trial ? '保存试采' : '存草稿' }}
      </button>
    </view>
    <text v-if="work.missingMedia" class="detail missing">原附件已缺失。文字仍在，请重新拍摄或选择附件。</text>
    <text v-if="work.review" class="detail">请核对“我的数据提交”和同步中心，勿重复提交。</text>
    <text v-if="work.restored && hasPosition" class="detail">草稿中已有坐标，请在原采集点核对。</text>
    <view v-if="photo || location || reference" class="extras">
      <FieldInput v-if="reference" class="reference" v-model="work.note.reference" :placeholder="reference" />
      <view class="tools">
        <button v-if="photo" :disabled="busy || !work.ready" class="act" @click="choose">
          {{ work.note.photo ? '重拍现场照片' : '拍照 / 传图' }}
        </button>
        <button v-if="location" :disabled="busy || !work.ready" class="act" @click="getFix">
          {{ locating ? '取消定位' : status || work.note.longitude ? '重新定位' : '现场定位' }}
        </button>
      </view>
      <image v-if="work.note.photo" class="photo" :src="work.note.photo" mode="aspectFit" @click="preview" />
      <text v-if="work.note.longitude" class="detail"
        >补充坐标 {{ work.note.longitude }}，{{ work.note.latitude
        }}</text
      >
      <text v-if="work.note.longitude" class="detail">{{ positionNote(work.note, work.note.fixes?.supplement) }}</text>
      <text v-if="status && status !== positionNote(work.note, work.note.fixes?.supplement)" class="detail">{{ status }}</text>
      <text class="detail">本栏为本机补充资料，不随正式表单上传。</text>
    </view>
  </view>
</template>
<script setup lang="ts">
import FieldInput from '@/components/FieldInput.vue';
import { useNetworkStatus } from '@/utils/reconnect';
import { positionNote, useFieldLocation } from '@/utils/field-location';
import type { useSurveyDraft } from '@/utils/survey-draft';
const props = defineProps<{
  work: ReturnType<typeof useSurveyDraft>['work'];
  busy?: boolean;
  photo?: boolean;
  location?: boolean;
  reference?: string;
  hasPosition?: boolean;
}>();
defineEmits<{ (event: 'save'): void }>();
const connected = useNetworkStatus();
const { locate, status, locating } = useFieldLocation();
function choose() {
  const version = props.work.generation;
  uni.chooseImage({
    count: 1,
    sizeType: ['compressed'],
    sourceType: ['camera', 'album'],
    success: (res) => {
      if (version === props.work.generation && props.work.ready && res.tempFilePaths[0]) {
        props.work.note.photo = res.tempFilePaths[0];
      }
    },
    fail: (error) => {
      if (!error.errMsg?.includes('cancel'))
        uni.showToast({ title: '未取到照片，请检查相机权限', icon: 'none' });
    }
  });
}
function preview() {
  if (props.work.note.photo) uni.previewImage({ urls: [props.work.note.photo] });
}
function getFix() {
  const version = props.work.generation;
  locate((fix) => {
    if (version !== props.work.generation || !props.work.ready) return;
    props.work.note.longitude = fix.longitude.toFixed(6);
    props.work.note.latitude = fix.latitude.toFixed(6);
    props.work.note.accuracy = fix.accuracy ? Math.ceil(fix.accuracy) : undefined;
    props.work.note.fixes = { ...props.work.note.fixes, supplement: fix };
  }, props.work.note);
}
</script>
<style scoped>
.detail.missing { color: #a4461b; font-weight: 600; }
.field-safe {
  margin: 18rpx 0 24rpx;
  padding: 22rpx;
  border-radius: 18rpx;
  border: 1px solid #c9e2d2;
  background: #ebf5ef;
  color: #21513c;
  line-height: 1.5;
  text-align: left;
}
.warn {
  background: #fff1df;
  color: #834628;
  border-color: #e6bb80;
}
.text {
  flex: 1;
  min-width: 0;
}
.kicker,
.detail {
  display: block;
  overflow-wrap: anywhere;
}
.kicker {
  font-weight: 650;
  font-size: 25rpx;
}
.detail {
  font-size: 23rpx;
  margin-top: 8rpx;
}
.summary,
.tools {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 14rpx;
}
.extras {
  border-top: 1px solid #c5dfd0;
  margin-top: 16rpx;
  padding-top: 16rpx;
}
.act {
  margin: 0;
  color: #1b6043;
  padding: 0 18rpx;
  line-height: 60rpx;
  background: white;
  font-size: 24rpx;
  border-radius: 12rpx;
}
.photo {
  margin-top: 12rpx;
  width: 180rpx;
  height: 144rpx;
  border-radius: 10rpx;
}
.reference {
  font-size: 26rpx;
  background: white;
  margin-bottom: 14rpx;
  padding: 0 14rpx;
  height: 68rpx;
}
</style>
