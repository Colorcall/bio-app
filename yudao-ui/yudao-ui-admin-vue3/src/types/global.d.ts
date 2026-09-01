/**
 * 全局通用类型定义
 */

/** 分页请求参数 */
export interface PageParam {
  pageNo: number
  pageSize: number
}

/** 分页响应结果 */
export interface PageResult<T> {
  list: T[]
  total: number
}

/** 基础响应结果 */
export interface ApiResult<T> {
  code: number
  data: T
  msg: string
}

/** ID 类型 */
export type IdType = number | string

/** 键值对类型 */
export interface KeyValue<K = any, V = any> {
  key: K
  value: V
  label?: string
}
