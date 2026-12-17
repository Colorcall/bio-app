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

const tenantKey = 'field_selected_tenant_v1';
function savedTenant(): Tenant | null {
  try {
    const cached = JSON.parse(uni.getStorageSync(tenantKey) || 'null');
    if (Number(cached?.id) > 0 && typeof cached?.name === 'string' && cached.name.trim()) {
      return { id: Number(cached.id), name: cached.name };
    }
  } catch { /* Allow login when the previous display name is unavailable. */ }
  return null;
}

export const useAuthStore = defineStore('auth', {
  state: () => ({
    token: uni.getStorageSync('token') || '' as string,
    refreshToken: uni.getStorageSync('refreshToken') || '' as string,
    tenantId: Number(uni.getStorageSync('tenantId')) || null as number | null,
    cachedTenant: savedTenant(),
    userInfo: uni.getStorageSync('userInfo') ? JSON.parse(uni.getStorageSync('userInfo')) : null as UserInfo | null,
    tenants: [] as Tenant[]
  }),
  
  getters: {
    tenantName(): string {
      if (!this.tenantId) return '';
      const fresh = this.tenants.find(t => Number(t.id) === this.tenantId);
      return fresh?.name || (this.cachedTenant?.id === this.tenantId ? this.cachedTenant.name : '');
    },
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
      this.tenantId = Number(tenantId) || null;
      if (tenantId !== null) {
        uni.setStorageSync('tenantId', tenantId.toString());
      } else {
        uni.removeStorageSync('tenantId');
      }
      this.rememberTenant();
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
      this.rememberTenant();
    },

    rememberTenant() {
      const active = this.tenants.find(t => Number(t.id) === this.tenantId);
      this.cachedTenant = active && active.name ? { id: Number(active.id), name: active.name } : null;
      try {
        if (this.cachedTenant) uni.setStorageSync(tenantKey, JSON.stringify(this.cachedTenant));
        else uni.removeStorageSync(tenantKey);
      } catch { /* A display-only cache must never block authentication. */ }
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
