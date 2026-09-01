import request from '@/config/axios'

// 疫源疫病监测记录 VO
export interface EpidemicRecordVO {
  id: number // 主键ID
  stationId: number // 关联的监测站ID
  monitorDate: Date // 日期
  speciesName: string // 物种名称
  populationCount: number // 种群数量
  longitude: number // 经度
  latitude: number // 纬度
  ecoFeatures: string // 生态特征
  monitorUser: string // 监测人
  patrolRoute: string // 巡护路线（观测点）
  notes: string // 备注
  attachmentUrls: string // 图片视频等附件
}

// 疫源疫病监测记录 API
export const EpidemicRecordApi = {
  // 查询疫源疫病监测记录分页
  getEpidemicRecordPage: async (params: any) => {
    return await request.get({ url: `/animal/epidemic-record/page`, params })
  },

  // 查询疫源疫病监测记录详情
  getEpidemicRecord: async (id: number) => {
    return await request.get({ url: `/animal/epidemic-record/get?id=` + id })
  },

  // 新增疫源疫病监测记录
  createEpidemicRecord: async (data: EpidemicRecordVO) => {
    return await request.post({ url: `/animal/epidemic-record/create`, data })
  },

  // 修改疫源疫病监测记录
  updateEpidemicRecord: async (data: EpidemicRecordVO) => {
    return await request.put({ url: `/animal/epidemic-record/update`, data })
  },

  // 删除疫源疫病监测记录
  deleteEpidemicRecord: async (id: number) => {
    return await request.delete({ url: `/animal/epidemic-record/delete?id=` + id })
  },

  // 导出疫源疫病监测记录 Excel
  exportEpidemicRecord: async (params) => {
    return await request.download({ url: `/animal/epidemic-record/export-excel`, params })
  },

  // 批量导出附件图片 (按监测站分组)
  exportMedia: async (params: any) => {
    return await request.download({ url: `/animal/epidemic-record/export-media`, params })
  }
}