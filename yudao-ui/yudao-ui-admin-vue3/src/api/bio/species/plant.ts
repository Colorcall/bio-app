import request from '@/config/axios'

export interface PlantVO {
  plantId?: number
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
  communityImageUrl?: string
  leafImageUrl?: string
  rootImageUrl?: string
  stemImageUrl?: string
  flowerImageUrl?: string
  fruitImageUrl?: string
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

export interface PlantPageReqVO extends PageParam {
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

export interface PlantExportReqVO {
  genusId?: number
  chineseName?: string
  speciesNameLatin?: string
  alias?: string
  protectionLevel?: string
  endangeredLevel?: string
  createTime?: Date[]
}

// 查询植物列表
export const getPlantPage = (params: PlantPageReqVO) => {
  return request.get({
    url: '/bio/species/plants/page',
    params,

  })
}

// 查询植物详情
export const getPlant = (id: number) => {
  return request.get({ url: '/bio/species/plants/get?id=' + id })
}

// 新增植物
export const createPlant = (data: PlantVO) => {
  return request.post({ url: '/bio/species/plants/create', data })
}

// 修改植物
export const updatePlant = (data: PlantVO) => {
  return request.put({ url: '/bio/species/plants/update', data })
}

// 删除植物
export const deletePlant = (id: number) => {
  return request.delete({ url: '/bio/species/plants/delete?id=' + id })
}

// 更新植物显示状态
export const updatePlantDisplayStatus = (id: number, displayed: boolean) => {
  return request.put({
    url: '/bio/species/plants/update-display?id=' + id + '&displayed=' + displayed
  })
}

// 导出植物 Excel
export const exportPlant = async (params: PlantExportReqVO) => {
  console.log('🔥 植物导出API调用开始')
  console.log('导出参数:', params)

  try {
    const response = await request.download({
      url: '/bio/species/plants/download-plants-data',
      params,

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
      link.download = '植物信息.xlsx'  // 设置下载文件名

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

// 上传植物图片
export const uploadPlantImage = (file: File) => {
  const formData = new FormData()
  formData.append('file', file)
  return request.upload({ url: '/infra/file/upload', data: formData })
}

// 导入植物数据
export const importPlantData = (data: FormData) => {
  return request.upload({ url: '/bio/species/plants/import', data })
}

// 下载导入模板
export const downloadImportTemplate = () => {
  return request.download({ url: '/bio/species/plants/get-import-template' })
}
