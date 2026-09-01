import request from '@/config/axios'

export interface KingdomVO {
  id: number
  kingdomName: string
  latinName: string
  description: string
  createTime: Date
}

export interface KingdomPageReqVO extends PageParam {
  kingdomName?: string
  latinName?: string
  createTime?: Date[]
}

// 查询生物界列表
export const getKingdomPage = (params: KingdomPageReqVO) => {
  return request.get({ url: '/bio/taxonomy/kingdom/page', params })
}

// 查询生物界详情
export const getKingdom = (id: number) => {
  return request.get({ url: '/bio/taxonomy/kingdom/get?id=' + id })
}

// 新增生物界
export const createKingdom = (data: KingdomVO) => {
  return request.post({ url: '/bio/taxonomy/kingdom/create', data })
}

// 修改生物界
export const updateKingdom = (data: KingdomVO) => {
  return request.put({ url: '/bio/taxonomy/kingdom/update', data })
}

// 删除生物界
export const deleteKingdom = (id: number) => {
  return request.delete({ url: '/bio/taxonomy/kingdom/delete?id=' + id })
}

// 导出生物界
export const exportKingdom = (params: KingdomPageReqVO) => {
  return request.download({ url: '/bio/taxonomy/kingdom/export-excel', params })
}
