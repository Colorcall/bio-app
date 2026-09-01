/**
 * Bio AI - 数据源API
 * 
 * 对应后端 /ai-api/v1/datasource 相关接口
 */

import bioAiRequest from './request'
import type {
  CommonResult,
  DatasourceVO,
  DatasourceCreateRequest,
  DatasourceUpdateRequest,
  DatasourceTestRequest,
  DatasourceTestResult,
  DatabaseSchema,
  TableSchema
} from './types'

const API_PREFIX = '/ai-api/v1'

// ========== 数据源管理 ==========

/** 测试数据源连接 */
export const testDatasourceConnection = (data: DatasourceTestRequest): Promise<CommonResult<DatasourceTestResult>> => {
  return bioAiRequest.post(`${API_PREFIX}/datasource/test`, data)
}

/** 获取数据源列表 */
export const getDatasourceList = (): Promise<CommonResult<DatasourceVO[]>> => {
  return bioAiRequest.get(`${API_PREFIX}/datasource`)
}

/** 获取数据源详情 */
export const getDatasource = (id: string): Promise<CommonResult<DatasourceVO>> => {
  return bioAiRequest.get(`${API_PREFIX}/datasource/${id}`)
}

/** 创建数据源 */
export const createDatasource = (data: DatasourceCreateRequest): Promise<CommonResult<DatasourceVO>> => {
  return bioAiRequest.post(`${API_PREFIX}/datasource`, data)
}

/** 更新数据源 */
export const updateDatasource = (id: string, data: DatasourceUpdateRequest): Promise<CommonResult<DatasourceVO>> => {
  return bioAiRequest.put(`${API_PREFIX}/datasource/${id}`, data)
}

/** 删除数据源 */
export const deleteDatasource = (id: string): Promise<CommonResult<boolean>> => {
  return bioAiRequest.delete(`${API_PREFIX}/datasource/${id}`)
}

// ========== 连接状态 ==========

/** 更新数据源连接状态 */
export const refreshDatasourceStatus = (id: string): Promise<CommonResult<DatasourceVO>> => {
  return bioAiRequest.post(`${API_PREFIX}/datasource/${id}/refresh`)
}

// ========== Schema ==========

/** 获取数据库Schema */
export const getDatabaseSchema = (id: string): Promise<CommonResult<DatabaseSchema>> => {
  return bioAiRequest.get(`${API_PREFIX}/datasource/${id}/schema`)
}

/** 获取表列表 */
export const getTableList = (id: string): Promise<CommonResult<string[]>> => {
  return bioAiRequest.get(`${API_PREFIX}/datasource/${id}/tables`)
}

/** 获取表详情 */
export const getTableSchema = (id: string, tableName: string): Promise<CommonResult<TableSchema>> => {
  return bioAiRequest.get(`${API_PREFIX}/datasource/${id}/tables/${tableName}`)
}
