import { request } from '@/utils/request';

import type { SpeciesKind } from '@/utils/species-detail';
import type { GenusChoice, SpeciesSource } from '@/utils/species-proposal';

/**
 * 动植物名录（物种资料库）接口
 * 对应后端 yudao-module-bio：
 * - 动物名录 /bio/species/animals/page
 * - 植物名录 /bio/species/plants/page
 * - 统一搜索 /bio/search/unified
 */
export const speciesApi = {
  source: (kind: SpeciesKind, id: number) =>
    request.get<SpeciesSource>('/app/submission/species/source', { kind, id }, { silent: true }),
  genera: (kind: SpeciesKind, q: string) =>
    request.get<GenusChoice[]>('/app/submission/species/genera', { kind, q }, { silent: true }),
  // 动物名录分页
  getAnimalPage: (params: any) => request.get('/bio/species/animals/page', params),
  // 植物名录分页
  getPlantPage: (params: any) => request.get('/bio/species/plants/page', params),
  getAnimalFacets: (params: any) => request.get('/bio/species/animals/facets', params),
  getPlantFacets: (params: any) => request.get('/bio/species/plants/facets', params),
  // 动物详情
  getAnimal: (id: number) => request.get('/bio/species/animals/get', { id }),
  // 植物详情
  getPlant: (id: number) => request.get('/bio/species/plants/get', { id }),
  getClassification: (id: number) => request.get('/bio/classification/get', { id }),
  // 跨物种统一搜索
  unifiedSearch: (keyword: string, pageSize = 10) =>
    request.get('/bio/search/unified', { keyword, pageSize }),
  // 动植物分类树
  getClassificationTree: (type?: string) =>
    request.get('/bio/classification/tree', type ? { type } : undefined)
};
