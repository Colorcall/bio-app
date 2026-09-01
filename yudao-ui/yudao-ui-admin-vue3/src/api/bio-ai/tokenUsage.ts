/**
 * Bio AI - Token用量追踪API
 * 
 * 对应后端 /ai-api/v1/usage 相关接口
 */

import { bioAiHttp } from './request'

const API_PREFIX = '/ai-api/v1'

/** 日/月使用量详情 */
export interface UsageDetailVO {
  total_tokens: number
  prompt_tokens?: number
  completion_tokens?: number
  total_requests?: number
}

/** 预算状态 */
export interface BudgetStatusVO {
  allowed: boolean
  daily_remaining: number
  monthly_remaining: number
  reason?: string
}

/** Token用量摘要 */
export interface TokenUsageSummaryVO {
  today: UsageDetailVO
  this_month: UsageDetailVO
  budget: BudgetStatusVO
  error?: string
}

/** 按模型的使用量明细 */
export interface ModelUsageVO {
  model: string
  prompt_tokens: number
  completion_tokens: number
  total_tokens: number
  request_count: number
}

/** 获取Token用量摘要 */
export const getTokenUsageSummary = (): Promise<TokenUsageSummaryVO> => {
  return bioAiHttp.get(`${API_PREFIX}/usage/summary`).then(res => {
    if (res && res.data) {
      return res.data
    }
    return {
      today: { total_tokens: 0, total_requests: 0 },
      this_month: { total_tokens: 0, total_requests: 0 },
      budget: { allowed: true, daily_remaining: -1, monthly_remaining: -1 }
    }
  }).catch(() => {
    return {
      today: { total_tokens: 0, total_requests: 0 },
      this_month: { total_tokens: 0, total_requests: 0 },
      budget: { allowed: true, daily_remaining: -1, monthly_remaining: -1 },
      error: '获取用量数据失败'
    }
  })
}

// ========== Budget Management ==========

/** 租户预算配置 */
export interface TenantBudgetVO {
  tenant_id: number
  daily_token_limit: number
  monthly_token_limit: number
  enabled: boolean
  remark?: string
  create_time?: string
  update_time?: string
}

/** 预算列表响应 */
export interface BudgetListVO {
  total: number
  page: number
  page_size: number
  items: TenantBudgetVO[]
}

/** 获取预算列表 */
export const getBudgetList = (page: number = 1, pageSize: number = 20): Promise<BudgetListVO> => {
  return bioAiHttp.get(`${API_PREFIX}/budget/list`, { page, page_size: pageSize }).then(res => {
    if (res && res.data) {
      return res.data
    }
    return { total: 0, page: 1, page_size: pageSize, items: [] }
  })
}

/** 获取指定租户预算 */
export const getTenantBudget = (tenantId: number): Promise<any> => {
  return bioAiHttp.get(`${API_PREFIX}/budget/${tenantId}`).then(res => {
    if (res && res.data) {
      return res.data
    }
    return null
  })
}

/** 创建或更新预算配置 */
export const saveTenantBudget = (data: TenantBudgetVO): Promise<boolean> => {
  return bioAiHttp.post(`${API_PREFIX}/budget`, data).then(res => {
    return res && res.code === 0
  }).catch(() => false)
}

/** 删除预算配置 */
export const deleteTenantBudget = (tenantId: number): Promise<boolean> => {
  return bioAiHttp.delete(`${API_PREFIX}/budget/${tenantId}`).then(res => {
    return res && res.code === 0
  }).catch(() => false)
}
