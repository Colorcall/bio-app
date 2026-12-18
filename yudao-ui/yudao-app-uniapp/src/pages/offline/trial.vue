<template>
  <view class="trial-page" v-if="!auth.isLoggedIn">
    <view class="intro">
      <text class="heading">离线试采</text>
      <text>填写后自动存草稿。点“保存试采”后，可登录并将记录逐条导入自己的草稿。</text>
      <text class="warning">同一部手机的使用者都能查看未导入的试采。请勿填写敏感信息。</text>
    </view>
    <SurveyChooser />
    <DraftShelf ref="shelf" trial />
    <button class="back" @click="back">返回登录</button>
  </view>
</template>
<script setup lang="ts">
import { ref } from 'vue';
import { onShow } from '@dcloudio/uni-app';
import { useAuthStore } from '@/store/auth';
import SurveyChooser from '@/components/SurveyChooser.vue';
import DraftShelf from '@/components/DraftShelf.vue';
const auth = useAuthStore();
const shelf = ref<InstanceType<typeof DraftShelf>>();
const back = () => uni.reLaunch({ url: '/pages/login/login' });
onShow(() => {
  if (auth.isLoggedIn) {
    back();
    return;
  }
  void shelf.value?.refresh();
});
</script>
<style scoped>
.trial-page {
  min-height: 100vh;
  padding: 24rpx 26rpx calc(68rpx + env(safe-area-inset-bottom));
  box-sizing: border-box;
}
.intro {
  padding: 28rpx;
  background: #e8f3ec;
  border-radius: 20rpx;
  color: #2a5945;
  font-size: 26rpx;
  line-height: 1.65;
}
.heading,
.warning {
  display: block;
}
.heading {
  font-size: 34rpx;
  font-weight: 700;
  margin-bottom: 10rpx;
}
.warning {
  font-size: 23rpx;
  color: #815322;
  margin-top: 12rpx;
}
.back {
  margin-top: 24rpx;
  font-size: 27rpx;
  background: white;
  color: #225e49;
}
</style>
