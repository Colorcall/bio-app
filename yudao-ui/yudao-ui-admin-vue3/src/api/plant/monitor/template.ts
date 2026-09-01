import request from '@/config/axios'
import type { PageParam } from '@/types/global.d'

export interface MonitorTemplateVO {
  id: number
  name: string
  type: number // 1: 乔木层, 2: 灌木层, 3: 草本层
  typeName?: string
  fields: MonitorTemplateField[]
  status: number // 0: 禁用, 1: 启用
  remark?: string
  createTime: Date
  tenantId?: number
}

export interface MonitorTemplateField {
  id?: number
  templateId?: number
  fieldName: string
  fieldCode: string
  fieldType: string // 字段类型: text, number, date, select
  required: boolean
  defaultValue?: string
  options?: string[] // 针对select类型
  unit?: string // 单位
  remark?: string
  sort: number
}

export interface MonitorTemplatePageReqVO extends PageParam {
  name?: string
  type?: number
  status?: number
  createTime?: Date[]
}

// 查询监测模板列表
export const getMonitorTemplatePage = (params: MonitorTemplatePageReqVO) => {
  return request.get({ url: '/plant/monitor/template/page', params })
}

// 查询监测模板详情
export const getMonitorTemplate = (id: number) => {
  return request.get({ url: `/plant/monitor/template/get?id=${id}` })
}

// 新增监测模板
export const createMonitorTemplate = (data: MonitorTemplateVO) => {
  return request.post({ url: '/plant/monitor/template/create', data })
}

// 修改监测模板
export const updateMonitorTemplate = (data: MonitorTemplateVO) => {
  return request.put({ url: '/plant/monitor/template/update', data })
}

// 删除监测模板
export const deleteMonitorTemplate = (id: number) => {
  return request.delete({ url: `/plant/monitor/template/delete?id=${id}` })
}

// 导出监测模板
export const exportMonitorTemplate = (params: MonitorTemplatePageReqVO) => {
  return request.download({ url: '/plant/monitor/template/export', params })
}

// 获取监测模板列表（精简版），主要用于下拉选择
export const getSimpleTemplates = (type?: number) => {
  return request.get({ url: '/plant/monitor/template/simple-list', params: { type } })
}

// 按类型获取监测模板列表
export const getTemplateListByTypeApi = (type: number) => {
  return request.get({ url: '/plant/monitor/template/list-by-type', params: { type } })
}

// 获取监测模板字段列表
export const getTemplateFields = (templateId: number) => {
  return request.get({ url: '/plant/monitor/template/fields', params: { templateId } })
}

// 修改模板状态
export const updateTemplateStatus = (id: number, status: number) => {
  return request.put({ url: `/plant/monitor/template/update-status?id=${id}&status=${status}` })
}
