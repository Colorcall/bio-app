export type ExportFieldOption = {
  key: string
  label: string
  checked?: boolean
}

export type ExportFieldGroup = {
  key: string
  title: string
  fields: ExportFieldOption[]
}

export type ExportTemplateOption = {
  key: 'basic' | 'survey' | 'full' | 'metrics'
  label: string
}

export const exportTemplateOptions: ExportTemplateOption[] = [
  { key: 'basic', label: '基础导出' },
  { key: 'survey', label: '调查信息导出' },
  { key: 'full', label: '完整导出' },
  { key: 'metrics', label: '仅物种指标' }
]

const commonGroups: ExportFieldGroup[] = [
  {
    key: 'basic',
    title: '基础信息',
    fields: [
      { key: 'location', label: '地点名称', checked: true },
      { key: 'sampleCode', label: '样地编号', checked: true },
      { key: 'plotArea', label: '样地面积', checked: true },
      { key: 'quadratCode', label: '样方编号', checked: true },
      { key: 'quadratSize', label: '样方长×宽', checked: true }
    ]
  },
  {
    key: 'environment',
    title: '环境信息',
    fields: [
      { key: 'longitude', label: '经度', checked: true },
      { key: 'latitude', label: '纬度', checked: true },
      { key: 'altitude', label: '海拔', checked: true },
      { key: 'weather', label: '天气', checked: true }
    ]
  },
  {
    key: 'survey',
    title: '调查信息',
    fields: [
      { key: 'surveyDate', label: '调查日期', checked: true },
      { key: 'surveyPersonnel', label: '调查人员', checked: true },
      { key: 'remark', label: '记录备注', checked: true }
    ]
  },
  {
    key: 'species',
    title: '物种信息',
    fields: [
      { key: 'plantChineseName', label: '中文名', checked: true },
      { key: 'plantLatinName', label: '拉丁名', checked: true },
      { key: 'phenology', label: '物候期', checked: true },
      { key: 'speciesRemark', label: '物种备注', checked: true }
    ]
  }
]

export const treeExportFieldGroups: ExportFieldGroup[] = [
  ...commonGroups,
  {
    key: 'metrics',
    title: '乔木层指标',
    fields: [
      { key: 'plantCount', label: '株数', checked: true },
      { key: 'dbh', label: '胸径(cm)', checked: true },
      { key: 'height', label: '高度(m)', checked: true },
      { key: 'branchHeight', label: '枝下高(m)', checked: true },
      { key: 'crownLength', label: '冠幅长(cm)', checked: true },
      { key: 'crownWidth', label: '冠幅宽(cm)', checked: true }
    ]
  }
]

export const shrubExportFieldGroups: ExportFieldGroup[] = [
  ...commonGroups,
  {
    key: 'metrics',
    title: '灌木层指标',
    fields: [
      { key: 'clusterCount', label: '株丛数', checked: true },
      { key: 'maxBaseDiameter', label: '最大基径(cm)', checked: true },
      { key: 'avgBaseDiameter', label: '平均基径(cm)', checked: true },
      { key: 'coverage', label: '盖度', checked: true },
      { key: 'maxHeight', label: '最大高度(m)', checked: true },
      { key: 'avgHeight', label: '平均高度(m)', checked: true }
    ]
  }
]

export const herbExportFieldGroups: ExportFieldGroup[] = [
  ...commonGroups,
  {
    key: 'metrics',
    title: '草本层指标',
    fields: [
      { key: 'density', label: '密度', checked: true },
      { key: 'coverage', label: '盖度', checked: true },
      { key: 'abundance', label: '多度', checked: true },
      { key: 'maxHeight', label: '最大高度', checked: true },
      { key: 'avgHeight', label: '平均高度', checked: true }
    ]
  }
]
