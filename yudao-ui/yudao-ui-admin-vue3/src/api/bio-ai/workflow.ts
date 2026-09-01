/**
 * Bio AI - 工作流API
 * 
 * 对应后端 /ai-api/v1/workflow 相关接口
 */

import request from '@/config/axios'
import type {
  CommonResult,
  WorkflowVO,
  WorkflowCreateRequest,
  WorkflowUpdateRequest,
  WorkflowExecuteRequest,
  WorkflowExecutionVO,
  WorkflowExecutionSummary,
  HumanConfirmRequest,
  ToolDefinition,
  WorkflowTemplate,
  WorkflowStatus,
  ExecutionStatus
} from './types'

const API_PREFIX = '/ai-api/v1'

// ========== 工作流定义 ==========

/** 获取工作流列表 */
export const getWorkflowList = (status?: WorkflowStatus): Promise<CommonResult<WorkflowVO[]>> => {
  const params = status ? { status } : {}
  return request.get({ url: `${API_PREFIX}/workflow`, params })
}

/** 获取工作流详情 */
export const getWorkflow = (id: string): Promise<CommonResult<WorkflowVO>> => {
  return request.get({ url: `${API_PREFIX}/workflow/${id}` })
}

/** 创建工作流 */
export const createWorkflow = (data: WorkflowCreateRequest): Promise<CommonResult<WorkflowVO>> => {
  return request.post({ url: `${API_PREFIX}/workflow`, data })
}

/** 更新工作流 */
export const updateWorkflow = (id: string, data: WorkflowUpdateRequest): Promise<CommonResult<WorkflowVO>> => {
  return request.put({ url: `${API_PREFIX}/workflow/${id}`, data })
}

/** 删除工作流 */
export const deleteWorkflow = (id: string): Promise<CommonResult<boolean>> => {
  return request.delete({ url: `${API_PREFIX}/workflow/${id}` })
}

/** 激活工作流 */
export const activateWorkflow = (id: string): Promise<CommonResult<WorkflowVO>> => {
  return request.post({ url: `${API_PREFIX}/workflow/${id}/activate` })
}

/** 禁用工作流 */
export const disableWorkflow = (id: string): Promise<CommonResult<WorkflowVO>> => {
  return request.post({ url: `${API_PREFIX}/workflow/${id}/disable` })
}

// ========== 工作流执行 ==========

/** 执行工作流 */
export const executeWorkflow = (
  id: string,
  data?: WorkflowExecuteRequest
): Promise<CommonResult<WorkflowExecutionVO>> => {
  return request.post({ url: `${API_PREFIX}/workflow/${id}/execute`, data })
}

/** 获取执行记录列表 */
export const getExecutionList = (params?: {
  workflowId?: string
  status?: ExecutionStatus
  limit?: number
}): Promise<CommonResult<WorkflowExecutionSummary[]>> => {
  return request.get({ url: `${API_PREFIX}/workflow/executions`, params })
}

/** 获取执行详情 */
export const getExecution = (executionId: string): Promise<CommonResult<WorkflowExecutionVO>> => {
  return request.get({ url: `${API_PREFIX}/workflow/executions/${executionId}` })
}

/** 获取执行状态 (别名) */
export const getExecutionStatus = getExecution

/** 审批人工节点 */
export const approveHumanNode = (
  executionId: string,
  nodeId: string,
  data: { action: 'approve' | 'reject'; comment?: string }
): Promise<CommonResult<boolean>> => {
  return request.post({ url: `${API_PREFIX}/workflow/executions/${executionId}/nodes/${nodeId}/approve`, data })
}

/** 人工确认 */
export const humanConfirm = (data: HumanConfirmRequest): Promise<CommonResult<boolean>> => {
  return request.post({ url: `${API_PREFIX}/workflow/executions/${data.executionId}/confirm`, data })
}

/** 取消执行 */
export const cancelExecution = (executionId: string): Promise<CommonResult<boolean>> => {
  return request.post({ url: `${API_PREFIX}/workflow/executions/${executionId}/cancel` })
}

// ========== 工具 ==========

/** 获取可用工具列表 */
export const getToolList = (category?: string): Promise<CommonResult<ToolDefinition[]>> => {
  const params = category ? { category } : {}
  return request.get({ url: `${API_PREFIX}/workflow/tools`, params })
}

// ========== 模板 ==========

/** 获取模板列表 */
export const getTemplateList = (): Promise<CommonResult<WorkflowTemplate[]>> => {
  return request.get({ url: `${API_PREFIX}/workflow/templates` })
}

/** 使用模板创建工作流 */
export const useTemplate = (templateId: string, name?: string): Promise<CommonResult<WorkflowVO>> => {
  return request.post({
    url: `${API_PREFIX}/workflow/templates/${templateId}/use`,
    params: { name }
  })
}

// ========== Template Marketplace (Phase 4.4) ==========

/** 导出工作流模板为JSON */
export const exportTemplate = (templateId: string): Promise<CommonResult<Record<string, any>>> => {
  return request.get({ url: `${API_PREFIX}/workflow/templates/${templateId}/export` })
}

/** 导入工作流模板JSON */
export const importTemplate = (bundle: Record<string, any>, name?: string): Promise<CommonResult<WorkflowVO>> => {
  return request.post({
    url: `${API_PREFIX}/workflow/templates/import`,
    data: bundle,
    params: name ? { name } : {}
  })
}

// ========== Job Queue (Phase 4.5) ==========

/** 获取任务列表 */
export const getJobList = (params?: {
  status?: string
  limit?: number
}): Promise<CommonResult<any[]>> => {
  return request.get({ url: `${API_PREFIX}/jobs`, params })
}

/** 获取任务详情 */
export const getJob = (jobId: string): Promise<CommonResult<any>> => {
  return request.get({ url: `${API_PREFIX}/jobs/${jobId}` })
}

/** 取消任务 */
export const cancelJob = (jobId: string): Promise<CommonResult<boolean>> => {
  return request.post({ url: `${API_PREFIX}/jobs/${jobId}/cancel` })
}

/** 重试任务 */
export const retryJob = (jobId: string): Promise<CommonResult<any>> => {
  return request.post({ url: `${API_PREFIX}/jobs/${jobId}/retry` })
}

// ========== 示例工作流 ==========

/** 示例信息 */
export interface ExampleInfo {
  id: string
  name: string
  description: string
  nodeCount: number
  hasCondition: boolean
  hasHumanReview: boolean
}

/** 获取示例工作流列表 */
export const getExampleList = (): Promise<CommonResult<ExampleInfo[]>> => {
  return request.get({ url: `${API_PREFIX}/workflow/examples/list` })
}

/** 获取默认示例工作流 */
export const getDefaultExample = (): Promise<CommonResult<WorkflowVO>> => {
  return request.get({ url: `${API_PREFIX}/workflow/examples/default` })
}

/** 从示例创建工作流 */
export const createFromExample = (exampleId: string, name?: string): Promise<CommonResult<WorkflowVO>> => {
  return request.post({
    url: `${API_PREFIX}/workflow/examples/${exampleId}/create`,
    params: name ? { name } : {}
  })
}
