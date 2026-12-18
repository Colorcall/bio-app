export const speciesModules = [
  { value: 'SPECIES_ANIMAL_CREATE', label: '动物名录新增' },
  { value: 'SPECIES_ANIMAL_UPDATE', label: '动物名录修改' },
  { value: 'SPECIES_PLANT_CREATE', label: '植物名录新增' },
  { value: 'SPECIES_PLANT_UPDATE', label: '植物名录修改' }
]

export const isSpecies = (module?: string) => speciesModules.some(item => item.value === module)

export const speciesLabels: Record<string, string> = {
  chineseName: '中文名称', speciesNameLatin: '拉丁学名', taxonomy: '所属分类', alias: '别名',
  protectionLevel: '保护级别', endangeredLevel: '濒危等级', morphology: '形态特征',
  habitat: '生境特征', distributionDescription: '分布', usageInfo: '用途', remark: '备注信息', notes: '补充说明'
}

export const imageLabels: Record<string, string> = {
  appearanceImageUrl: '外观', headImageUrl: '头部', bodyImageUrl: '身体', habitatImageUrl: '栖息地',
  limpsImageUrl: '四肢', tailImageUrl: '尾部', wholeImageUrl: '全株', communityImageUrl: '群落',
  leafImageUrl: '叶', rootImageUrl: '根', stemImageUrl: '茎', flowerImageUrl: '花', fruitImageUrl: '果实'
}

export function speciesChoices(module: string, key: string) {
  const labels = key === 'endangeredLevel'
    ? ['灭绝（EX）', '野生灭绝（EW）', '极危（CR）', '濒危（EN）', '易危（VU）', '近危（NT）', '无危（LC）']
    : key !== 'protectionLevel' ? []
    : module.startsWith('SPECIES_ANIMAL')
      ? ['一级保护野生动物', '二级保护野生动物', '地方重点保护野生动物', '三有保护动物', '非保护动物']
      : ['国家一级保护野生植物', '国家二级保护野生植物', '地方重点保护/非保护植物']
  return labels.map((label, i) => ({ label, value: String(i) }))
}

export function speciesValue(module: string, field: string, value: unknown) {
  if (value === null || value === undefined || value === '') return '未填写'
  const options = speciesChoices(module, field)
  if (!options.length) return String(value)
  return String(value).split(/[,，]/).map(code => options.find(o => o.value === code.trim())?.label || code).join('、')
}

export function catalogUrls(raw: unknown): string[] {
  if (Array.isArray(raw)) return raw.flatMap(catalogUrls)
  if (raw && typeof raw === 'object') return catalogUrls((raw as { url?: string }).url)
  if (typeof raw !== 'string') return []
  if (raw.trim().startsWith('[')) {
    try { return catalogUrls(JSON.parse(raw)) } catch { return [] }
  }
  return raw.split(/[,;\n]\s*(?=https?:\/\/|\/)/).map(url => url.trim())
    .filter(url => /^(https?:\/\/|\/(?!\/))/i.test(url))
}
