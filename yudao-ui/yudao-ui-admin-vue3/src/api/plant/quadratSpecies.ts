import request from '@/config/axios'
import type { PageParam } from '@/types/global.d'

export interface QuadratSpeciesVO {
  id?: number
  quadratId: number
  type: number
  plantId?: number
  plantNameCn?: string
  plantNameLat?: string
  remark?: string
  createTime?: Date
}

export interface QuadratSpeciesPageReqVO extends PageParam {
  quadratId?: number
  type?: number
  plantId?: number
  plantNameCn?: string
  plantNameLat?: string
}

export const getQuadratSpeciesPage = (params: QuadratSpeciesPageReqVO) => {
  return request.get({ url: '/plant/quadrat-species/page', params })
}

export const getQuadratSpecies = (id: number) => {
  return request.get({ url: `/plant/quadrat-species/get?id=${id}` })
}

export const createQuadratSpecies = (data: QuadratSpeciesVO) => {
  return request.post({ url: '/plant/quadrat-species/create', data })
}

export const updateQuadratSpecies = (data: QuadratSpeciesVO) => {
  return request.put({ url: '/plant/quadrat-species/update', data })
}

export const deleteQuadratSpecies = (id: number) => {
  return request.delete({ url: `/plant/quadrat-species/delete?id=${id}` })
}

export const exportQuadratSpecies = (params: QuadratSpeciesPageReqVO) => {
  return request.download({ url: '/plant/quadrat-species/export-excel', params })
}

export const downloadQuadratSpeciesImportTemplate = () => {
  return request.download({ url: '/plant/quadrat-species/get-import-template' })
}

export const importQuadratSpecies = (file: File, updateSupport = false) => {
  const formData = new FormData()
  formData.append('file', file)
  return request.upload({
    url: '/plant/quadrat-species/import',
    params: { updateSupport },
    data: formData
  })
}
