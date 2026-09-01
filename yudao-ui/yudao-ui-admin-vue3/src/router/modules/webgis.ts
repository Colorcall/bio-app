import { Layout } from '@/utils/routerHelper'
import { useI18n } from '@/hooks/web/useI18n'

const { t } = useI18n()

// Import WebGIS components directly to avoid dynamic import issues
import MapView from '@/views/webgis/mapview/index.vue'
import LayerManagement from '@/views/webgis/layer/index.vue'
import DataSources from '@/views/webgis/datasource/index.vue'
import MapSettings from '@/views/webgis/map/index.vue'

// WebGIS module routes
export const webgisRoutes: AppRouteRecordRaw = {
  path: '/webgis',
  component: Layout,
  redirect: '/webgis/mapview',
  name: 'WebGIS',
  meta: {
    title: 'WebGIS',
    icon: 'ep:map',
    orderNo: 100
  },
  children: [
    {
      path: 'mapview',
      component: MapView, 
      name: 'WebGISMapView',
      meta: {
        title: t('WebGIS.mapViewer'),
        icon: 'ep:map-location',
        noCache: true
      }
    },
    {
      path: 'layer',
      component: LayerManagement, 
      name: 'WebGISLayer',
      meta: {
        title: t('WebGIS.layerManagement'),
        icon: 'ep:files',
        noCache: true
      }
    },
    {
      path: 'datasource',
      component: DataSources, 
      name: 'WebGISDataSource',
      meta: {
        title: t('WebGIS.dataSources'),
        icon: 'ep:database',
        noCache: true
      }
    },
    {
      path: 'map',
      component: MapSettings, 
      name: 'WebGISMapSettings',
      meta: {
        title: t('WebGIS.mapSettings'),
        icon: 'ep:setting',
        noCache: true
      }
    }
  ]
}

export default webgisRoutes
