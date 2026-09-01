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

/**
 * 获取租户ID，包含多重fallback机制
 * @returns 租户ID或默认值
 */
export const getTenantId = () => {
  // 首先从缓存获取
  let tenantId = wsCache.get(CACHE_KEY.TenantId)
  
  if (tenantId) {
    return tenantId
  }
  
  // 从用户信息中尝试恢复
  try {
    const userInfo = wsCache.get(CACHE_KEY.USER)
    if (userInfo && userInfo.tenantId) {
      tenantId = userInfo.tenantId
      // 恢复到缓存中
      setTenantId(tenantId)
      console.log('从用户信息中恢复租户ID:', tenantId)
      return tenantId
    }
  } catch (error) {
    console.warn('从用户信息恢复租户ID失败:', error)
  }
  
  // 从登录表单中尝试恢复
  try {
    const loginForm = wsCache.get(CACHE_KEY.LoginForm)
    if (loginForm && loginForm.tenantName) {
      // 这里可以根据租户名称推断租户ID，暂时使用默认值
      tenantId = '1'
      setTenantId(tenantId)
      console.log('从登录表单恢复租户ID:', tenantId)
      return tenantId
    }
  } catch (error) {
    console.warn('从登录表单恢复租户ID失败:', error)
  }
  
  // 最后使用默认租户ID
  tenantId = '1'
  console.log('使用默认租户ID:', tenantId)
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
 * 确保租户ID存在且有效，如果不存在则设置默认值
 * @returns 有效的租户ID
 */
export const ensureTenantId = (): string => {
  let tenantId = getTenantId()
  
  if (!validateTenantId(tenantId)) {
    tenantId = '1'
    setTenantId(tenantId, true)
    console.log('租户ID无效，已设置默认值:', tenantId)
  }
  
  return tenantId
}
