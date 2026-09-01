/**
 * Bio AI - 分析报告API
 * 
 * 对应后端 /ai-api/v1/reports 相关接口
 */

import request from '@/config/axios'
import type {
  CommonResult,
  PageParam,
  PageResult,
  ReportVO
} from './types'

const API_PREFIX = '/ai-api/v1'

// ========== 报告管理 ==========

/** 获取报告列表 */
export const getReportList = (params?: PageParam): Promise<CommonResult<PageResult<ReportVO>>> => {
  return request.get({ url: `${API_PREFIX}/reports`, params })
}

/** 获取报告详情 */
export const getReport = (id: string): Promise<CommonResult<ReportVO>> => {
  return request.get({ url: `${API_PREFIX}/reports/${id}` })
}

/** 删除报告 */
export const deleteReport = (id: string): Promise<CommonResult<boolean>> => {
  return request.delete({ url: `${API_PREFIX}/reports/${id}` })
}

/** 获取报告HTML内容 */
export const getReportHtml = (id: string): Promise<CommonResult<string>> => {
  return request.get({ url: `${API_PREFIX}/reports/${id}/html` })
}

// ========== 从分析结果生成报告 ==========

/** 从已保存的分析结果生成报告 */
export const generateReportFromAnalysis = (data: {
  title: string
  format?: string
  includeCharts?: boolean
  analysisResultIds: string[]
  additionalNotes?: string
  ragChunks?: Array<{ content: string; source: string; score: number; kb_name: string }>
  narrativeStyle?: string
  reportTemplate?: string
  autoOrganize?: boolean
  includeRecommendations?: boolean
}): Promise<CommonResult<{ id: string }>> => {
  return request.post({
    url: `${API_PREFIX}/reports/generate-from-analysis`,
    data: {
      title: data.title,
      format: data.format,
      include_charts: data.includeCharts,
      analysis_result_ids: data.analysisResultIds,
      additional_notes: data.additionalNotes,
      rag_chunks: data.ragChunks,
      narrative_style: data.narrativeStyle,
      report_template: data.reportTemplate,
      auto_organize: data.autoOrganize,
      include_recommendations: data.includeRecommendations,
    },
  })
}

// Phase 2: Preview executive summary before generating
export const previewReport = (data: {
  analysisResultIds: string[]
  narrativeStyle?: string
  reportTemplate?: string
  includeRecommendations?: boolean
}): Promise<CommonResult<{ executive_summary: string; suggestions: string[] }>> => {
  return request.post({
    url: `${API_PREFIX}/reports/preview`,
    data: {
      analysis_result_ids: data.analysisResultIds,
      narrative_style: data.narrativeStyle,
      report_template: data.reportTemplate,
      include_recommendations: data.includeRecommendations,
    },
  })
}
