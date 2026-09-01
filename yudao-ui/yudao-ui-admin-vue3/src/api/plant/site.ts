import request from '@/config/axios'
import { SiteVO } from './types'
import type { PageParam } from '@/types/global.d'

// 重新导出类型，确保可以被其他模块正确引用
export type { SiteVO } from './types'

export interface SitePageReqVO extends PageParam {
  name?: string
  code?: string
  type?: number
  createTime?: Date[]
}

export interface SiteCodeGenerateRespVO {
  prefix: string
  serial: string
  fullCode: string
}

export interface SiteRecordExportReqVO {
  name?: string
  code?: string
  type?: number
  siteIds?: number[]
  selectedFields?: string[]
}

// 查询监测点位列表
export const getSitePage = (params: SitePageReqVO) => {
  return request.get({ url: '/plant/monitor-site/page', params })
}

// 查询监测点位详情
export const getSite = (id: number) => {
  return request.get({ url: `/plant/monitor-site/get?id=${id}` })
}

// 新增监测点位
export const createSite = (data: SiteVO) => {
  return request.post({ url: '/plant/monitor-site/create', data })
}

// 修改监测点位
export const updateSite = (data: SiteVO) => {
  return request.put({ url: '/plant/monitor-site/update', data })
}

// 删除监测点位
export const deleteSite = (id: number) => {
  return request.delete({ url: `/plant/monitor-site/delete?id=${id}` })
}

// 导出监测点位
export const exportSite = (params: SitePageReqVO) => {
  return request.download({ url: '/plant/monitor-site/export-excel', params })
}

export const exportSiteRecords = (params: SiteRecordExportReqVO) => {
  return request.download({ url: '/plant/monitor-record/export-by-sites', params })
}

// 获取监测点位列表（精简版），主要用于下拉选择
export const getSimpleSites = () => {
  return request.get({ url: '/plant/monitor-site/simple-list' })
}

export const getNextSiteCode = (prefix: string, type: number, placeName: string) => {
  return request.get<SiteCodeGenerateRespVO>({
    url: '/plant/monitor-site/next-code',
    params: { prefix, type, placeName }
  })
}
