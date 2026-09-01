import request from '@/config/axios'

export interface GeoServerLayer {
  name: string
  workspace?: string
  title?: string
  serviceType?: 'wms' | 'wfs' | string
}

// 获取 GeoServer 工作空间列表
export const getGeoServerWorkspaces = (datasourceId: number) => {
  return request.get<{ data: string[] }>({
    url: '/webgis/layer/geoserver-workspaces',
    params: { datasourceId }
  })
}

// 获取 GeoServer 图层列表（支持 WMS / WFS）
export const getGeoServerLayers = (datasourceId: number, serviceType: string, workspace?: string) => {
  return request.get<{ data: GeoServerLayer[]}>({
    url: '/webgis/layer/geoserver-layers',
    params: { datasourceId, serviceType, ...(workspace && { workspace }) }
  })
}
