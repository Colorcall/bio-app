import request from '@/config/axios'

export interface DatasourceVO {
  id: number
  name: string
  type: string
  url: string
  username?: string
  password?: string
  config?: string
  enabled?: boolean
  testQuery?: string
  createTime: Date
}

export interface DatasourcePageReqVO extends PageParam {
  name?: string
  type?: string
  enabled?: boolean
  createTime?: Date[]
}

export interface DatasourceCreateReqVO {
  name: string
  type: string
  url: string
  username?: string
  password?: string
  config?: string
  enabled?: boolean
  testQuery?: string
}

export interface DatasourceUpdateReqVO extends DatasourceCreateReqVO {
  id: number
}

// 创建数据源
export const createDatasource = (data: DatasourceCreateReqVO) => {
  return request.post({ url: '/webgis/datasource/create', data })
}

// 更新数据源
export const updateDatasource = (data: DatasourceUpdateReqVO) => {
  return request.put({ url: '/webgis/datasource/update', data })
}

// 删除数据源
export const deleteDatasource = (id: number) => {
  return request.delete({ url: '/webgis/datasource/delete?id=' + id })
}

// 获得数据源
export const getDatasource = (id: number) => {
  return request.get<DatasourceVO>({ url: '/webgis/datasource/get?id=' + id })
}

// 获得数据源分页
export const getDatasourcePage = (params: DatasourcePageReqVO) => {
  return request.get<{ data: { list: DatasourceVO[], total: number } }>({ url: '/webgis/datasource/page', params })
}

// 获取数据源列表
export const getDatasourceList = () => {
  return request.get<{ data: DatasourceVO[] }>({ url: '/webgis/datasource/list' })
}

// 导出数据源
export const exportDatasource = (params: DatasourcePageReqVO) => {
  return request.download({ url: '/webgis/datasource/export-excel', params })
}

// 下载数据源导入模板
export const importDatasourceTemplate = () => {
  return request.download({ url: '/webgis/datasource/get-import-template' })
}

// 导入数据源
export const importDatasource = (data: any) => {
  return request.upload({ url: '/webgis/datasource/import', data })
}

// 测试数据源连接
export const testConnection = (id: number) => {
  return request.post({ url: '/webgis/datasource/test-connection?id=' + id })
}
