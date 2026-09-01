/**
 * Bio AI - 数据分析API
 * 
 * 对应后端 /ai-api/v1/analysis 相关接口
 */

import request from '@/config/axios'
import type {
  CommonResult,
  QuickAnalysisRequest,
  QuickAnalysisResponse,
  BiodiversityMetrics,
  AnalysisType
} from './types'

const API_PREFIX = '/ai-api/v1'

// ========== 快速分析 ==========

/** 快速分析 */
export const quickAnalysis = (data: QuickAnalysisRequest): Promise<CommonResult<QuickAnalysisResponse>> => {
  return request.post({ url: `${API_PREFIX}/analysis/quick`, data })
}

/** 快速分析（简化版） */
export const askQuestion = (question: string): Promise<CommonResult<QuickAnalysisResponse>> => {
  return request.get({ url: `${API_PREFIX}/analysis/quick`, params: { question } })
}

// ========== 指标统计 ==========

/** 获取生物多样性指标 */
export const getBiodiversityMetrics = (): Promise<CommonResult<BiodiversityMetrics>> => {
  return request.get({ url: `${API_PREFIX}/analysis/metrics` })
}

/** 计算指定区域的生物多样性指标 */
export const calculateMetrics = (params: {
  region?: string
  startDate?: string
  endDate?: string
}): Promise<CommonResult<BiodiversityMetrics>> => {
  return request.get({ url: `${API_PREFIX}/analysis/metrics/calculate`, params })
}

// ========== 趋势分析 ==========

/** 获取趋势数据 */
export const getTrendData = (params: {
  indicator: string
  timeRange?: 'week' | 'month' | 'quarter' | 'year'
  startDate?: string
  endDate?: string
}): Promise<CommonResult<{
  labels: string[]
  datasets: Array<{
    label: string
    data: number[]
  }>
}>> => {
  return request.get({ url: `${API_PREFIX}/analysis/trends`, params })
}

/** 物种数量趋势 */
export const getSpeciesCountTrend = (timeRange?: string): Promise<CommonResult<any>> => {
  return getTrendData({ indicator: 'species_count', timeRange: timeRange as any })
}

/** 个体数量趋势 */
export const getIndividualCountTrend = (timeRange?: string): Promise<CommonResult<any>> => {
  return getTrendData({ indicator: 'individual_count', timeRange: timeRange as any })
}

// ========== 分析类型 ==========

/** 获取可用的分析类型 */
export const getAnalysisTypes = (): Promise<CommonResult<Array<{
  type: AnalysisType
  name: string
  description: string
}>>> => {
  return request.get({ url: `${API_PREFIX}/analysis/types` })
}

/** 执行特定类型分析 */
export const executeAnalysis = (
  type: AnalysisType,
  params?: Record<string, any>
): Promise<CommonResult<QuickAnalysisResponse>> => {
  return request.post({
    url: `${API_PREFIX}/analysis/execute`,
    data: { analysisType: type, parameters: params }
  })
}

// ========== Phase 1: 概念列表 ==========

/** 获取预定义的分析概念 */
export const getConcepts = (): Promise<CommonResult<Record<string, { name: string; description: string; prompt_template: string }>>> => {
  return request.get({ url: `${API_PREFIX}/concepts` })
}

// ========== Phase 1: 分析版本历史 ==========

/** 获取分析结果的版本历史链 */
export const getAnalysisHistory = (resultId: string): Promise<CommonResult<any[]>> => {
  return request.get({ url: `${API_PREFIX}/analysis-results/${resultId}/history` })
}

// ========== Phase 2: 分析建议 ==========

/** 根据数据特征获取智能分析建议 */
export const suggestAnalyses = (data: {
  columns: string[]
  data_sample: Record<string, any>
}): Promise<CommonResult<Array<{
  type: string
  name: string
  reason: string
  confidence: 'high' | 'medium' | 'low'
  suggested_question: string
}>>> => {
  return request.post({ url: `${API_PREFIX}/analysis/suggest`, data })
}

// ========== Phase 4: Data Upload and Preview ==========

/** 获取数据源列表 */
export const getDatasources = (): Promise<CommonResult<Array<{
  id: string
  name: string
  type: string
  row_count?: number
  created_at?: string
}>>> => {
  return request.get({ url: `${API_PREFIX}/datasources` })
}

/** 预览数据源内容 */
export const previewDatasource = (datasourceId: string, limit: number = 100): Promise<CommonResult<{
  columns: Array<{ name: string; type: string }>
  rows: any[]
  total_rows: number
}>> => {
  return request.get({ url: `${API_PREFIX}/datasources/${datasourceId}/preview`, params: { limit } })
}
