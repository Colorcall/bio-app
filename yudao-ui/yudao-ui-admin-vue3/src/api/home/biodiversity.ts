import request from '@/config/axios'

// ==================== Bio Statistics ====================

export interface BioStatisticsOverviewVO {
  plantCount: number
  animalCount: number
  fungiCount: number
  totalSpecies: number
  // 植物监测数据
  plantSiteCount?: number
  plantQuadratCount?: number
  plantRecordCount?: number
  plantTrend?: number
  // 动物监测数据
  mammalRecordCount?: number
  birdRecordCount?: number
  animalRecordCount?: number
  mammalTrend?: number
  birdTrend?: number
  animalTotalTrend?: number
  // 环境监测数据
  waterQualityRecordCount?: number
  hydrologyRecordCount?: number
  meteorologyRecordCount?: number
  envTotalRecords?: number
  envStationCount?: number
  waterQualityTrend?: number
  hydrologyTrend?: number
  meteorologyTrend?: number
  envTotalTrend?: number
  // WebGIS 数据
  webgisLayerCount?: number
  webgisDatasourceCount?: number
}

export interface BioMediaStatisticsOverviewVO {
  plantPicCount: number
  fungiPicCount: number
  animalPicCount: number
  animalVideoCount: number
}

export interface ProtectionLevelItem {
  level: string
  count: number
  speciesType: string
}

export interface BioProtectionLevelVO {
  levels: ProtectionLevelItem[]
}

export interface BioRecentSpeciesVO {
  id: number
  chineseName: string
  latinName: string
  speciesType: string
  protectionLevel: string
  imageUrl: string
  createTime: Date
}

// 获取物种统计概览
export const getBioStatisticsOverview = () => {
  return request.get<BioStatisticsOverviewVO>({ url: '/bio/statistics/overview' })
}

// 获取媒体统计概览
export const getBioMediaStatisticsOverview = () => {
  return request.get<BioMediaStatisticsOverviewVO>({ url: '/bio/statistics/media-overview' })
}

// 获取保护级别分布统计
export const getBioProtectionLevels = (speciesType?: string) => {
  return request.get<BioProtectionLevelVO>({
    url: '/bio/statistics/protection-levels',
    params: { speciesType }
  })
}

// 获取最近添加的物种
export const getBioRecentSpecies = (limit?: number) => {
  return request.get<BioRecentSpeciesVO[]>({
    url: '/bio/statistics/recent-species',
    params: { limit: limit || 6 }
  })
}

// 获取统一仪表盘数据（聚合植物、动物、环境、WebGIS 所有模块）
// 注意：如果 dashboard-overview 端点不可用（404），请重启后端服务
export const getBioDashboardOverview = () => {
  return request.get<BioStatisticsOverviewVO>({ url: '/bio/statistics/dashboard-overview' })
}

// ==================== Plant Statistics ====================

export interface PlantStatisticsOverviewVO {
  siteCount: number
  quadratCount: number
  treeRecordCount: number
  shrubRecordCount: number
  herbRecordCount: number
  totalRecords: number
  treeTrend?: number
  shrubTrend?: number
  herbTrend?: number
  totalTrend?: number
}

export interface PlantMonthlyTrendVO {
  months: string[]
  treeRecords: number[]
  shrubRecords: number[]
  herbRecords: number[]
}

export interface PlantRecentActivityVO {
  id: number
  siteName: string
  quadratName: string
  type: string
  typeName: string
  monitorTime: Date
  monitorUser: string
}

// 获取监测统计概览
export const getPlantStatisticsOverview = () => {
  return request.get<PlantStatisticsOverviewVO>({ url: '/plant/statistics/overview' })
}

// 获取月度监测趋势
export const getPlantMonthlyTrend = (months?: number) => {
  return request.get<PlantMonthlyTrendVO>({
    url: '/plant/statistics/monthly-trend',
    params: { months: months || 12 }
  })
}

// 获取最近监测活动
export const getPlantRecentActivities = (limit?: number) => {
  return request.get<PlantRecentActivityVO[]>({
    url: '/plant/statistics/recent-activities',
    params: { limit: limit || 10 }
  })
}

// ==================== Animal Statistics ====================

export interface AnimalStatisticsOverviewVO {
  mammalRecordCount: number
  birdRecordCount: number
  totalRecords: number
  mammalTrend?: number
  birdTrend?: number
  totalTrend?: number
}

export interface AnimalMonthlyTrendVO {
  months: string[]
  mammalRecords: number[]
  birdRecords: number[]
}

export interface AnimalRecentActivityVO {
  id: number
  siteName: string
  type: string
  typeName: string
  monitorTime: Date
  monitorUser: string
}

// 获取动物监测统计概览
export const getAnimalStatisticsOverview = () => {
  return request.get<AnimalStatisticsOverviewVO>({ url: '/animal/statistics/overview' })
}

// 获取动物月度监测趋势
export const getAnimalMonthlyTrend = (months?: number) => {
  return request.get<AnimalMonthlyTrendVO>({
    url: '/animal/statistics/monthly-trend',
    params: { months: months || 12 }
  })
}

// 获取最近动物监测活动
export const getAnimalRecentActivities = (limit?: number) => {
  return request.get<AnimalRecentActivityVO[]>({
    url: '/animal/statistics/recent-activities',
    params: { limit: limit || 10 }
  })
}

// ==================== WebGIS Statistics ====================

export interface WebGISStatisticsOverviewVO {
  layerCount: number
  datasourceCount: number
  mapConfigCount: number
}

// 获取 WebGIS 统计概览
export const getWebGISStatisticsOverview = () => {
  return request.get<WebGISStatisticsOverviewVO>({ url: '/webgis/statistics/overview' })
}

// ==================== Environment Statistics ====================

export interface EnvStatisticsOverviewVO {
  waterQualityRecordCount: number
  hydrologyRecordCount: number
  meteorologyRecordCount: number
  totalRecords: number
  stationCount: number
  waterQualityTrend?: number
  hydrologyTrend?: number
  meteorologyTrend?: number
  totalTrend?: number
}

export interface EnvMonthlyTrendVO {
  months: string[]
  waterQualityRecords: number[]
  hydrologyRecords: number[]
  meteorologyRecords: number[]
}

export interface EnvRecentActivityVO {
  id: number
  siteName: string
  type: string
  typeName: string
  monitorTime: Date
}

// 获取环境监测统计概览
export const getEnvStatisticsOverview = () => {
  return request.get<EnvStatisticsOverviewVO>({ url: '/env/statistics/overview' })
}

// 获取环境月度监测趋势
export const getEnvMonthlyTrend = (months?: number) => {
  return request.get<EnvMonthlyTrendVO>({
    url: '/env/statistics/monthly-trend',
    params: { months: months || 12 }
  })
}

// 获取最近环境监测活动
export const getEnvRecentActivities = (limit?: number) => {
  return request.get<EnvRecentActivityVO[]>({
    url: '/env/statistics/recent-activities',
    params: { limit: limit || 10 }
  })
}

// ==================== API Access Statistics ====================

export interface ModuleAccessItem {
  module: string
  moduleName: string
  count: number
}

export interface DayAccessItem {
  day: string
  dayName: string
  count: number
}

export interface ApiAccessSummaryVO {
  byModule: ModuleAccessItem[]
  byDay: DayAccessItem[]
  totalCount: number
}

// 获取 API 访问统计摘要
export const getApiAccessSummary = (days?: number) => {
  return request.get<ApiAccessSummaryVO>({
    url: '/infra/statistics/api-access-summary',
    params: { days: days || 7 }
  })
}
