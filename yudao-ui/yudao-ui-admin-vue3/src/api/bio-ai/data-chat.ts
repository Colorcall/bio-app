/**
 * Bio AI - 数据对话API
 * 
 * 对应后端 /ai-api/v1/data-chat 相关接口
 */

import bioAiRequest from './request'
import type {
  CommonResult,
  DataChatRequest,
  DataChatResponse,
  SqlExecuteRequest,
  SqlExecuteResponse,
  BIAnalyzeRequest,
  BIAnalyzeResponse,
  SaveAnalysisResultRequest,
  SavedAnalysisResult,
  RefineAnalysisRequest
} from './types'

const API_PREFIX = '/ai-api/v1'

// ========== 数据对话 ==========

/** 自然语言查询 */
export const queryWithNaturalLanguage = (data: DataChatRequest): Promise<CommonResult<DataChatResponse>> => {
  return bioAiRequest.post(`${API_PREFIX}/data-chat/query`, data)
}

/** 直接执行SQL */
export const executeSql = (data: SqlExecuteRequest): Promise<CommonResult<SqlExecuteResponse>> => {
  return bioAiRequest.post(`${API_PREFIX}/data-chat/execute-sql`, data)
}

/** 导出查询结果为CSV */
export const exportToCsv = async (datasourceId: string, sql: string): Promise<Blob> => {
  return bioAiRequest.post(`${API_PREFIX}/data-chat/export-csv`, 
    { datasource_id: datasourceId, sql }, 
    { responseType: 'blob' }
  ) as Promise<Blob>
}

/** 获取数据源表列表 */
export const getDataChatTables = (datasourceId: string): Promise<CommonResult<string[]>> => {
  return bioAiRequest.get(`${API_PREFIX}/data-chat/tables`, { params: { datasourceId } })
}

/** 获取数据源表列表（带详情） */
export const getTableList = (datasourceId: string): Promise<CommonResult<TableInfo[]>> => {
  return bioAiRequest.get(`${API_PREFIX}/data-chat/tables/${datasourceId}`)
}

interface TableInfo {
  name: string
  comment?: string
  rowCount?: number
  columnCount?: number
}

/** BI智能分析 - 含图表推荐和洞察 */
export const analyzeWithBI = (data: BIAnalyzeRequest): Promise<CommonResult<BIAnalyzeResponse>> => {
  return bioAiRequest.post(`${API_PREFIX}/data-chat/analyze`, data)
}

// ========== 辅助函数 ==========

/**
 * 下载CSV文件
 */
export const downloadCsv = async (datasourceId: string, sql: string, filename?: string) => {
  console.log('downloadCsv called with:', { datasourceId, sql: sql.substring(0, 100) + '...' })
  const blob = await exportToCsv(datasourceId, sql)
  console.log('Received blob:', { size: blob.size, type: blob.type })
  
  if (!blob || blob.size === 0) {
    throw new Error('导出数据为空')
  }
  
  const url = window.URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = filename || `query_result_${Date.now()}.csv`
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
  window.URL.revokeObjectURL(url)
}

// ========== 分析结果存储 ==========

/** 保存BI分析结果，供后续报告引用 */
export const saveAnalysisResult = (data: SaveAnalysisResultRequest): Promise<CommonResult<{ id: string }>> => {
  return bioAiRequest.post(`${API_PREFIX}/data-chat/save`, data)
}

/** 获取已保存的BI分析结果列表 */
export const listAnalysisResults = (params?: {
  datasourceId?: string
  limit?: number
}): Promise<CommonResult<SavedAnalysisResult[]>> => {
  return bioAiRequest.get(`${API_PREFIX}/analysis-results`, { params })
}

/** 获取单个已保存的BI分析结果 */
export const getAnalysisResult = (id: string): Promise<CommonResult<SavedAnalysisResult>> => {
  return bioAiRequest.get(`${API_PREFIX}/analysis-results/${id}`)
}

/** 删除已保存的BI分析结果 */
export const deleteAnalysisResult = (id: string): Promise<CommonResult<boolean>> => {
  return bioAiRequest.delete(`${API_PREFIX}/analysis-results/${id}`)
}

// ========== Phase 1: 分析优化 ==========

/** 优化分析 - 创建新版本 */
export const refineAnalysisResult = (id: string, data: RefineAnalysisRequest): Promise<CommonResult<SavedAnalysisResult>> => {
  return bioAiRequest.post(`${API_PREFIX}/data-chat/analysis-results/${id}/refine`, data)
}

/** 获取分析版本历史 */
export const getAnalysisHistory = (id: string): Promise<CommonResult<SavedAnalysisResult[]>> => {
  return bioAiRequest.get(`${API_PREFIX}/data-chat/analysis-results/${id}/history`)
}
