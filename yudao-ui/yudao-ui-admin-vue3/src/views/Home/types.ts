export type WorkplaceTotal = {
  project: number
  access: number
  todo: number
}

export type Project = {
  name: string
  icon: string
  message: string
  personal: string
  time: Date | number | string
  color: string
}

export type Notice = {
  title: string
  type: string
  keys: string[]
  date: Date | number | string
}

export type Shortcut = {
  name: string
  icon: string
  url: string
  color: string
}

export type RadarData = {
  personal: number
  team: number
  max: number
  name: string
}
export type AnalysisTotalTypes = {
  users: number
  messages: number
  moneys: number
  shoppings: number
}

export type UserAccessSource = {
  value: number
  name: string
}

export type WeeklyUserActivity = {
  value: number
  name: string
}

export type MonthlySales = {
  name: string
  estimate: number
  actual: number
}

// ==================== Biodiversity Dashboard Types ====================

export type BiodiversityTotal = {
  plantCount: number
  animalCount: number
  fungiCount: number
  siteCount: number
  totalSpecies: number
}

export type BiodiversityShortcut = {
  name: string
  icon: string
  url: string
  color: string
  badge?: string
  disabled?: boolean
}

export type RecentSpecies = {
  id: number
  chineseName: string
  latinName: string
  speciesType: 'plant' | 'animal' | 'fungi'
  protectionLevel: string
  imageUrl: string
  createTime: Date
}

export type MonitoringActivity = {
  id: number
  siteName: string
  quadratName: string
  type: string
  typeName: string
  monitorTime: Date
  monitorUser: string
}

export type ProtectionLevelStat = {
  level: string
  count: number
}
