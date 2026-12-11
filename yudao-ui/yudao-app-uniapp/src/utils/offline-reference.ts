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
  for (let pageNo = 1; ; pageNo++) {
    assertAccountScope(owner);
    const page = await request.get<{ list: Row[]; total: number }>(path,
      { ...data, pageNo, pageSize: 100 }, silent);
    assertAccountScope(owner);
    rows.push(...page.list);
    if (!page.list.length || rows.length >= page.total) return rows;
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
  return rows.map(row => compactSpecies(row, kind)).filter(row => row.id > 0);
}

async function loadPlots(owner: string) {
  const sites = await readPage('/plant/monitor-site/page', {}, owner);
  const quadrats: Row[] = [];
  for (const site of sites) {
    assertAccountScope(owner);
    const rows = await request.get<Row[]>('/plant/quadrat/list-by-site', { siteId: site.id }, silent);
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

export function readReference<K extends ReferenceKind>(kind: K, owner = accountScope()): Snapshot<K> | null {
  if (!owner || owner !== accountScope()) return null;
  const raw = uni.getStorageSync(prefix + owner + ':' + kind);
  if (!raw) return null;
  try { return JSON.parse(raw); } catch { return null; }
}

export async function downloadReference<K extends ReferenceKind>(kind: K, owner: string) {
  assertAccountScope(owner);
  const data = await loaders[kind](owner);
  assertAccountScope(owner);
  const snapshot = { savedAt: Date.now(), data };
  try {
    uni.setStorageSync(prefix + owner + ':' + kind, JSON.stringify(snapshot));
  } catch {
    throw new Error('本机存储空间不足，资料下载未保存');
  }
  return snapshot;
}

export async function referenceForSurvey<K extends ReferenceKind>(kind: K) {
  const owner = requireAccountScope();
  const offline = !await checkOnline();
  assertAccountScope(owner);
  if (!offline) {
    try {
      const data = await loaders[kind](owner);
      assertAccountScope(owner);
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

async function plotList<T extends Row[]>(readOnline: (owner: string) => Promise<T>,
  select: (plots: ReferenceData['plots']) => T) {
  const owner = requireAccountScope();
  if (await checkOnline()) {
    assertAccountScope(owner);
    try {
      const data = await readOnline(owner);
      assertAccountScope(owner);
      return { data, savedAt: 0 };
    } catch (error) {
      assertAccountScope(owner);
      if (!readReference('plots', owner)) throw error;
    }
  }
  const saved = readReference('plots', owner);
  if (!saved) throw new Error('本机尚无样地样方，请联网到同步中心下载');
  return { data: select(saved.data), savedAt: saved.savedAt };
}

export function siteReferences() {
  return plotList(owner => readPage('/plant/monitor-site/page', {}, owner), data => data.sites);
}

export function quadratReferences(siteId: number) {
  return plotList(() => request.get<Row[]>('/plant/quadrat/list-by-site', { siteId }, silent),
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
