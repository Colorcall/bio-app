import request from '@/config/axios'

export interface ExportRequest {
  format: 'geojson' | 'kml' | 'csv'
  features: any[]
  filename?: string
  crs?: string
  includeProperties?: boolean
}

export interface WfsExportRequest {
  datasourceId: number
  typeName: string
  format: 'geojson' | 'kml' | 'csv'
  filename?: string
  cqlFilter?: string
  maxFeatures?: number
  bbox?: string
  crs?: string
  includeProperties?: boolean
  propertyNames?: string
}

// Export as GeoJSON
export const exportGeoJSON = (data: ExportRequest) => {
  return request.post({ url: `/webgis/export/geojson`, data })
}

// Export as KML
export const exportKML = (data: ExportRequest) => {
  return request.post({ url: `/webgis/export/kml`, data })
}

// Export as CSV
export const exportCSV = (data: ExportRequest) => {
  return request.post({ url: `/webgis/export/csv`, data })
}

// Export layer data
export const exportLayer = (layerId: number, format: string = 'geojson') => {
  return request.get({ url: `/webgis/export/layer/${layerId}`, params: { format } })
}

// Export from WFS (GeoServer)
export const exportFromWfs = (data: WfsExportRequest) => {
  return request.post({ url: `/webgis/export/wfs`, data })
}
