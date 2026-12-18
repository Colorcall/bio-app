export type SpeciesKind = 'animal' | 'plant';
export const animalImages = [
  ['appearanceImageUrl', '外观'], ['headImageUrl', '头部'], ['bodyImageUrl', '身体'],
  ['habitatImageUrl', '栖息地'], ['limpsImageUrl', '四肢'], ['tailImageUrl', '尾部']
] as const;
export const plantImages = [
  ['wholeImageUrl', '全株'], ['communityImageUrl', '群落'], ['leafImageUrl', '叶'],
  ['rootImageUrl', '根'], ['stemImageUrl', '茎'], ['flowerImageUrl', '花'], ['fruitImageUrl', '果实']
] as const;
export function mediaUrls(value: unknown): string[] {
  if (Array.isArray(value)) return [...new Set(value.flatMap(mediaUrls))];
  if (value && typeof value === 'object') return mediaUrls((value as any).url);
  if (typeof value !== 'string' || !value.trim()) return [];
  const text = value.trim();
  if (text.startsWith('[')) { try { return mediaUrls(JSON.parse(text)); } catch { return []; } }
  return [...new Set(text.split(/[,;\n]\s*(?=https?:\/\/|\/)/).map(url => url.trim()).filter(url => /^(https?:\/\/|\/(?!\/)|data:(image|video)\/)/i.test(url)))];
}
export function speciesPhotos(kind: SpeciesKind, record: any) {
  return (kind === 'animal' ? animalImages : plantImages).flatMap(([key, name]) => mediaUrls(record?.[key]).map((url, index) => ({ key: `${key}-${index}`, name, url })));
}
export function levelLabel(value: unknown, kind: SpeciesKind, endangered = false): string {
  if (value === null || value === undefined || value === '') return '';
  const labels: Record<string, string> = endangered
    ? { '0': '灭绝（EX）', '1': '野生灭绝（EW）', '2': '极危（CR）', '3': '濒危（EN）', '4': '易危（VU）', '5': '近危（NT）', '6': '无危（LC）' }
    : kind === 'animal'
      ? { '0': '一级保护野生动物', '1': '二级保护野生动物', '2': '地方重点保护野生动物', '3': '三有保护动物', '4': '非保护动物' }
      : { '0': '国家一级保护野生植物', '1': '国家二级保护野生植物', '2': '地方重点保护/非保护植物', '3': '三有保护动物', '4': '非保护动物' };
  return String(value).split(/[,，]/).map(part => labels[part.trim()] || part.trim()).join('、');
}
