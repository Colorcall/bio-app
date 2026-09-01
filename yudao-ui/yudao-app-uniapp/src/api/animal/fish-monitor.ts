import { request } from '@/utils/request';

export const fishMonitorApi = {
  getFishMonitorPage: (params: any) => request.get('/fish/survey-event/page', params),
  getFishMonitor: (id: number) => request.get('/fish/survey-event/get', { id }),
  createFishMonitor: (data: any) => request.post('/fish/survey-event/create', data),
  updateFishMonitor: (data: any) => request.put('/fish/survey-event/update', data),
  deleteFishMonitor: (id: number) => request.delete('/fish/survey-event/delete', { id }),
  // 子表：渔获物与生物学测量（表A）
  getObsAdultCatchAList: (eventId: number) =>
    request.get('/fish/survey-event/obs-adult-catch-a/list-by-event-id', { eventId }),
  // 子表：早期资源（表B）
  getObsEarlyResourceBList: (eventId: number) =>
    request.get('/fish/survey-event/obs-early-resource-b/list-by-event-id', { eventId }),
  // 子表：声呐探测（表C）
  getObsSonarCList: (eventId: number) =>
    request.get('/fish/survey-event/obs-sonar-c/list-by-event-id', { eventId }),
  // 子表：标记重捕（表D）
  getObsMarkRecapDList: (eventId: number) =>
    request.get('/fish/survey-event/obs-mark-recap-d/list-by-event-id', { eventId })
};
