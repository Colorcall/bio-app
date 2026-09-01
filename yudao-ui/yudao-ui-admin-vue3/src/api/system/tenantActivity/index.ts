import request from '@/config/axios'

export interface TenantActivityVO {
  tenantId: number
  tenantName: string
  contactName: string
  status: number
  plantCount: number
  animalCount: number
  fungiCount: number
  mediaCount: number
  plantSiteCount: number
  plantMonitorCount: number
  animalMonitorCount: number
  recentSpeciesAdded: number
  recentMonitorAdded: number
  roleCount: number
  userCount: number
  lastActiveTime: string | null
  recentActivities: ActivityItem[]
}

export interface ActivityItem {
  type: string
  typeLabel: string
  name: string
  createTime: string
  creator: string
}

// 获取所有租户活动概览
export const getTenantActivityList = () => {
  return request.get<TenantActivityVO[]>({ url: '/system/tenant-activity/list' })
}

// 获取当前租户活动概览（普通租户使用）
export const getMyTenantActivity = () => {
  return request.get<TenantActivityVO>({ url: '/system/tenant-activity/get-mine' })
}

// 获取指定租户活动详情
export const getTenantActivityDetail = (tenantId: number) => {
  return request.get<TenantActivityVO>({ url: '/system/tenant-activity/detail', params: { tenantId } })
}
