/**
 * Bio AI - 统计信息API
 * 
 * 对应后端 /ai-api/v1/statistics 相关接口
 */

import { bioAiHttp } from './request'

const API_PREFIX = '/ai-api/v1'

/** AI服务统计概览 */
export interface BioAiStatisticsOverviewVO {
  modelCount: number
  knowledgeBaseCount: number
  documentCount: number
  conversationCount: number
  wikiArticleCount: number
  reportCount: number
}

/** 获取AI服务统计概览 */
export const getBioAiStatisticsOverview = (): Promise<BioAiStatisticsOverviewVO> => {
  return bioAiHttp.get(`${API_PREFIX}/statistics/overview`).then(res => {
    // 处理响应，返回data部分
    if (res && res.data) {
      return res.data
    }
    // 返回默认值
    return {
      modelCount: 0,
      knowledgeBaseCount: 0,
      documentCount: 0,
      conversationCount: 0,
      wikiArticleCount: 0,
      reportCount: 0
    }
  }).catch(() => {
    // 出错时返回默认值
    return {
      modelCount: 0,
      knowledgeBaseCount: 0,
      documentCount: 0,
      conversationCount: 0,
      wikiArticleCount: 0,
      reportCount: 0
    }
  })
}
