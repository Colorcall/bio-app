<template>
  <view class="app-shell">
    
    <!-- ========================================== -->
    <!-- 页面一：【监测调查】 (tab === 'survey') -->
    <!-- ========================================== -->
    <scroll-view scroll-y class="scroll-container" v-if="currentTab === 'survey'">
      <FieldSurveyHub />
    </scroll-view>
    <scroll-view scroll-y class="scroll-container" v-else-if="currentTab === 'home'">
      <FieldOverview :tenant-name="selectedTenantName" :nickname="userInfo?.nickname"
        :online="isOnline" :offline-count="offlineCount" :offline-queue="offlineQueue"
        :syncing="syncing" :refresh-key="overviewVersion" @tab="switchTab" @sync="handleSync" />
    </scroll-view>
    <!-- 页面三：【个人中心】 (tab === 'my') -->
    <!-- ========================================== -->
    <view class="page-body" v-else-if="currentTab === 'my'">
      <view class="profile-page">
        <!-- 个人背景 Banner -->
        <view class="profile-banner" style="background-image: url('/static/images/tree_bg.png');">
          <view class="profile-overlay"></view>
          <view class="user-profile-card glass-card">
            <view class="user-avatar-placeholder">🧑‍🌾</view>
            <view class="user-profile-meta">
              <text class="user-nickname">{{ userInfo?.nickname || '监测调查员' }}</text>
              <text class="user-role-tag">生态监测调查员</text>
              <text class="user-institution">🏢 {{ selectedTenantName }}</text>
            </view>
          </view>
        </view>

        <!-- 设置功能列表 -->
        <view class="menu-group card-panel">
          <view class="menu-row" hover-class="btn-hover" @click="openOfflineRecords">
            <view class="row-left"><uni-icons class="row-icon" type="download" size="20" color="#2e7d32" /><text class="row-text">同步中心（待同步 {{ offlineCount }} 条）</text></view>
            <uni-icons class="row-arrow" type="right" size="16" color="#cbd5e1" />
          </view>
          <view class="menu-row" hover-class="btn-hover" @click="openMySubmissions">
            <view class="row-left"><uni-icons class="row-icon" type="cloud-upload-filled" size="20" color="#2e7d32" /><text class="row-text">我的数据提交</text></view>
            <uni-icons class="row-arrow" type="right" size="16" color="#cbd5e1" />
          </view>
          <view class="menu-row" hover-class="btn-hover" @click="openGisMap">
            <view class="row-left"><uni-icons class="row-icon" type="map-filled" size="20" color="#2e7d32" /><text class="row-text">GIS 地图</text></view>
            <uni-icons class="row-arrow" type="right" size="16" color="#cbd5e1" />
          </view>
          <view class="menu-row" hover-class="btn-hover" @click="switchTab('species')">
            <view class="row-left"><uni-icons class="row-icon" type="paperplane-filled" size="20" color="#2e7d32" /><text class="row-text">生态物种词典</text></view>
            <uni-icons class="row-arrow" type="right" size="16" color="#cbd5e1" />
          </view>
          <view class="menu-row" hover-class="btn-hover" @click="clearLocalCache">
            <view class="row-left"><uni-icons class="row-icon" type="trash-filled" size="20" color="#2e7d32" /><text class="row-text">清理本地缓存</text></view>
            <uni-icons class="row-arrow" type="right" size="16" color="#cbd5e1" />
          </view>
        </view>

        <view class="menu-group card-panel">
          <view class="menu-row" hover-class="btn-hover">
            <view class="row-left"><uni-icons class="row-icon" type="info-filled" size="20" color="#2e7d32" /><text class="row-text">关于监测平台</text></view>
            <uni-icons class="row-arrow" type="right" size="16" color="#cbd5e1" />
          </view>
        </view>

        <!-- 退出按钮 -->
        <button class="logout-btn-premium" hover-class="btn-hover" @click="handleLogout">
          退出当前账号
        </button>

        <view class="bottom-placeholder"></view>
      </view>
    </view>

    <!-- ========================================== -->
    <!-- 页面：【物种】 (tab === 'species') 动植物名录 -->
    <!-- ========================================== -->
    <view class="page-body" v-else-if="currentTab === 'species'">
      <SpeciesLibrary />
    </view>

    <!-- ========================================== -->
    <!-- 页面：【地图】 (tab === 'map') 占位 -->
    <!-- ========================================== -->
    <view class="page-body" v-else-if="currentTab === 'map'">
      <view class="placeholder-page">
        <uni-icons type="map-filled" size="64" color="#2e7d32" />
        <text class="placeholder-title">野外 GIS 地图</text>
        <text class="placeholder-hint">查看当前位置和空间图层，探索野外调查区域</text>
        <view class="map-shortcuts">
          <view @click="openGisMap('locate')"><uni-icons type="location" size="26" color="#2e7d32" /><text>用户定位</text></view>
          <view @click="openGisMap('layers')"><uni-icons type="list" size="26" color="#2e7d32" /><text>图层管理</text></view>
          <!-- #ifdef H5 -->
          <view @click="openGisMap('import')"><uni-icons type="upload" size="26" color="#2e7d32" /><text>导入 SHP/KML</text></view>
          <!-- #endif -->
        </view>
        <view class="enter-btn" @click="openGisMap()">进入地图</view>
        <!-- #ifdef H5 -->
        <text class="placeholder-hint">支持 SHP.zip 和 KML，导入后独立显示点、线、面。</text>
        <!-- #endif -->
      </view>
    </view>

    <!-- ========================================== -->
    <!-- 🛠️ 底部手写高保真浮动毛玻璃 Tabbar（5 Tab） -->
    <!-- ========================================== -->
    <view class="glass-tabbar">
      <!-- 首页 -->
      <view class="tab-item" :class="{ 'is-active': currentTab === 'home' }" @click="switchTab('home')">
        <uni-icons class="tab-icon" type="home-filled" size="24" :color="currentTab === 'home' ? '#2e7d32' : '#9aa0a6'" />
        <text class="tab-text">首页</text>
        <view class="active-dot"></view>
      </view>

      <!-- 物种 -->
      <view class="tab-item" :class="{ 'is-active': currentTab === 'species' }" @click="switchTab('species')">
        <uni-icons class="tab-icon" type="paperplane-filled" size="24" :color="currentTab === 'species' ? '#2e7d32' : '#9aa0a6'" />
        <text class="tab-text">物种</text>
        <view class="active-dot"></view>
      </view>

      <!-- 调查 -->
      <view class="tab-item" :class="{ 'is-active': currentTab === 'survey' }" @click="switchTab('survey')">
        <uni-icons class="tab-icon" type="compose" size="24" :color="currentTab === 'survey' ? '#2e7d32' : '#9aa0a6'" />
        <text class="tab-text">调查</text>
        <view class="active-dot"></view>
      </view>

      <!-- 地图 -->
      <view class="tab-item" :class="{ 'is-active': currentTab === 'map' }" @click="switchTab('map')">
        <uni-icons class="tab-icon" type="map-filled" size="24" :color="currentTab === 'map' ? '#2e7d32' : '#9aa0a6'" />
        <text class="tab-text">地图</text>
        <view class="active-dot"></view>
      </view>

      <!-- 我的 -->
      <view class="tab-item" :class="{ 'is-active': currentTab === 'my' }" @click="switchTab('my')">
        <uni-icons class="tab-icon" type="person-filled" size="24" :color="currentTab === 'my' ? '#2e7d32' : '#9aa0a6'" />
        <text class="tab-text">我的</text>
        <view class="active-dot"></view>
      </view>
    </view>

  </view>
</template>

<script lang="ts">
import { defineComponent, ref, computed, onMounted } from 'vue';
import { onShow } from '@dcloudio/uni-app';
import { useAuthStore } from '@/store/auth';
import { getOfflineCount, getOfflineRecords, clearOfflineRecords, OfflineRecord } from '@/utils/offline';
import SpeciesLibrary from '@/components/SpeciesLibrary.vue';
import FieldOverview from '@/components/FieldOverview.vue';
import FieldSurveyHub from '@/components/FieldSurveyHub.vue';

export default defineComponent({
  name: 'Index',
  components: { SpeciesLibrary, FieldOverview, FieldSurveyHub },
  setup() {
    const authStore = useAuthStore();
    // 底部 5 Tab：首页 / 物种 / 调查 / 地图 / 我的
    const currentTab = ref<'home' | 'species' | 'survey' | 'map' | 'my'>('home');
    const isOnline = ref(true);
    const offlineCount = ref(0); // 本地待同步离线数据条数（真实来自离线存储）
    const offlineQueue = ref<OfflineRecord[]>([]); // 待同步队列明细
    const syncing = ref(false);
    const overviewVersion = ref(0);

    // 模块对应的图标与配色（用于待同步队列展示）
    const moduleIcon = (rec: OfflineRecord) => {
      if (rec.module === 'animal') {
        const icons: Record<string, string> = {
          bird: '🦅', mammal: '🐅', fish: '🐟', amphibian: '🐸', reptile: '🦎',
          nest: '🪺', 'nest-record': '🪺', 'epidemic-record': '🛡️'
        };
        return icons[rec.apiType] || '🐾';
      }
      if (rec.module === 'environment') {
        const icons: Record<string, string> = { meteorology: '🌦️', hydrology: '🌊', 'water-quality': '💧', station: '📡' };
        return icons[rec.apiType] || '🌍';
      }
      return '🌲';
    };

    // 从离线存储刷新计数与队列
    const refreshOffline = async () => {
      try {
        offlineCount.value = await getOfflineCount();
        offlineQueue.value = await getOfflineRecords();
        overviewVersion.value++;
      } catch (e) {
        console.log('读取离线数据失败', e);
      }
    };

    const formatQueueTime = (ts: number) => {
      const d = new Date(ts);
      const p = (n: number) => (n < 10 ? '0' + n : '' + n);
      return `${p(d.getMonth() + 1)}-${p(d.getDate())} ${p(d.getHours())}:${p(d.getMinutes())}`;
    };

    const userInfo = computed(() => authStore.userInfo);

    const selectedTenantName = computed(() => {
      const activeTenant = authStore.tenants.find(t => t.id === authStore.tenantId);
      return activeTenant ? activeTenant.name : '当前调查机构';
    });

    onMounted(() => {
      // 监测网络
      uni.getNetworkType({
        success: (res) => {
          isOnline.value = res.networkType !== 'none';
        }
      });
      uni.onNetworkStatusChange((res) => {
        isOnline.value = res.isConnected;
      });
    });

    // 每次回到首页都刷新离线计数（采集页暂存后返回即可看到最新数量）
    onShow(() => {
      refreshOffline();
    });

    const switchTab = (tab: 'home' | 'species' | 'survey' | 'map' | 'my') => {
      currentTab.value = tab;
      if (tab === 'home') refreshOffline();
    };

    // 跳转到样地管理页（无type参数，样地是公共的）
    const navigateToSite = () => {
      uni.navigateTo({
        url: '/pages/plant/site'
      });
    };

    // 跳转到监测记录列表（按类型过滤：1-乔木/2-灌木/3-草本）
    const navigateToRecordList = (type: number) => {
      uni.navigateTo({
        url: `/pages/plant/record-list?type=${type}`
      });
    };

    const navigateToAnimal = (animalClass: string) => {
      uni.navigateTo({
        url: `/pages/animal/record-list?animalClass=${animalClass}`
      });
    };

    const openGisMap = (action?: string | MouseEvent) => {
      uni.navigateTo({
        url: '/pages/webgis/map' + (typeof action === 'string' ? `?action=${encodeURIComponent(action)}` : '')
      });
    };

    const navigateToEnvironment = (type: string) => {
      uni.navigateTo({
        url: `/pages/environment/list?type=${type}`
      });
    };

    const openMySubmissions = () => {
      uni.navigateTo({ url: '/pages/submission/list' });
    };
    const openOfflineRecords = () => uni.navigateTo({ url: '/pages/offline/list' });

    // 清缓存
    const clearLocalCache = () => {
      uni.showModal({
        title: '清空本账号待同步记录？',
        content: '此操作会删除当前账号尚未提交的暂存记录。',
        success: async (res) => {
          if (res.confirm) {
            try {
              await clearOfflineRecords();
              await refreshOffline();
              uni.showToast({ title: '本账号待同步记录已清空', icon: 'success' });
            } catch (error: any) {
              uni.showToast({ title: error?.message || '清空失败', icon: 'none' });
            }
          }
        }
      });
    };

    // 同步前先展示本地记录，供用户核对、修改或删除。
    const handleSync = async () => {
      // 先展示本地记录，让用户核对机构、查看或修改后再主动同步。
      openOfflineRecords();
    };
    const handleLogout = () => {
      uni.showModal({
        title: '退出登录',
        content: '确定退出当前的一线调查员账户吗？',
        success: (res) => {
          if (res.confirm) {
            authStore.clearAuth();
            uni.reLaunch({
              url: '/pages/login/login'
            });
          }
        }
      });
    };

    return {
      currentTab,
      overviewVersion,
      userInfo,
      selectedTenantName,
      isOnline,
      offlineCount,
      offlineQueue,
      moduleIcon,
      formatQueueTime,
      syncing,
      switchTab,
      navigateToSite,
      navigateToRecordList,
      navigateToAnimal,
      navigateToEnvironment,
      openGisMap,
      openMySubmissions,
      openOfflineRecords,
      clearLocalCache,
      handleSync,
      handleLogout
    };
  }
});
</script>

<style scoped>
.app-shell {
  width: 100vw;
  height: 100vh;
  overflow: hidden;
  display: flex;
  flex-direction: column;
  background-color: #f7fbfa; /* 更淡雅的背景 */
  font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, Helvetica, Arial, sans-serif;
}

.scroll-container {
  flex: 1;
  height: 0;
}

.page-body {
  flex: 1;
  overflow-y: auto;
  padding: 0;
  box-sizing: border-box;
  background-color: #f7fbfa;
}

/* ========================================== */
/* 1. 【监测调查】 栏目样式 */
/* ========================================== */
.forest-hero {
  position: relative;
  height: 420rpx;
  overflow: hidden;
  border-radius: 0 0 48rpx 48rpx;
  box-shadow: 0 12rpx 36rpx rgba(27, 94, 32, 0.15);
  background-size: cover;
  background-position: center;
}

.hero-bg-image {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  z-index: 1;
}

.top-overlay {
  position: absolute;
  top: 0; left: 0; right: 0; bottom: 0;
  background: linear-gradient(to bottom, rgba(0,0,0,0.1) 0%, rgba(0,0,0,0.7) 100%);
  z-index: 1;
}

.hero-content {
  position: relative;
  z-index: 3;
  padding: 60rpx 40rpx;
  color: #ffffff;
}

.hero-header-row {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
}

.institution-box {
  display: flex;
  flex-direction: column;
}

.institution-name {
  font-size: 34rpx;
  font-weight: 800;
  letter-spacing: 1rpx;
  text-shadow: 0 2rpx 8rpx rgba(0, 0, 0, 0.2);
}

.badge-role {
  font-size: 20rpx;
  background-color: rgba(255, 255, 255, 0.25);
  backdrop-filter: blur(8px);
  align-self: flex-start;
  padding: 4rpx 16rpx;
  border-radius: 20rpx;
  margin-top: 12rpx;
  font-weight: 600;
}

.glass-badge {
  background-color: rgba(255, 255, 255, 0.2);
  backdrop-filter: blur(8px);
  padding: 8rpx 20rpx;
  border-radius: 30rpx;
  font-size: 22rpx;
  display: flex;
  align-items: center;
  font-weight: 600;
}

.glass-badge.is-offline {
  background-color: rgba(229, 57, 53, 0.4);
}

.glass-badge .dot {
  width: 12rpx;
  height: 12rpx;
  border-radius: 50%;
  background-color: #69f0ae;
  margin-right: 10rpx;
  box-shadow: 0 0 8rpx #69f0ae;
}

.glass-badge.is-offline .dot {
  background-color: #ff5252;
  box-shadow: 0 0 8rpx #ff5252;
}

.hero-welcome {
  margin-top: 60rpx;
}

.greet-text {
  font-size: 46rpx;
  font-weight: 800;
  display: block;
  text-shadow: 0 2rpx 10rpx rgba(0, 0, 0, 0.2);
}

.task-summary {
  font-size: 24rpx;
  opacity: 0.9;
  margin-top: 12rpx;
  display: block;
  text-shadow: 0 1rpx 6rpx rgba(0, 0, 0, 0.15);
}

.sync-banner {
  margin: -30rpx 40rpx 0rpx;
  background: rgba(255, 255, 255, 0.9);
  backdrop-filter: blur(10px);
  border-radius: 24rpx;
  padding: 24rpx 30rpx;
  display: flex;
  justify-content: space-between;
  align-items: center;
  box-shadow: 0 8rpx 24rpx rgba(245, 127, 23, 0.15);
  position: relative;
  z-index: 4;
  border: 1px solid rgba(255, 245, 157, 0.8);
}

.banner-left {
  display: flex;
  align-items: center;
}

.banner-icon {
  font-size: 32rpx;
}

.banner-text {
  font-size: 24rpx;
  color: #e65100;
  font-weight: 700;
  margin-left: 16rpx;
}

.banner-arrow {
  color: #e65100;
  font-size: 22rpx;
  font-weight: 600;
  display: flex;
  align-items: center;
  gap: 6rpx;
}

.main-section {
  padding: 40rpx 40rpx 0rpx;
}

.main-section.no-padding-bottom {
  padding-bottom: 40rpx;
}

.section-title {
  font-size: 30rpx;
  font-weight: 800;
  color: #1a2a22;
  margin-bottom: 24rpx;
  display: block;
  letter-spacing: 1rpx;
  position: relative;
  padding-left: 20rpx;
}
.section-title::before {
  content: '';
  position: absolute;
  left: 0;
  top: 50%;
  transform: translateY(-50%);
  width: 8rpx;
  height: 28rpx;
  background: #2e7d32;
  border-radius: 4rpx;
}

.plant-channels {
  display: flex;
  flex-direction: column;
}

.card-panel {
  background: #ffffff;
  border-radius: 28rpx;
  box-shadow: 0 6rpx 24rpx rgba(0, 0, 0, 0.04);
  transition: all 0.2s ease;
  border: 1px solid rgba(0,0,0,0.02);
}

.channel-card {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 32rpx 30rpx;
  margin-bottom: 24rpx;
}

.channel-left {
  display: flex;
  align-items: center;
}

.channel-icon-circle {
  width: 80rpx;
  height: 80rpx;
  border-radius: 50%;
  display: flex;
  justify-content: center;
  align-items: center;
  font-size: 40rpx;
  margin-right: 24rpx;
}

/* 动物多样性监测专属样式 */
.animal-grid {
  display: flex;
  flex-wrap: wrap;
  gap: 20rpx;
}
.animal-card {
  width: calc(50% - 10rpx);
  display: flex;
  align-items: center;
  padding: 24rpx 20rpx;
  box-sizing: border-box;
}
.animal-icon {
  width: 72rpx;
  height: 72rpx;
  border-radius: 20rpx;
  display: flex;
  justify-content: center;
  align-items: center;
  font-size: 36rpx;
  margin-right: 16rpx;
  flex-shrink: 0;
}
.animal-info {
  display: flex;
  flex-direction: column;
}
.animal-name {
  font-size: 28rpx;
  font-weight: 800;
  color: #2c3e50;
}
.animal-desc {
  font-size: 20rpx;
  color: #7f8c8d;
  margin-top: 6rpx;
}

/* 辅助工具区 */
.bg-red { background-color: rgba(229, 57, 53, 0.1); color: #e53935; }
.bg-orange { background-color: rgba(251, 140, 0, 0.1); color: #fb8c00; }
.bg-green { background-color: rgba(46, 125, 50, 0.1); color: #2e7d32; }
.bg-indigo { background-color: rgba(57, 73, 171, 0.1); color: #3949ab; }

.channel-meta {
  display: flex;
  flex-direction: column;
  width: 380rpx;
}

.channel-title {
  font-size: 30rpx;
  font-weight: 800;
  color: #1c2833;
}

.channel-desc {
  font-size: 22rpx;
  color: #7f8c8d;
  margin-top: 8rpx;
  line-height: 1.4;
}

.channel-action {
  display: flex;
  align-items: center;
}

.badge {
  font-size: 20rpx;
  font-weight: 600;
  padding: 4rpx 12rpx;
  border-radius: 8rpx;
  margin-right: 12rpx;
}

.red-badge { background-color: rgba(229, 57, 53, 0.1); color: #e53935; }
.orange-badge { background-color: rgba(251, 140, 0, 0.1); color: #fb8c00; }
.green-badge { background-color: rgba(46, 125, 50, 0.1); color: #2e7d32; }

.right-arrow {
  font-size: 24rpx;
  color: #bdc3c7;
}

.tool-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 24rpx;
}

.tool-item {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  padding: 32rpx;
}

.tool-icon-box {
  width: 72rpx;
  height: 72rpx;
  border-radius: 20rpx;
  display: flex;
  justify-content: center;
  align-items: center;
  font-size: 36rpx;
  margin-bottom: 20rpx;
}

.bg-purple { background-color: rgba(156, 39, 176, 0.1); }
.bg-cyan { background-color: rgba(0, 188, 212, 0.1); }
.bg-blue { background-color: rgba(33, 150, 243, 0.1); }
.bg-teal { background-color: rgba(0, 150, 136, 0.1); }

.tool-name {
  font-size: 28rpx;
  font-weight: 800;
  color: #1c2833;
}

.tool-desc {
  font-size: 22rpx;
  color: #7f8c8d;
  margin-top: 8rpx;
}

/* ========================================== */
/* 2. 【数据同步】 栏目样式 */
/* ========================================== */
.sync-page {
  padding: 40rpx;
}

/* ===== 首页（home）现代仪表盘 ===== */
.home-page { padding-bottom: 40rpx; }

/* 渐变 Hero */
.home-hero2 { position: relative; padding: 70rpx 40rpx 48rpx; border-radius: 0 0 40rpx 40rpx; overflow: hidden; background-size: cover; background-position: center; box-shadow: 0 12rpx 36rpx rgba(27, 94, 32, 0.18); }
.home-hero2 .hero-overlay { background: linear-gradient(135deg, rgba(27,94,32,0.82) 0%, rgba(46,125,50,0.78) 50%, rgba(0,105,92,0.8) 100%); }
.hero2-content { position: relative; z-index: 3; }
.hero2-top { display: flex; align-items: center; }
.avatar2 { width: 88rpx; height: 88rpx; border-radius: 50%; background: rgba(255,255,255,0.22); backdrop-filter: blur(8px); display: flex; align-items: center; justify-content: center; font-size: 44rpx; border: 2rpx solid rgba(255,255,255,0.35); }
.hero2-meta { flex: 1; margin-left: 20rpx; display: flex; flex-direction: column; }
.hero2-greet { font-size: 38rpx; font-weight: 800; color: #fff; text-shadow: 0 2rpx 10rpx rgba(0,0,0,0.2); }
.hero2-inst { font-size: 22rpx; color: rgba(255,255,255,0.88); margin-top: 8rpx; }
.net-pill { display: flex; align-items: center; gap: 8rpx; background: rgba(255,255,255,0.22); backdrop-filter: blur(8px); padding: 8rpx 20rpx; border-radius: 30rpx; font-size: 22rpx; color: #fff; font-weight: 600; }
.net-pill .dot { width: 12rpx; height: 12rpx; border-radius: 50%; background: #69f0ae; box-shadow: 0 0 8rpx #69f0ae; }
.net-pill.is-offline { background: rgba(229,57,53,0.45); }
.net-pill.is-offline .dot { background: #ff5252; box-shadow: 0 0 8rpx #ff5252; }
.hero2-stats { display: flex; align-items: center; justify-content: space-around; margin-top: 44rpx; background: rgba(255,255,255,0.16); backdrop-filter: blur(10px); border-radius: 24rpx; padding: 28rpx 0; border: 1rpx solid rgba(255,255,255,0.2); }
.stat2 { flex: 1; display: flex; flex-direction: column; align-items: center; }
.stat2-num { font-size: 40rpx; font-weight: 800; color: #fff; }
.stat2-label { font-size: 20rpx; color: rgba(255,255,255,0.85); margin-top: 8rpx; }
.stat2-divider { width: 1rpx; height: 56rpx; background: rgba(255,255,255,0.25); }

/* 首页分区 */
.home-section { padding: 36rpx 40rpx 0; }
.home-sec-title { font-size: 30rpx; font-weight: 800; color: #1a2a22; margin-bottom: 24rpx; display: block; padding-left: 20rpx; position: relative; }
.home-sec-title::before { content: ''; position: absolute; left: 0; top: 50%; transform: translateY(-50%); width: 8rpx; height: 28rpx; background: #2e7d32; border-radius: 4rpx; }

/* 快捷入口 */
.quick-grid { display: flex; gap: 20rpx; }
.quick-card { flex: 1; display: flex; flex-direction: column; align-items: center; gap: 14rpx; background: #fff; border-radius: 24rpx; padding: 28rpx 0; box-shadow: 0 6rpx 20rpx rgba(0,0,0,0.04); border: 1rpx solid rgba(0,0,0,0.02); }
.quick-ic { width: 84rpx; height: 84rpx; border-radius: 24rpx; display: flex; align-items: center; justify-content: center; }
.quick-card-text { font-size: 24rpx; color: #2c3e50; font-weight: 600; }

/* 首页重点监测入口 */
.monitor-shortcut-list { display: flex; flex-direction: column; gap: 18rpx; }
.monitor-shortcut-card { display: flex; align-items: center; min-height: 112rpx; padding: 22rpx 26rpx; background: #fff; border: 1rpx solid rgba(46,125,50,0.08); border-radius: 24rpx; box-shadow: 0 6rpx 20rpx rgba(0,0,0,0.04); }
.monitor-shortcut-icon { width: 76rpx; height: 76rpx; flex-shrink: 0; display: flex; align-items: center; justify-content: center; border-radius: 22rpx; font-size: 38rpx; }
.monitor-shortcut-info { flex: 1; min-width: 0; display: flex; flex-direction: column; margin: 0 20rpx; }
.monitor-shortcut-title { font-size: 28rpx; font-weight: 800; color: #1c2833; }
.monitor-shortcut-desc { margin-top: 8rpx; font-size: 22rpx; line-height: 1.4; color: #7f8c8d; }

/* 离线同步卡片 */
.sync-card { padding: 36rpx 32rpx; }
.sync-card-head { display: flex; align-items: center; }
.sync-ring { width: 140rpx; height: 140rpx; border-radius: 50%; display: flex; flex-direction: column; align-items: center; justify-content: center; flex-shrink: 0; background: #f1f5f4; border: 8rpx solid #e0e0e0; }
.sync-ring.active { border-color: #ff9800; background: #fff8e1; }
.ring-num { font-size: 48rpx; font-weight: 800; color: #455a64; }
.sync-ring.active .ring-num { color: #e65100; }
.ring-label { font-size: 18rpx; color: #90a4ae; margin-top: 2rpx; }
.sync-card-info { flex: 1; margin-left: 28rpx; }
.sync-info-title { font-size: 30rpx; font-weight: 800; color: #1c2833; display: block; }
.sync-info-desc { font-size: 23rpx; color: #7f8c8d; margin-top: 12rpx; display: block; line-height: 1.5; }
.sync-btn2 { display: flex; align-items: center; justify-content: center; gap: 12rpx; margin-top: 32rpx; height: 88rpx; line-height: 88rpx; background: linear-gradient(135deg, #2e7d32, #43a047); color: #fff; border-radius: 22rpx; font-size: 30rpx; font-weight: 700; box-shadow: 0 10rpx 24rpx rgba(46,125,50,0.3); border: none; }
.sync-btn2.disabled { background: #eceff1; color: #9e9e9e; box-shadow: none; }
.sync-btn2-text { font-size: 30rpx; font-weight: 700; }

.map-shortcuts { display: flex; flex-wrap: wrap; justify-content: center; gap: 16rpx; margin: 32rpx 0; width: 100%; }
.map-shortcuts>view { display: flex; flex: 1; min-width: 140rpx; flex-direction: column; align-items: center; gap: 12rpx; padding: 24rpx 10rpx; background: #f0f7f1; border: 1px solid #e0ebe2; border-radius: 18rpx; font-size: 23rpx; color: #315641; }
/* 占位页（物种 / 地图） */
.placeholder-page { display: flex; flex-direction: column; align-items: center; justify-content: center; height: 70vh; padding: 0 60rpx; }
.placeholder-title { font-size: 32rpx; font-weight: 800; color: #2c3e50; margin-top: 28rpx; }
.placeholder-hint { font-size: 24rpx; color: #95a5a6; margin-top: 14rpx; text-align: center; }

.page-title-header {
  margin-bottom: 40rpx;
}

.page-main-title {
  font-size: 42rpx;
  font-weight: 800;
  color: #1c2833;
}

.page-sub-title {
  font-size: 24rpx;
  color: #7f8c8d;
  margin-top: 10rpx;
  display: block;
}

.sync-status-sphere {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 60rpx 40rpx;
  margin-bottom: 40rpx;
  background: linear-gradient(180deg, #ffffff, #f9fbfb);
}

.sphere-radial-bg {
  width: 240rpx;
  height: 240rpx;
  border-radius: 50%;
  background: conic-gradient(#e0e0e0 0%, #f5f5f5 100%);
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  margin-bottom: 30rpx;
  box-shadow: inset 0 8rpx 16rpx rgba(0,0,0,0.05), 0 12rpx 24rpx rgba(0,0,0,0.08);
  position: relative;
}

.sphere-radial-bg::after {
  content: '';
  position: absolute;
  width: 200rpx;
  height: 200rpx;
  background: #ffffff;
  border-radius: 50%;
  z-index: 1;
}

.sphere-radial-bg.has-unsynced {
  background: conic-gradient(#ff9800 0%, #ffeb3b 100%);
  animation: pulse-ring 2s infinite alternate;
}

@keyframes pulse-ring {
  0% { box-shadow: 0 0 0 0 rgba(255, 152, 0, 0.4); }
  100% { box-shadow: 0 0 0 20rpx rgba(255, 152, 0, 0); }
}

.sphere-number {
  position: relative;
  z-index: 2;
  font-size: 72rpx;
  font-weight: 800;
  color: #333;
}

.has-unsynced .sphere-number {
  color: #e65100;
}

.sphere-label {
  position: relative;
  z-index: 2;
  font-size: 22rpx;
  color: #888;
  margin-top: 4rpx;
}

.sphere-description {
  font-size: 24rpx;
  color: #666;
  text-align: center;
  line-height: 1.6;
}

.huge-sync-btn {
  background: linear-gradient(135deg, #2e7d32, #43a047);
  color: white;
  border-radius: 30rpx;
  font-size: 32rpx;
  font-weight: 700;
  padding: 12rpx 0;
  box-shadow: 0 12rpx 30rpx rgba(46, 125, 50, 0.3);
  margin-bottom: 40rpx;
  border: none;
}
.huge-sync-btn[disabled] {
  background: #e0e0e0;
  color: #9e9e9e;
  box-shadow: none;
}

.sync-list-box {
  margin-bottom: 40rpx;
}

.list-section-title {
  font-size: 28rpx;
  font-weight: 800;
  color: #1a2a22;
  margin-bottom: 24rpx;
  display: block;
}

.queue-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 24rpx;
  margin-bottom: 20rpx;
}

.item-left {
  display: flex;
  align-items: center;
}

.item-icon-box {
  width: 64rpx;
  height: 64rpx;
  border-radius: 16rpx;
  display: flex;
  justify-content: center;
  align-items: center;
  font-size: 32rpx;
  margin-right: 20rpx;
}

.item-meta {
  display: flex;
  flex-direction: column;
}

.item-title {
  font-size: 26rpx;
  font-weight: 700;
  color: #2c3e50;
}

.item-time {
  font-size: 20rpx;
  color: #7f8c8d;
  margin-top: 8rpx;
}

.item-status {
  font-size: 22rpx;
  color: #f57c00;
  font-weight: 600;
  background: rgba(255, 152, 0, 0.1);
  padding: 6rpx 16rpx;
  border-radius: 12rpx;
}

/* ========================================== */
/* 3. 【个人中心】 栏目样式 */
/* ========================================== */
.profile-page {
  padding-bottom: 60rpx;
}

.profile-banner {
  position: relative;
  height: 480rpx;
  display: flex;
  justify-content: center;
  align-items: center;
  margin-bottom: 60rpx;
  background-size: cover;
  background-position: center;
}

.profile-bg-image {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  z-index: 1;
}

.profile-overlay {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background: linear-gradient(to bottom, rgba(0,0,0,0.1) 0%, rgba(0,0,0,0.7) 100%);
  z-index: 2;
}

.glass-card {
  position: relative;
  z-index: 3;
  background: rgba(255, 255, 255, 0.85);
  backdrop-filter: blur(12px);
  border-radius: 32rpx;
  padding: 40rpx;
  width: 80%;
  display: flex;
  flex-direction: column;
  align-items: center;
  box-shadow: 0 16rpx 40rpx rgba(0, 0, 0, 0.15);
  border: 1px solid rgba(255, 255, 255, 0.5);
  margin-top: 100rpx;
}

.user-avatar-placeholder {
  width: 130rpx;
  height: 130rpx;
  border-radius: 50%;
  background: #ffffff;
  display: flex;
  justify-content: center;
  align-items: center;
  font-size: 64rpx;
  box-shadow: 0 8rpx 20rpx rgba(0,0,0,0.1);
  margin-top: -80rpx;
  margin-bottom: 24rpx;
  border: 6rpx solid #ffffff;
}

.user-profile-meta {
  text-align: center;
}

.user-nickname {
  font-size: 32rpx;
  font-weight: 700;
  color: #2c3e50;
}

.user-role-tag {
  font-size: 18rpx;
  color: #2e7d32;
  background-color: rgba(46, 125, 50, 0.08);
  font-weight: 600;
  align-self: flex-start;
  padding: 2rpx 12rpx;
  border-radius: 6rpx;
  margin-top: 6rpx;
}

.user-institution {
  font-size: 18rpx;
  color: #7f8c8d;
  margin-top: 8rpx;
}

.menu-group {
  margin-bottom: 24rpx;
  padding: 10rpx 20rpx;
}

.menu-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 26rpx 0;
  border-bottom: 1rpx solid #eef2ee;
}

.menu-row:last-child {
  border-bottom: none;
}

.row-icon {
  font-size: 32rpx;
  margin-right: 18rpx;
}

.row-text {
  flex: 1;
  font-size: 26rpx;
  color: #2c3e50;
  font-weight: 600;
}

.row-arrow {
  font-size: 18rpx;
  color: #bdc3c7;
}

.logout-btn-premium {
  height: 88rpx;
  background-color: #ffffff;
  color: #e53935;
  border: 1rpx solid rgba(229, 57, 53, 0.25);
  font-size: 26rpx;
  font-weight: 600;
  border-radius: 18rpx;
  display: flex;
  justify-content: center;
  align-items: center;
  margin-top: 40rpx;
}

/* ========================================== */
/* 🛠️ 底部手写高保真浮动毛玻璃 Tabbar 样式 */
/* ========================================== */
.glass-tabbar {
  position: fixed;
  bottom: 24rpx;
  left: 30rpx;
  right: 30rpx;
  height: 120rpx;
  border-radius: 30rpx;
  background: rgba(255, 255, 255, 0.82);
  backdrop-filter: blur(25rpx);
  border: 1rpx solid rgba(255, 255, 255, 0.4);
  box-shadow: 0 10rpx 40rpx rgba(0, 0, 0, 0.05);
  z-index: 99;
  display: flex;
  justify-content: space-around;
  align-items: center;
  padding: 0 10rpx;
}

.tab-item {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 100%;
  position: relative;
  transition: all 0.2s cubic-bezier(0.25, 0.8, 0.25, 1);
}

.tab-icon {
  font-size: 40rpx;
  color: #7f8c8d;
  margin-bottom: 6rpx;
  transition: all 0.2s ease;
}

.tab-text {
  font-size: 18rpx;
  color: #7f8c8d;
  margin-top: 8rpx;
  font-weight: 500;
  transition: all 0.2s ease;
}

.tab-item.is-active .tab-icon {
  transform: translateY(-4rpx) scale(1.15);
  color: #2e7d32;
}

.tab-item.is-active .tab-text {
  color: #2e7d32;
  font-weight: 700;
}

.active-dot {
  position: absolute;
  bottom: 8rpx;
  width: 8rpx;
  height: 8rpx;
  border-radius: 50%;
  background-color: #2e7d32;
  box-shadow: 0 2rpx 8rpx rgba(46, 125, 50, 0.4);
  opacity: 0;
  transform: scale(0);
  transition: all 0.2s cubic-bezier(0.175, 0.885, 0.32, 1.275);
}

.tab-item.is-active .active-dot {
  opacity: 1;
  transform: scale(1);
}

@keyframes spin {
  from { transform: rotate(0deg); }
  to { transform: rotate(360deg); }
}

.tab-item.is-active .icon-sync {
  animation: spin 8s linear infinite;
}
.glass-tabbar { bottom: 0; left: 0; right: 0; border-radius: 0; height: 110rpx; padding: 0 12rpx env(safe-area-inset-bottom); background: #fff; backdrop-filter: none; border-top: 1px solid #e0e7dc; box-shadow: 0 -4rpx 20rpx #23452a06; }
.glass-tabbar { min-height: 58px; }.tab-item { gap: 5rpx; }.tab-icon { display: flex; align-items: center; line-height: 1; margin-bottom: 0; }.tab-text { display: block; font-size: 23rpx; line-height: 1.3; margin-top: 0; }.active-dot { display: none; }.tab-item.is-active .tab-text { color: #27664b; }.app-shell { background: var(--field-bg); }
</style>
