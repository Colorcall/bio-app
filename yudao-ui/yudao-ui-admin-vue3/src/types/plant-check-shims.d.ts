/* Temporary shims for targeted plant monitor type-check */
// Module shims for unresolved imports used only in plant monitor scope

declare module '@/utils/auth' {
  export function getAccessToken(): string
  export function getTenantId(): number | string
  const _default: {
    (): string
  }
  export default _default
}

declare module '@/utils/formatTime' {
  export const dateFormatter: any
  export const formatDate: any
  const _default: any
  export default _default
}

declare module '@/hooks/web/useMessage' {
  export const useMessage: any
  const _default: any
  export default _default
}

declare module '@/api/system/user/index' {
  const mod: any
  export = mod
}

declare module '@/api/plant/monitor/*' {
  const mod: any
  export = mod
}

declare module '@/api/plant/types' {
  export interface PlantTaxonomyVO {
    familyName?: string
    genusName?: string
    orderName?: string
    className?: string
    phylumName?: string
    kingdomName?: string
    familyLatinName?: string
    genusLatinName?: string
    orderLatinName?: string
    classLatinName?: string
    phylumLatinName?: string
    kingdomLatinName?: string
    [key: string]: any
  }
  export interface MonitorImageVO { id: number; url: string; name?: string }
  export interface MonitorRecordVO { id?: number; [key: string]: any }
  export interface SiteVO { id: number; name?: string }
  export type AnyObject = Record<string, any>
}

declare namespace UserApi {
  const getSimpleUserList: any
}

declare module '@/api/plant/monitor/template' {
  export interface MonitorTemplatePageReqVO { [key: string]: any }
}

declare module '@/api/plant/quadrat' {
  export interface QuadratPageReqVO { [key: string]: any }
}

declare module '@/components/PlantBatchImport/index.vue' {
  const comp: any
  export default comp
}

declare module '@/components/PlantDataExport/index.vue' {
  const comp: any
  export default comp
}

declare module '@/components/Dialog' {
  export const Dialog: any
  const comp: any
  export default comp
}

// Replace webgis SFC imports with any to avoid pulling full module into plant-only check
declare module '@/views/webgis/*' {
  const comp: any
  export default comp
}

declare module '@/views/webgis/**' {
  const comp: any
  export default comp
}

// Fallback globals when auto-import d.ts is not picked up
declare const useMessage: any
declare const useI18n: any

// Common Vue Composition API globals used in SFCs during focused check
// Provide minimal generic-friendly signatures to allow type arguments
declare function ref<T = any>(value?: any): any
declare function reactive<T extends object = any>(obj: T): any
declare function computed<T = any>(getter?: any): any
declare const onMounted: any
declare const onBeforeMount: any

// Router composable
declare const useRouter: any

declare const PlantApi: any

// Missing API namespaces and functions used in plant monitor components
declare namespace UserApi {
  type UserVO = any
  const getSimpleUserList: any
}

declare module '@/api/system/user' {
  export type UserVO = any
  export const getSimpleUserList: any
}

declare module '@/api/plant/quadrat' {
  export const getQuadratPage: any
  export const getQuadrat: any
  export const createQuadrat: any
  export const updateQuadrat: any
  export const deleteQuadrat: any
  export const exportQuadrat: any
  export const getQuadratsBySiteId: any
  export const getSimpleQuadrats: any
  export const getNextQuadratCode: any
  export interface QuadratPageReqVO { [key: string]: any }
}

declare module '@/api/plant/monitor/template' {
  export const getMonitorTemplatePage: any
  export const getMonitorTemplate: any
  export interface MonitorTemplatePageReqVO { [key: string]: any }
}

 

declare module '@/api/plant/bio/plant' {
  export type PlantVO = any
  export const getPlantListByNameApi: any
  export const getPlantDetailApi: any
}

declare module '@/api/plant/monitor/image' {
  export const getMonitorImagesApi: any
}

declare module '@/api/plant/monitor/herb' {
  export const createHerbMonitorRecordApi: any
  export const updateHerbMonitorRecordApi: any
  export const getHerbMonitorRecordApi: any
  export const getHerbMonitorRecordDetailApi: any
  export const getHerbMonitorRecordPageApi: any
  export const deleteHerbMonitorRecordApi: any
}

declare module '@/api/plant/monitor/shrub' {
  export const getShrubMonitorRecordPageApi: any
  export const deleteShrubMonitorRecordApi: any
  export const getShrubMonitorRecordApi: any
  export const getShrubMonitorRecordDetailApi: any
  export const createShrubMonitorRecordApi: any
  export const updateShrubMonitorRecordApi: any
  export const getMonitorImagesApi: any
}

declare module '@/api/plant/monitor/tree' {
  export const getTreeMonitorRecordPageApi: any
  export const batchDeleteTreeMonitorRecordApi: any
  export const deleteTreeMonitorRecordApi: any
  export const getTreeMonitorRecordApi: any
  export const getTreeMonitorRecordDetailApi: any
  export const createTreeMonitorRecordApi: any
  export const updateTreeMonitorRecordApi: any
  export const getMonitorImagesApi: any
}

declare module '@/api/plant/monitor/herb' {
  export const createHerbMonitorRecordApi: any
  export const updateHerbMonitorRecordApi: any
  export const getHerbMonitorRecordApi: any
  export const getHerbMonitorRecordDetailApi: any
  export const getHerbMonitorRecordPageApi: any
  export const deleteHerbMonitorRecordApi: any
  export const getMonitorImagesApi: any
}

// Ensure ImportMeta has env typing for Vite usage in isolated check
interface ImportMetaEnv {
  readonly VITE_API_URL?: string
  [key: string]: any
}
interface ImportMeta {
  readonly env: ImportMetaEnv
}
