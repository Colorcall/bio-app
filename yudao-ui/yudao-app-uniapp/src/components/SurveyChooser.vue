<template>
  <view class="survey">
    <view class="tabs">
      <button
        v-for="(name, i) in groups"
        :key="name"
        class="tab"
        :class="{ chosen: section === i }"
        @click="section = i"
      >
        {{ name }}
      </button>
    </view>
    <view v-for="block in catalog[section]" :key="block.name" class="survey-block">
      <text class="survey-name">{{ block.name }}</text>
      <view class="choices">
        <button v-for="choice in block.choices" :key="choice.url" class="entry" @click="openSurvey(choice.url)">
          {{ choice.label }}
        </button>
      </view>
    </view>
    <text class="tip">{{
      section === 1
        ? '可以先填物种和拍照，登录后再选正式样地或样方。'
        : section === 0
          ? '涉及已有鸟巢或监测站时，登录后再关联正式档案。'
          : '现场照片和表单外的定位作为本机补充资料保存。'
    }}</text>
  </view>
</template>
<script setup lang="ts">
import { ref } from 'vue';
import { groups, catalog, openSurvey } from '@/utils/field-catalog';
const section = ref(0);
</script>
<style scoped>
.survey {
  margin: 22rpx 0 12rpx;
  padding: 22rpx;
  border: 1px solid #d7e8df;
  background: #fff;
  border-radius: 20rpx;
}
.tabs {
  display: flex;
  background: #edf4f1;
  padding: 6rpx;
  border-radius: 16rpx;
  gap: 6rpx;
}
.tab,
.entry {
  margin: 0;
  box-sizing: border-box;
  font-size: 26rpx;
  letter-spacing: 0;
  color: #305d4e;
  border: 0;
}
.tab {
  flex: 1;
  background: transparent;
  line-height: 72rpx;
  border-radius: 13rpx;
  font-weight: 600;
  padding: 0;
}
.tab.chosen {
  background: #1b6548;
  color: white;
  box-shadow: 0 4rpx 10rpx #17443117;
}
.tab:after,
.entry:after {
  border: none;
}
.survey-block {
  margin-top: 22rpx;
}
.survey-name {
  display: block;
  font-size: 26rpx;
  color: #1d392e;
  font-weight: 650;
  margin-bottom: 10rpx;
}
.choices {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12rpx;
}
.entry {
  padding: 18rpx 10rpx;
  background: #f1f7f4;
  line-height: 1.4;
  border-radius: 12rpx;
  min-height: 78rpx;
  display: flex;
  align-items: center;
  justify-content: center;
}
.entry:active {
  background: #deefe5;
}
.tip {
  display: block;
  color: #647971;
  font-size: 23rpx;
  line-height: 1.6;
  margin-top: 22rpx;
}
</style>
