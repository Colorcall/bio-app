/**
 * Bio AI - 知识库API
 * 
 * 对应后端 /ai-api/v1/knowledge-bases 相关接口
 */

import bioAiRequest from './request'
import type {
  CommonResult,
  KnowledgeBaseVO,
  KnowledgeBaseCreateRequest,
  KnowledgeBaseUpdateRequest,
  DocumentVO,
  VectorSearchResult,
  VectorSearchRequest
} from './types'

const API_PREFIX = '/ai-api/v1'

// ========== 知识库管理 ==========

/** 获取知识库列表 */
export const getKnowledgeBaseList = (): Promise<CommonResult<KnowledgeBaseVO[]>> => {
  return bioAiRequest.get(`${API_PREFIX}/knowledge-bases`)
}

/** 获取知识库详情 */
export const getKnowledgeBase = (id: string): Promise<CommonResult<KnowledgeBaseVO>> => {
  return bioAiRequest.get(`${API_PREFIX}/knowledge-bases/${id}`)
}

/** 创建知识库 */
export const createKnowledgeBase = (data: KnowledgeBaseCreateRequest): Promise<CommonResult<KnowledgeBaseVO>> => {
  return bioAiRequest.post(`${API_PREFIX}/knowledge-bases`, data)
}

/** 更新知识库 */
export const updateKnowledgeBase = (id: string, data: KnowledgeBaseUpdateRequest): Promise<CommonResult<KnowledgeBaseVO>> => {
  return bioAiRequest.put(`${API_PREFIX}/knowledge-bases/${id}`, data)
}

/** 删除知识库 */
export const deleteKnowledgeBase = (id: string): Promise<CommonResult<boolean>> => {
  return bioAiRequest.delete(`${API_PREFIX}/knowledge-bases/${id}`)
}

// ========== 文档管理 ==========

/** 获取文档列表 */
export const getDocumentList = (knowledgeBaseId: string): Promise<CommonResult<DocumentVO[]>> => {
  return bioAiRequest.get(`${API_PREFIX}/knowledge-bases/${knowledgeBaseId}/documents`)
}

/** 上传文档 */
export const uploadDocument = (knowledgeBaseId: string, file: File): Promise<CommonResult<DocumentVO>> => {
  const formData = new FormData()
  formData.append('file', file)
  return bioAiRequest.post(`${API_PREFIX}/knowledge-bases/${knowledgeBaseId}/documents`, formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

/** 批量上传文档 */
export const uploadDocuments = (knowledgeBaseId: string, files: File[]): Promise<CommonResult<DocumentVO[]>> => {
  const formData = new FormData()
  files.forEach(file => formData.append('files', file))
  return bioAiRequest.post(`${API_PREFIX}/knowledge-bases/${knowledgeBaseId}/documents/batch`, formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

/** 删除文档 */
export const deleteDocument = (knowledgeBaseId: string, documentId: string): Promise<CommonResult<boolean>> => {
  return bioAiRequest.delete(`${API_PREFIX}/knowledge-bases/${knowledgeBaseId}/documents/${documentId}`)
}

/** 重新处理文档 */
export const reprocessDocument = (knowledgeBaseId: string, documentId: string): Promise<CommonResult<DocumentVO>> => {
  return bioAiRequest.post(`${API_PREFIX}/knowledge-bases/${knowledgeBaseId}/documents/${documentId}/reprocess`)
}

/** 获取文档处理状态 */
export const getDocumentStatus = (knowledgeBaseId: string, documentId: string): Promise<CommonResult<DocumentVO>> => {
  return bioAiRequest.get(`${API_PREFIX}/knowledge-bases/${knowledgeBaseId}/documents/${documentId}`)
}

/** 异步上传文档（带进度跟踪） */
export const uploadDocumentAsync = (knowledgeBaseId: string, file: File): Promise<CommonResult<any>> => {
  const formData = new FormData()
  formData.append('file', file)
  return bioAiRequest.post(`${API_PREFIX}/knowledge-bases/${knowledgeBaseId}/documents/async`, formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

/** 获取任务状态 */
export const getTaskStatus = (taskId: string): Promise<CommonResult<any>> => {
  return bioAiRequest.get(`${API_PREFIX}/tasks/${taskId}`)
}

// ========== 向量检索 ==========

/** 向量检索 */
export const searchVectors = (knowledgeBaseId: string, data: VectorSearchRequest): Promise<CommonResult<VectorSearchResult[]>> => {
  return bioAiRequest.post(`${API_PREFIX}/knowledge-bases/${knowledgeBaseId}/search`, data)
}

/** 跨知识库检索 */
export const searchAcrossKnowledgeBases = (
  knowledgeBaseIds: string[],
  data: VectorSearchRequest
): Promise<CommonResult<VectorSearchResult[]>> => {
  return bioAiRequest.post(`${API_PREFIX}/knowledge-bases/search`, { ...data, knowledgeBaseIds })
}
