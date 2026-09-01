// 植物监测类型字段配置
export interface FieldConfig {
  key: string
  label: string
  type: 'input-number' | 'input' | 'select'
  min?: number
  max?: number
  unit?: string
  required?: boolean
  placeholder?: string
}

// 植物监测类型配置
export interface MonitorTypeConfig {
  type: number
  name: string
  description: string
  fields: FieldConfig[]
}

// 三种监测类型的字段配置
export const MONITOR_TYPE_CONFIGS: MonitorTypeConfig[] = [
  {
    type: 1, // 乔木层
    name: '乔木层',
    description: '乔木层植物监测数据',
    fields: [
      { key: 'count', label: '株数', type: 'input-number', min: 1, unit: '株', required: true, placeholder: '请输入株数(≥1)' },
      { key: 'dbh', label: '胸径(cm)', type: 'input-number', min: 0, unit: 'cm', placeholder: '请输入胸径' },
      { key: 'height', label: '高度(cm)', type: 'input-number', min: 0, unit: 'cm', placeholder: '请输入高度' },
      { key: 'branchHeight', label: '枝下高(cm)', type: 'input-number', min: 0, unit: 'cm', placeholder: '请输入枝下高' },
      { key: 'crownLength', label: '冠幅长(cm)', type: 'input-number', min: 0, unit: 'cm', placeholder: '请输入冠幅长度' },
      { key: 'crownWidth', label: '冠幅宽(cm)', type: 'input-number', min: 0, unit: 'cm', placeholder: '请输入冠幅宽度' },
      { key: 'phenology', label: '物候', type: 'input', placeholder: '请输入物候信息' },
      { key: 'photoName', label: '照片名', type: 'input', placeholder: '请输入照片名称' },
      { key: 'remark', label: '备注', type: 'input', placeholder: '请输入备注信息' }
    ]
  },
  {
    type: 2, // 灌木层
    name: '灌木层',
    description: '灌木层植物监测数据',
    fields: [
      { key: 'clusterCount', label: '丛数', type: 'input-number', min: 0, unit: '丛', placeholder: '请输入丛数' },
      { key: 'maxBaseDiameter', label: '最大基径(cm)', type: 'input-number', min: 0, unit: 'cm', placeholder: '请输入最大基径' },
      { key: 'avgBaseDiameter', label: '平均基径(cm)', type: 'input-number', min: 0, unit: 'cm', placeholder: '请输入平均基径' },
      { key: 'coverage', label: '盖度(%)', type: 'input-number', min: 0, max: 100, unit: '%', placeholder: '请输入盖度' },
      { key: 'maxHeight', label: '最大高度(cm)', type: 'input-number', min: 0, unit: 'cm', placeholder: '请输入最大高度' },
      { key: 'avgHeight', label: '平均高度(cm)', type: 'input-number', min: 0, unit: 'cm', placeholder: '请输入平均高度' },
      { key: 'phenology', label: '物候', type: 'input', placeholder: '请输入物候信息' },
      { key: 'photoName', label: '照片名', type: 'input', placeholder: '请输入照片名称' },
      { key: 'remark', label: '备注', type: 'input', placeholder: '请输入备注信息' }
    ]
  },
  {
    type: 3, // 草本层
    name: '草本层',
    description: '草本层植物监测数据',
    fields: [
      { key: 'density', label: '密度(株/m²)', type: 'input-number', min: 0, unit: '株/m²', placeholder: '请输入密度' },
      { key: 'coverage', label: '盖度(%)', type: 'input-number', min: 0, max: 100, unit: '%', placeholder: '请输入盖度' },
      { key: 'abundance', label: '多度', type: 'input-number', min: 0, placeholder: '请输入多度' },
      { key: 'maxHeight', label: '最大高度(cm)', type: 'input-number', min: 0, unit: 'cm', placeholder: '请输入最大高度' },
      { key: 'avgHeight', label: '平均高度(cm)', type: 'input-number', min: 0, unit: 'cm', placeholder: '请输入平均高度' },
      { key: 'phenology', label: '物候', type: 'input', placeholder: '请输入物候信息' },
      { key: 'photoName', label: '照片名', type: 'input', placeholder: '请输入照片名称' },
      { key: 'remark', label: '备注', type: 'input', placeholder: '请输入备注信息' }
    ]
  }
]

// 根据type获取配置
export const getMonitorTypeConfig = (type: number): MonitorTypeConfig | undefined => {
  return MONITOR_TYPE_CONFIGS.find(config => config.type === type)
}

// 获取字段配置
export const getFieldsConfig = (type: number): FieldConfig[] => {
  const config = getMonitorTypeConfig(type)
  return config?.fields || []
}

// 获取监测类型名称
export const getMonitorTypeName = (type: number): string => {
  const config = getMonitorTypeConfig(type)
  return config?.name || '未知类型'
}
