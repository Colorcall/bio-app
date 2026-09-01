/**
 * Bio AI - 模型配置API
 * 
 * 对应后端 /ai-api/v1/model 相关接口
 */

import { bioAiHttp } from './request'
import type {
  CommonResult,
  ApiKeyVO,
  ApiKeyCreateRequest,
  ApiKeyUpdateRequest,
  ApiKeyVerifyResult,
  ModelVO,
  ModelConfigRequest
} from './types'

// API基础路径 (通过代理转发到 bio-ai-service)
const API_PREFIX = '/ai-api/v1'

// ========== API Key 管理 ==========

/** 获取API Key列表 */
export const getApiKeyList = (): Promise<CommonResult<ApiKeyVO[]>> => {
  return bioAiHttp.get(`${API_PREFIX}/model/api-keys`)
}

/** 获取API Key详情 */
export const getApiKey = (id: string): Promise<CommonResult<ApiKeyVO>> => {
  return bioAiHttp.get(`${API_PREFIX}/model/api-keys/${id}`)
}

/** 添加API Key */
export const createApiKey = (data: ApiKeyCreateRequest): Promise<CommonResult<ApiKeyVO>> => {
  return bioAiHttp.post(`${API_PREFIX}/model/api-keys`, data)
}

/** 更新API Key */
export const updateApiKey = (id: string, data: ApiKeyUpdateRequest): Promise<CommonResult<ApiKeyVO>> => {
  return bioAiHttp.put(`${API_PREFIX}/model/api-keys/${id}`, data)
}

/** 删除API Key */
export const deleteApiKey = (id: string): Promise<CommonResult<boolean>> => {
  return bioAiHttp.delete(`${API_PREFIX}/model/api-keys/${id}`)
}

/** 验证API Key */
export const verifyApiKey = (id: string): Promise<CommonResult<ApiKeyVerifyResult>> => {
  return bioAiHttp.post(`${API_PREFIX}/model/api-keys/${id}/verify`)
}

/** 启用API Key */
export const enableApiKey = (id: string): Promise<CommonResult<ApiKeyVO>> => {
  return bioAiHttp.post(`${API_PREFIX}/model/api-keys/${id}/enable`)
}

/** 禁用API Key */
export const disableApiKey = (id: string): Promise<CommonResult<ApiKeyVO>> => {
  return bioAiHttp.post(`${API_PREFIX}/model/api-keys/${id}/disable`)
}

// ========== 模型管理 ==========

/** 获取模型列表 */
export const getModelList = (type?: string): Promise<CommonResult<ModelVO[]>> => {
  const params = type ? { type } : {}
  return bioAiHttp.get(`${API_PREFIX}/model/list`, params)
}

/** 获取模型详情 */
export const getModel = (id: string): Promise<CommonResult<ModelVO>> => {
  return bioAiHttp.get(`${API_PREFIX}/model/${id}`)
}

/** 配置模型 */
export const configureModel = (id: string, data: ModelConfigRequest): Promise<CommonResult<ModelVO>> => {
  return bioAiHttp.put(`${API_PREFIX}/model/${id}/config`, data)
}

/** 启用模型 */
export const enableModel = (id: string): Promise<CommonResult<ModelVO>> => {
  return bioAiHttp.post(`${API_PREFIX}/model/${id}/enable`)
}

/** 禁用模型 */
export const disableModel = (id: string): Promise<CommonResult<ModelVO>> => {
  return bioAiHttp.post(`${API_PREFIX}/model/${id}/disable`)
}

/** 设置模型优先级 */
export const setModelPriority = (id: string, priority: number): Promise<CommonResult<ModelVO>> => {
  return bioAiHttp.post(`${API_PREFIX}/model/${id}/priority`, { priority })
}

/** 获取可用的对话模型 */
export const getChatModels = (): Promise<CommonResult<ModelVO[]>> => {
  return getModelList('chat')
}

/** 获取可用的嵌入模型 */
export const getEmbeddingModels = (): Promise<CommonResult<ModelVO[]>> => {
  return getModelList('embedding')
}
