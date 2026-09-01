import request from '@/config/axios'

export interface GenusVO {
  genusId: number
  genusName: string
  latinName: string
  familyId: number
  familyName?: string
  orderName?: string
  className?: string
  phylumName?: string
  kingdomName?: string
}

// 查询属列表
export const getGenusList = async () => {
  return request.get({ url: '/bio/taxonomy/genus/list' })
}

// 获取属分页
export const getGenusPage = (params) => {
  return request.get({ url: '/bio/taxonomy/genus/page', params })
}

// 获取属详情
export const getGenus = (id: number) => {
  return request.get({ url: '/bio/taxonomy/genus/get?id=' + id })
}

// 创建属
export const createGenus = (data: GenusVO) => {
  return request.post({ url: '/bio/taxonomy/genus/create', data })
}

// 更新属
export const updateGenus = (data: GenusVO) => {
  return request.put({ url: '/bio/taxonomy/genus/update', data })
}

// 删除属
export const deleteGenus = (id: number) => {
  return request.delete({ url: '/bio/taxonomy/genus/delete?id=' + id })
}

// 导出属
export const exportGenus = (params) => {
  return request.download({ url: '/bio/taxonomy/genus/export-excel', params })
}
