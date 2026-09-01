import request from '@/config/axios'

// 两栖动物监测-调查活动主表（A/B/C公共信息） VO
export interface SurveyEventVO {
  id: number // 调查活动ID
  surveyCode: string // 调查活动编号
  surveyType: string // 调查类型
  siteName: string // 观测样地名称
  sampleCode: string // 样线/样方/陷阱编号
  surveyDate: string // 日期
  startTime: string // 开始时间
  endTime: string // 结束时间
  observers: string // 观测人员
  recorder: string // 记录人员
  gpsStartLat: number // 起点/中心点 纬度
  gpsStartLon: number // 起点/中心点 经度
  gpsEndLat: number // 终点 纬度(样线法)
  gpsEndLon: number // 终点 经度(样线法)
  altitudeM: number // 海拔(m)
  weather: string // 天气状况
  airTempC: number // 气温(℃)
  humidityPercent: number // 湿度(%)
  waterTempC: number // 水温(℃)
  waterPh: number // pH值
  waterDepthCm: number // 水深(cm)
  habitatType: string // 生境类型
  shoreVegType: string // 岸边植被类型
  disturbance: string // 人为干扰类型和程度

  cameraTrapCs?: any[] // 两栖动物监测-红外相机记录（表C）列表
  obsGeneralAs?: any[] // 两栖动物监测-常规观测记录（表A）列表
  obsMarkRecapBs?: any[] // 两栖动物监测-标记重捕记录（表B）列表
}

// 两栖动物监测-调查活动主表（A/B/C公共信息） API
export const SurveyEventApi = {
  // 查询两栖动物监测-调查活动主表（A/B/C公共信息）分页
  getSurveyEventPage: async (params: any) => {
    return await request.get({ url: `/amphib/survey-event/page`, params })
  },

  // 查询两栖动物监测-调查活动主表（A/B/C公共信息）详情
  getSurveyEvent: async (id: number) => {
    return await request.get({ url: `/amphib/survey-event/get?id=` + id })
  },

  // 新增两栖动物监测-调查活动主表（A/B/C公共信息）
  createSurveyEvent: async (data: SurveyEventVO) => {
    return await request.post({ url: `/amphib/survey-event/create`, data })
  },

  // 修改两栖动物监测-调查活动主表（A/B/C公共信息）
  updateSurveyEvent: async (data: SurveyEventVO) => {
    return await request.put({ url: `/amphib/survey-event/update`, data })
  },

  // 删除两栖动物监测-调查活动主表（A/B/C公共信息）
  deleteSurveyEvent: async (id: number) => {
    return await request.delete({ url: `/amphib/survey-event/delete?id=` + id })
  },

  // 导出两栖动物监测-调查活动主表（A/B/C公共信息） Excel
  exportSurveyEvent: async (params) => {
    return await request.download({ url: `/amphib/survey-event/export-excel`, params })
  },

  // 导出两栖动物监测（主表及子表多 Sheet）Excel
  exportDetailSurveyEvent: async (params) => {
    return await request.download({ url: `/amphib/survey-event/export-detail-excel`, params })
  },

// ==================== 子表（两栖动物监测-红外相机记录（表C）） ====================

  // 获得两栖动物监测-红外相机记录（表C）列表
  getCameraTrapCListByEventId: async (eventId) => {
    return await request.get({ url: `/amphib/survey-event/camera-trap-c/list-by-event-id?eventId=` + eventId })
  },

// ==================== 子表（两栖动物监测-常规观测记录（表A）） ====================

  // 获得两栖动物监测-常规观测记录（表A）列表
  getObsGeneralAListByEventId: async (eventId) => {
    return await request.get({ url: `/amphib/survey-event/obs-general-a/list-by-event-id?eventId=` + eventId })
  },

// ==================== 子表（两栖动物监测-标记重捕记录（表B）） ====================

  // 获得两栖动物监测-标记重捕记录（表B）列表
  getObsMarkRecapBListByEventId: async (eventId) => {
    return await request.get({ url: `/amphib/survey-event/obs-mark-recap-b/list-by-event-id?eventId=` + eventId })
  }
}