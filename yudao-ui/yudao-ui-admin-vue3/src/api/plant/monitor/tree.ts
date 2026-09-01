import request from '@/config/axios'
import { MonitorImageVO } from '@/api/plant/types'

// 监测记录类型 - 乔木
const MONITOR_TYPE_TREE = 1

// 获取乔木层监测记录列表
export const getTreeMonitorRecordListApi = () => {
  return request.get({
    url: '/plant/monitor-record/list-by-type',
    params: {
      type: MONITOR_TYPE_TREE
    }
  })
}

// 获取乔木层监测记录树结构
export const getTreeMonitorRecordTreeApi = () => {
  return request.get({
    url: '/plant/monitor-record/tree',
    params: {
      type: MONITOR_TYPE_TREE
    }
  })
}

// 获取乔木层监测记录分页
export const getTreeMonitorRecordPageApi = (params) => {
  return request.get({
    url: '/plant/monitor-record/page',
    params: {
      ...params,
      type: MONITOR_TYPE_TREE
    }
  })
}

// 获取单个乔木层监测记录详情
export const getTreeMonitorRecordApi = (id: number) => {
  return request.get({
    url: '/plant/monitor-record/get',
    params: { id }
  })
}

// 获取乔木层监测记录详情（含 speciesData）
export const getTreeMonitorRecordDetailApi = (id: number) => {
  return request.get({
    url: '/plant/monitor-record/detail',
    params: { id }
  })
}

// 创建乔木层监测记录 - 基于实际后端API
export const createTreeMonitorRecordApi = (data) => {
  return request.post({
    url: '/plant/monitor-record/create',
    data: {
      ...data,
      type: MONITOR_TYPE_TREE
    }
  })
}

// 更新乔木层监测记录
export const updateTreeMonitorRecordApi = (data) => {
  return request.put({
    url: '/plant/monitor-record/update',
    data
  })
}

// 删除乔木层监测记录
export const deleteTreeMonitorRecordApi = (id: number) => {
  return request.delete({
    url: '/plant/monitor-record/delete',
    params: { id }
  })
}

// 批量删除乔木层监测记录
// 说明：后端当前仅提供单条删除接口 `/plant/monitor-record/delete?id=...`
// 这里在前端逐条调用单条删除，避免调用不存在的 `/batch-delete` 接口导致 404 或请求异常
export const batchDeleteTreeMonitorRecordApi = async (ids: number[]) => {
  if (!ids || ids.length === 0) return
  await Promise.all(
    ids.map((id) =>
      request.delete({
        url: '/plant/monitor-record/delete',
        params: { id }
      })
    )
  )
}

// 获取乔木层监测记录导入模板 - 基于实际后端API
export const getTreeMonitorImportTemplateApi = (type = 1) => {
  return request.get({
    url: '/plant/monitor-record/download-template',
    params: { type }, // type=1 乔木层
    responseType: 'blob'
  })
}

// 批量导入乔木层监测记录 - 基于实际后端API
export const batchImportTreeMonitorRecordsApi = (data) => {
  return request.post({
    url: '/plant/monitor-record/batch-import',
    data
  })
}

// 导出乔木层监测记录
export const exportTreeMonitorRecordApi = (params) => {
  return request.get({
    url: '/plant/monitor-record/export-excel',
    params: {
      ...params,
      type: MONITOR_TYPE_TREE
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
