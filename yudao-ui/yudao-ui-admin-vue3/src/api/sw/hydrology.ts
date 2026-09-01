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
  stationPkId?: number
}

export const getHydrologyRecordPage = (params: HydrologyRecordPageReqVO) => {
  return request.get({ url: '/sw/hydrology/page', params })
}

export const getHydrologyRecord = (id: number) => {
  return request.get({ url: '/sw/hydrology/get?id=' + id })
}

export const createHydrologyRecord = (data: HydrologyRecordVO) => {
  return request.post({ url: '/sw/hydrology/create', data })
}

export const updateHydrologyRecord = (data: HydrologyRecordVO) => {
  return request.put({ url: '/sw/hydrology/update', data })
}

export const deleteHydrologyRecord = (id: number) => {
  return request.delete({ url: '/sw/hydrology/delete?id=' + id })
}

export const exportHydrologyRecord = (params: HydrologyRecordPageReqVO) => {
  return request.download({ url: '/sw/hydrology/export-excel', params })
}

export const deleteHydrologyRecordBatch = (ids: number[]) => {
  return request.delete({ url: '/sw/hydrology/delete-batch', data: ids })
}

export const getHydrologyRecordImportTemplate = () => {
  return request.download({ url: '/sw/hydrology/get-import-template' })
}

export const importHydrologyRecord = (data: FormData) => {
  return request.upload({ url: '/sw/hydrology/import', data })
}
