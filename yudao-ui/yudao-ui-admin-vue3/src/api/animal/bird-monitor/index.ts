import request from '@/config/axios'

// 鸟类监测 VO
export interface monitorVO {
  id: number // 观测事件ID
  eventDate: Date // 日期
  observer: string // 观测/记录者
  locationName: string // 地点名称
  longitude: number // 经度
  latitude: number // 纬度
  altitude: number // 海拔
  weather: string // 天气
  temperature: number // 温度
  observationGoal: string // 观测目标
  observationMethod: string // 观测方法
  reportId: string // 观测报告ID
  notes: string // 备注
  attachmentUrls?: string // 附件URLs(逗号分隔)
  // 子表：鸟体测量数据
  measurements?: any[]
  // 子表：样点/样线/分区观测细节
  surveyDetails?: any[]
  // 子表：红外相机记录
  cameraTrapRecords?: any[]
  // 子表：声纹记录
  voiceprintRecords?: any[]
}

// 鸟类监测 API
export const monitorApi = {
  // 查询鸟类监测分页
  getmonitorPage: async (params: any) => {
    return await request.get({ url: `/animal/bird-monitor/page`, params })
  },

  // 查询鸟类监测详情
  getmonitor: async (id: number) => {
    return await request.get({ url: `/animal/bird-monitor/get?id=` + id })
  },

  // 新增鸟类监测
  createmonitor: async (data: monitorVO) => {
    return await request.post({ url: `/animal/bird-monitor/create`, data })
  },

  // 修改鸟类监测
  updatemonitor: async (data: monitorVO) => {
    return await request.put({ url: `/animal/bird-monitor/update`, data })
  },

  // 删除鸟类监测
  deletemonitor: async (id: number) => {
    return await request.delete({ url: `/animal/bird-monitor/delete?id=` + id })
  },

  // 导出鸟类监测 Excel（主表）
  exportmonitor: async (params) => {
    return await request.download({ url: `/animal/bird-monitor/export-excel`, params })
  },

  // 导出鸟类监测（主表及子表多 Sheet）Excel
  exportDetailmonitor: async (params) => {
    return await request.download({ url: `/animal/bird-monitor/export-detail-excel`, params })
  },

  // 批量导出附件图片 (按地点分组)
  exportMedia: async (params: any) => {
    return await request.download({ url: `/animal/bird-monitor/export-media`, params })
  },

// ==================== 子表（鸟类多样性观测-鸟体测量数据） ====================

  // 获得鸟类多样性观测-鸟体测量数据列表
  getMeasurementListByEventId: async (eventId) => {
    return await request.get({ url: `/animal/bird-monitor/measurement/list-by-event-id?eventId=` + eventId })
  },

// ==================== 子表（鸟类多样性观测-样点/样线/分区观测细节） ====================

  // 获得鸟类多样性观测-样点/样线/分区观测细节列表
  getSurveyDetailListByEventId: async (eventId) => {
    return await request.get({ url: `/animal/bird-monitor/survey-detail/list-by-event-id?eventId=` + eventId })
  },

// ==================== 子表（鸟类多样性观测-红外相机记录） ====================

  // 获得鸟类多样性观测-红外相机记录列表
  getCameraTrapRecordListByEventId: async (eventId) => {
    return await request.get({ url: `/animal/bird-monitor/camera-trap-record/list-by-event-id?eventId=` + eventId })
  },

// ==================== 子表（鸟类多样性观测-声纹记录） ====================

  // 获得鸟类多样性观测-声纹记录列表
  getVoiceprintRecordListByEventId: async (eventId) => {
    return await request.get({ url: `/animal/bird-monitor/voiceprint-record/list-by-event-id?eventId=` + eventId })
  }
}