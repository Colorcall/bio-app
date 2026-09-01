import { request } from '@/utils/request';

export const amphibMonitorApi = {
  getAmphibMonitorPage: (params: any) => request.get('/amphib/survey-event/page', params),
  getAmphibMonitor: (id: number) => request.get('/amphib/survey-event/get', { id }),
  createAmphibMonitor: (data: any) => request.post('/amphib/survey-event/create', data),
  updateAmphibMonitor: (data: any) => request.put('/amphib/survey-event/update', data),
  deleteAmphibMonitor: (id: number) => request.delete('/amphib/survey-event/delete', { id }),
  // 子表：常规观测记录（表A）
  getObsGeneralAList: (eventId: number) =>
    request.get('/amphib/survey-event/obs-general-a/list-by-event-id', { eventId }),
  // 子表：标记重捕记录（表B）
  getObsMarkRecapBList: (eventId: number) =>
    request.get('/amphib/survey-event/obs-mark-recap-b/list-by-event-id', { eventId }),
  // 子表：红外相机记录（表C）
  getCameraTrapCList: (eventId: number) =>
    request.get('/amphib/survey-event/camera-trap-c/list-by-event-id', { eventId })
};
