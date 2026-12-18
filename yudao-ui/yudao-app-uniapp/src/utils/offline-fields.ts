import { fieldNumber } from './field-number';
import { mediaKind } from './field-media';
import { animalFormConfigs } from '@/pages/animal/form-config';
import { environmentConfigs } from '@/pages/environment/form-config';

const labels: Record<string, string> = {
  suggestedGenus: '手填属名', genusId: '属编号', chineseName: '中文名称', speciesNameLatin: '拉丁学名', alias: '别名',
  protectionLevel: '保护级别', endangeredLevel: '濒危等级', morphology: '形态特征',
  habitat: '生境特征', distributionDescription: '分布', usageInfo: '用途',
  addedPhotos: '新增图片', part: '图片部位', imageUrl: '图片',
  reportId: '调查活动编号', surveyDate: '调查日期时间', eventDate: '调查日期',
  surveyType: '调查方法', observationMethod: '调查方法', monitorTime: '监测时间',
  monitorUser: '监测人员', remark: '备注', type: '类型', name: '名称', code: '编号',
  longitude: '经度', latitude: '纬度', altitude: '海拔', location: '地点',
  fieldLocationProof: '定位来源与核对', placeCode: '地点编码', quadratSize: '样方尺寸',
  siteName: '样地名称', siteCode: '样地编号', quadratName: '样方名称', description: '描述',
  plantId: '植物编号', speciesId: '物种编号', plantSpecies: '植物明细', speciesList: '物种清单',
  phenology: '物候', clusterCount: '株丛数', maxBaseDiameter: '最大基径', avgBaseDiameter: '平均基径',
  coverage: '盖度', abundance: '多度', maxHeight: '最大高', avgHeight: '平均高', density: '密度',
  photoFile: '照片', recordingUrl: '录音', mediaSequence: '影像资料', remarkMedia: '备注附件',
  placeName: '所在地点', weather: '天气', temperature: '气温', humidity: '湿度',
  samplePhoto: '现场照片', attachmentUrls: '现场附件', speciesData: '物种明细',
  speciesCount: '物种数量', count: '数量', plantNameCn: '植物中文名', plantNameLat: '植物拉丁名',
  dbh: '胸径', height: '高度', branchHeight: '枝下高', crownLength: '冠长', crownWidth: '冠宽',
  quadratCode: '样方编号', siteId: '样地标识', quadratId: '样方标识', plotArea: '样方面积',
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
  kind: 'text' | 'number' | 'boolean' | 'image' | 'attachment' | 'proof';
}
export function offlineFields(payload: any): OfflineField[] {
  const result: OfflineField[] = [];
  function walk(value: any, path: (string | number)[], caption: string[]) {
    if (Array.isArray(value)) {
      value.forEach((item, index) => walk(item, [...path, index], [...caption, `第 ${index + 1} 条`]));
    } else if (value && typeof value === 'object') {
      Object.entries(value).forEach(([key, item]) => {
        if (!key.startsWith('_recording_') && key !== 'baseVersion') walk(item, [...path, key], [...caption, labels[key] || key]);
      });
    } else {
      const key = String([...path].reverse().find(item => typeof item === 'string') || '');
      result.push({ path, label: caption.join(' · '), value,
        kind: key === 'fieldLocationProof' ? 'proof' : mediaKind(key) || (typeof value === 'boolean' ? 'boolean' : typeof value === 'number' ? 'number' : 'text') });
    }
  }
  walk(payload, [], []);
  return result;
}
export function setOfflineField(payload: any, field: OfflineField, value: any) {
  if (!field.path.length || field.kind === 'proof' || field.kind === 'attachment') return;
  let parent = payload;
  for (const key of field.path.slice(0, -1)) parent = parent[key];
  const key = String(field.path[field.path.length - 1]);
  if (field.kind === 'number' || key === 'monitorYear' || (key === 'firstFoundYear' && value != null && value !== '')) {
    value = fieldNumber(value, key, field.label);
  }
  parent[key] = value;
}
