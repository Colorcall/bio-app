import request from '../utils/request'

export function getFeaturedSpecies(params?: Record<string, any>) {
  return request.get('/content/featured-species', { params })
}

export function getSpeciesStatistics() {
  return request.get('/content/species-statistics')
}

export function getReserveInfo() {
  return request.get('/content/reserve-info')
}

export function getProtectedSpecies(params?: Record<string, any>) {
  return request.get('/content/protected-species', { params })
}
