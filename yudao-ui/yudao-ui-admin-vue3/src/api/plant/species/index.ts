import request from '@/config/axios'

// 物种查找或创建请求参数
export interface PlantSpeciesFindOrCreateReqVO {
  chineseName: string
  latinName?: string
  family?: string
  genus?: string
}

// 物种响应数据
export interface PlantSpeciesRespVO {
  id: number
  plant_id: number
  chineseName: string
  latinName: string
  family?: string
  genus?: string
  name: string
}

// 物种分页查询参数
export interface PlantSpeciesPageReqVO {
  pageNo?: number
  pageSize?: number
  name?: string
  chineseName?: string
  latinName?: string
  family?: string
  genus?: string
  layerType?: 'tree' | 'shrub' | 'herb'
}

// 物种创建参数
export interface PlantSpeciesCreateReqVO {
  name: string
  chineseName?: string
  latinName?: string
  family?: string
  genus?: string
  layerType?: 'tree' | 'shrub' | 'herb'
  description?: string
}

// 物种详情响应数据
export interface PlantSpeciesDetailRespVO {
  id: number
  chineseName: string
  latinName: string
  alias?: string
  family?: string
  genus?: string
  order?: string
  class?: string
  phylum?: string
  kingdom?: string
  description?: string
  imageUrl?: string
  status: number
  createTime?: Date
}

// 搜索物种
export const searchPlantSpeciesApi = async (keyword: string) => {
  return await request.get({
    url: '/plant/species/search',
    params: { keyword }
  })
}

// 查找或创建物种
export const findOrCreatePlantSpeciesApi = async (data: PlantSpeciesFindOrCreateReqVO) => {
  return await request.post<{ data: PlantSpeciesRespVO }>({
    url: '/plant/species/find-or-create',
    data
  })
}

// 批量查找或创建物种
export const batchFindOrCreatePlantSpeciesApi = async (speciesList: PlantSpeciesFindOrCreateReqVO[]) => {
  return await request.post({
    url: '/plant/species/batch-find-or-create',
    data: { speciesList }
  })
}

// 获取物种详情
export const getPlantSpeciesDetailApi = async (id: number) => {
  return await request.get<{ data: PlantSpeciesDetailRespVO }>({
    url: '/plant/species/detail',
    params: { id }
  })
}

// 分页查询物种
export const getPlantSpeciesPage = async (params: PlantSpeciesPageReqVO) => {
  return await request.get({
    url: '/plant/species/page',
    params
  })
}

// 根据IDs批量获取物种
export const getPlantSpeciesByIds = async (ids: number[]) => {
  return await request.post({
    url: '/plant/species/batch-get',
    data: { ids }
  })
}

// 创建新物种
export const createPlantSpecies = async (data: PlantSpeciesCreateReqVO) => {
  return await request.post({
    url: '/plant/species/create',
    data
  })
}

// 植物物种API命名空间
export const PlantSpeciesApi = {
  searchPlantSpeciesApi,
  findOrCreatePlantSpeciesApi,
  batchFindOrCreatePlantSpeciesApi,
  getPlantSpeciesDetailApi,
  getPlantSpeciesPage,
  getPlantSpeciesByIds,
  createPlantSpecies
}
