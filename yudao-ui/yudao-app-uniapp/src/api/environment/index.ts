import { request } from '@/utils/request';

export type EnvironmentKind = 'meteorology' | 'hydrology' | 'water-quality' | 'station';

const basePath: Record<EnvironmentKind, string> = {
  meteorology: '/env/meteorology',
  hydrology: '/env/hydrology',
  'water-quality': '/env/water-quality',
  station: '/env/station'
};

export const environmentApi = {
  getPage: (kind: EnvironmentKind, params: any) =>
    request.get(`${basePath[kind]}/page`, params),
  get: (kind: EnvironmentKind, id: number) =>
    request.get(`${basePath[kind]}/get`, { id }),
  create: (kind: EnvironmentKind, data: any) =>
    request.post(`${basePath[kind]}/create`, data),
  update: (kind: EnvironmentKind, data: any) =>
    request.put(`${basePath[kind]}/update`, data),
  delete: (kind: EnvironmentKind, id: number) =>
    request.delete(`${basePath[kind]}/delete`, { id })
};
