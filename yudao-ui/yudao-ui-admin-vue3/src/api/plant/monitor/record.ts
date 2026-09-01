import request from '@/config/axios'

// 监测类型标签常量（统一命名）
export const TYPE_LABELS: Record<number, string> = {
  1: '乔木层',
  2: '灌木层',
  3: '草本层'
}

// 监测记录分页查询（通用，不限定 type）
export const getMonitorRecordPageApi = (params: any) => {
  return request.get({
    url: '/plant/monitor-record/page',
    params
  })
}

// 获取单条监测记录详情（含 speciesData）
export const getMonitorRecordDetailApi = (id: number) => {
  return request.get({
    url: '/plant/monitor-record/detail',
    params: { id }
  })
}

// 获取单条监测记录基本信息
export const getMonitorRecordApi = (id: number) => {
  return request.get({
    url: '/plant/monitor-record/get',
    params: { id }
  })
}

// 删除监测记录
export const deleteMonitorRecordApi = (id: number) => {
  return request.delete({
    url: '/plant/monitor-record/delete',
    params: { id }
  })
}

// 导出监测记录 Excel
export const exportMonitorRecordExcelApi = (params: any) => {
  return request.get({
    url: '/plant/monitor-record/export-excel',
    params,
    responseType: 'blob'
  })
}

export const fixUnboundSitesApi = (data: any) => {
  return request.post({
    url: '/plant/monitor-record/fix-unbound-sites',
    data
  })
}
