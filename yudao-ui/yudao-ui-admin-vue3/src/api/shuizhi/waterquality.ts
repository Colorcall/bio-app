import request from '@/config/axios'

export interface WaterQualityRecordVO {
  id?: number
  stationName?: string
  recordDate?: number | string
  batteryVoltageV?: number
  totalDissolvedSolidsGL?: number
  codMgL?: number
  waterTemperatureC?: number
  dissolvedOxygenMgL?: number
  turbidityNtu?: number
  conductivityMsCm?: number
  chlorophyllUgL?: number
  cyanobacteriaUgL?: number
  ph?: number
  ammoniumIonMgL?: number
  ammoniaNitrogenMgL?: number
  salinityPpt?: number
  suspendedSolidsMgL?: number
  transparencyCm?: number
  createTime?: Date
}

export interface WaterQualityRecordPageReqVO extends PageParam {
  recordDate?: Date[]
  stationPkId?: number
  stationName?: string
  /** 可选：排序字段（例如 recordDate、stationName 等） */
  sortField?: string
  /** 可选：排序方向，约定为 asc 或 desc */
  sortOrder?: string
}

export const getWaterQualityRecordPage = (params: WaterQualityRecordPageReqVO) => {
  return request.get({ url: '/shuizhi/water-quality/page', params })
}

export const getWaterQualityRecord = (id: number) => {
  return request.get({ url: '/shuizhi/water-quality/get?id=' + id })
}

export const createWaterQualityRecord = (data: WaterQualityRecordVO) => {
  return request.post({ url: '/shuizhi/water-quality/create', data })
}

export const updateWaterQualityRecord = (data: WaterQualityRecordVO) => {
  return request.put({ url: '/shuizhi/water-quality/update', data })
}

export const deleteWaterQualityRecord = (id: number) => {
  return request.delete({ url: '/shuizhi/water-quality/delete?id=' + id })
}

export const exportWaterQualityRecord = (params: WaterQualityRecordPageReqVO) => {
  return request.download({ url: '/shuizhi/water-quality/export-excel', params })
}

export const deleteWaterQualityRecordBatch = (ids: number[]) => {
  return request.delete({ url: '/shuizhi/water-quality/delete-batch', data: ids })
}

export const getWaterQualityRecordImportTemplate = () => {
  return request.download({ url: '/shuizhi/water-quality/get-import-template' })
}

export const importWaterQualityRecord = (data: FormData) => {
  return request.upload({ url: '/shuizhi/water-quality/import', data })
}
