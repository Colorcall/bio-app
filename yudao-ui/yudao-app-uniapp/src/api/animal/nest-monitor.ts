import { request } from '@/utils/request';

export const nestMonitorApi = {
  getNestPage: (params: any) => request.get('/animal/nest/page', params),
  getNest: (id: number) => request.get('/animal/nest/get', { id }),
  getSimpleNestList: () => request.get<any[]>('/animal/nest/list-all-simple'),
  updateNest: (data: any) => request.put('/animal/nest/update', data),

  getNestRecordPage: (params: any) => request.get('/animal/nest-record/page', params),
  getNestRecord: (id: number) => request.get('/animal/nest-record/get', { id }),
  updateNestRecord: (data: any) => request.put('/animal/nest-record/update', data)
};
