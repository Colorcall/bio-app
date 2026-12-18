import { animalImages, plantImages, speciesPhotos, levelLabel, type SpeciesKind } from './species-detail';
import type { SubmissionInput } from './offline';

export interface GenusChoice {
  id: number;
  name: string;
  latin?: string;
  path: string;
}

export interface SpeciesSource {
  speciesId: number;
  baseVersion: string;
  genusId: number;
  taxonomy: string;
  [key: string]: any;
}

export interface Addition { part: string; imageUrl: string }
export interface SpeciesForm {
  values: Record<string, string>;
  genus: GenusChoice | null;
  suggestedGenus: string;
  addedPhotos: Addition[];
}

export const textFields = [
  { key: 'chineseName', label: '中文名称', max: 100 },
  { key: 'speciesNameLatin', label: '拉丁学名', max: 100 },
  { key: 'alias', label: '别名', max: 255 }
];
export const descriptionFields = [
  { key: 'morphology', label: '形态特征', max: 4000 },
  { key: 'habitat', label: '生境特征', max: 4000 },
  { key: 'distributionDescription', label: '分布', max: 4000 },
  { key: 'usageInfo', label: '用途', max: 4000 },
  { key: 'remark', label: '备注信息', max: 500 },
  { key: 'notes', label: '补充说明', max: 4000 }
];
export const levelFields = [
  { key: 'protectionLevel', label: '保护级别' },
  { key: 'endangeredLevel', label: '濒危等级' }
];
const keys = [...textFields, ...levelFields, ...descriptionFields].map(field => field.key);

export function levelChoices(kind: SpeciesKind, key: string) {
  const endangered = key === 'endangeredLevel';
  const count = endangered ? 7 : kind === 'animal' ? 5 : 3;
  return Array.from({ length: count }, (_, index) => ({
    code: String(index), label: levelLabel(index, kind, endangered)
  }));
}

export function emptyForm(record?: Record<string, any>, path?: string): SpeciesForm {
  const values: Record<string, string> = {};
  for (const key of keys) values[key] = String(record?.[key] ?? '');
  const taxonomy = path || record?.taxonomy || '';
  return {
    values,
    suggestedGenus: record?.suggestedGenus || '',
    genus: record?.genusId
      ? { id: record.genusId, name: taxonomy.split(' › ').pop() || '已选属', path: taxonomy }
      : null,
    addedPhotos: (record?.addedPhotos || []).map(({ part, imageUrl }: Addition) => ({ part, imageUrl }))
  };
}

export function speciesRoute(kind: SpeciesKind, id?: number) {
  return '/pages/species/edit?kind=' + kind + (id ? '&id=' + id : '');
}

export function speciesRequest(kind: SpeciesKind, form: SpeciesForm, original?: SpeciesSource): SubmissionInput {
  const suggestion = form.suggestedGenus?.trim();
  if (!form.genus?.id && (original || !suggestion)) throw new Error('请先选择所属分类' + (original ? '。' : '或手填属名。'));
  if (!form.genus && suggestion.length > 100) throw new Error('手填属名不能超过 100 字。');
  const fields: Record<string, string> = {};
  for (const key of keys) {
    const text = form.values[key] || '';
    fields[key] = original && text === original[key] ? text : text.trim();
  }
  if (!fields.chineseName.trim()) throw new Error('请填写中文名称。');
  if (!fields.speciesNameLatin.trim()) throw new Error('请填写拉丁学名。');
  for (const field of [...textFields, ...descriptionFields]) {
    if (fields[field.key].length > field.max) throw new Error(field.label + '不能超过 ' + field.max + ' 字。');
  }
  const allowed = new Set<string>((kind === 'animal' ? animalImages : plantImages).map(part => part[0]));
  const images = speciesPhotos(kind, original);
  const used = new Set<string>();
  if (form.addedPhotos.length > 12) throw new Error('每次最多追加 12 张图片。');
  for (const { part, imageUrl } of form.addedPhotos) {
    if (!allowed.has(part) || !imageUrl) throw new Error('请检查图片和部位。');
    if (used.has(imageUrl)) throw new Error('已选择重复图片，请移除重复项。');
    used.add(imageUrl);
    const count = images.filter(photo => photo.key.startsWith(part + '-')).length;
    if (count + form.addedPhotos.filter(add => add.part === part).length > 5)
      throw new Error('同一部位最多保留 5 张图，请核对图片部位。');
  }
  if (original && original.genusId === form.genus?.id && !form.addedPhotos.length &&
      keys.every(key => fields[key] === String(original[key] ?? '')))
    throw new Error('请先修改资料或添加图片。');
  const action = original ? '修改' : '新增';
  return {
    module: kind, apiType: original ? 'species-update' : 'species-create',
    title: action + (kind === 'animal' ? '动物' : '植物') + ' · ' + fields.chineseName,
    subtitle: (fields.speciesNameLatin + ' · ' + (form.genus?.path || '待核对 · ' + suggestion)).slice(0, 500),
    payload: {
      ...(original ? { speciesId: original.speciesId, baseVersion: original.baseVersion } : {}),
      ...(form.genus ? { genusId: form.genus.id } : { suggestedGenus: suggestion }), ...fields,
      addedPhotos: form.addedPhotos.map(({ part, imageUrl }) => ({ part, imageUrl }))
    }
  };
}
