import { getConfigKey } from '@/utils/env'
import { getTenantId } from '@/utils/auth'

/**
 * ArcGIS API 配置工具
 * 支持多租户架构，可以根据不同租户配置不同的地图参数
 */

// API 密钥（从环境变量获取）
const API_KEY = getConfigKey('ARCGIS_API_KEY')
const PORTAL_URL = getConfigKey('ARCGIS_PORTAL_URL')

/**
 * 获取ArcGIS API配置
 * @returns ArcGIS API配置对象
 */
export function getArcGISConfig() {
  // 当前租户ID
  const tenantId = getTenantId()

  return {
    apiKey: API_KEY,
    portalUrl: PORTAL_URL,
    tenantId: tenantId
  }
}

/**
 * 初始化ArcGIS API
 * 多租户支持：确保在租户切换时重新加载地图配置
 */
export function initArcGIS() {
  // 确保ArcGIS API已加载
  return new Promise<void>((resolve, reject) => {
    if ((window as any).require) {
      resolve()
      return
    }

    // 如果API还未加载完成，等待加载
    const checkLoaded = setInterval(() => {
      if ((window as any).require) {
        clearInterval(checkLoaded)
        resolve()
      }
    }, 100)

    // 5秒超时
    setTimeout(() => {
      clearInterval(checkLoaded)
      reject(new Error('ArcGIS API加载超时'))
    }, 5000)
  })
}

/**
 * 获取指定租户的地图默认配置
 * @param tenantId 租户ID
 * @returns 默认地图配置
 */
export function getTenantMapDefaults(tenantId: string | number) {
  // 这里可以根据租户ID返回不同的默认配置
  // 在实际应用中，这些配置可能来自后端API
  
  // 默认配置
  const defaultConfig = {
    basemap: 'streets',
    center: [116.3, 39.9], // 默认中心点：北京
    zoom: 10,
    ui: {
      components: ['zoom', 'compass', 'attribution']
    }
  }

  // 根据租户ID返回特定配置（示例）
  // 实际应用中，这里应该调用 API 获取租户特定的地图配置
  const tenantConfigs: Record<string, any> = {
    '1': {
      ...defaultConfig,
      // 租户1的特定设置
    },
    '2': {
      ...defaultConfig,
      center: [121.4, 31.2], // 上海
      zoom: 12
    }
  }

  return tenantConfigs[tenantId as string] || defaultConfig
}
