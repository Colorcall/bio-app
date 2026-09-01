import request from '@/config/axios'

// 地址搜索
// Note: request.get already unwraps CommonResult via service interceptor, returning the data directly
export const searchAddress = (query: string) => {
  return request.get({ url: '/webgis/geocode/search', params: { query } })
}

// 反向地理编码
export const reverseGeocode = (longitude: number, latitude: number) => {
  return request.get({ url: '/webgis/geocode/reverse', params: { longitude, latitude } })
}

// 坐标定位
export const locateByCoordinates = (longitude: number, latitude: number) => {
  return request.get({ url: '/webgis/geocode/coordinates', params: { longitude, latitude } })
}
