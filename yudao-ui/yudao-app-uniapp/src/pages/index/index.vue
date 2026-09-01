<template>
  <view class="app-shell">
    
    <!-- ========================================== -->
    <!-- 页面一：【监测调查】 (tab === 'survey') -->
    <!-- ========================================== -->
    <scroll-view scroll-y class="scroll-container" v-if="currentTab === 'survey'">
      <view class="survey-page">
        <!-- 顶部真实森林背景 + 毛玻璃流动渐变 -->
        <view class="forest-hero" style="background-image: url('/static/images/site_bg.png');">
          <view class="hero-overlay"></view>
          
          <view class="hero-content">
            <view class="hero-header-row">
              <view class="institution-box">
                <text class="institution-name">{{ selectedTenantName }}</text>
                <text class="badge-role">国家一级监测员</text>
              </view>
              <view class="network-badge glass-badge" :class="{ 'is-offline': !isOnline }">
                <text class="dot"></text>
                <text>{{ isOnline ? '在线' : '离线' }}</text>
              </view>
            </view>
            
            <!-- 核心问候与今日任务概览 -->
            <view class="hero-welcome">
              <text class="greet-text">你好，{{ userInfo?.nickname || '监测调查员' }}</text>
              <text class="task-summary">今日预计巡检 3 块样地。祝野外调查顺利！</text>
            </view>
          </view>
        </view>

        <!-- 离线未同步警示小条 -->
        <view class="sync-banner glass-card" v-if="offlineCount > 0" @click="switchTab('home')">
          <view class="banner-left">
            <uni-icons class="banner-icon" type="info-filled" size="18" color="#e65100" />
            <text class="banner-text">您有 {{ offlineCount }} 条离线数据未同步</text>
          </view>
          <view class="banner-arrow">
            <text>立即上传</text>
            <uni-icons type="forward" size="14" color="#e65100" />
          </view>
        </view>

        <!-- 主核心区 1：植物群落乔灌草三大独立入口 + 样地管理（同级） -->
        <view class="main-section">
          <text class="section-title">植物群落采集</text>
          <view class="plant-channels">
            
            <!-- 1. 样地管理 -->
            <view class="channel-card card-panel channel-quadrat" hover-class="btn-hover" @click="navigateToSite">
              <view class="channel-left">
                <view class="channel-icon-circle bg-indigo">📍</view>
                <view class="channel-meta">
                  <text class="channel-title">样地与样方管理</text>
                  <text class="channel-desc">建立监测样地、创建调查样方</text>
                </view>
              </view>
              <view class="channel-action">
                <uni-icons class="right-arrow" type="right" size="16" color="#bdc3c7" />
              </view>
            </view>

            <!-- 2. 乔木层通道 -->
            <view class="channel-card card-panel channel-tree" hover-class="btn-hover" @click="navigateToRecordList(1)">
              <view class="channel-left">
                <view class="channel-icon-circle bg-red">🌲</view>
                <view class="channel-meta">
                  <text class="channel-title">乔木层监测</text>
                  <text class="channel-desc">胸径、树高、冠幅、株数</text>
                </view>
              </view>
              <view class="channel-action">
                <text class="badge red-badge">建群种</text>
                <uni-icons class="right-arrow" type="right" size="16" color="#bdc3c7" />
              </view>
            </view>

            <!-- 3. 灌木层通道 -->
            <view class="channel-card card-panel channel-shrub" hover-class="btn-hover" @click="navigateToRecordList(2)">
              <view class="channel-left">
                <view class="channel-icon-circle bg-orange">🌿</view>
                <view class="channel-meta">
                  <text class="channel-title">灌木层监测</text>
                  <text class="channel-desc">株丛数、基径、盖度、高度</text>
                </view>
              </view>
              <view class="channel-action">
                <text class="badge orange-badge">伴生种</text>
                <uni-icons class="right-arrow" type="right" size="16" color="#bdc3c7" />
              </view>
            </view>

            <!-- 4. 草本层通道 -->
            <view class="channel-card card-panel channel-herb" hover-class="btn-hover" @click="navigateToRecordList(3)">
              <view class="channel-left">
                <view class="channel-icon-circle bg-green">🌱</view>
                <view class="channel-meta">
                  <text class="channel-title">草本层监测</text>
                  <text class="channel-desc">地被密度、覆被盖度、多度</text>
                </view>
              </view>
              <view class="channel-action">
                <text class="badge green-badge">地被层</text>
                <uni-icons class="right-arrow" type="right" size="16" color="#bdc3c7" />
              </view>
            </view>

          </view>
        </view>

        <!-- 主核心区 1.5：动物多样性监测 -->
        <view class="main-section">
          <text class="section-title">动物多样性监测</text>
          
          <view class="animal-grid">
            <view class="animal-card card-panel" hover-class="btn-hover" @click="navigateToAnimal('bird')">
              <view class="animal-icon bg-blue">🦅</view>
              <view class="animal-info">
                <text class="animal-name">鸟类</text>
                <text class="animal-desc">样线/样点/网捕</text>
              </view>
            </view>
            <view class="animal-card card-panel" hover-class="btn-hover" @click="navigateToAnimal('mammal')">
              <view class="animal-icon bg-orange">🐅</view>
              <view class="animal-info">
                <text class="animal-name">兽类</text>
                <text class="animal-desc">样线/相机</text>
              </view>
            </view>
            <view class="animal-card card-panel" hover-class="btn-hover" @click="navigateToAnimal('fish')">
              <view class="animal-icon bg-cyan">🐟</view>
              <view class="animal-info">
                <text class="animal-name">鱼类</text>
                <text class="animal-desc">捕捞/eDNA</text>
              </view>
            </view>
            <view class="animal-card card-panel" hover-class="btn-hover" @click="navigateToAnimal('amphibian')">
              <view class="animal-icon bg-green">🐸</view>
              <view class="animal-info">
                <text class="animal-name">两栖动物</text>
                <text class="animal-desc">常规/相机等</text>
              </view>
            </view>
            <view class="animal-card card-panel" hover-class="btn-hover" @click="navigateToAnimal('reptile')">
              <view class="animal-icon bg-teal">🦎</view>
              <view class="animal-info">
                <text class="animal-name">爬行动物</text>
                <text class="animal-desc">常规/相机等</text>
              </view>
            </view>
          </view>
        </view>

        <!-- 主核心区 2：AI智能识别与辅助模块 -->
        <view class="main-section no-padding-bottom">
          <text class="section-title">智能辅助工具</text>
          
          <view class="tool-grid">
            <view class="tool-item card-panel" hover-class="btn-hover" @click="openAiScan">
              <view class="tool-icon-box bg-purple">🤖</view>
              <text class="tool-name">AI 物种识图</text>
              <text class="tool-desc">拍照极速鉴定</text>
            </view>
            <view class="tool-item card-panel" hover-class="btn-hover" @click="showDevelopmentTip('智能环境传感器接入')">
              <view class="tool-icon-box bg-cyan">📡</view>
              <text class="tool-name">环境物联</text>
              <text class="tool-desc">自动气象站接入</text>
            </view>
            <view class="tool-item card-panel" hover-class="btn-hover" @click="showDevelopmentTip('水质与物理环境监测')">
              <view class="tool-icon-box bg-blue">💧</view>
              <text class="tool-name">生境水质</text>
              <text class="tool-desc">理化指标测定</text>
            </view>
            <view class="tool-item card-panel" hover-class="btn-hover" @click="showDevelopmentTip('离线GIS地图')">
              <view class="tool-icon-box bg-teal">🗺️</view>
              <text class="tool-name">离线GIS</text>
              <text class="tool-desc">野外卫星地图</text>
            </view>
          </view>
        </view>
        
        <!-- 占位垫底高度防止遮挡 -->
        <view class="bottom-placeholder"></view>
      </view>
    </scroll-view>

    <!-- ========================================== -->
    <!-- 页面一：【首页】 (tab === 'home') 概览 + 离线同步 -->
    <!-- ========================================== -->
    <scroll-view scroll-y class="scroll-container" v-else-if="currentTab === 'home'">
      <view class="home-page">
        <!-- 渐变 Hero -->
        <view class="home-hero2" style="background-image: url('/static/images/site_bg.png');">
          <view class="hero-overlay"></view>
          <view class="hero2-content">
            <view class="hero2-top">
              <view class="avatar2">🧑‍🌾</view>
              <view class="hero2-meta">
                <text class="hero2-greet">你好，{{ userInfo?.nickname || '监测调查员' }}</text>
                <text class="hero2-inst">{{ selectedTenantName }}</text>
              </view>
              <view class="net-pill" :class="{ 'is-offline': !isOnline }">
                <text class="dot"></text>
                <text>{{ isOnline ? '在线' : '离线' }}</text>
              </view>
            </view>
            <!-- 概览统计 -->
            <view class="hero2-stats">
              <view class="stat2">
                <text class="stat2-num">{{ offlineCount }}</text>
                <text class="stat2-label">待同步</text>
              </view>
              <view class="stat2-divider"></view>
              <view class="stat2">
                <text class="stat2-num">3</text>
                <text class="stat2-label">今日样地</text>
              </view>
              <view class="stat2-divider"></view>
              <view class="stat2">
                <text class="stat2-num">{{ isOnline ? '云端' : '本地' }}</text>
                <text class="stat2-label">当前模式</text>
              </view>
            </view>
          </view>
        </view>

        <!-- 快捷入口 -->
        <view class="home-section">
          <text class="home-sec-title">快捷入口</text>
          <view class="quick-grid">
            <view class="quick-card" hover-class="btn-hover" @click="switchTab('survey')">
              <view class="quick-ic bg-green"><uni-icons type="compose" size="26" color="#2e7d32" /></view>
              <text class="quick-card-text">去采集</text>
            </view>
            <view class="quick-card" hover-class="btn-hover" @click="switchTab('species')">
              <view class="quick-ic bg-blue"><uni-icons type="paperplane" size="26" color="#2196f3" /></view>
              <text class="quick-card-text">物种库</text>
            </view>
            <view class="quick-card" hover-class="btn-hover" @click="switchTab('map')">
              <view class="quick-ic bg-orange"><uni-icons type="map" size="26" color="#fb8c00" /></view>
              <text class="quick-card-text">地图</text>
            </view>
            <view class="quick-card" hover-class="btn-hover" @click="switchTab('my')">
              <view class="quick-ic bg-purple"><uni-icons type="gear" size="26" color="#9c27b0" /></view>
              <text class="quick-card-text">我的</text>
            </view>
          </view>
        </view>

        <!-- 离线数据同步 -->
        <view class="home-section">
          <text class="home-sec-title">离线数据同步</text>
          <view class="sync-card card-panel">
            <view class="sync-card-head">
              <view class="sync-ring" :class="{ active: offlineCount > 0 }">
                <text class="ring-num">{{ offlineCount }}</text>
                <text class="ring-label">条待传</text>
              </view>
              <view class="sync-card-info">
                <text class="sync-info-title">{{ offlineCount > 0 ? '有数据等待上传' : '已全部同步' }}</text>
                <text class="sync-info-desc">{{ offlineCount > 0 ? '联网后点击下方按钮一键上传至云端。' : '本地暂存区干净，所有数据已入库。' }}</text>
              </view>
            </view>
            <button class="sync-btn2" :class="{ disabled: offlineCount === 0 }" :disabled="offlineCount === 0" @click="handleSync" :loading="syncing">
              <uni-icons v-if="!syncing" type="cloud-upload-filled" size="18" :color="offlineCount === 0 ? '#9e9e9e' : '#ffffff'" />
              <text class="sync-btn2-text">{{ syncing ? '正在上传...' : '一键同步至云端' }}</text>
            </button>
          </view>

          <!-- 待同步队列 -->
          <view class="sync-list-box" v-if="offlineCount > 0">
            <view class="sync-queue">
              <view class="queue-item card-panel" v-for="item in offlineQueue" :key="item.localId">
                <view class="item-left">
                  <view class="item-icon-box bg-green"><text>{{ moduleIcon(item) }}</text></view>
                  <view class="item-meta">
                    <text class="item-title">{{ item.title }}</text>
                    <text class="item-time">{{ item.subtitle }} | {{ formatQueueTime(item.createdAt) }}</text>
                  </view>
                </view>
                <text class="item-status">待传</text>
              </view>
            </view>
          </view>
        </view>
        <view class="bottom-placeholder"></view>
      </view>
    </scroll-view>

    <!-- ========================================== -->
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
              <text class="user-nickname">{{ userInfo?.nickname || '张建国' }}</text>
              <text class="user-role-tag">高级生态调查专家</text>
              <text class="user-institution">🏢 {{ selectedTenantName }}</text>
            </view>
          </view>
        </view>

        <!-- 设置功能列表 -->
        <view class="menu-group card-panel">
          <view class="menu-row" hover-class="btn-hover" @click="showDevelopmentTip('离线地图切片包下载')">
            <view class="row-left"><uni-icons class="row-icon" type="map-filled" size="20" color="#2e7d32" /><text class="row-text">离线地图管理</text></view>
            <uni-icons class="row-arrow" type="right" size="16" color="#cbd5e1" />
          </view>
          <view class="menu-row" hover-class="btn-hover" @click="showDevelopmentTip('系统数据字典同步')">
            <view class="row-left"><uni-icons class="row-icon" type="paperplane-filled" size="20" color="#2e7d32" /><text class="row-text">生态物种词典</text></view>
            <uni-icons class="row-arrow" type="right" size="16" color="#cbd5e1" />
          </view>
          <view class="menu-row" hover-class="btn-hover" @click="clearLocalCache">
            <view class="row-left"><uni-icons class="row-icon" type="trash-filled" size="20" color="#2e7d32" /><text class="row-text">清理本地缓存</text></view>
            <uni-icons class="row-arrow" type="right" size="16" color="#cbd5e1" />
          </view>
        </view>

        <view class="menu-group card-panel">
          <view class="menu-row" hover-class="btn-hover" @click="showDevelopmentTip('关于系统')">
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
      <view class="placeholder-page" @click="openGisMap">
        <uni-icons type="map-filled" size="64" color="#2e7d32" />
        <text class="placeholder-title">野外 GIS 地图</text>
        <text class="placeholder-hint">点击进入交互式地图（含用户定位、图层管理）</text>
        <view class="enter-btn">进入地图</view>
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
import { getOfflineCount, getOfflineRecords, syncOfflineRecords, clearOfflineRecords, OfflineRecord } from '@/utils/offline';
import SpeciesLibrary from '@/components/SpeciesLibrary.vue';

export default defineComponent({
  name: 'Index',
  components: { SpeciesLibrary },
  setup() {
    const authStore = useAuthStore();
    // 底部 5 Tab：首页 / 物种 / 调查 / 地图 / 我的
    const currentTab = ref<'home' | 'species' | 'survey' | 'map' | 'my'>('home');
    const isOnline = ref(true);
    const offlineCount = ref(0); // 本地待同步离线数据条数（真实来自离线存储）
    const offlineQueue = ref<OfflineRecord[]>([]); // 待同步队列明细
    const syncing = ref(false);

    // 模块对应的图标与配色（用于待同步队列展示）
    const moduleIcon = (rec: OfflineRecord) => {
      if (rec.module === 'animal') return rec.apiType === 'mammal' ? '🐅' : '🦅';
      return '🌲';
    };

    // 从离线存储刷新计数与队列
    const refreshOffline = async () => {
      try {
        offlineCount.value = await getOfflineCount();
        offlineQueue.value = await getOfflineRecords();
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
      return activeTenant ? activeTenant.name : '苍山生态观测站';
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
        url: `/pages/plant/record-list?monitorType=${type}`
      });
    };

    const navigateToAnimal = (animalClass: string) => {
      uni.navigateTo({
        url: `/pages/animal/record-list?animalClass=${animalClass}`
      });
    };

    const showDevelopmentTip = (moduleName: string) => {
      uni.showModal({
        title: '模块建设中',
        content: `【${moduleName}】正在根据移动端 Phase 3/4 规划精细化研发中，即将推出！`,
        showCancel: false
      });
    };

    // 清缓存
    const clearLocalCache = () => {
      uni.showModal({
        title: '清除缓存',
        content: '确定清空所有本地暂存的离线数据与缓存照片吗？此操作在无信号环境下可能会导致数据丢失！',
        success: async (res) => {
          if (res.confirm) {
            await clearOfflineRecords();
            await refreshOffline();
            uni.showToast({ title: '本地暂存区已彻底清空', icon: 'success' });
          }
        }
      });
    };

    // AI 拍照识别
    const openAiScan = () => {
      uni.chooseImage({
        count: 1,
        sourceType: ['camera', 'album'],
        success: (res) => {
          uni.showLoading({ title: 'AI 物种特征分析中...' });
          
          // 模拟请求 Python FastAPI 服务
          setTimeout(() => {
            uni.hideLoading();
            uni.showModal({
              title: 'AI 图像鉴定结果',
              content: '【物种学名】：滇龙胆 (Gentiana rigescens)\n【科属类别】：龙胆科龙胆属\n【置信度】：98.4%\n【形态指标】：多年生草本，常绿，药用价值极高。建议记录于苍山亚高山草甸监测样地中。',
              showCancel: false
            });
          }, 1500);
        }
      });
    };

    // 一键同步：真实批量上传本地离线队列至后端
    const handleSync = async () => {
      if (offlineCount.value === 0) return;
      if (!isOnline.value) {
        uni.showToast({ title: '当前无网络，请联网后再同步', icon: 'none' });
        return;
      }
      syncing.value = true;
      uni.showLoading({ title: '正在向后台上传暂存数据...' });
      try {
        const result = await syncOfflineRecords();
        await refreshOffline();
        uni.hideLoading();
        if (result.failed === 0) {
          uni.showToast({ title: `同步成功！已入库 ${result.success} 条`, icon: 'success', duration: 2000 });
        } else {
          uni.showModal({
            title: '部分同步失败',
            content: `成功 ${result.success} 条，失败 ${result.failed} 条。\n${result.errors.slice(0, 3).join('\n')}`,
            showCancel: false
          });
        }
      } catch (e: any) {
        uni.hideLoading();
        uni.showToast({ title: '同步异常: ' + (e?.message || '未知错误'), icon: 'none' });
      } finally {
        syncing.value = false;
      }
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
      showDevelopmentTip,
      clearLocalCache,
      openAiScan,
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
</style>
