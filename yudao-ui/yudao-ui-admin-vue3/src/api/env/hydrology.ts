import request from '@/config/axios'

export interface HydrologyRecordVO {
  id?: number
  stationName?: string
  recordDate?: number | string
  batteryVoltageV?: number
  cumulativeFlowM3?: number
  averageVelocityMs?: number
  averageFlowM3s?: number
  waterDepthM?: number
  createTime?: Date
}

export interface HydrologyRecordPageReqVO extends PageParam {
  recordDate?: Date[]
  stationName?: string
}

export const getHydrologyRecordPage = (params: HydrologyRecordPageReqVO) => {
  return request.get({ url: '/env/hydrology/page', params })
}

export const getHydrologyRecord = (id: number) => {
  return request.get({ url: '/env/hydrology/get?id=' + id })
}

export const createHydrologyRecord = (data: HydrologyRecordVO) => {
  return request.post({ url: '/env/hydrology/create', data })
}

export const updateHydrologyRecord = (data: HydrologyRecordVO) => {
  return request.put({ url: '/env/hydrology/update', data })
}

export const deleteHydrologyRecord = (id: number) => {
  return request.delete({ url: '/env/hydrology/delete?id=' + id })
}

export const exportHydrologyRecord = (params: HydrologyRecordPageReqVO) => {
  return request.download({ url: '/env/hydrology/export-excel', params })
}

export const deleteHydrologyRecordBatch = (ids: number[]) => {
  return request.delete({ url: '/env/hydrology/delete-batch', data: ids })
}

export const getHydrologyRecordImportTemplate = () => {
  return request.download({ url: '/env/hydrology/get-import-template' })
}

export const importHydrologyRecord = (data: FormData) => {
  return request.upload({ url: '/env/hydrology/import', data })
}

// 动态获取水文监测站点名称列表（去重，支持关键字模糊）
export const listHydrologyStationNames = (keyword?: string) => {
  return request.get<string[]>({ url: '/env/hydrology/station-names', params: { keyword } })
}
