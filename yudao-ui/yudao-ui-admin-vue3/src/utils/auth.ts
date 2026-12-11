import { useCache, CACHE_KEY } from '@/hooks/web/useCache'
import { TokenType } from '@/api/login/types'
import { decrypt, encrypt } from '@/utils/jsencrypt'

const { wsCache } = useCache()

const AccessTokenKey = 'ACCESS_TOKEN'
const RefreshTokenKey = 'REFRESH_TOKEN'

// 获取token
export const getAccessToken = () => {
  // 此处与TokenKey相同，此写法解决初始化时Cookies中不存在TokenKey报错
  const accessToken = wsCache.get(AccessTokenKey)
  return accessToken ? accessToken : wsCache.get('ACCESS_TOKEN')
}

// 刷新token
export const getRefreshToken = () => {
  return wsCache.get(RefreshTokenKey)
}

// 设置token
export const setToken = (token: TokenType) => {
  wsCache.set(RefreshTokenKey, token.refreshToken)
  wsCache.set(AccessTokenKey, token.accessToken)
}

// 删除token
export const removeToken = () => {
  wsCache.delete(AccessTokenKey)
  wsCache.delete(RefreshTokenKey)
}

/** 格式化token（jwt格式） */
export const formatToken = (token: string): string => {
  return 'Bearer ' + token
}
// ========== 账号相关 ==========

export type LoginFormType = {
  tenantName: string
  username: string
  password: string
  rememberMe: boolean
}

export const getLoginForm = () => {
  const loginForm: LoginFormType = wsCache.get(CACHE_KEY.LoginForm)
  if (loginForm) {
    loginForm.password = decrypt(loginForm.password) as string
  }
  return loginForm
}

export const setLoginForm = (loginForm: LoginFormType) => {
  loginForm.password = encrypt(loginForm.password) as string
  wsCache.set(CACHE_KEY.LoginForm, loginForm, 30 * 24 * 60 * 60)
}

export const removeLoginForm = () => {
  wsCache.delete(CACHE_KEY.LoginForm)
}

// ========== 租户相关 ==========

/** Thrown before an authenticated request can be sent without tenant scope. */
export class MissingTenantContextError extends Error {
  constructor() {
    super('租户上下文缺失，请重新登录后再试')
    this.name = 'MissingTenantContextError'
  }
}

/**
 * Read the tenant from the authenticated session only.
 *
 * The login form carries a tenant *name*, not an authoritative tenant ID, so
 * it must never be used to infer tenant 1.  Callers that make authenticated
 * requests should use requireTenantId() and fail closed when it is absent.
 */
export const getTenantId = (): string | undefined => {
  const cachedTenantId = wsCache.get(CACHE_KEY.TenantId)
  if (validateTenantId(cachedTenantId)) {
    return String(cachedTenantId)
  }

  // Recover only from the cached authenticated user profile.
  try {
    const userInfo = wsCache.get(CACHE_KEY.USER)
    if (userInfo && validateTenantId(userInfo.tenantId)) {
      const tenantId = String(userInfo.tenantId)
      setTenantId(tenantId)
      return tenantId
    }
  } catch (error) {
    console.warn('从用户信息恢复租户ID失败:', error)
  }

  return undefined
}

export const requireTenantId = (): string => {
  const tenantId = getTenantId()
  if (!tenantId) throw new MissingTenantContextError()
  return tenantId
}

/**
 * 设置租户ID，支持持久化策略
 * @param tenantId 租户ID
 * @param persistent 是否长期持久化（默认24小时）
 */
export const setTenantId = (tenantId: string, persistent: boolean = true) => {
  if (!tenantId) {
    console.warn('尝试设置空的租户ID，忽略设置')
    return
  }
  
  // 设置缓存，如果需要持久化则设置24小时过期时间（86400秒）
  if (persistent) {
    wsCache.set(CACHE_KEY.TenantId, tenantId, 24 * 60 * 60) // 24小时
  } else {
    wsCache.set(CACHE_KEY.TenantId, tenantId)
  }
  
  console.log('设置租户ID:', tenantId, '持久化:', persistent)
}

/**
 * 验证租户ID是否有效
 * @param tenantId 要验证的租户ID (可能是字符串或数字)
 * @returns 是否有效
 */
export const validateTenantId = (tenantId: any): boolean => {
  if (!tenantId) return false
  
  // 转换为字符串进行验证
  const tenantIdStr = String(tenantId)
  return !!(tenantIdStr && tenantIdStr.trim() && tenantIdStr !== 'undefined' && tenantIdStr !== 'null' && tenantIdStr !== 'NaN')
}

/**
 * 确保租户ID存在且有效；不再把缺失会话伪装成租户 1。
 * @returns 有效的租户ID
 */
export const ensureTenantId = (): string => {
  return requireTenantId()
}
