import request from '@/config/axios'

// 鸟巢监测统计 VO
export interface BirdNestVO {
  id: number // 编号
  location: string // 地点
  monitorYear: number // 监测年度
  totalNests: number // 总巢数
  activeNests: number // 营巢数
  nestingRate: number // 营巢率(%)
  chickCount: number // 幼鸟数
  avgChicksPerNest: number // 巢均幼鸟
  winterSupplement: number // 冬季补充
  winterActiveNests: number // 冬季营巢数
  totalCumulativeNests: number // 总巢数(累计)
  totalCumulativeActive: number // 总营巢(累计)
  totalNestingRate: number // 总营巢率(%)
  attachmentUrls: string[] // 附件列表
  notes: string // 备注
  createTime: Date // 创建时间
}

// 鸟巢监测统计 API
export const BirdNestApi = {
  // 查询鸟巢监测统计分页
  getBirdNestPage: async (params: any) => {
    return await request.get({ url: `/animal/bird-nest/page`, params })
  },

  // 查询鸟巢监测统计详情
  getBirdNest: async (id: number) => {
    return await request.get({ url: `/animal/bird-nest/get?id=` + id })
  },

  // 新增鸟巢监测统计
  createBirdNest: async (data: BirdNestVO) => {
    return await request.post({ url: `/animal/bird-nest/create`, data })
  },

  // 修改鸟巢监测统计
  updateBirdNest: async (data: BirdNestVO) => {
    return await request.put({ url: `/animal/bird-nest/update`, data })
  },

  // 删除鸟巢监测统计
  deleteBirdNest: async (id: number) => {
    return await request.delete({ url: `/animal/bird-nest/delete?id=` + id })
  },

  // 导出鸟巢监测统计 Excel
  exportBirdNest: async (params: any) => {
    return await request.download({ url: `/animal/bird-nest/export-excel`, params })
  },

  // 批量导出附件图片 (按地点分组)
  exportMedia: async (params: any) => {
    return await request.download({ url: `/animal/bird-nest/export-media`, params })
  },

  // 下载导入模板
  importTemplate: async () => {
    return await request.download({ url: `/animal/bird-nest/get-import-template` })
  },
}
