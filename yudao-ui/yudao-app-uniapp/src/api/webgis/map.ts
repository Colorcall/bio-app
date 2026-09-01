import { request } from '@/utils/request';

/** WebGIS 移动端 API：复用管理端 webgis 模块接口 */
export const webgisApi = {
  /** 获取默认地图设置（中心点/缩放/底图） */
  getDefaultMapSetting: () => request.get('/webgis/map-setting/default'),
  /** 获取地图设置列表 */
  getMapSettingList: () => request.get('/webgis/map-setting/list'),
  /** 获取图层列表（含 GeoServer/ArcGIS/tile 等） */
  getLayerList: () => request.get('/webgis/layer/list'),
  /** 获取数据源列表（含 GeoServer/PostGIS/MySQL） */
  getDatasourceList: () => request.get('/webgis/datasource/list'),
  /** 获取单个数据源，用于拼接 URL/凭据 */
  getDatasource: (id: number) => request.get('/webgis/datasource/get', { id })
};
