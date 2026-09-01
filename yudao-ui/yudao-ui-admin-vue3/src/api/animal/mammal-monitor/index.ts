import request from '@/config/axios'

// 兽类监测 VO
export interface MammalMonitorVO {
  id: number // 监测记录ID
  recordCode: string // 记录编号
  surveyDate: Date // 调查日期时间
  noteTaker: string // 记录人
  surveyLocation: string // 调查地点名称
  sampleLinenumber: string // 样线编号
  longitudeLatitudeStartingPointSpline: string // 样线起点经纬度
  longitudeLatitudeSampleLineStop: string // 样线终点经纬度
  monitoringArea: string // 监测区域/栅格
  habitat: string // 栖息生境
  weather: string // 天气
  gender: string // 性别
  notes: string // 备注
  attachmentUrls?: string // 附件URLs(逗号分隔)
  // 子表：兽类监测记录-物种明细
  monitorRecordSpeciess?: any[]
  // 子表：兽类监测-红外相机记录
  mammalCameraTraps?: any[]
}

// 兽类监测 API
export const mammalMonitorApi = {
  // 查询兽类监测分页
  getMammalMonitorPage: async (params: any) => {
    return await request.get({ url: `/animal/mammal-monitor/page`, params })
  },

  // 查询兽类监测详情
  getMammalMonitor: async (id: number) => {
    return await request.get({ url: `/animal/mammal-monitor/get?id=` + id })
  },

  // 新增兽类监测
  createMammalMonitor: async (data: MammalMonitorVO) => {
    return await request.post({ url: `/animal/mammal-monitor/create`, data })
  },

  // 修改兽类监测
  updateMammalMonitor: async (data: MammalMonitorVO) => {
    return await request.put({ url: `/animal/mammal-monitor/update`, data })
  },

  // 删除兽类监测
  deleteMammalMonitor: async (id: number) => {
    return await request.delete({ url: `/animal/mammal-monitor/delete?id=` + id })
  },

  // 导出兽类监测 Excel（主表）
  exportMammalMonitor: async (params) => {
    return await request.download({ url: `/animal/mammal-monitor/export-excel`, params })
  },

  // 导出兽类监测（主表及子表多 Sheet）Excel
  exportDetailMammalMonitor: async (params) => {
    return await request.download({ url: `/animal/mammal-monitor/export-detail-excel`, params })
  },

  // 批量导出附件图片
  exportMedia: async (params: any) => {
    return await request.download({ url: `/animal/mammal-monitor/export-media`, params })
  },

// ==================== 子表（兽类监测记录-物种明细） ====================

  // 获得兽类监测记录-物种明细列表
  getMonitorRecordSpeciesListByRecordId: async (recordId) => {
    return await request.get({ url: `/animal/mammal-monitor/monitor-record-species/list-by-record-id?recordId=` + recordId })
  },

// ==================== 子表（兽类监测-红外相机记录） ====================

  // 获得兽类监测-红外相机记录列表
  getMammalCameraTrapListByRecordId: async (recordId) => {
    return await request.get({ url: `/animal/mammal-monitor/mammal-camera-trap/list-by-record-id?recordId=` + recordId })
  }
}