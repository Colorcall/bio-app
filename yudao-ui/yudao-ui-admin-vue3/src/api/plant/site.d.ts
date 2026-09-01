/**
 * 植物监测点位API类型声明文件
 */

import { SiteVO, PageResult, PageParam } from './types'

declare module '@/api/plant/site' {
  export interface SitePageReqVO extends PageParam {
    name?: string
    code?: string
    createTime?: Date[]
  }
  
  // 类型重新导出
  export { SiteVO } from './types'
  
  // API函数
  export function getSimpleSites(): Promise<SiteVO[]>
  export function getSite(id: number): Promise<SiteVO>
  export function createSite(data: SiteVO): Promise<number>
  export function updateSite(data: SiteVO): Promise<boolean>
  export function deleteSite(id: number): Promise<boolean>
  export function getSitePage(params: SitePageReqVO): Promise<PageResult<SiteVO>>
  export function exportSite(params: SitePageReqVO): Promise<any>
}
