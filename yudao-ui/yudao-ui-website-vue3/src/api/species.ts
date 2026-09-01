import request from '../utils/request'

export interface PageParams {
  pageNo?: number
  pageSize?: number
  keyword?: string
  family?: string
  genus?: string
  familyId?: number
  genusId?: number
  classId?: number
  protectedOnly?: boolean
}

export function getPlants(params: PageParams) {
  return request.get('/species/plants', { params })
}

export function getAnimals(params: PageParams) {
  return request.get('/species/animals', { params })
}

export function getFungi(params: PageParams) {
  return request.get('/species/fungi', { params })
}

export function getSpeciesDetail(id: number | string, type: 'plant' | 'animal' | 'fungi') {
  return request.get(`/species/detail/${id}`, { params: { type } })
}

export function searchSpecies(params: PageParams & { type?: 'plant' | 'animal' | 'fungi' }) {
  return request.get('/species/search', { params })
}

export function getProtectedSpeciesPage(params: PageParams & { type: 'plant' | 'animal' | 'fungi' }) {
  return request.get('/species/protected', { params })
}

export function listFamilies(type: 'plant' | 'animal' | 'fungi', keyword?: string) {
  return request.get(`/species/taxonomy/${type}/families`, { params: { keyword } })
}

export function listGenus(
  type: 'plant' | 'animal' | 'fungi',
  params?: { familyId?: number; keyword?: string }
) {
  return request.get(`/species/taxonomy/${type}/genus`, { params })
}

export function listClasses(type: 'plant' | 'animal' | 'fungi', keyword?: string) {
  return request.get(`/species/taxonomy/${type}/classes`, { params: { keyword } })
}
