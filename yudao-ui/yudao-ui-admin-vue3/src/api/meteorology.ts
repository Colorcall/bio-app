import request from '@/config/axios'

export interface MeteorologyRecordVO {
  id?: number
  stationId?: string
  stationName?: string
  recordDate?: Date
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
  stationId?: string
  stationPkId?: number
}

export const getMeteorologyRecordPage = (params: MeteorologyRecordPageReqVO) => {
  return request.get({ url: '/meteorology/record/page', params })
}

export const getMeteorologyRecord = (id: number) => {
  return request.get({ url: '/meteorology/record/get', params: { id } })
}

export const createMeteorologyRecord = (data: MeteorologyRecordVO) => {
  return request.post({ url: '/meteorology/record/create', data })
}

export const updateMeteorologyRecord = (data: MeteorologyRecordVO) => {
  return request.put({ url: '/meteorology/record/update', data })
}

export const deleteMeteorologyRecord = (id: number) => {
  return request.delete({ url: '/meteorology/record/delete?id=' + id })
}

export const deleteMeteorologyRecordBatch = (ids: number[]) => {
  return request.delete({ url: '/meteorology/record/delete-batch', data: ids })
}

export const exportMeteorologyRecord = (params: MeteorologyRecordPageReqVO) => {
  return request.download({ url: '/meteorology/record/export-excel', params })
}

export const getMeteorologyRecordImportTemplate = () => {
  return request.download({ url: '/meteorology/record/get-import-template' })
}

export const importMeteorologyRecord = (data: FormData) => {
  return request.upload({ url: '/meteorology/record/import', data })
}

export const syncMeteorologyFromExternalApi = (startTime: string, endTime: string) => {
  return request.post({ url: '/meteorology/sync', params: { startTime, endTime } })
}
