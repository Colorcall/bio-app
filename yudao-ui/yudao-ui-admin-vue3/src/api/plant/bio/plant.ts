import request from '@/config/axios'
import { PlantDetailVO } from '@/api/plant/types'


export interface PlantVO {
  id: number
  name: string
  latinName: string
  chineseName: string
  alias: string
  family: string
  genus: string
  description: string
  imageUrl: string
  status: number
  createTime: Date
}

// 获得植物列表
export const getPlantListApi = async (params: any) => {
  return await request.get({ url: '/plant/bio/plant/list', params })
}

// 获得植物分页
export const getPlantPageApi = async (params: any) => {
  return await request.get({ url: '/plant/bio/plant/page', params })
}

// 获得植物详情
export const getPlantApi = async (id: number) => {
  return await request.get({ url: '/plant/bio/plant/get?id=' + id })
}

// 根据名称模糊查询植物列表
export const getPlantListByNameApi = async (name: string) => {
  return await request.get<PlantVO[]>({
    url: '/plant/bio/plant/list-by-name',
    params: { name }
  })
}

// 导出植物 Excel
export const exportPlantApi = async (params: any) => {
  return await request.download({ url: '/plant/bio/plant/export-excel', params })
}

// 下载植物导入模板
export const importPlantTemplateApi = async () => {
  return await request.download({ url: '/plant/bio/plant/get-import-template' })
}

// 导入植物
export const importPlantApi = async (file: File) => {
  const formData = new FormData()
  formData.append('file', file)
  return await request.post({ url: '/plant/bio/plant/import', data: formData })
}

// 创建植物
export const createPlantApi = async (data: any) => {
  return await request.post({ url: '/plant/bio/plant/create', data })
}

// 更新植物
export const updatePlantApi = async (data: any) => {
  return await request.put({ url: '/plant/bio/plant/update', data })
}

// 删除植物
export const deletePlantApi = async (id: number) => {
  return await request.delete({ url: '/plant/bio/plant/delete?id=' + id })
}

// 批量删除植物
export const deletePlantBatchApi = async (ids: number[]) => {
  return await request.delete({
    url: '/plant/bio/plant/delete-batch',
    data: { ids }
  })
}

// 搜索植物（用于下拉选择）
export const searchPlantApi = async (keyword: string) => {
  return await request.get({
    url: '/plant/species/search',
    params: { keyword }
  })
}

// 获得植物详情（包含分类学信息和图片）
export const getPlantDetailApi = async (id: number) => {
  return await request.get<{ data: PlantDetailVO }>({ url: '/plant/bio/plant/detail?id=' + id })
}

// 批量上传图片返回结果
export interface BatchImageUploadResultVO {
  totalSpecies: number
  matchedSpecies: number
  unmatchedSpecies: number
  totalImages: number
  uploadedImages: number
  unmatchedList: string[]
  errorMessage: string
}

// 批量上传图片（ZIP文件）- 支持进度回调
export const batchUploadImagesApi = async (
  file: File, 
  onProgress?: (percent: number) => void
) => {
  const formData = new FormData()
  formData.append('file', file)
  return await request.upload<BatchImageUploadResultVO>({ 
    url: '/bio/species/plants/batch-upload-images', 
    data: formData,
    onUploadProgress: (progressEvent: any) => {
      if (progressEvent.total && onProgress) {
        const percent = Math.round((progressEvent.loaded * 100) / progressEvent.total)
        onProgress(percent)
      }
    }
  })
}
