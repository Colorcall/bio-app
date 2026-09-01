import request from '@/config/axios'

export interface EnvStationModuleInfoVO {
  id?: number
  stationId: number
  moduleCode: 'WQ' | 'HY' | 'MET' | string
  name?: string
  location?: string
  maintenanceFrequency?: number
  usageDate?: string
  attachment?: string
  longitude?: number
  latitude?: number
  status?: number
  remark?: string
  createTime?: Date
}

export const listStationModuleInfos = (stationId: number, moduleCode: string) => {
  return request.get({ url: '/env/station-module/list', params: { stationId, module: moduleCode } })
}

export const createStationModuleInfo = (data: EnvStationModuleInfoVO) => {
  return request.post({ url: '/env/station-module/create', data })
}

export const updateStationModuleInfo = (data: EnvStationModuleInfoVO) => {
  return request.put({ url: '/env/station-module/update', data })
}

export const deleteStationModuleInfo = (id: number) => {
  return request.delete({ url: '/env/station-module/delete?id=' + id })
}
