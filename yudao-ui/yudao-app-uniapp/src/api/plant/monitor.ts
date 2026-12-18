import { request } from '@/utils/request';

export const plantMonitorApi = {
  createMonitorRecord: (data: any) => request.post('/plant/monitor-record/create', data),
  updateMonitorRecord: (data: any) => request.put('/plant/monitor-record/update', data)
};
