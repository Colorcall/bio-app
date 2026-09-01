import { request } from '@/utils/request';

export const mammalMonitorApi = {
  getMammalMonitorPage: (params: any) => request.get('/animal/mammal-monitor/page', params),
  getMammalMonitor: (id: number) => request.get('/animal/mammal-monitor/get', { id }),
  createMammalMonitor: (data: any) => request.post('/animal/mammal-monitor/create', data),
  updateMammalMonitor: (data: any) => request.put('/animal/mammal-monitor/update', data),
  deleteMammalMonitor: (id: number) => request.delete('/animal/mammal-monitor/delete', { id }),
  // 子表：兽类监测记录-物种明细
  getSpeciesList: (recordId: number) =>
    request.get('/animal/mammal-monitor/monitor-record-species/list-by-record-id', { recordId }),
  // 子表：兽类监测-红外相机记录
  getCameraTrapList: (recordId: number) =>
    request.get('/animal/mammal-monitor/mammal-camera-trap/list-by-record-id', { recordId })
};
