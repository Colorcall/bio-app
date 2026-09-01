<template>
  <view class="page-root">
    <view class="top-bar" style="background-image: url('/static/images/trace_bg.png');">
      <view class="top-overlay"></view>
      <view class="top-content">
        <text class="top-title">🐾 新增痕迹记录</text>
        <text class="top-sub">填写动物痕迹详情</text>
      </view>
    </view>

    <scroll-view scroll-y class="form-scroll">
      <view class="form-container glass-card">
        
        <view class="form-item">
          <text class="form-label">痕迹类型 *</text>
          <view class="radio-group">
            <view class="radio-item" :class="{'active': form.traceType === 'footprint'}" @click="form.traceType = 'footprint'">👣 足迹</view>
            <view class="radio-item" :class="{'active': form.traceType === 'camera'}" @click="form.traceType = 'camera'">📷 相机</view>
            <view class="radio-item" :class="{'active': form.traceType === 'feces'}" @click="form.traceType = 'feces'">💩 粪便</view>
            <view class="radio-item" :class="{'active': form.traceType === 'nest'}" @click="form.traceType = 'nest'">🪹 巢穴</view>
          </view>
        </view>

        <view class="form-item">
          <text class="form-label">疑似物种 (选填)</text>
          <view class="input-wrap">
            <input v-model="form.species" placeholder="如果能判断物种请填写" />
          </view>
        </view>

        <view class="form-item">
          <text class="form-label">GPS 定位 *</text>
          <view class="gps-row">
            <view class="input-wrap flex-1">
              <input v-model="form.location" placeholder="经纬度或地点名称" />
            </view>
            <button class="gps-btn" @click="fetchGps">🛰 定位</button>
          </view>
        </view>

        <view class="form-item">
          <text class="form-label">痕迹描述</text>
          <view class="input-wrap textarea-wrap">
            <textarea v-model="form.description" placeholder="描述痕迹的新鲜程度、大小、数量等特征" />
          </view>
        </view>

        <button class="btn-submit" @click="handleSubmit">保存记录</button>
      </view>
    </scroll-view>
  </view>
</template>

<script lang="ts">
import { defineComponent, ref } from 'vue';

export default defineComponent({
  name: 'AnimalTraceRecord',
  setup() {
    const form = ref({
      traceType: 'footprint',
      species: '',
      location: '',
      description: ''
    });

    const fetchGps = () => {
      uni.showLoading({ title: '定位中' });
      setTimeout(() => {
        uni.hideLoading();
        form.value.location = '126.632, 45.722 (GPS获取)';
        uni.showToast({ title: '定位成功', icon: 'success' });
      }, 800);
    };

    const handleSubmit = () => {
      if (!form.value.location) {
        uni.showToast({ title: '请获取GPS定位', icon: 'none' });
        return;
      }
      uni.showLoading({ title: '保存中' });
      setTimeout(() => {
        uni.hideLoading();
        uni.showToast({ title: '保存成功', icon: 'success' });
        setTimeout(() => {
          uni.navigateBack();
        }, 1000);
      }, 600);
    };

    return { form, fetchGps, handleSubmit };
  }
});
</script>

<style scoped>
.page-root { display: flex; flex-direction: column; height: 100vh; background: #f7fbfa; }

.top-bar { 
  position: relative;
  height: 240rpx;
  background-size: cover;
  background-position: center;
  border-radius: 0 0 48rpx 48rpx;
}
.top-overlay {
  position: absolute;
  top: 0; left: 0; right: 0; bottom: 0;
  background: linear-gradient(to bottom, rgba(0,0,0,0.1) 0%, rgba(0,0,0,0.6) 100%);
  z-index: 1;
}
.top-content { position: relative; z-index: 2; padding: 40rpx 40rpx 0; }
.top-title { font-size: 40rpx; font-weight: 800; color: #fff; display: block; text-shadow: 0 2rpx 8rpx rgba(0,0,0,0.2); }
.top-sub { font-size: 24rpx; color: rgba(255,255,255,0.9); margin-top: 10rpx; display: block; }

.form-scroll { flex: 1; padding: 40rpx 24rpx; }
.form-container { background: #fff; border-radius: 32rpx; padding: 40rpx 32rpx; box-shadow: 0 8rpx 24rpx rgba(0,0,0,0.04); margin-bottom: 60rpx; }

.form-item { margin-bottom: 36rpx; }
.form-label { font-size: 26rpx; font-weight: 700; color: #2c3e50; margin-bottom: 16rpx; display: block; }

.input-wrap { background: #f8f9fa; border-radius: 16rpx; padding: 20rpx 24rpx; border: 1px solid #eef2f5; }
.input-wrap input { font-size: 28rpx; color: #333; width: 100%; }
.textarea-wrap { padding: 24rpx; }
.textarea-wrap textarea { font-size: 28rpx; color: #333; width: 100%; height: 160rpx; }

.radio-group { display: flex; flex-wrap: wrap; gap: 20rpx; }
.radio-item { background: #f0f2f5; color: #555; padding: 12rpx 24rpx; border-radius: 100rpx; font-size: 26rpx; border: 1px solid transparent; transition: all 0.2s; }
.radio-item.active { background: #e0f2f1; color: #00796b; border-color: #009688; font-weight: 600; box-shadow: 0 4rpx 12rpx rgba(0, 150, 136, 0.15); }

.gps-row { display: flex; align-items: center; }
.flex-1 { flex: 1; margin-right: 20rpx; }
.gps-btn { background: #009688; color: #fff; font-size: 24rpx; padding: 0 30rpx; height: 76rpx; line-height: 76rpx; border-radius: 16rpx; font-weight: 600; box-shadow: 0 4rpx 12rpx rgba(0,150,136,0.3); }

.btn-submit { background: linear-gradient(135deg, #009688, #00796b); color: #fff; border-radius: 20rpx; font-size: 32rpx; font-weight: 700; padding: 12rpx 0; margin-top: 60rpx; box-shadow: 0 10rpx 24rpx rgba(0, 150, 136, 0.3); border: none; }
</style>
