import request from '@/config/axios'
import type { PageParam } from '@/types/global.d'

export interface QuadratVO {
  id?: number
  name: string
  code: string
  siteId: number
  siteName?: string
  type: number
  length: number
  width: number
  area?: number
  description?: string
  createTime?: Date
}

export interface QuadratPageReqVO extends PageParam {
  name?: string
  code?: string
  siteId?: number
  type?: number
  createTime?: Date[]
}

// 查询样方列表
export const getQuadratPage = (params: QuadratPageReqVO) => {
  return request.get({ url: '/plant/quadrat/page', params })
}

// 查询样方详情
export const getQuadrat = (id: number) => {
  return request.get({ url: `/plant/quadrat/get?id=${id}` })
}

// 新增样方
export const createQuadrat = (data: QuadratVO) => {
  return request.post({ url: '/plant/quadrat/create', data })
}

// 修改样方
export const updateQuadrat = (data: QuadratVO) => {
  return request.put({ url: '/plant/quadrat/update', data })
}

// 删除样方
export const deleteQuadrat = (id: number) => {
  return request.delete({ url: `/plant/quadrat/delete?id=${id}` })
}

// 导出样方
export const exportQuadrat = (params: QuadratPageReqVO) => {
  return request.download({ url: '/plant/quadrat/export-excel', params })
}

// 根据监测点位ID获取样方列表
export const getQuadratsBySiteId = (siteId: number) => {
  return request.get({ url: '/plant/quadrat/list-by-site', params: { siteId } })
}

// 获取样方列表（精简版），主要用于下拉选择
export const getSimpleQuadrats = (siteId: number) => {
  return request.get({ url: '/plant/quadrat/list-by-site', params: { siteId } })
}

export const getNextQuadratCode = (prefix: string, type: number) => {
  return request.get({ url: '/plant/quadrat/next-code', params: { prefix, type } })
}
