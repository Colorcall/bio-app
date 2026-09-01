import request from '@/config/axios'

export interface ClassificationVO {
  id: number
  name: string
  parentId: number
  type: string
  phylum: string
  clazz: string
  order: string
  family: string
  genus: string
  latin: string
  sort: number
  status: number
  createTime: Date
}

export interface ClassificationPageReqVO extends PageParam {
  name?: string
  parentId?: number
  type?: string
  status?: number
}

export interface ClassificationTreeVO {
  id: number
  name: string
  parentId?: number
  type?: string
  latin?: string
  children?: ClassificationTreeVO[]
  hasChildren?: boolean
  level?: number
}

// 查询分类信息分页
export const getClassificationPage = async (params: ClassificationPageReqVO) => {
  return await request.get({ url: '/bio/classification/page', params })
}

// 查询分类信息详情
export const getClassification = async (id: number) => {
  return await request.get({ url: `/bio/classification/get?id=${id}` })
}

// 新增分类信息
export const createClassification = async (data: ClassificationVO) => {
  return await request.post({ url: '/bio/classification/create', data })
}

// 修改分类信息
export const updateClassification = async (data: ClassificationVO) => {
  return await request.put({ url: '/bio/classification/update', data })
}

// 删除分类信息
export const deleteClassification = async (id: number) => {
  return await request.delete({ url: `/bio/classification/delete?id=${id}` })
}

// 获取分类树结构
export const getClassificationTree = async (type?: string) => {
  return await request.get({ url: '/bio/classification/tree', params: { type } })
}

// 根据父ID获取子分类列表
export const getChildClassifications = async (parentId: number = 0) => {
  return await request.get({ url: '/bio/classification/list-by-parent', params: { parentId } })
}

// 获取指定类型的所有分类
export const getAllClassificationsByType = async (type?: string) => {
  return await request.get({ url: '/bio/classification/list-all-by-type', params: { type } })
}

// 导出分类信息 Excel
export const exportClassification = async (params: ClassificationPageReqVO) => {
  return await request.download({ url: '/bio/classification/export-excel', params })
}

// 获取导入模板
export const getImportTemplate = async () => {
  return await request.download({ url: '/bio/classification/get-import-template' })
}

// 批量导入名录Excel文件
export const importCatalogData = async (file: File) => {
  const formData = new FormData()
  formData.append('file', file)
  return await request.post({ 
    url: '/bio/classification/import-catalog', 
    data: formData,
    headersType: 'multipart'
  })
}

// 清空分类信息数据
export const clearClassificationData = async () => {
  return await request.post({ url: '/bio/classification/clear-data' })
}
export const importClassification = (data: FormData) => {
  return request.post({ url: '/bio/classification/import', data })
}

// 获取指定级别的分类列表（用于筛选）
export const getClassificationsByLevel = async (level: string, type?: string) => {
  return await request.get({ url: '/bio/classification/list-by-level', params: { level, type } })
}

// 根据父级名称获取子级分类（用于级联筛选）
export const getChildClassificationsByParent = async (parentLevel: string, parentName: string, type?: string) => {
  return await request.get({ url: '/bio/classification/list-by-parent-name', params: { parentLevel, parentName, type } })
}
