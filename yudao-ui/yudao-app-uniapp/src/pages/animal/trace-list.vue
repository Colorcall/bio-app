<template>
  <view class="page-root">
    <!-- 顶部标题栏 -->
    <view class="top-bar" style="background-image: url('/static/images/trace_bg.png');">
      <view class="top-overlay"></view>
      <view class="top-content">
        <text class="top-title">🐾 动物痕迹</text>
        <text class="top-sub">记录红外相机触发、足迹、粪便等野生动物活动痕迹</text>
      </view>
    </view>

    <!-- 搜索 -->
    <view class="search-wrapper">
      <uni-icons type="search" size="20" color="#999"></uni-icons>
      <input type="text" v-model="searchQuery" placeholder="搜索物种/痕迹类型/地点" class="search-input" />
    </view>

    <!-- 痕迹列表 -->
    <scroll-view scroll-y class="list-scroll">
      <view v-if="filteredList.length === 0" class="empty-box">
        <text class="empty-icon">📭</text>
        <text class="empty-text">暂无动物痕迹记录，请点击下方按钮采集</text>
      </view>
      <view v-else>
        <view class="site-card" v-for="item in filteredList" :key="item.id">
          <view class="card-header">
            <view class="header-left">
              <text class="card-name">{{ item.species || '未知物种' }}</text>
              <text class="trace-badge" :class="'badge-' + item.traceType">{{ getTraceTypeName(item.traceType) }}</text>
            </view>
            <text class="card-code">{{ item.collectTime }}</text>
          </view>
          <view class="card-body">
            <view class="info-row">
              <text class="info-label">发现地点</text>
              <text class="info-val">{{ item.location }}</text>
            </view>
            <view class="info-row">
              <text class="info-label">痕迹描述</text>
              <text class="info-val desc-val">{{ item.description || '无' }}</text>
            </view>
          </view>
        </view>
      </view>
    </scroll-view>

    <!-- 悬浮创建按钮 -->
    <button class="fab-btn" hover-class="btn-hover" @click="goToRecord">
      <text class="fab-icon">+</text>
      <text class="fab-text">采集动物痕迹</text>
    </button>
  </view>
</template>

<script lang="ts">
import { defineComponent, ref, computed } from 'vue';

export default defineComponent({
  name: 'AnimalTraceList',
  setup() {
    const searchQuery = ref('');
    
    // 模拟的框架数据
    const list = ref([
      { id: 1, species: '东北虎', traceType: 'footprint', location: '1号样地北侧小路', collectTime: '2026-05-27 10:30', description: '清晰的新鲜梅花足印，宽约15cm' },
      { id: 2, species: '野猪', traceType: 'camera', location: '3号红外相机位点', collectTime: '2026-05-26 22:15', description: '夜间红外相机抓拍到成年野猪一头' },
      { id: 3, species: '未知', traceType: 'feces', location: '水源地附近', collectTime: '2026-05-26 09:00', description: '发现草食性动物粪便，疑似狍子' }
    ]);

    const getTraceTypeName = (type: string) => {
      const map: any = {
        'footprint': '👣 足迹',
        'feces': '💩 粪便',
        'nest': '🪹 巢穴',
        'camera': '📷 相机',
        'other': '❓ 其他'
      };
      return map[type] || '其他';
    };

    const filteredList = computed(() => {
      if (!searchQuery.value) return list.value;
      const q = searchQuery.value.toLowerCase();
      return list.value.filter(s => 
        (s.species && s.species.toLowerCase().includes(q)) || 
        (getTraceTypeName(s.traceType).includes(q)) ||
        (s.location && s.location.toLowerCase().includes(q))
      );
    });

    const goToRecord = () => {
      uni.navigateTo({ url: '/pages/animal/trace-record' });
    };

    return { searchQuery, filteredList, getTraceTypeName, goToRecord };
  }
});
</script>

<style scoped>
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
.empty-box { display: flex; flex-direction: column; align-items: center; padding: 120rpx 0; color: #999; }
.empty-icon { font-size: 80rpx; }
.empty-text { font-size: 26rpx; margin-top: 20rpx; }

.site-card { background: #fff; border-radius: 20rpx; margin-bottom: 20rpx; overflow: hidden; box-shadow: 0 4rpx 16rpx rgba(0,0,0,0.06); }
.card-header { display: flex; align-items: center; justify-content: space-between; padding: 24rpx 28rpx 12rpx; }
.header-left { display: flex; align-items: center; }
.card-name { font-size: 30rpx; font-weight: 800; color: #2c3e50; }
.trace-badge { font-size: 20rpx; padding: 4rpx 12rpx; border-radius: 8rpx; margin-left: 16rpx; font-weight: 600; }
.badge-footprint { background: #e3f2fd; color: #1565c0; }
.badge-camera { background: #ffebee; color: #c62828; }
.badge-feces { background: #efebe9; color: #4e342e; }
.badge-nest { background: #e8f5e9; color: #2e7d32; }
.badge-other { background: #f5f5f5; color: #616161; }

.card-code { font-size: 22rpx; color: #999; }
.card-body { padding: 10rpx 28rpx 24rpx; }
.info-row { display: flex; margin-bottom: 8rpx; }
.info-label { font-size: 22rpx; color: #888; width: 120rpx; flex-shrink: 0; }
.info-val { font-size: 22rpx; color: #333; flex: 1; line-height: 1.4; }
.desc-val { color: #666; }

.fab-btn { position: fixed; bottom: 60rpx; right: 32rpx; background: linear-gradient(135deg, #009688, #00796b); color: #fff; display: flex; align-items: center; padding: 20rpx 36rpx; border-radius: 60rpx; box-shadow: 0 8rpx 24rpx rgba(0, 150, 136, 0.35); z-index: 99; border: none; }
.fab-icon { font-size: 36rpx; margin-right: 10rpx; }
.fab-text { font-size: 28rpx; font-weight: 600; }
</style>
