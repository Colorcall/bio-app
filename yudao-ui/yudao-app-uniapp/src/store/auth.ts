import { defineStore } from 'pinia';

interface UserInfo {
  id: number;
  nickname: string;
  avatar?: string;
  username: string;
  roles?: string[];
}

interface Tenant {
  id: number;
  name: string;
}

export const useAuthStore = defineStore('auth', {
  state: () => ({
    token: uni.getStorageSync('token') || '' as string,
    refreshToken: uni.getStorageSync('refreshToken') || '' as string,
    tenantId: uni.getStorageSync('tenantId') || null as number | null,
    userInfo: uni.getStorageSync('userInfo') ? JSON.parse(uni.getStorageSync('userInfo')) : null as UserInfo | null,
    tenants: [] as Tenant[]
  }),
  
  getters: {
    isLoggedIn(): boolean {
      return !!this.token;
    }
  },
  
  actions: {
    // 设置令牌
    setToken(token: string, refreshToken: string) {
      this.token = token;
      this.refreshToken = refreshToken;
      uni.setStorageSync('token', token);
      uni.setStorageSync('refreshToken', refreshToken);
    },
    
    // 设置当前选中的租户
    setTenantId(tenantId: number | null) {
      this.tenantId = tenantId;
      if (tenantId !== null) {
        uni.setStorageSync('tenantId', tenantId.toString());
      } else {
        uni.removeStorageSync('tenantId');
      }
    },
    
    // 保存用户信息
    setUserInfo(userInfo: UserInfo | null) {
      this.userInfo = userInfo;
      if (userInfo) {
        uni.setStorageSync('userInfo', JSON.stringify(userInfo));
      } else {
        uni.removeStorageSync('userInfo');
      }
    },
    
    // 保存可用的多租户列表
    setTenants(tenants: Tenant[]) {
      this.tenants = tenants;
    },
    
    // 清除登录信息 (注销/Token失效)
    clearAuth() {
      this.token = '';
      this.refreshToken = '';
      this.userInfo = null;
      // 注意：可以保留 tenantId 方便下次登录默认选择
      uni.removeStorageSync('token');
      uni.removeStorageSync('refreshToken');
      uni.removeStorageSync('userInfo');
    }
  }
});
