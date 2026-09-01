import request from '@/config/axios'

export interface WaterQualityRecordVO {
  id?: number
  stationPkId?: number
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
  sortField?: string
  sortOrder?: string
}

export const getWaterQualityRecordPage = (params: WaterQualityRecordPageReqVO) => {
  return request.get({ url: '/env/water-quality/page', params })
}

export const getWaterQualityRecord = (id: number) => {
  return request.get({ url: '/env/water-quality/get?id=' + id })
}

export const createWaterQualityRecord = (data: WaterQualityRecordVO) => {
  return request.post({ url: '/env/water-quality/create', data })
}

export const updateWaterQualityRecord = (data: WaterQualityRecordVO) => {
  return request.put({ url: '/env/water-quality/update', data })
}

export const deleteWaterQualityRecord = (id: number) => {
  return request.delete({ url: '/env/water-quality/delete?id=' + id })
}

export const exportWaterQualityRecord = (params: WaterQualityRecordPageReqVO) => {
  return request.download({ url: '/env/water-quality/export-excel', params })
}

export const deleteWaterQualityRecordBatch = (ids: number[]) => {
  return request.delete({ url: '/env/water-quality/delete-batch', data: ids })
}

export const getWaterQualityRecordImportTemplate = () => {
  return request.download({ url: '/env/water-quality/get-import-template' })
}

export const importWaterQualityRecord = (data: FormData) => {
  return request.upload({ url: '/env/water-quality/import', data })
}

// 动态获取水质监测站点名称列表（去重，支持关键字模糊）
export const listWaterQualityStationNames = (keyword?: string) => {
  return request.get<string[]>({ url: '/env/water-quality/station-names', params: { keyword } })
}
