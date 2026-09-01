import request from '@/config/axios'
import { MonitorImageVO } from '@/api/plant/types'

// 监测记录类型 - 灌木
const MONITOR_TYPE_SHRUB = 2

// 获取灌木层监测记录列表
export const getShrubMonitorRecordListApi = () => {
  return request.get({
    url: '/plant/monitor-record/list-by-type',
    params: {
      type: MONITOR_TYPE_SHRUB
    }
  })
}

// 获取灌木层监测记录树结构
export const getShrubMonitorRecordTreeApi = () => {
  return request.get({
    url: '/plant/monitor-record/tree',
    params: {
      type: MONITOR_TYPE_SHRUB
    }
  })
}

// 获取灌木层监测记录分页
export const getShrubMonitorRecordPageApi = (params) => {
  return request.get({
    url: '/plant/monitor-record/page',
    params: {
      ...params,
      type: MONITOR_TYPE_SHRUB
    }
  })
}

// 获取单个灌木层监测记录详情
export const getShrubMonitorRecordApi = (id: number) => {
  return request.get({
    url: '/plant/monitor-record/get',
    params: { id }
  })
}

// 获取灌木层监测记录详情（含 speciesData）
export const getShrubMonitorRecordDetailApi = (id: number) => {
  return request.get({
    url: '/plant/monitor-record/detail',
    params: { id }
  })
}

// 创建灌木层监测记录
export const createShrubMonitorRecordApi = (data) => {
  return request.post({
    url: '/plant/monitor-record/create',
    data: {
      ...data,
      type: MONITOR_TYPE_SHRUB
    }
  })
}

// 更新灌木层监测记录
export const updateShrubMonitorRecordApi = (data) => {
  return request.put({
    url: '/plant/monitor-record/update',
    data
  })
}

// 删除灌木层监测记录
export const deleteShrubMonitorRecordApi = (id: number) => {
  return request.delete({
    url: '/plant/monitor-record/delete',
    params: { id }
  })
}

// 获取灌木层监测记录导入模板
export const getShrubMonitorImportTemplateApi = () => {
  return request.get({
    url: '/plant/monitor-record/download-template',
    params: {
      type: MONITOR_TYPE_SHRUB
    },
    responseType: 'blob'
  })
}

// 批量导入灌木层监测记录
export const batchImportShrubMonitorRecordsApi = (data) => {
  return request.post({
    url: '/plant/monitor-record/batch-import',
    data
  })
}

// 导出灌木层监测记录
export const exportShrubMonitorRecordApi = (params) => {
  return request.get({
    url: '/plant/monitor-record/export-excel',
    params: {
      ...params,
      type: MONITOR_TYPE_SHRUB
    },
    responseType: 'blob'
  })
}

// 获取监测记录相关图片
export const getMonitorImagesApi = (recordId: number) => {
  return request.get<{ data: MonitorImageVO[] }>({ 
    url: '/plant/monitor-record/images', 
    params: { recordId } 
  })
}
