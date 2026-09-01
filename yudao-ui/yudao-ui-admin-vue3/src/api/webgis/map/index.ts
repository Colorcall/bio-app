import request from '@/config/axios'

export interface MapSettingVO {
  id: number
  name: string
  centerLongitude: number
  centerLatitude: number
  zoomLevel: number
  basemapType: string
  engineType?: string
  enabled?: boolean
  isDefault?: boolean
  defaultFlag?: boolean // Added to match the backend field name
  remark?: string
  createTime: Date
}

export interface MapSettingPageReqVO extends PageParam {
  name?: string
  basemapType?: string
  engineType?: string
  enabled?: boolean
  createTime?: Date[]
}

export interface MapSettingCreateReqVO {
  name: string
  centerLongitude: number
  centerLatitude: number
  zoomLevel: number
  basemapType: string
  engineType?: string
  enabled?: boolean
  defaultFlag?: boolean  // Changed from isDefault to match backend field name
  remark?: string
}

export interface MapSettingUpdateReqVO extends MapSettingCreateReqVO {
  id: number
}

// 创建地图设置
export const createMapSetting = (data: MapSettingCreateReqVO) => {
  return request.post({ url: '/webgis/map-setting/create', data })
}

// 更新地图设置
export const updateMapSetting = (data: MapSettingUpdateReqVO) => {
  return request.put({ url: '/webgis/map-setting/update', data })
}

// 删除地图设置
export const deleteMapSetting = (id: number) => {
  return request.delete({ url: '/webgis/map-setting/delete?id=' + id })
}

// 获得地图设置
export const getMapSetting = (id: number) => {
  return request.get<{ data: MapSettingVO }>({ url: '/webgis/map-setting/get?id=' + id })
}

// 获得地图设置分页
export const getMapSettingPage = (params: MapSettingPageReqVO) => {
  return request.get<{ data: { list: MapSettingVO[], total: number } }>({ url: '/webgis/map-setting/page', params })
}

// 获取默认地图设置
export const getDefaultMapSetting = () => {
  return request.get<{ data: MapSettingVO }>({ url: '/webgis/map-setting/default' })
}

// 导出地图设置
export const exportMapSetting = (params: MapSettingPageReqVO) => {
  return request.download({ url: '/webgis/map-setting/export-excel', params })
}

// 下载地图设置导入模板
export const importMapSettingTemplate = () => {
  return request.download({ url: '/webgis/map-setting/get-import-template' })
}

// 导入地图设置
export const importMapSetting = (data: any) => {
  return request.upload({ url: '/webgis/map-setting/import', data })
}
