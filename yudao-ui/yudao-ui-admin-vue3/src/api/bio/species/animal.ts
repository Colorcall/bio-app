import request from '@/config/axios'

export interface AnimalVO {
  animalId?: number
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
  creatorName?: string
  remark?: string
  appearanceImageUrl?: string
  habitatImageUrl?: string
  bodyImageUrl?: string
  headImageUrl?: string
  limpsImageUrl?: string
  tailImageUrl?: string
  videoUrls?: string
  notes?: string
  createTime?: Date
  updateTime?: Date
  recordTime?: Date
  genusName?: string
  familyName?: string
  orderName?: string
  className?: string
  phylumName?: string
}

export interface AnimalPageReqVO extends PageParam {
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

export interface AnimalExportReqVO {
  genusId?: number
  chineseName?: string
  speciesNameLatin?: string
  alias?: string
  protectionLevel?: string
  endangeredLevel?: string
  createTime?: Date[]
}

// 查询动物列表
export const getAnimalPage = (params: AnimalPageReqVO) => {
  return request.get({
    url: '/bio/species/animals/page',
    params
  })
}

// 查询动物详情
export const getAnimal = (id: number) => {
  return request.get({ url: '/bio/species/animals/get?id=' + id })
}

// 新增动物
export const createAnimal = (data: AnimalVO) => {
  return request.post({ url: '/bio/species/animals/create', data })
}

// 修改动物
export const updateAnimal = (data: AnimalVO) => {
  return request.put({ url: '/bio/species/animals/update', data })
}

// 删除动物
export const deleteAnimal = (id: number) => {
  return request.delete({ url: '/bio/species/animals/delete?id=' + id })
}

// 更新动物显示状态
export const updateAnimalDisplayStatus = (id: number, displayed: boolean) => {
  return request.put({
    url: '/bio/species/animals/update-display?id=' + id + '&displayed=' + displayed
  })
}

// 导出动物 Excel
export const exportAnimal = async (params: AnimalExportReqVO) => {
  console.log('🔥 动物导出API调用开始')
  console.log('导出参数:', params)
  
  try {
    const response = await request.download({
      url: '/bio/species/animals/download-animals-data',
      params
    })
    
    console.log('✅ API调用成功，响应数据:', response)
    console.log('响应类型:', typeof response)
    console.log('响应大小:', response instanceof Blob ? response.size : 'Not a Blob')
    
    // 如果是Blob数据，创建下载链接并触发下载
    if (response instanceof Blob) {
      console.log('🔗 创建下载链接并触发文件下载')
      
      // 创建下载链接
      const url = window.URL.createObjectURL(response)
      const link = document.createElement('a')
      link.href = url
      link.download = '动物信息.xlsx'  // 设置下载文件名
      
      // 添加到DOM并点击下载
      document.body.appendChild(link)
      link.click()
      
      // 清理资源
      document.body.removeChild(link)
      window.URL.revokeObjectURL(url)
      
      console.log('✅ 文件下载已触发')
      return { success: true, message: '导出成功' }
    }
    
    return response
  } catch (error) {
    console.error('❌ 导出API调用失败:', error)
    throw error
  }
}

// 上传动物图片
export const uploadAnimalImage = (file: File) => {
  const formData = new FormData()
  formData.append('file', file)
  return request.upload({ url: '/infra/file/upload', data: formData })
}

// 导入动物数据
export const importAnimalData = (data: FormData) => {
  return request.upload({ url: '/bio/species/animals/import', data })
}

// 下载导入模板
export const downloadImportTemplate = () => {
  return request.download({ url: '/bio/species/animals/get-import-template' })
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

// 批量上传图片（ZIP文件）- 支持进度回调
export const batchUploadImagesApi = async (
  file: File, 
  onProgress?: (percent: number) => void
) => {
  const formData = new FormData()
  formData.append('file', file)
  return await request.upload<BatchImageUploadResultVO>({ 
    url: '/bio/species/animals/batch-upload-images', 
    data: formData,
    onUploadProgress: (progressEvent: any) => {
      if (progressEvent.total && onProgress) {
        const percent = Math.round((progressEvent.loaded * 100) / progressEvent.total)
        onProgress(percent)
      }
    }
  })
}

// 批量上传视频（ZIP文件）- 支持进度回调
export const batchUploadVideosApi = async (
  file: File, 
  onProgress?: (percent: number) => void
) => {
  const formData = new FormData()
  formData.append('file', file)
  return await request.upload<BatchImageUploadResultVO>({ 
    url: '/bio/species/animals/batch-upload-videos', 
    data: formData,
    onUploadProgress: (progressEvent: any) => {
      if (progressEvent.total && onProgress) {
        const percent = Math.round((progressEvent.loaded * 100) / progressEvent.total)
        onProgress(percent)
      }
    }
  })
}
