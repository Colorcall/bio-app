import request from '@/config/axios'

export interface LayerVO {
  id: number
  name: string
  type: string
  providerType?: string
  serviceType?: string
  workspace?: string
  layerName?: string
  url?: string
  order?: number
  visible?: boolean
  config?: string
  datasourceId?: number
  createTime: Date
}

export interface LayerPageReqVO extends PageParam {
  name?: string
  type?: string
  providerType?: string
  serviceType?: string
  visible?: boolean
  datasourceId?: number
  createTime?: Date[]
}

export interface LayerCreateReqVO {
  name: string
  type: string
  providerType?: string
  serviceType?: string
  workspace?: string
  layerName?: string
  url?: string
  order?: number
  visible?: boolean
  config?: string
  datasourceId?: number
}

export interface LayerUpdateReqVO extends LayerCreateReqVO {
  id: number
}

// 创建图层
export const createLayer = (data: LayerCreateReqVO) => {
  return request.post({ url: '/webgis/layer/create', data })
}

// 更新图层
export const updateLayer = (data: LayerUpdateReqVO) => {
  return request.put({ url: '/webgis/layer/update', data })
}

// 删除图层
export const deleteLayer = (id: number) => {
  return request.delete({ url: '/webgis/layer/delete?id=' + id })
}

// 获得图层
export const getLayer = (id: number) => {
  return request.get<LayerVO>({ url: '/webgis/layer/get?id=' + id })
}

// 获得图层分页
export const getLayerPage = (params: LayerPageReqVO) => {
  return request.get<{ data: { list: LayerVO[], total: number } }>({ url: '/webgis/layer/page', params })
}

// 获取图层列表 (支持多租户)
export const getLayerList = (params?: Partial<LayerPageReqVO>) => {
  // Support filtering by datasourceId and other parameters
  return request.get<{ data: LayerVO[] }>({ url: '/webgis/layer/list', params })
}

// 导出图层
export const exportLayer = (params: LayerPageReqVO) => {
  return request.download({ url: '/webgis/layer/export-excel', params })
}

// 下载图层导入模板
export const importLayerTemplate = () => {
  return request.download({ url: '/webgis/layer/get-import-template' })
}

// 导入图层
export const importLayer = (data: any) => {
  return request.upload({ url: '/webgis/layer/import', data })
}
