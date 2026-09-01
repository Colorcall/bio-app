/**
 * Bio AI - Wiki知识百科 API
 *
 * 对应后端 /ai-api/v1/wiki 相关接口
 */

import bioAiRequest from './request'
import type { CommonResult } from './types'

const API_PREFIX = '/ai-api/v1'

// ========== 类型定义 ==========

/** Wiki页面摘要 */
export interface WikiPageSummary {
  id: number
  slug: string
  title: string
  summary: string
  category: string
  status: string
  tags: string[]
  source_type?: string
  source_id?: string
  updated_at?: string
}

/** Wiki页面详情 */
export interface WikiPageDetail extends WikiPageSummary {
  content: string
  frontmatter?: Record<string, any>
  created_by?: number
  created_at?: string
  version?: number
}

/** Wiki查询请求 */
export interface WikiQueryRequest {
  question: string
  max_pages?: number
  category?: string
}

/** Wiki查询响应 */
export interface WikiQueryResponse {
  answer: string
  sources: WikiPageSummary[]
  follow_ups: string[]
}

/** Wiki摄入请求 */
export interface WikiIngestRequest {
  source_id: string
  source_type: string
  max_pages?: number
  title?: string
}

/** Wiki摄入响应 */
export interface WikiIngestResponse {
  pages_created: number
  pages_updated: number
  page_ids: number[]
  message: string
}

/** Wiki页面更新请求 */
export interface WikiPageUpdateRequest {
  title?: string
  content?: string
  summary?: string
  category?: string
  tags?: string[]
  status?: string
}

/** Wiki统计响应 */
export interface WikiStatsResponse {
  total_pages: number
  published_pages: number
  draft_pages: number
  total_links: number
  categories: Record<string, number>
}

/** Wiki Lint Issue */
export interface WikiLintIssue {
  page_id?: number
  slug?: string
  issue_type: string
  severity: string
  message: string
}

/** Wiki Lint 响应 */
export interface WikiLintResponse {
  total_issues: number
  fixed_count: number
  issues: WikiLintIssue[]
}

/** Wiki图谱响应 */
export interface WikiGraphResponse {
  nodes: Array<{ id: number; slug: string; title: string; category: string }>
  edges: Array<{ from_id: number; to_id: number; relation_type: string }>
}

// ========== 查询 ==========

/** Wiki智能问答 */
export const queryWiki = (data: WikiQueryRequest): Promise<CommonResult<WikiQueryResponse>> => {
  return bioAiRequest.post(`${API_PREFIX}/wiki/query`, data)
}

// ========== 混合搜索 (Phase 1) ==========

export interface WikiSearchRequest {
  query: string
  top_k?: number
  category?: string
  status?: string
  min_score?: number
}

export interface WikiSearchHit {
  page_id: number
  title: string
  slug: string
  summary?: string
  category?: string
  score: number
  match_type: 'vector' | 'keyword' | 'hybrid'
}

export interface WikiSearchResponse {
  query: string
  total: number
  results: WikiSearchHit[]
}

/** 混合搜索 Wiki 页面（向量 + 关键字 RRF 融合）。 */
export const searchWiki = (data: WikiSearchRequest): Promise<CommonResult<WikiSearchResponse>> => {
  return bioAiRequest.post(`${API_PREFIX}/wiki/search`, data)
}

/** 重建 Wiki 向量索引（管理员）。 */
export const reindexWiki = (): Promise<CommonResult<{ indexed: number; tenant_id: number }>> => {
  return bioAiRequest.post(`${API_PREFIX}/wiki/reindex`)
}

// ========== 摄入 ==========

/** 同步摄入来源 */
export const ingestWikiSource = (data: WikiIngestRequest): Promise<CommonResult<WikiIngestResponse>> => {
  return bioAiRequest.post(`${API_PREFIX}/wiki/ingest`, data)
}

/** 异步摄入来源（JobQueue） */
export const ingestWikiSourceAsync = (data: WikiIngestRequest): Promise<CommonResult<any>> => {
  return bioAiRequest.post(`${API_PREFIX}/wiki/ingest/async`, data)
}

/** 上传文件并异步摄入（JobQueue） */
export const ingestWikiFileAsync = (
  file: File,
  title?: string,
  maxPages: number = 5
): Promise<CommonResult<any>> => {
  const formData = new FormData()
  formData.append('file', file)
  if (title) {
    formData.append('title', title)
  }
  formData.append('max_pages', String(maxPages))
  return bioAiRequest.post(`${API_PREFIX}/wiki/ingest/file`, formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

/** 批量摄入 */
export const batchIngestWiki = (items: WikiIngestRequest[]): Promise<CommonResult<WikiIngestResponse[]>> => {
  return bioAiRequest.post(`${API_PREFIX}/wiki/batch-ingest`, { items })
}

/** 重新摄入来源 */
export const reingestWikiSource = (sourceId: string): Promise<CommonResult<WikiIngestResponse>> => {
  return bioAiRequest.post(`${API_PREFIX}/wiki/reingest/${sourceId}`)
}

// ========== 页面管理 ==========

/** 获取页面列表 */
export const getWikiPages = (params?: {
  keyword?: string
  category?: string
  status?: string
}): Promise<CommonResult<WikiPageSummary[]>> => {
  return bioAiRequest.get(`${API_PREFIX}/wiki/pages`, { params })
}

/** 获取页面详情 */
export const getWikiPage = (pageId: number): Promise<CommonResult<WikiPageDetail>> => {
  return bioAiRequest.get(`${API_PREFIX}/wiki/pages/${pageId}`)
}

/** 根据slug获取页面 */
export const getWikiPageBySlug = (slug: string): Promise<CommonResult<WikiPageDetail>> => {
  return bioAiRequest.get(`${API_PREFIX}/wiki/pages/by-slug/${slug}`)
}

/** 更新Wiki页面 */
export const updateWikiPage = (
  pageId: number,
  data: WikiPageUpdateRequest
): Promise<CommonResult<WikiPageDetail>> => {
  return bioAiRequest.put(`${API_PREFIX}/wiki/pages/${pageId}`, data)
}

/** 删除Wiki页面 */
export const deleteWikiPage = (pageId: number): Promise<CommonResult<boolean>> => {
  return bioAiRequest.delete(`${API_PREFIX}/wiki/pages/${pageId}`)
}

// ========== 图谱 ==========

/** 获取页面知识图谱 */
export const getWikiPageGraph = (pageId: number): Promise<CommonResult<WikiGraphResponse>> => {
  return bioAiRequest.get(`${API_PREFIX}/wiki/pages/${pageId}/graph`)
}

// ========== 维护 ==========

/** 运行Wiki维护检查 */
export const runWikiLint = (data: {
  fix?: boolean
  scope?: string
}): Promise<CommonResult<WikiLintResponse>> => {
  return bioAiRequest.post(`${API_PREFIX}/wiki/lint`, data)
}

// ========== 统计 ==========

/** 获取Wiki统计 */
export const getWikiStats = (): Promise<CommonResult<WikiStatsResponse>> => {
  return bioAiRequest.get(`${API_PREFIX}/wiki/stats`)
}

// ========== 分析提升 ==========

/** 手动将分析结果提升为Wiki页面 */
export const promoteAnalysisToWiki = (reportId: string): Promise<CommonResult<any>> => {
  return bioAiRequest.post(`${API_PREFIX}/wiki/promote/analysis/${reportId}`)
}

// ========== 摄入辅助：列表加载 ==========

/** 获取分析结果列表（用于摄入对话框下拉选择） */
export const getAnalysisResultsForIngest = (): Promise<CommonResult<Array<{
  id: string
  title?: string
  analysis_type?: string
  created_at?: string
}>>> => {
  return bioAiRequest.get(`${API_PREFIX}/analysis-results`, { params: { page: 1, size: 100 } })
}

// ========== 知识图谱 (graphify-inspired) ==========

/** 图谱节点 */
export interface WikiGraphNode {
  id: string            // "p:<pageId>" | "c:<conceptId>"
  label: string
  type: 'page' | 'concept'
  category?: string
  concept_type?: string
  community?: number
  pagerank: number
  degree: number
  slug?: string
  page_id?: number
  concept_id?: number
}

/** 图谱边 */
export interface WikiGraphEdge {
  source: string
  target: string
  relation: string
  weight: number
  confidence: 'EXTRACTED' | 'INFERRED' | 'AMBIGUOUS'
}

/** 完整图谱数据 */
export interface WikiGraphData {
  nodes: WikiGraphNode[]
  edges: WikiGraphEdge[]
}

/** 图谱统计 */
export interface WikiGraphStats {
  nodes: number
  edges: number
  communities: number
  pages: number
  concepts: number
  god_nodes: Array<{
    id: string; label: string; type: string
    degree: number; pagerank: number; score: number
  }>
  surprising_connections: Array<{
    source: string; source_label: string
    target: string; target_label: string
    relation: string; confidence: string
    score: number; why: string
  }>
  suggested_questions: string[]
}

/** 重建 Wiki 知识图谱（LLM 抽取概念+关系，后台任务） */
export const rebuildWikiGraph = (
  payload?: { page_ids?: number[]; sync?: boolean }
): Promise<CommonResult<any>> => {
  return bioAiRequest.post(`${API_PREFIX}/wiki/graph/rebuild`, payload || {}, {
    params: payload?.sync ? { sync: 'true' } : undefined,
  })
}

/** 运行社区检测 / PageRank 分析（不触发 LLM，秒级返回） */
export const analyzeWikiGraph = (): Promise<CommonResult<WikiGraphStats>> => {
  return bioAiRequest.post(`${API_PREFIX}/wiki/graph/analyze`)
}

/** 获取完整图谱数据（供 vis.js 渲染） */
export const getWikiGraphData = (): Promise<CommonResult<WikiGraphData>> => {
  return bioAiRequest.get(`${API_PREFIX}/wiki/graph/data`)
}

/** 获取图谱洞察（上帝节点/跨社区连接/建议问题） */
export const getWikiGraphStats = (): Promise<CommonResult<WikiGraphStats>> => {
  return bioAiRequest.get(`${API_PREFIX}/wiki/graph/stats`)
}
