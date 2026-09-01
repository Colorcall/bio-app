import request from '@/config/axios'

export interface FungiVO {
  fungiId?: number
  genusId: number
  speciesNameLatin: string
  chineseName: string
  alias?: string
  morphology?: string
  habitat?: string
  distributionDescription?: string
  usageInfo?: string
  protectionLevel?: string
  endangeredLevel?: string
  displayed?: boolean
  fungiImageUrl?: string | string[]
  notes?: string
  createTime?: Date
  updateTime?: Date
  recordTime?: Date
  // 分类层级（导出/展示用）
  genusName?: string
  familyName?: string
  orderName?: string
  className?: string
  phylumName?: string
}

export interface FungiPageReqVO extends PageParam {
  genusId?: number
  chineseName?: string
  speciesNameLatin?: string
  alias?: string
  phylumName?: string
  className?: string
  orderName?: string
  familyName?: string
  genusName?: string
  protectionLevel?: string
  endangeredLevel?: string
  displayed?: boolean
  imageFirst?: boolean
  createTime?: Date[]
}

export interface FungiExportReqVO {
  genusId?: number
  chineseName?: string
  speciesNameLatin?: string
  alias?: string
  protectionLevel?: string
  endangeredLevel?: string
  displayed?: boolean
  createTime?: Date[]
}

// 查询真菌列表
export const getFungiPage = (params: FungiPageReqVO) => {
  return request.get({
    url: '/bio/species/fungi/page',
    params
  })
}

// 查询真菌详情
export const getFungi = (id: number) => {
  return request.get({ url: '/bio/species/fungi/get?id=' + id })
}

// 新增真菌
export const createFungi = (data: FungiVO) => {
  return request.post({ url: '/bio/species/fungi/create', data })
}

// 修改真菌
export const updateFungi = (data: FungiVO) => {
  return request.put({ url: '/bio/species/fungi/update', data })
}

// 删除真菌
export const deleteFungi = (id: number) => {
  return request.delete({ url: '/bio/species/fungi/delete?id=' + id })
}

// 更新真菌显示状态
export const updateFungiDisplayStatus = (id: number, displayed: boolean) => {
  return request.put({ url: '/bio/species/fungi/update-display?id=' + id + '&displayed=' + displayed })
}

// 导出真菌（包含分类层级）
export const exportFungi = async (params: FungiExportReqVO) => {
  return await request.download({
    url: '/bio/species/fungi/download-fungi-data',
    params
  })
}

// 导入真菌数据
export const importFungiData = (data: FormData) => {
  return request.upload({ url: '/bio/species/fungi/import', data })
}

// 下载导入模板
export const downloadImportTemplate = () => {
  return request.download({ url: '/bio/species/fungi/get-import-template' })
}

// 批量上传图片结果VO
export interface BatchImageUploadResultVO {
  totalSpecies: number
  matchedSpecies: number
  unmatchedSpecies: number
  totalImages: number
  uploadedImages: number
  unmatchedList: string[]
  errorMessage: string
}

// 批量上传图片（ZIP文件）
export const batchUploadImagesApi = async (
  file: File, 
  onProgress?: (percent: number) => void
) => {
  const formData = new FormData()
  formData.append('file', file)
  return await request.upload<BatchImageUploadResultVO>({ 
    url: '/bio/species/fungi/batch-upload-images', 
    data: formData,
    onUploadProgress: (progressEvent: any) => {
      if (progressEvent.total && onProgress) {
        const percent = Math.round((progressEvent.loaded * 100) / progressEvent.total)
        onProgress(percent)
      }
    }
  })
}
