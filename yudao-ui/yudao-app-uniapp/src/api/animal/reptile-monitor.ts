import { request } from '@/utils/request';

export const reptileMonitorApi = {
  getReptileMonitorPage: (params: any) => request.get('/reptile/survey-event/page', params),
  getReptileMonitor: (id: number) => request.get('/reptile/survey-event/get', { id }),
  createReptileMonitor: (data: any) => request.post('/reptile/survey-event/create', data),
  updateReptileMonitor: (data: any) => request.put('/reptile/survey-event/update', data),
  deleteReptileMonitor: (id: number) => request.delete('/reptile/survey-event/delete', { id }),
  // 子表：常规观测记录（表A）
  getObsGeneralAList: (eventId: number) =>
    request.get('/reptile/survey-event/obs-general-a/list-by-event-id', { eventId }),
  // 子表：标记重捕记录（表B）
  getObsRecaptureBList: (eventId: number) =>
    request.get('/reptile/survey-event/obs-recapture-b/list-by-event-id', { eventId }),
  // 子表：红外相机记录（表C）
  getCameraTrapCList: (eventId: number) =>
    request.get('/reptile/survey-event/camera-trap-c/list-by-event-id', { eventId })
};
