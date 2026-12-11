import { animalFormConfigs } from '@/pages/animal/form-config';
import { environmentConfigs } from '@/pages/environment/form-config';

const labels: Record<string, string> = {
  reportId: '调查活动编号', surveyDate: '调查日期时间', eventDate: '调查日期',
  surveyType: '调查方法', observationMethod: '调查方法', monitorTime: '监测时间',
  monitorUser: '监测人员', remark: '备注', type: '类型', name: '名称', code: '编号',
  longitude: '经度', latitude: '纬度', altitude: '海拔', location: '地点',
  placeName: '所在地点', weather: '天气', temperature: '气温', humidity: '湿度',
  samplePhoto: '现场照片', attachmentUrls: '现场附件', speciesData: '物种明细',
  speciesCount: '物种数量', count: '数量', plantNameCn: '植物中文名', plantNameLat: '植物拉丁名',
  dbh: '胸径', height: '高度', branchHeight: '枝下高', crownLength: '冠长', crownWidth: '冠宽',
  quadratCode: '样方编号', siteId: '样地编号', quadratId: '样方编号', plotArea: '样方面积',
  length: '长度', width: '宽度', area: '面积', notes: '备注', stationName: '监测站名称',
  stationId: '监测站编号', monitorDate: '监测日期', stationType: '监测站类型',
  surveyDetails: '调查明细', measurements: '测量明细', cameraTrapRecords: '红外相机记录',
  voiceprintRecords: '声纹记录', monitorRecordSpeciess: '兽类物种明细', mammalCameraTraps: '兽类红外相机记录'
};
// 使用采集表单已有中文标签，避免维护两套动物字段名称。
function collectLabels(value: any) {
  if (!value || typeof value !== 'object') return;
  if (value.key && value.label) labels[value.key] = value.label;
  Object.values(value).forEach(item => { if (item && typeof item === 'object') collectLabels(item); });
}
collectLabels(animalFormConfigs);
collectLabels(environmentConfigs);

export interface OfflineField {
  path: (string | number)[];
  label: string;
  value: any;
  kind: 'text' | 'number' | 'boolean' | 'image' | 'attachment';
}
export function offlineFields(payload: any): OfflineField[] {
  const result: OfflineField[] = [];
  function walk(value: any, path: (string | number)[], caption: string[]) {
    if (Array.isArray(value)) {
      value.forEach((item, index) => walk(item, [...path, index], [...caption, `第 ${index + 1} 条`]));
    } else if (value && typeof value === 'object') {
      Object.entries(value).forEach(([key, item]) => {
        if (!key.startsWith('_recording_')) walk(item, [...path, key], [...caption, labels[key] || key]);
      });
    } else {
      const key = String([...path].reverse().find(item => typeof item === 'string') || '');
      const media = /photo|image|attachment|audio|video|recording/i.test(key);
      const image = media && !/audio|video|recording/i.test(key);
      result.push({ path, label: caption.join(' · '), value,
        kind: image ? 'image' : media ? 'attachment' : typeof value === 'boolean' ? 'boolean' : typeof value === 'number' ? 'number' : 'text' });
    }
  }
  walk(payload, [], []);
  return result;
}
export function setOfflineField(payload: any, field: OfflineField, value: any) {
  if (!field.path.length) return;
  let parent = payload;
  for (const key of field.path.slice(0, -1)) parent = parent[key];
  if (field.kind === 'number') {
    if (String(value).trim() === '' || !Number.isFinite(Number(value))) throw new Error(`${field.label}必须填写有效数字`);
    value = Number(value);
  }
  parent[field.path[field.path.length - 1]] = value;
}
