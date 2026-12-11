import { request } from '@/utils/request';
import { surveyPositions } from '@/utils/survey-location';

export const surveyKinds = [
  { id: 'bird', name: '鸟类调查', path: '/animal/bird-monitor', color: '#327da1' },
  { id: 'mammal', name: '兽类调查', path: '/animal/mammal-monitor', color: '#a26837' },
  { id: 'fish', name: '鱼类调查', path: '/fish/survey-event', color: '#287f90' },
  { id: 'amphibian', name: '两栖类调查', path: '/amphib/survey-event', color: '#578149' },
  { id: 'reptile', name: '爬行类调查', path: '/reptile/survey-event', color: '#8a7643' },
  { id: 'plant', name: '植物监测', path: '/plant/monitor-record', color: '#28724c' },
  { id: 'site', name: '样地点位', path: '/plant/monitor-site', color: '#53734a' },
  { id: 'quadrat', name: '样方点位', path: '/plant/quadrat', color: '#7b8050' },
  { id: 'nest', name: '鸟巢档案', path: '/animal/nest', color: '#a46b5e' },
  { id: 'station', name: '环境监测站', path: '/env/station', color: '#557ea1' }
] as const;
export type SurveyKind = typeof surveyKinds[number]['id'];
export function surveyConfig(kind: string) {
  const config = surveyKinds.find(item => item.id === kind);
  if (!config) throw new Error('不支持的调查类型，请从调查列表重新进入。');
  return config;
}
export function recordIdentity(value: unknown): string {
  const id = String(value ?? '');
  if (!/^[1-9]\d{0,18}$/.test(id)) throw new Error('记录编号无效，请从调查列表重新进入。');
  return id;
}
export const surveyRecordTitle = (record: any) => record.locationName || record.surveyLocation || record.siteName || record.waterBody || record.placeName || record.name || record.location || record.nestCode || '未填写地点';
export const surveyRecordDate = (record: any) => record.eventDate ?? record.surveyDate ?? record.monitorTime ?? record.monitorDate ?? record.usageDate;
export const surveyRecordCode = (record: any) => record.reportId || record.recordCode || record.surveyCode || record.quadratCode || record.code || record.nestCode || `记录 ${record.id}`;
export const surveyRecordPerson = (record: any) => record.observer || record.noteTaker || record.observers || record.recorder || record.monitorUser || '';
export const surveyMapUrl = (kind: string, id: unknown) => `/pages/webgis/map?surveyKind=${surveyConfig(kind).id}&recordId=${recordIdentity(id)}`;
export const surveyDetailUrl = (kind: string, id: unknown) => `/pages/webgis/record-detail?kind=${surveyConfig(kind).id}&id=${recordIdentity(id)}`;
export const getSurveyPage = (kind: string, pageNo = 1) => request.get<{ list: any[]; total: number }>(`${surveyConfig(kind).path}/page`, { pageNo, pageSize: 20 });
export async function getSurveyRecord(kind: string, id: unknown) {
  const config = surveyConfig(kind);
  const data = await request.get(`${config.path}/${kind === 'plant' ? 'detail' : 'get'}`, { id: recordIdentity(id) });
  if (!data) throw new Error('记录不存在或当前账号无权查看。');
  return data;
}
/** Load children independently so a failed child request does not hide the record. */
export async function getSurveyChildren(kind: string, id: unknown) {
  const recordId = recordIdentity(id), root = surveyConfig(kind).path;
  const routes: Record<string, Array<[string, string, string]>> = {
    bird: [['样点/样线观测', 'survey-detail', 'eventId'], ['鸟体测量', 'measurement', 'eventId'], ['红外相机', 'camera-trap-record', 'eventId'], ['声纹记录', 'voiceprint-record', 'eventId']],
    mammal: [['物种明细', 'monitor-record-species', 'recordId'], ['红外相机', 'mammal-camera-trap', 'recordId']],
    fish: [['渔获物', 'obs-adult-catch-a', 'eventId'], ['早期资源', 'obs-early-resource-b', 'eventId'], ['声呐', 'obs-sonar-c', 'eventId'], ['标记重捕', 'obs-mark-recap-d', 'eventId']],
    amphibian: [['常规观测', 'obs-general-a', 'eventId'], ['标记重捕', 'obs-mark-recap-b', 'eventId'], ['红外相机', 'camera-trap-c', 'eventId']],
    reptile: [['常规观测', 'obs-general-a', 'eventId'], ['标记重捕', 'obs-recapture-b', 'eventId'], ['红外相机', 'camera-trap-c', 'eventId']]
  };
  return Promise.all((routes[kind] || []).map(async ([name, path, field]) => {
    try { return { name, rows: await request.get<any[]>(`${root}/${path}/list-by-${field === 'recordId' ? 'record' : 'event'}-id`, { [field]: recordId }), error: '' }; }
    catch { return { name, rows: [], error: '明细读取失败，请重试' }; }
  }));
}
export const hasSurveyPosition = (kind: string, record: any) => surveyPositions(kind, record).length > 0;
