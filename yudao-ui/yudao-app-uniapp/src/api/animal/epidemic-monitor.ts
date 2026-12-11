import { request } from '@/utils/request';

export const epidemicMonitorApi = {
  getStationList: () => request.get<any[]>('/animal/epidemic-station/list'),
  getRecordPage: (params: any) => request.get('/animal/epidemic-record/page', params),
  getRecord: (id: number) => request.get('/animal/epidemic-record/get', { id }),
  updateRecord: (data: any) => request.put('/animal/epidemic-record/update', data)
};
