import request from '@/config/axios'

// 鱼类监测-调查活动主表（A/B/C/D公共表头与环境参数） VO
export interface SurveyEventVO {
  id: number // 调查活动ID
  surveyCode: string // 调查活动编号
  surveyType: string // 调查类型
  waterBody: string // 水体名称
  sectionName: string // 断面/样点名称
  surveyDate: string // 日期
  timeStart: string // 开始时间
  observers: string // 观测人员
  gpsLat: number // 纬度
  gpsLon: number // 经度
  altitudeM: number // 海拔(m)
  weather: string // 天气
  waterTempC: number // 水温(℃)
  phValue: number // pH值
  doValue: number // 溶氧量(mg/L)
  transparencyCm: number // 透明度(cm)
  conductivityUsCm: number // 电导率(µs/cm)
  substrateType: string // 底质类型
  habitatDesc: string // 生境/干扰描述

  obsEarlyResourceBs?: any[]
  obsMarkRecapDs?: any[]
  obsSonarCs?: any[]
  obsAdultCatchAs?: any[]
}

// 鱼类监测-调查活动主表（A/B/C/D公共表头与环境参数） API
export const SurveyEventApi = {
  // 查询鱼类监测-调查活动主表（A/B/C/D公共表头与环境参数）分页
  getSurveyEventPage: async (params: any) => {
    return await request.get({ url: `/fish/survey-event/page`, params })
  },

  // 查询鱼类监测-调查活动主表（A/B/C/D公共表头与环境参数）详情
  getSurveyEvent: async (id: number) => {
    return await request.get({ url: `/fish/survey-event/get?id=` + id })
  },

  // 新增鱼类监测-调查活动主表（A/B/C/D公共表头与环境参数）
  createSurveyEvent: async (data: SurveyEventVO) => {
    return await request.post({ url: `/fish/survey-event/create`, data })
  },

  // 修改鱼类监测-调查活动主表（A/B/C/D公共表头与环境参数）
  updateSurveyEvent: async (data: SurveyEventVO) => {
    return await request.put({ url: `/fish/survey-event/update`, data })
  },

  // 删除鱼类监测-调查活动主表（A/B/C/D公共表头与环境参数）
  deleteSurveyEvent: async (id: number) => {
    return await request.delete({ url: `/fish/survey-event/delete?id=` + id })
  },

  // 导出鱼类监测-调查活动主表（A/B/C/D公共表头与环境参数） Excel
  exportSurveyEvent: async (params) => {
    return await request.download({ url: `/fish/survey-event/export-excel`, params })
  },

  // 导出鱼类监测（主表及子表多 Sheet）Excel
  exportDetailSurveyEvent: async (params) => {
    return await request.download({ url: `/fish/survey-event/export-detail-excel`, params })
  },

// ==================== 子表（鱼类监测-早期资源（鱼卵仔鱼，表B）） ====================

  // 获得鱼类监测-早期资源（鱼卵仔鱼，表B）列表
  getObsEarlyResourceBListByEventId: async (eventId) => {
    return await request.get({ url: `/fish/survey-event/obs-early-resource-b/list-by-event-id?eventId=` + eventId })
  },

// ==================== 子表（鱼类监测-标记重捕（表D）） ====================

  // 获得鱼类监测-标记重捕（表D）列表
  getObsMarkRecapDListByEventId: async (eventId) => {
    return await request.get({ url: `/fish/survey-event/obs-mark-recap-d/list-by-event-id?eventId=` + eventId })
  },

// ==================== 子表（鱼类监测-声呐探测（表C）） ====================

  // 获得鱼类监测-声呐探测（表C）列表
  getObsSonarCListByEventId: async (eventId) => {
    return await request.get({ url: `/fish/survey-event/obs-sonar-c/list-by-event-id?eventId=` + eventId })
  },

// ==================== 子表（鱼类监测-渔获物与生物学测量（表A）） ====================

  // 获得鱼类监测-渔获物与生物学测量（表A）列表
  getObsAdultCatchAListByEventId: async (eventId) => {
    return await request.get({ url: `/fish/survey-event/obs-adult-catch-a/list-by-event-id?eventId=` + eventId })
  }
}