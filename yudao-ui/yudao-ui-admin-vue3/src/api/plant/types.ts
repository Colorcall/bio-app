/**
 * 植物监测模块类型声明文件
 */

import type { PageParam, PageResult } from '@/types/global.d'

export type { PageParam, PageResult }

/**
 * 监测点位对象类型
 */
export interface SiteVO {
  id?: number
  name: string
  code: string
  type?: number // 1-乔木层, 2-灌木层, 3-草本层
  placeName?: string
  placeCode?: string
  quadratCount?: number
  plotArea?: string
  quadratCode?: string
  quadratSize?: string
  longitude?: number
  latitude?: number
  altitude?: number
  longitudeText?: string
  latitudeText?: string
  altitudeText?: string
  monitorTime?: Date | string
  monitorUser?: string
  weather?: string
  remark?: string
  samplePhoto?: string
  description?: string
  createTime?: Date
}

/**
 * 监测记录对象类型
 */
export interface MonitorRecordVO {
  id: number
  plantId: number
  plantName: string
  siteId: number
  siteName: string
  quadratId?: number
  quadratName?: string
  monitorTime: Date
  monitorType: string // 'tree' | 'shrub' | 'herb'
  monitorData: Record<string, any>
  images?: MonitorImageVO[]
  createTime: Date
  updateTime?: Date
  plant?: PlantVO
}

/**
 * 监测图片对象类型
 */
export interface MonitorImageVO {
  id: number
  url: string
  caption?: string
  createTime: Date
}

/**
 * 植物对象类型
 */
export interface PlantVO {
  id: number
  name: string
  latinName: string
  chineseName: string
  alias?: string
  familyId?: number
  genusId?: number
  description?: string
  imageUrl?: string
  status: number
  createTime: Date
  taxonomy?: PlantTaxonomyVO
}

/**
 * 植物分类对象类型
 */
export interface PlantTaxonomyVO {
  kingdom: {
    id: number
    name: string
    latinName: string
    chineseName?: string
  }
  phylum: {
    id: number
    name: string
    latinName: string
    chineseName?: string
  }
  class: {
    id: number
    name: string
    latinName: string
    chineseName?: string
  }
  order: {
    id: number
    name: string
    latinName: string
    chineseName?: string
  }
  family: {
    id: number
    name: string
    latinName: string
    chineseName?: string
  }
  genus: {
    id: number
    name: string
    latinName: string
    chineseName?: string
  }
}

/**
 * 植物详情对象类型（包含分类和图片）
 */
export interface PlantDetailVO extends PlantVO {
  taxonomy: PlantTaxonomyVO
  images: {
    id: number
    url: string
    caption?: string
    createTime?: Date
  }[]
}
