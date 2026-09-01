import request from '@/config/axios'

export interface MeteorologyRecordVO {
  id?: number
  stationId?: string
  stationName?: string
  recordDate?: number | string
  batteryVoltageV?: number
  windDirectionDeg?: number
  atmosphericPressureHpa?: number
  airTemperatureC?: number
  airHumidityPct?: number
  windSpeedMs?: number
  rainfallMm?: number
  createTime?: Date
}

export interface MeteorologyRecordPageReqVO extends PageParam {
  recordDate?: Date[]
  stationName?: string
}

export const getMeteorologyRecordPage = (params: MeteorologyRecordPageReqVO) => {
  return request.get({ url: '/env/meteorology/page', params })
}

export const getMeteorologyRecord = (id: number) => {
  return request.get({ url: '/env/meteorology/get?id=' + id })
}

export const createMeteorologyRecord = (data: MeteorologyRecordVO) => {
  return request.post({ url: '/env/meteorology/create', data })
}

export const updateMeteorologyRecord = (data: MeteorologyRecordVO) => {
  return request.put({ url: '/env/meteorology/update', data })
}

export const deleteMeteorologyRecord = (id: number) => {
  return request.delete({ url: '/env/meteorology/delete?id=' + id })
}

export const exportMeteorologyRecord = (params: MeteorologyRecordPageReqVO) => {
  return request.download({ url: '/env/meteorology/export-excel', params })
}

export const deleteMeteorologyRecordBatch = (ids: number[]) => {
  return request.delete({ url: '/env/meteorology/delete-batch', data: ids })
}

export const getMeteorologyRecordImportTemplate = () => {
  return request.download({ url: '/env/meteorology/get-import-template' })
}

export const importMeteorologyRecord = (data: FormData) => {
  return request.upload({ url: '/env/meteorology/import', data })
}

// 动态获取站点名称列表（去重，支持关键字模糊）
export const listMeteorologyStationNames = (keyword?: string) => {
  return request.get<string[]>({ url: '/env/meteorology/station-names', params: { keyword } })
}
