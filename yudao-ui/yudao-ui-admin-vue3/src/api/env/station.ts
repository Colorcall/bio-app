import request from '@/config/axios'

export interface EnvironmentalMonitoringStationVO {
  id?: number
  name: string
  stationType: string
  location?: string
  maintenanceFrequency?: number
  usageDate?: string
  attachment?: string
  longitude?: number
  latitude?: number
  status: number
  remark?: string
  createTime?: Date
}

export interface EnvironmentalMonitoringStationPageReqVO extends PageParam {
  id?: number
  name?: string
  stationType?: string
  location?: string
  status?: number
  createTime?: Date[]
}

// 查询环境监测站点分页
export const getEnvironmentalMonitoringStationPage = (params: EnvironmentalMonitoringStationPageReqVO) => {
  return request.get({ url: '/env/station/page', params })
}

// 查询环境监测站点详情
export const getEnvironmentalMonitoringStation = (id: number) => {
  return request.get({ url: '/env/station/get?id=' + id })
}

// 新增环境监测站点
export const createEnvironmentalMonitoringStation = (data: EnvironmentalMonitoringStationVO) => {
  return request.post({ url: '/env/station/create', data })
}

// 修改环境监测站点
export const updateEnvironmentalMonitoringStation = (data: EnvironmentalMonitoringStationVO) => {
  return request.put({ url: '/env/station/update', data })
}

// 删除环境监测站点
export const deleteEnvironmentalMonitoringStation = (id: number) => {
  return request.delete({ url: '/env/station/delete?id=' + id })
}

// 导出环境监测站点 Excel
export const exportEnvironmentalMonitoringStation = (params: EnvironmentalMonitoringStationPageReqVO) => {
  return request.download({ url: '/env/station/export-excel', params })
}

// 批量删除环境监测站点
export const deleteEnvironmentalMonitoringStationBatch = (ids: number[]) => {
  return request.delete({ url: '/env/station/delete-batch', data: ids })
}
