import request from '@/config/axios'

// 疫源疫病监测站信息 VO
export interface EpidemicStationVO {
  id: number // 监测站ID
  deptId: number // 所属管理单位
  stationName: string // 监测站名称(如：海吉管理站)
  stationLevel: string // 监测站级别
  principal: string // 负责人
  contactPhone: string // 联系电话
  notes: string // 备注
  attachmentUrls: string // 图片视频等附件
}

// 疫源疫病监测站信息 API
export const EpidemicStationApi = {
  // 查询疫源疫病监测站信息分页
  getEpidemicStationPage: async (params: any) => {
    return await request.get({ url: `/animal/epidemic-station/page`, params })
  },

  // 获得所有监测站列表
  getEpidemicStationList: async () => {
    return await request.get({ url: `/animal/epidemic-station/list` })
  },

  // 查询疫源疫病监测站信息详情
  getEpidemicStation: async (id: number) => {
    return await request.get({ url: `/animal/epidemic-station/get?id=` + id })
  },

  // 新增疫源疫病监测站信息
  createEpidemicStation: async (data: EpidemicStationVO) => {
    return await request.post({ url: `/animal/epidemic-station/create`, data })
  },

  // 修改疫源疫病监测站信息
  updateEpidemicStation: async (data: EpidemicStationVO) => {
    return await request.put({ url: `/animal/epidemic-station/update`, data })
  },

  // 删除疫源疫病监测站信息
  deleteEpidemicStation: async (id: number) => {
    return await request.delete({ url: `/animal/epidemic-station/delete?id=` + id })
  },

  // 导出疫源疫病监测站信息 Excel
  exportEpidemicStation: async (params) => {
    return await request.download({ url: `/animal/epidemic-station/export-excel`, params })
  },
}