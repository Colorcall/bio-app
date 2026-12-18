import type { EnvironmentKind } from '@/api/environment';

export interface EnvironmentField {
  key: string;
  label: string;
  type: 'input' | 'number' | 'date' | 'select' | 'textarea' | 'location';
  required?: boolean;
  placeholder?: string;
  options?: Array<{ label: string; value: string | number }>;
}

export interface EnvironmentConfig {
  title: string;
  icon: string;
  color: string;
  searchKey: 'stationName' | 'name';
  nameKey: 'stationName' | 'name';
  dateKey: 'recordDate' | 'usageDate';
  fields: EnvironmentField[];
  summary: Array<{ key: string; label: string; unit?: string }>;
}

const commonRecordFields: EnvironmentField[] = [
  { key: 'stationName', label: '监测站名称', type: 'input', required: true, placeholder: '请输入或选择已有监测站名称' },
  { key: 'recordDate', label: '监测日期', type: 'date', required: true }
];

export const environmentConfigs: Record<EnvironmentKind, EnvironmentConfig> = {
  meteorology: {
    title: '气象监测', icon: '🌦️', color: '#1976d2', searchKey: 'stationName', nameKey: 'stationName', dateKey: 'recordDate',
    fields: [
      ...commonRecordFields,
      { key: 'stationId', label: '设备编号', type: 'input', placeholder: '选填' },
      { key: 'batteryVoltageV', label: '电池电压（V）', type: 'number' },
      { key: 'windDirectionDeg', label: '风向（°）', type: 'number' },
      { key: 'atmosphericPressureHpa', label: '大气压力（hPa）', type: 'number' },
      { key: 'airTemperatureC', label: '空气温度（℃）', type: 'number' },
      { key: 'airHumidityPct', label: '空气湿度（%）', type: 'number' },
      { key: 'windSpeedMs', label: '风速（m/s）', type: 'number' },
      { key: 'rainfallMm', label: '雨量（mm）', type: 'number' }
    ],
    summary: [
      { key: 'airTemperatureC', label: '气温', unit: '℃' },
      { key: 'airHumidityPct', label: '湿度', unit: '%' },
      { key: 'rainfallMm', label: '雨量', unit: 'mm' }
    ]
  },
  hydrology: {
    title: '水文监测', icon: '🌊', color: '#00897b', searchKey: 'stationName', nameKey: 'stationName', dateKey: 'recordDate',
    fields: [
      ...commonRecordFields,
      { key: 'batteryVoltageV', label: '电池电压（V）', type: 'number' },
      { key: 'cumulativeFlowM3', label: '累计流量（m³）', type: 'number' },
      { key: 'averageVelocityMs', label: '平均流速（m/s）', type: 'number' },
      { key: 'averageFlowM3s', label: '平均流量（m³/s）', type: 'number' },
      { key: 'waterDepthM', label: '水深（m）', type: 'number' }
    ],
    summary: [
      { key: 'waterDepthM', label: '水深', unit: 'm' },
      { key: 'averageVelocityMs', label: '流速', unit: 'm/s' },
      { key: 'averageFlowM3s', label: '流量', unit: 'm³/s' }
    ]
  },
  'water-quality': {
    title: '水质监测', icon: '💧', color: '#0277bd', searchKey: 'stationName', nameKey: 'stationName', dateKey: 'recordDate',
    fields: [
      ...commonRecordFields,
      { key: 'waterTemperatureC', label: '水温（℃）', type: 'number' },
      { key: 'ph', label: 'pH', type: 'number' },
      { key: 'dissolvedOxygenMgL', label: '溶解氧（mg/L）', type: 'number' },
      { key: 'codMgL', label: 'COD（mg/L）', type: 'number' },
      { key: 'turbidityNtu', label: '浊度（NTU）', type: 'number' },
      { key: 'conductivityMsCm', label: '电导率（mS/cm）', type: 'number' },
      { key: 'totalDissolvedSolidsGL', label: '总溶解固体（g/L）', type: 'number' },
      { key: 'chlorophyllUgL', label: '叶绿素（μg/L）', type: 'number' },
      { key: 'cyanobacteriaUgL', label: '蓝绿藻（μg/L）', type: 'number' },
      { key: 'ammoniumIonMgL', label: '铵离子（mg/L）', type: 'number' },
      { key: 'ammoniaNitrogenMgL', label: '氨氮（mg/L）', type: 'number' },
      { key: 'salinityPpt', label: '盐度（ppt）', type: 'number' },
      { key: 'suspendedSolidsMgL', label: '悬浮物（mg/L）', type: 'number' },
      { key: 'transparencyCm', label: '透明度（cm）', type: 'number' },
      { key: 'batteryVoltageV', label: '电池电压（V）', type: 'number' }
    ],
    summary: [
      { key: 'waterTemperatureC', label: '水温', unit: '℃' },
      { key: 'ph', label: 'pH' },
      { key: 'dissolvedOxygenMgL', label: '溶解氧', unit: 'mg/L' }
    ]
  },
  station: {
    title: '监测站', icon: '📡', color: '#6a1b9a', searchKey: 'name', nameKey: 'name', dateKey: 'usageDate',
    fields: [
      { key: 'name', label: '站点名称', type: 'input', required: true, placeholder: '请输入站点名称' },
      {
        key: 'stationType', label: '监测类型', type: 'select', required: true,
        options: [
          { label: '气象监测', value: '气象监测' },
          { label: '水文监测', value: '水文监测' },
          { label: '水质监测', value: '水质监测' }
        ]
      },
      { key: 'location', label: '建设单位/位置', type: 'input' },
      { key: 'usageDate', label: '使用日期', type: 'date' },
      { key: 'maintenanceFrequency', label: '维修次数', type: 'number' },
      { key: 'attachment', label: '附属设备', type: 'textarea' },
      { key: 'coordinate', label: '站点坐标', type: 'location' },
      { key: 'longitude', label: '经度', type: 'number' },
      { key: 'latitude', label: '纬度', type: 'number' },
      {
        key: 'status', label: '状态', type: 'select', required: true,
        options: [{ label: '启用', value: 1 }, { label: '停用', value: 0 }]
      },
      { key: 'remark', label: '备注', type: 'textarea' }
    ],
    summary: [
      { key: 'stationType', label: '类型' },
      { key: 'location', label: '位置' },
      { key: 'statusText', label: '状态' }
    ]
  }
};

export const isEnvironmentKind = (value: string): value is EnvironmentKind =>
  value === 'meteorology' || value === 'hydrology' || value === 'water-quality' || value === 'station';
