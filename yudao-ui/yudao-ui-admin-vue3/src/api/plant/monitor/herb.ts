import request from '@/config/axios'
import { MonitorImageVO } from '@/api/plant/types'

// 监测记录类型 - 草本
const MONITOR_TYPE_HERB = 3

// 获取草本层监测记录列表
export const getHerbMonitorRecordListApi = () => {
  return request.get({
    url: '/plant/monitor-record/list-by-type',
    params: {
      type: MONITOR_TYPE_HERB
    }
  })
}

// 获取草本层监测记录树结构
export const getHerbMonitorRecordTreeApi = () => {
  return request.get({
    url: '/plant/monitor-record/tree',
    params: {
      type: MONITOR_TYPE_HERB
    }
  })
}

// 获取草本层监测记录分页
export const getHerbMonitorRecordPageApi = (params) => {
  return request.get({
    url: '/plant/monitor-record/page',
    params: {
      ...params,
      type: MONITOR_TYPE_HERB
    }
  })
}

// 获取单个草本层监测记录详情
export const getHerbMonitorRecordApi = (id: number) => {
  return request.get({
    url: '/plant/monitor-record/get',
    params: { id }
  })
}

// 获取草本层监测记录详情（含 speciesData）
export const getHerbMonitorRecordDetailApi = (id: number) => {
  return request.get({
    url: '/plant/monitor-record/detail',
    params: { id }
  })
}

// 创建草本层监测记录
export const createHerbMonitorRecordApi = (data) => {
  return request.post({
    url: '/plant/monitor-record/create',
    data: {
      ...data,
      type: MONITOR_TYPE_HERB
    }
  })
}

// 更新草本层监测记录
export const updateHerbMonitorRecordApi = (data) => {
  return request.put({
    url: '/plant/monitor-record/update',
    data
  })
}

// 删除草本层监测记录
export const deleteHerbMonitorRecordApi = (id: number) => {
  return request.delete({
    url: '/plant/monitor-record/delete',
    params: { id }
  })
}

// 获取草本层监测记录导入模板
export const getHerbMonitorImportTemplateApi = () => {
  return request.get({
    url: '/plant/monitor-record/download-template',
    params: {
      type: MONITOR_TYPE_HERB
    },
    responseType: 'blob'
  })
}

// 批量导入草本层监测记录
export const batchImportHerbMonitorRecordsApi = (data) => {
  return request.post({
    url: '/plant/monitor-record/batch-import',
    data
  })
}

// 导出草本层监测记录
export const exportHerbMonitorRecordApi = (params) => {
  return request.get({
    url: '/plant/monitor-record/export-excel',
    params: {
      ...params,
      type: MONITOR_TYPE_HERB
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

// 通过文件导入草本层监测记录（支持 .xlsx/.csv）
export const importHerbMonitorRecordFileApi = (file: File) => {
  const formData = new FormData()
  formData.append('file', file)
  formData.append('type', String(MONITOR_TYPE_HERB))
  return request.post({
    url: '/plant/monitor-record/import-excel',
    data: formData,
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

// 按类型导出草本层监测记录（每个物种一行）
export const exportHerbMonitorRecordByTypeApi = (params?: any) => {
  return request.get({
    url: '/plant/monitor-record/export-by-type',
    params: {
      ...(params || {}),
      type: MONITOR_TYPE_HERB
    },
    responseType: 'blob'
  })
}
