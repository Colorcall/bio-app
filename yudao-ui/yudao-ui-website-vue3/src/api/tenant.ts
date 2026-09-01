import request from '../utils/request'

export interface TenantInfo {
  id: number
  name: string
  website?: string
  logo?: string
}

export function getCurrentTenant() {
  return request.get('/system/tenant/get-current')
}
