import { request } from '@/utils/request';
import { accountScope, assertAccountScope, requireAccountScope } from '@/utils/account-scope';
import { checkOnline } from '@/utils/offline';

export interface SpeciesOption {
  id: number;
  chineseName: string;
  speciesNameLatin: string;
  alias?: string;
  phylumName?: string;
  className?: string;
  orderName?: string;
  familyName?: string;
  genusName?: string;
  protectionLevel?: string;
}

type Row = Record<string, any>;
type SpeciesKind = 'animal' | 'plant';
type ReferenceData = {
  animal: SpeciesOption[];
  plant: SpeciesOption[];
  plots: { sites: Row[]; quadrats: Row[] };
  nests: Row[];
  epidemicStations: Row[];
};
export type ReferenceKind = keyof ReferenceData;
type Snapshot<K extends ReferenceKind> = { savedAt: number; data: ReferenceData[K] };
const prefix = 'field_reference_v1:';
const silent = { silent: true };

async function readPage(path: string, data: Row, owner: string): Promise<Row[]> {
  const rows: Row[] = [];
  let expected: number | undefined;
  for (let pageNo = 1; ; pageNo++) {
    assertAccountScope(owner);
    const page = await request.get<{ list: Row[]; total: number }>(path,
      { ...data, pageNo, pageSize: 100 }, silent);
    assertAccountScope(owner);
    const total = Number(page?.total);
    if (!Array.isArray(page?.list) || page.total == null || !Number.isSafeInteger(total) || total < 0 ||
        (expected !== undefined && total !== expected) || rows.length + page.list.length > total) {
      throw new Error('资料有变动或不完整，请重新下载');
    }
    expected = total;
    rows.push(...page.list);
    if (rows.length === total) return rows;
    if (!page.list.length) throw new Error('资料尚未下载完整，已保留上次缓存');
  }
}

function speciesPath(kind: SpeciesKind) {
  return `/bio/species/${kind === 'animal' ? 'animals' : 'plants'}/page`;
}

function compactSpecies(row: Row, kind: SpeciesKind): SpeciesOption {
  return {
    id: Number(kind === 'animal' ? row.animalId : row.plantId),
    chineseName: row.chineseName || '',
    speciesNameLatin: row.speciesNameLatin || '',
    alias: row.alias, phylumName: row.phylumName, className: row.className,
    orderName: row.orderName, familyName: row.familyName, genusName: row.genusName,
    protectionLevel: row.protectionLevel
  };
}

async function loadSpecies(kind: SpeciesKind, owner: string) {
  const rows = await readPage(speciesPath(kind), { displayed: true }, owner);
  const species = rows.map(row => compactSpecies(row, kind));
  if (species.some(row => !(row.id > 0)) || new Set(species.map(row => row.id)).size !== rows.length)
    throw new Error('名录中有重复或无效编号，已保留上次缓存');
  return species;
}

async function loadSites(owner: string) {
  const sites = await readPage('/plant/monitor-site/page', {}, owner);
  if (sites.some(s => !(Number(s.id) > 0)) || new Set(sites.map(s => Number(s.id))).size !== sites.length)
    throw new Error('样地数据不完整，已保留上次缓存');
  return sites;
}

async function loadQuadrats(siteId: number, owner: string) {
  assertAccountScope(owner);
  const rows = await request.get<Row[]>('/plant/quadrat/list-by-site', { siteId }, silent);
  assertAccountScope(owner);
  if (!Array.isArray(rows) || rows.some(q => !(Number(q?.id) > 0) || Number(q.siteId) !== siteId) ||
    new Set(rows.map(q => Number(q.id))).size !== rows.length) {
    throw new Error('样方数据不完整，已保留上次缓存');
  }
  return rows;
}

async function loadPlots(owner: string) {
  const sites = await loadSites(owner);
  const quadrats: Row[] = [];
  for (const site of sites) {
    const rows = await loadQuadrats(Number(site.id), owner);
    for (const q of rows) {
      quadrats.push({
        id: q.id, name: q.name, code: q.code, type: q.type,
        length: q.length, width: q.width, area: q.area || (q.length * q.width),
        siteId: q.siteId, siteName: site.name, siteCode: site.code,
        placeName: site.placeName, placeCode: site.placeCode, description: q.description,
        longitude: site.longitude, latitude: site.latitude, altitude: site.altitude
      });
    }
  }
  return { sites, quadrats };
}

const loaders: { [K in ReferenceKind]: (owner: string) => Promise<ReferenceData[K]> } = {
  animal: owner => loadSpecies('animal', owner),
  plant: owner => loadSpecies('plant', owner),
  plots: loadPlots,
  nests: () => request.get('/animal/nest/list-all-simple', undefined, silent),
  epidemicStations: () => request.get('/animal/epidemic-station/list', undefined, silent)
};

export const referenceGroups: { key: ReferenceKind; label: string }[] = [
  { key: 'animal', label: '动物名录' }, { key: 'plant', label: '植物名录' },
  { key: 'plots', label: '样地与样方' }, { key: 'nests', label: '鸟巢档案' },
  { key: 'epidemicStations', label: '巡护监测站' }
];

function cacheSnapshot<T>(owner: string, key: string, data: T, required = false) {
  assertAccountScope(owner);
  const snapshot = { savedAt: Date.now(), data };
  try {
    const storageKey = prefix + owner + ':' + key;
    const content = JSON.stringify(snapshot);
    uni.setStorageSync(storageKey, content);
    if (required && uni.getStorageSync(storageKey) !== content) throw new Error('写入未完成');
  } catch {
    if (required) throw new Error('本机存储空间不足，资料下载未保存');
    return;
  }
  return snapshot;
}

function complete<K extends ReferenceKind>(key: K, data: ReferenceData[K]) {
  if (key === 'plots') {
    const plots = data as ReferenceData['plots'];
    return Array.isArray(plots?.sites) && Array.isArray(plots?.quadrats);
  }
  return Array.isArray(data);
}

export function readReference<K extends ReferenceKind>(kind: K, owner = accountScope()): Snapshot<K> | null {
  if (!owner || owner !== accountScope()) return null;
  try {
    const raw = uni.getStorageSync(prefix + owner + ':' + kind);
    const saved = raw && JSON.parse(raw);
    return saved && Number.isFinite(saved.savedAt) && complete(kind, saved.data) ? saved : null;
  } catch { return null; }
}

export function referenceCount(data: ReferenceData[ReferenceKind]) {
  return Array.isArray(data) ? `共 ${data.length} 条` :
    `样地 ${data.sites.length} 个，样方 ${data.quadrats.length} 个`;
}

export function referenceReadiness(owner = accountScope()) {
  const missing: string[] = [], empty: string[] = [];
  let oldest = 0;
  for (const { key, label } of referenceGroups) {
    const snapshot = readReference(key, owner);
    if (!snapshot) missing.push(label);
    else {
      const data = snapshot.data;
      if (Array.isArray(data)) {
        if (!data.length) empty.push(label);
      } else {
        if (!data.sites.length) empty.push('样地');
        if (!data.quadrats.length) empty.push('样方');
      }
      if (!oldest || snapshot.savedAt < oldest) oldest = snapshot.savedAt;
    }
  }
  return { missing, empty, oldest, saved: referenceGroups.length - missing.length, total: referenceGroups.length };
}

export async function downloadReference<K extends ReferenceKind>(kind: K, owner: string) {
  assertAccountScope(owner);
  const data = await loaders[kind](owner);
  if (!complete(kind, data)) throw new Error('资料不完整，请稍后重试');
  return cacheSnapshot(owner, kind, data, true)!;
}

export async function referenceForSurvey<K extends ReferenceKind>(kind: K) {
  const owner = requireAccountScope();
  const offline = !await checkOnline();
  assertAccountScope(owner);
  if (!offline) {
    try {
      const data = await loaders[kind](owner);
      if (!complete(kind, data)) throw new Error('资料不完整，请稍后重试');
      cacheSnapshot(owner, kind, data);
      return { data, savedAt: 0 };
    } catch (error) {
      assertAccountScope(owner);
      if (!readReference(kind, owner)) throw error;
    }
  }
  const saved = readReference(kind, owner);
  if (!saved) throw new Error('本机尚无此资料，请联网到同步中心下载');
  return saved;
}

// Browsing a single site must never overwrite a complete multi-site download.
async function plotList<T extends Row[]>(subset: string, readOnline: (owner: string) => Promise<T>,
  select: (plots: ReferenceData['plots']) => T) {
  const owner = requireAccountScope();
  const cached = () => {
    assertAccountScope(owner);
    const all = readReference('plots', owner);
    try {
      const raw = uni.getStorageSync(prefix + owner + ':' + subset);
      const part = raw && JSON.parse(raw);
      if (Array.isArray(part?.data) && Number.isFinite(part.savedAt) && (!all || part.savedAt > all.savedAt)) {
        return { data: part.data as T, savedAt: Number(part.savedAt) };
      }
    } catch { /* A complete download can still be used. */ }
    return all && { data: select(all.data), savedAt: all.savedAt };
  };
  if (await checkOnline()) {
    assertAccountScope(owner);
    try {
      const data = await readOnline(owner);
      if (!Array.isArray(data)) throw new Error('样地样方列表无效');
      cacheSnapshot(owner, subset, data);
      assertAccountScope(owner);
      return { data, savedAt: 0 };
    } catch (error) {
      assertAccountScope(owner);
      if (!cached()) throw error;
    }
  }
  const saved = cached();
  if (!saved) throw new Error('本机尚无样地样方，请联网到同步中心下载');
  return saved;
}

export function siteReferences() {
  return plotList('site-list', loadSites, data => data.sites);
}

export function quadratReferences(siteId: number) {
  return plotList('quadrats-' + siteId, owner => loadQuadrats(siteId, owner),
    data => data.quadrats.filter(q => Number(q.siteId) === siteId));
}

export async function searchSurveySpecies(kind: SpeciesKind, keyword: string, pageNo: number) {
  const owner = requireAccountScope();
  const pageSize = 25;
  if (await checkOnline()) {
    assertAccountScope(owner);
    try {
      const page = await request.get<{ list: Row[]; total: number }>(speciesPath(kind),
        { displayed: true, keyword, pageNo, pageSize }, silent);
      assertAccountScope(owner);
      return { list: page.list.map(row => compactSpecies(row, kind)), total: page.total, savedAt: 0 };
    } catch (error) {
      assertAccountScope(owner);
      if (!readReference(kind, owner)) throw error;
    }
  }
  assertAccountScope(owner);
  const saved = readReference(kind, owner);
  if (!saved) throw new Error('暂无离线名录，可先手工记录，或联网后下载名录');
  const query = keyword.trim().toLowerCase();
  const matches = saved.data.filter(row => [
    row.chineseName, row.speciesNameLatin, row.alias, row.className, row.familyName, row.genusName
  ].some(value => (value || '').toLowerCase().includes(query)));
  return { list: matches.slice((pageNo - 1) * pageSize, pageNo * pageSize), total: matches.length, savedAt: saved.savedAt };
}
