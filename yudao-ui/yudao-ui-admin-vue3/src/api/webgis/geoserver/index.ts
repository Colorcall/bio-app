import request from '@/config/axios'

export interface GeoServerLayer {
  name: string
  workspace?: string
  title?: string
  serviceType?: 'wms' | 'wfs' | string
}

export interface GeoServerTileTicket {
  ticket: string
  expiresInSeconds: number
}

// A ticket is required for browser image requests to the protected WMS/legend
// proxy. The normal Axios request carries the user's authorization header.
export const createGeoServerTileTicket = (layerId?: number, datasourceId?: number) => {
  return request.post<GeoServerTileTicket>({
    url: '/webgis/geoserver/tile-ticket',
    params: { ...(layerId != null && { layerId }), ...(datasourceId != null && { datasourceId }) }
  })
}

export interface WorkspaceReqVO {
  name: string
}

export interface PostgisDatastoreReqVO {
  name: string
  host: string
  port?: number
  database: string
  schema?: string
  user: string
  password?: string
}

export interface PublishFeatureTypeReqVO {
  name: string
  nativeName?: string
  title?: string
  srs?: string
}

export interface StyleReqVO {
  name: string
  sld: string
}

export interface GeoTiffPublishReqVO {
  fileUrl: string
  coverageName: string
  srs?: string
}

export interface LayerGroupReqVO {
  name: string
  title?: string
  layers: string[]
  styles?: string[]
}

export interface GwcSeedReqVO {
  layerName: string
  type: 'seed' | 'truncate' | 'reseed'
  gridSetId?: string
  mimeFormat?: string
  minZoom?: number
  maxZoom?: number
  threadCount?: number
}

export type SpatialImportStatus = 'PENDING' | 'VALIDATING' | 'IMPORTING' | 'PUBLISHING' | 'COMPLETED' | 'FAILED'

export interface SpatialImportTask {
  id: number
  datasourceId: number
  workspace: string
  datastore: string
  tableName: string
  layerTitle?: string
  sourceFileName: string
  sourceFormat: string
  sourceSrs?: string
  targetSrs?: string
  autoRegister: boolean
  status: SpatialImportStatus
  progress: number
  message?: string
  errorMessage?: string
  geoserverImportId?: number
  geoserverTaskId?: number
  layerId?: number
  createTime: string
  updateTime: string
}

/** 上传空间文件，并通过 GeoServer Importer 导入现有 PostGIS 存储。 */
export const importVectorFile = (data: FormData) => {
  return request.upload<SpatialImportTask>({ url: '/webgis/geoserver/imports/vector', data })
}

export const getSpatialImportTask = (id: number) => {
  return request.get<SpatialImportTask>({ url: `/webgis/geoserver/imports/${id}` })
}

export const getRecentSpatialImportTasks = (limit = 20) => {
  return request.get<SpatialImportTask[]>({ url: '/webgis/geoserver/imports', params: { limit } })
}

// 获取 GeoServer 工作空间列表
export const getGeoServerWorkspaces = (datasourceId: number) => {
  return request.get<string[]>({
    url: '/webgis/geoserver/rest/workspaces',
    params: { datasourceId }
  })
}

// 获取 GeoServer 图层列表（支持 WMS / WFS）
export const getGeoServerLayers = (datasourceId: number, serviceType: string, workspace?: string) => {
  return request.get<GeoServerLayer[]>({
    url: '/webgis/geoserver/layers',
    params: { datasourceId, serviceType, ...(workspace && { workspace }) }
  })
}

export const createGeoServerWorkspace = (datasourceId: number, data: WorkspaceReqVO) => {
  return request.post<boolean>({ url: '/webgis/geoserver/rest/workspaces', params: { datasourceId }, data })
}

export const deleteGeoServerWorkspace = (datasourceId: number, workspace: string, recurse = false) => {
  return request.delete<boolean>({
    url: `/webgis/geoserver/rest/workspaces/${encodeURIComponent(workspace)}`,
    params: { datasourceId, recurse }
  })
}

export const getGeoServerDatastores = (datasourceId: number, workspace: string) => {
  return request.get<string[]>({
    url: `/webgis/geoserver/rest/workspaces/${encodeURIComponent(workspace)}/datastores`,
    params: { datasourceId }
  })
}

export const createPostgisDatastore = (datasourceId: number, workspace: string, data: PostgisDatastoreReqVO) => {
  return request.post<boolean>({
    url: `/webgis/geoserver/rest/workspaces/${encodeURIComponent(workspace)}/datastores/postgis`,
    params: { datasourceId },
    data
  })
}

export const publishFeatureType = (
  datasourceId: number,
  workspace: string,
  datastore: string,
  data: PublishFeatureTypeReqVO
) => {
  return request.post<boolean>({
    url: `/webgis/geoserver/rest/workspaces/${encodeURIComponent(workspace)}/datastores/${encodeURIComponent(datastore)}/featuretypes`,
    params: { datasourceId },
    data
  })
}

export const getGeoServerStyles = (datasourceId: number, workspace?: string) => {
  return request.get<string[]>({ url: '/webgis/geoserver/rest/styles', params: { datasourceId, workspace } })
}

export const createOrUpdateGeoServerStyle = (datasourceId: number, data: StyleReqVO, workspace?: string) => {
  return request.post<boolean>({ url: '/webgis/geoserver/rest/styles', params: { datasourceId, workspace }, data })
}

export const assignLayerStyle = (datasourceId: number, workspace: string, layer: string, styleName: string) => {
  return request.put<boolean>({
    url: `/webgis/geoserver/rest/workspaces/${encodeURIComponent(workspace)}/layers/${encodeURIComponent(layer)}/style`,
    params: { datasourceId, styleName }
  })
}

export const publishGeoTiff = (
  datasourceId: number,
  workspace: string,
  coverageStore: string,
  data: GeoTiffPublishReqVO
) => {
  return request.post<boolean>({
    url: `/webgis/geoserver/rest/workspaces/${encodeURIComponent(workspace)}/coveragestores/${encodeURIComponent(coverageStore)}/geotiff`,
    params: { datasourceId },
    data
  })
}

export const getGeoServerLayerGroups = (datasourceId: number, workspace?: string) => {
  return request.get<string[]>({ url: '/webgis/geoserver/rest/layergroups', params: { datasourceId, workspace } })
}

export const createGeoServerLayerGroup = (datasourceId: number, data: LayerGroupReqVO, workspace?: string) => {
  return request.post<boolean>({ url: '/webgis/geoserver/rest/layergroups', params: { datasourceId, workspace }, data })
}

export const seedOrTruncateGwc = (datasourceId: number, data: GwcSeedReqVO) => {
  return request.post<Record<string, any>>({ url: '/webgis/geoserver/rest/gwc/seed', params: { datasourceId }, data })
}

// ========== WebGIS 监控 API ==========

export const getWebGISHealth = () => {
  return request.get<Record<string, any>>({ url: '/webgis/monitor/health' })
}

export const getWebGISMetrics = () => {
  return request.get<Record<string, any>>({ url: '/webgis/monitor/metrics' })
}

export const getWebGISCacheStatus = () => {
  return request.get<Record<string, any>>({ url: '/webgis/monitor/cache' })
}

export const getGeoServerPoolStatus = () => {
  return request.get<Record<string, any>>({ url: '/webgis/monitor/geoserver-pool' })
}

// ========== Phase 6.1 空间分析 API ==========

export interface SpatialAnalysisReqVO {
  wktA: string
  wktB?: string
  distance?: number
  segments?: number
}

export const spatialBuffer = (wkt: string, distance: number, segments = 16) => {
  return request.post<Record<string, any>>({ url: '/webgis/spatial/buffer', data: { wktA: wkt, distance, segments } })
}

export const spatialIntersect = (wktA: string, wktB: string) => {
  return request.post<Record<string, any>>({ url: '/webgis/spatial/intersect', data: { wktA, wktB } })
}

export const spatialUnion = (wktA: string, wktB: string) => {
  return request.post<Record<string, any>>({ url: '/webgis/spatial/union', data: { wktA, wktB } })
}

export const spatialDifference = (wktA: string, wktB: string) => {
  return request.post<Record<string, any>>({ url: '/webgis/spatial/difference', data: { wktA, wktB } })
}

export const spatialCentroid = (wkt: string) => {
  return request.post<Record<string, any>>({ url: '/webgis/spatial/centroid', data: { wktA: wkt } })
}

export const spatialConvexHull = (wkt: string) => {
  return request.post<Record<string, any>>({ url: '/webgis/spatial/convex-hull', data: { wktA: wkt } })
}

export interface WfsFeatureParams {
  datasourceId: number
  typeName: string
  cqlFilter?: string
  count?: number
}

export const getWfsFeatures = (params: WfsFeatureParams) => {
  return request.get<Record<string, any> | string | ArrayBuffer>({
    url: '/webgis/geoserver/wfs',
    params: {
      service: 'WFS',
      version: '2.0.0',
      request: 'GetFeature',
      outputFormat: 'application/json',
      count: params.count ?? 500,
      datasourceId: params.datasourceId,
      typeName: params.typeName,
      ...(params.cqlFilter?.trim() ? { CQL_FILTER: params.cqlFilter.trim() } : {})
    }
  })
}

// ========== Phase 6.2 热力图 API ==========

export interface HeatmapPointsParams {
  datasourceId: number
  typeName: string
  intensityField?: string
  cqlFilter?: string
  maxFeatures?: number
  bbox?: string
}

export const getHeatmapPoints = (params: HeatmapPointsParams) => {
  return request.get<{ points: number[][]; count: number; maxIntensity: number }>({
    url: '/webgis/heatmap/points',
    params
  })
}
