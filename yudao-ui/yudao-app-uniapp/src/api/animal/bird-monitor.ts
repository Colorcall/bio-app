import { request } from '@/utils/request';

export const birdMonitorApi = {
  // 查询鸟类监测分页
  getBirdMonitorPage: (params: any) => {
    return request.get('/animal/bird-monitor/page', params);
  },

  // 查询鸟类监测详情
  getBirdMonitor: (id: number) => {
    return request.get('/animal/bird-monitor/get', { id });
  },

  // 新增鸟类监测
  createBirdMonitor: (data: any) => {
    return request.post('/animal/bird-monitor/create', data);
  },

  // 修改鸟类监测
  updateBirdMonitor: (data: any) => {
    return request.put('/animal/bird-monitor/update', data);
  },

  // 删除鸟类监测
  deleteBirdMonitor: (id: number) => {
    return request.delete('/animal/bird-monitor/delete', { id });
  },

  // 子表：样点/样线/分区观测细节
  getSurveyDetailList: (eventId: number) => {
    return request.get('/animal/bird-monitor/survey-detail/list-by-event-id', { eventId });
  },

  // 子表：鸟体测量数据
  getMeasurementList: (eventId: number) => {
    return request.get('/animal/bird-monitor/measurement/list-by-event-id', { eventId });
  },

  // 子表：红外相机记录
  getCameraTrapRecordList: (eventId: number) => {
    return request.get('/animal/bird-monitor/camera-trap-record/list-by-event-id', { eventId });
  },

  // 子表：声纹记录
  getVoiceprintRecordList: (eventId: number) => {
    return request.get('/animal/bird-monitor/voiceprint-record/list-by-event-id', { eventId });
  }
};
