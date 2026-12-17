<template>
  <view class="login-container">
    <!-- 顶部生态绿渐变背景与虚化光晕 -->
    <view class="header-bg">
      <view class="circle circle-1"></view>
      <view class="circle circle-2"></view>
    </view>

    <!-- 登录卡片 (毛玻璃质感) -->
    <view class="login-card card-panel">
      <view class="logo-area">
        <view class="logo-icon">🌿</view>
        <text class="logo-title">生物多样性移动监测</text>
        <text class="logo-subtitle">Biodiversity Mobile Monitoring</text>
      </view>

      <view class="form-area">
        <!-- 1. 机构/多租户选择 -->
        <view class="input-item">
          <text class="input-label">所属监测机构 (多租户)</text>
          <picker v-if="tenantNames.length > 0" :value="tenantIndex" :range="tenantNames" @change="onTenantChange">
            <view class="picker-selector">
              <text class="picker-text">{{ selectedTenant ? selectedTenant.name : '请选择调查机构...' }}</text>
              <text class="arrow">▼</text>
            </view>
          </picker>
          <view v-else class="picker-selector picker-unavailable" @click="loadTenants">
            <text class="picker-text picker-state">
              {{ tenantLoading ? '正在加载调查机构...' : '机构列表加载失败' }}
            </text>
            <text v-if="!tenantLoading" class="retry-action">重试</text>
          </view>
          <text v-if="tenantError" class="input-hint">{{ tenantError }}</text>
        </view>

        <!-- 2. 账号 -->
        <view class="input-item">
          <text class="input-label">调查员账号</text>
          <input type="text" v-model="form.username" placeholder="请输入系统登录账号" placeholder-style="color:#aaa" class="form-input" />
        </view>

        <!-- 3. 密码 -->
        <view class="input-item">
          <text class="input-label">登录密码</text>
          <input type="password" v-model="form.password" placeholder="请输入密码" placeholder-style="color:#aaa" class="form-input" />
        </view>

        <!-- 进入系统按钮 -->
        <button class="login-btn" hover-class="btn-hover" @click="handleLogin" :loading="loading">
          安全登录
        </button>
        <button class="trial-entry" :disabled="loading" @click="openTrial">离线试采 · 动物 / 植物 / 环境</button>
        <text class="trial-hint">无网络可试填、拍照和定位。试采只保存在本机。</text>
      </view>
    </view>
    
    <view class="footer-text">
      <text>生物多样性现场监测管理平台</text>
      <text class="build-info" selectable>{{ platform }} · v{{ build.version }} · 构建 {{ build.code }} · {{ build.revision ? '提交 ' + build.revision : '源码快照' }}</text>
    </view>
  </view>
</template>

<script lang="ts">
import { defineComponent, ref, onMounted } from 'vue';
import { useAuthStore } from '@/store/auth';
import { accountScope } from '@/utils/account-scope';
import { request } from '@/utils/request';

export default defineComponent({
  name: 'Login',
  setup() {
    const authStore = useAuthStore();
    const loading = ref(false);
    
    const form = ref({
      username: '',
      password: ''
    });

    // 真实多租户列表（来自后端 /system/tenant/simple-list，@PermitAll 公开接口）
    const tenants = ref<Array<{ id: number; name: string; logo?: string }>>([]);
    const tenantNames = ref<string[]>([]);
    const tenantIndex = ref(0);
    const selectedTenant = ref<{ id: number; name: string } | null>(null);
    const tenantLoading = ref(false);
    const tenantError = ref('');

    const openTrial = () => {
      if (loading.value) return;
      uni.navigateTo({ url: '/pages/offline/trial' });
    };

    const loadTenants = async () => {
      if (tenantLoading.value || accountScope()) return;
      tenantLoading.value = true;
      tenantError.value = '';
      try {
        const list = await request.get<Array<{ id: number; name: string; logo?: string }>>(
          '/system/tenant/simple-list', undefined, { silent: true }
        );
        tenants.value = Array.isArray(list) ? list : [];
        tenantNames.value = tenants.value.map(t => t.name);
        if (tenants.value.length > 0) {
          const storedTenantIndex = tenants.value.findIndex(t => String(t.id) === String(authStore.tenantId));
          tenantIndex.value = storedTenantIndex >= 0 ? storedTenantIndex : 0;
          selectedTenant.value = tenants.value[tenantIndex.value];
          authStore.setTenants(tenants.value);
          authStore.setTenantId(selectedTenant.value.id);
        } else {
          selectedTenant.value = null;
          authStore.setTenantId(null);
          tenantError.value = '后端未配置可用机构，请联系管理员';
        }
      } catch (e) {
        console.error('加载租户列表失败:', e);
        tenants.value = [];
        tenantNames.value = [];
        selectedTenant.value = null;
        tenantError.value = (authStore.tenantName ? '上次机构 ' + authStore.tenantName + '。' : '') +
          '暂时无法获取机构，请联网重试。';
      } finally {
        tenantLoading.value = false;
      }
    };

    onMounted(() => {
      // A failed tenant lookup must never reset the owner of offline data.
      if (accountScope()) {
        uni.reLaunch({ url: '/pages/index/index' });
        return;
      }
      loadTenants();
    });

    const onTenantChange = (e: any) => {
      const idx = Number(e.detail.value);
      const tenant = tenants.value[idx];
      if (!tenant) return;
      tenantIndex.value = idx;
      selectedTenant.value = tenant;
      authStore.setTenantId(tenant.id);
    };

    const handleLogin = async () => {
      if (loading.value) return;
      if (!selectedTenant.value) {
        uni.showToast({
          title: '请先加载并选择所属监测机构',
          icon: 'none'
        });
        return;
      }
      if (!form.value.username || !form.value.password) {
        uni.showToast({
          title: '请输入账号和密码',
          icon: 'none'
        });
        return;
      }

      loading.value = true;
      try {
        // 1. 发起账号密码登录请求
        const data = await request.post('/system/auth/login', {
          username: form.value.username,
          password: form.value.password
        });

        // 保存登录凭证
        authStore.setUserInfo(null);
        authStore.setToken(data.accessToken, data.refreshToken);
        
        // 2. 发起获取用户权限及详情请求
        const profile = await request.get('/system/auth/get-permission-info');
        authStore.setUserInfo({
          id: profile.user.id,
          nickname: profile.user.nickname,
          avatar: profile.user.avatar,
          username: profile.user.username,
          roles: profile.roles
        });

        uni.showToast({
          title: '登录验证成功',
          icon: 'success'
        });

        // 3. 延时跳转至首页，保证动画平滑
        setTimeout(() => {
          uni.reLaunch({
            url: '/pages/index/index'
          });
        }, 1200);
      } catch (err) {
        if (!accountScope()) authStore.clearAuth();
      } finally {
        loading.value = false;
      }
    };

    let platform = __FIELD_BUILD__.platform;
    // Generic app builds use one resource set on both runtime platforms.
    // #ifdef APP-PLUS
    if (platform === 'App') {
      try {
        const os = uni.getSystemInfoSync().platform;
        if (os === 'ios') platform = 'iOS';
        if (os === 'android') platform = 'Android';
      } catch { /* Keep login available even when the device API is not ready. */ }
    }
    // #endif
    return {
      build: __FIELD_BUILD__,
      platform,
      form,
      loading,
      tenants,
      tenantNames,
      tenantIndex,
      selectedTenant,
      tenantLoading,
      tenantError,
      loadTenants,
      onTenantChange,
      openTrial, handleLogin
    };
  }
});
</script>

<style scoped>
.login-container {
  position: relative;
  width: 100vw;
  min-height: 100vh;
  box-sizing: border-box;
  padding: calc(30rpx + env(safe-area-inset-top)) 0 calc(56rpx + env(safe-area-inset-bottom));
  overflow-x: hidden;
  background-color: #e8e8e8;
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
}

.header-bg {
  position: absolute;
  pointer-events: none;
  overflow: hidden;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  z-index: 1;
}

.circle {
  position: absolute;
  border-radius: 50%;
  filter: blur(90px);
}

.circle-1 {
  width: 450rpx;
  height: 450rpx;
  background-color: rgba(46, 125, 50, 0.22);
  top: -80rpx;
  right: -60rpx;
}

.circle-2 {
  width: 550rpx;
  height: 550rpx;
  background-color: rgba(129, 199, 132, 0.18);
  bottom: -120rpx;
  left: -80rpx;
}

.login-card {
  position: relative;
  z-index: 2;
  width: 640rpx;
  border-radius: 32rpx;
  padding: 60rpx 40rpx;
  background: rgba(255, 255, 255, 0.88);
  backdrop-filter: blur(20px);
  border: 1rpx solid rgba(255, 255, 255, 0.4);
  box-shadow: 0 20rpx 50rpx rgba(0, 0, 0, 0.05);
}

.logo-area {
  display: flex;
  flex-direction: column;
  align-items: center;
  margin-bottom: 50rpx;
}

.logo-icon {
  font-size: 80rpx;
  margin-bottom: 12rpx;
}

.logo-title {
  font-size: 38rpx;
  font-weight: 700;
  color: #2e7d32;
  letter-spacing: 2rpx;
}

.logo-subtitle {
  font-size: 20rpx;
  color: #7f8c8d;
  margin-top: 8rpx;
  text-transform: uppercase;
  letter-spacing: 1rpx;
}

.form-area {
  display: flex;
  flex-direction: column;
}

.input-item {
  display: flex;
  flex-direction: column;
  margin-bottom: 30rpx;
}

.input-label {
  font-size: 24rpx;
  color: #555;
  margin-bottom: 12rpx;
  font-weight: 500;
}

.picker-selector {
  display: flex;
  justify-content: space-between;
  align-items: center;
  height: 84rpx;
  background-color: rgba(255, 255, 255, 0.95);
  border: 1rpx solid rgba(46, 125, 50, 0.15);
  border-radius: 16rpx;
  padding: 0 24rpx;
}

.picker-text {
  font-size: 28rpx;
  color: #2c3e50;
}

.picker-unavailable {
  border-style: dashed;
  cursor: pointer;
}

.picker-state {
  color: #7f8c8d;
}

.retry-action {
  flex-shrink: 0;
  margin-left: 20rpx;
  font-size: 26rpx;
  font-weight: 600;
  color: #2e7d32;
}

.input-hint {
  margin-top: 10rpx;
  font-size: 22rpx;
  line-height: 1.5;
  color: #c0392b;
}

.arrow {
  font-size: 20rpx;
  color: #2e7d32;
}

.form-input {
  height: 84rpx;
  background-color: rgba(255, 255, 255, 0.95);
  border: 1rpx solid rgba(46, 125, 50, 0.15);
  border-radius: 16rpx;
  padding: 0 24rpx;
  font-size: 28rpx;
  color: #2c3e50;
}

.form-input:focus {
  border-color: #2e7d32;
}

.login-btn {
  height: 94rpx;
  background: linear-gradient(135deg, #2e7d32, #43a047);
  color: #ffffff;
  font-size: 32rpx;
  font-weight: 600;
  border-radius: 20rpx;
  display: flex;
  justify-content: center;
  align-items: center;
  margin-top: 24rpx;
  border: none;
  box-shadow: 0 10rpx 24rpx rgba(46, 125, 50, 0.15);
}

.footer-text {
  position: relative;
  z-index: 2;
  margin-top: 32rpx;
  max-width: 94%;
  text-align: center;
  font-size: 23rpx;
  line-height: 1.6;
  color: #53645e;
}
.build-info { display: block; overflow-wrap: anywhere; }
.trial-entry { margin-top: 22rpx; color: #1c634a; background: #e8f4ec; font-size: 27rpx; font-weight: 600; border-radius: 16rpx; line-height: 78rpx; }
.trial-entry::after { border: 0; }
.trial-hint { display: block; color: #536b63; font-size: 23rpx; line-height: 1.6; margin-top: 14rpx; }
</style>
