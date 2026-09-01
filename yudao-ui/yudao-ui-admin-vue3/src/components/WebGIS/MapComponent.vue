<template>
  <div class="webgis-map-container">
    <div ref="mapViewRef" class="map-view"></div>
    <div v-if="loading" class="map-loading">
      <el-icon class="is-loading"><Loading /></el-icon>
      <span>{{ t('common.loading') }}</span>
    </div>
    <div class="map-tools" v-if="!loading">
      <el-button-group>
        <el-tooltip :content="t('webgis.tools.zoomIn')">
          <el-button @click="zoomIn" :icon="ZoomIn" circle />
        </el-tooltip>
        <el-tooltip :content="t('webgis.tools.zoomOut')">
          <el-button @click="zoomOut" :icon="ZoomOut" circle />
        </el-tooltip>
        <el-tooltip :content="t('webgis.tools.home')">
          <el-button @click="resetView" :icon="House" circle />
        </el-tooltip>
      </el-button-group>
      
      <el-divider direction="vertical" />
      
      <el-button-group>
        <el-tooltip :content="t('webgis.tools.measure.distance')">
          <el-button @click="toggleMeasurement('distance')" :type="activeTool === 'distance' ? 'primary' : ''" :icon="Aim" circle />
        </el-tooltip>
        <el-tooltip :content="t('webgis.tools.measure.area')">
          <el-button @click="toggleMeasurement('area')" :type="activeTool === 'area' ? 'primary' : ''" :icon="Select" circle />
        </el-tooltip>
      </el-button-group>
      
      <el-divider direction="vertical" />
      
      <el-dropdown @command="changeBasemap">
        <el-button>
          {{ t('webgis.basemap') }}
          <el-icon class="el-icon--right"><arrow-down /></el-icon>
        </el-button>
        <template #dropdown>
          <el-dropdown-menu>
            <el-dropdown-item command="streets">{{ t('webgis.basemap.streets') }}</el-dropdown-item>
            <el-dropdown-item command="satellite">{{ t('webgis.basemap.satellite') }}</el-dropdown-item>
            <el-dropdown-item command="hybrid">{{ t('webgis.basemap.hybrid') }}</el-dropdown-item>
            <el-dropdown-item command="topo">{{ t('webgis.basemap.topo') }}</el-dropdown-item>
            <el-dropdown-item command="gray">{{ t('webgis.basemap.gray') }}</el-dropdown-item>
            <el-dropdown-item command="osm">{{ t('webgis.basemap.osm') }}</el-dropdown-item>
          </el-dropdown-menu>
        </template>
      </el-dropdown>
    </div>
    
    <div class="layer-panel" v-if="!loading && showLayerPanel">
      <div class="layer-panel-header">
        <div class="title">{{ t('webgis.layers') }}</div>
        <el-button @click="showLayerPanel = false" :icon="Close" circle plain size="small" />
      </div>
      <div id="layerList" class="layer-list"></div>
    </div>
    
    <el-tooltip :content="showLayerPanel ? t('webgis.hideLayers') : t('webgis.showLayers')" placement="left">
      <el-button 
        class="toggle-layer-panel" 
        @click="showLayerPanel = !showLayerPanel"
        :icon="showLayerPanel ? ArrowRight : Layers"
        circle
        v-if="!loading"
      />
    </el-tooltip>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, onUnmounted, watch } from 'vue'
import { useI18n } from '@/hooks/web/useI18n'
import { getTenantId } from '@/utils/auth'
import { getArcGISConfig, initArcGIS, getTenantMapDefaults } from '@/utils/arcgis-config'
import { ZoomIn, ZoomOut, House, Aim, Select, Layers, ArrowRight, Close, Loading } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'

const { t } = useI18n()

// Props
const props = defineProps({
  mapId: {
    type: [String, Number],
    default: null
  },
  initialView: {
    type: Object,
    default: () => ({})
  },
  height: {
    type: String,
    default: '600px'
  }
})

// Emits
const emit = defineEmits(['loaded', 'click', 'error'])

// Refs & state
const mapViewRef = ref<HTMLDivElement | null>(null)
const loading = ref(true)
const showLayerPanel = ref(false)
const activeTool = ref('')

// Map objects
let view: any = null
let map: any = null
let layerList: any = null
let distanceMeasurement: any = null
let areaMeasurement: any = null

// Methods
const initMap = async () => {
  try {
    loading.value = true
    
    // Get tenant-specific configuration
    const tenantId = getTenantId()
    const defaultMapConfig = getTenantMapDefaults(tenantId)
    const arcgisConfig = getArcGISConfig()
    
    // Initialize ArcGIS API
    await initArcGIS()
    
    // Load ArcGIS modules with require
    await new Promise<void>((resolve) => {
      if (!(window as any).require) {
        ElMessage.error(t('webgis.errors.apiNotLoaded'))
        loading.value = false
        emit('error', new Error('ArcGIS API not loaded'))
        return
      }
      
      ;(window as any).require([
        'esri/config',
        'esri/Map',
        'esri/views/MapView',
        'esri/widgets/LayerList',
        'esri/widgets/DistanceMeasurement2D',
        'esri/widgets/AreaMeasurement2D'
      ], (
        esriConfig: any,
        Map: any,
        MapView: any,
        LayerList: any,
        DistanceMeasurement2D: any,
        AreaMeasurement2D: any
      ) => {
        try {
          // Configure API key
          if (arcgisConfig.apiKey) {
            esriConfig.apiKey = arcgisConfig.apiKey
          }
          
          // Set portal URL if provided
          if (arcgisConfig.portalUrl) {
            esriConfig.portalUrl = arcgisConfig.portalUrl
          }
          
          // Create map
          map = new Map({
            basemap: defaultMapConfig.basemap || 'streets'
          })
          
          // Merge props with default config
          const viewConfig = {
            container: mapViewRef.value,
            map: map,
            center: props.initialView.center || defaultMapConfig.center,
            zoom: props.initialView.zoom || defaultMapConfig.zoom,
            ui: {
              components: defaultMapConfig.ui?.components || ['zoom', 'compass', 'attribution']
            }
          }
          
          // Create view
          view = new MapView(viewConfig)
          
          // Create layer list widget
          layerList = new LayerList({
            view: view,
            container: 'layerList'
          })
          
          // Initialize measurement widgets
          distanceMeasurement = new DistanceMeasurement2D({
            view: view,
            unit: 'kilometers'
          })
          
          areaMeasurement = new AreaMeasurement2D({
            view: view,
            unit: 'square-kilometers'
          })
          
          // Set up view event listeners
          view.on('click', (event: any) => {
            emit('click', {
              x: event.x,
              y: event.y,
              mapPoint: event.mapPoint,
              tenantId: tenantId
            })
          })
          
          // When view is ready
          view.when(() => {
            loading.value = false
            emit('loaded', {
              mapId: props.mapId,
              tenantId: tenantId,
              center: view.center,
              zoom: view.zoom
            })
          })
          
          resolve()
        } catch (error) {
          console.error('Error initializing map:', error)
          loading.value = false
          emit('error', error)
        }
      }, (error: any) => {
        console.error('Error loading ArcGIS modules:', error)
        loading.value = false
        emit('error', error)
      })
    })
  } catch (error) {
    console.error('Error initializing map:', error)
    loading.value = false
    emit('error', error)
  }
}

// Map control methods
const zoomIn = () => {
  if (view) {
    view.zoom += 1
  }
}

const zoomOut = () => {
  if (view) {
    view.zoom -= 1
  }
}

const resetView = () => {
  if (view) {
    const tenantId = getTenantId()
    const defaultMapConfig = getTenantMapDefaults(tenantId)
    
    view.goTo({
      center: props.initialView.center || defaultMapConfig.center,
      zoom: props.initialView.zoom || defaultMapConfig.zoom
    })
  }
}

const changeBasemap = (basemapId: string) => {
  if (map) {
    map.basemap = basemapId
  }
}

const toggleMeasurement = (toolType: string) => {
  if (activeTool.value === toolType) {
    // Deactivate current tool
    if (toolType === 'distance') {
      view.ui.remove(distanceMeasurement)
      distanceMeasurement.viewModel.clear()
    } else if (toolType === 'area') {
      view.ui.remove(areaMeasurement)
      areaMeasurement.viewModel.clear()
    }
    activeTool.value = ''
  } else {
    // Deactivate current tool if any
    if (activeTool.value === 'distance') {
      view.ui.remove(distanceMeasurement)
      distanceMeasurement.viewModel.clear()
    } else if (activeTool.value === 'area') {
      view.ui.remove(areaMeasurement)
      areaMeasurement.viewModel.clear()
    }
    
    // Activate new tool
    if (toolType === 'distance') {
      view.ui.add(distanceMeasurement, 'bottom-right')
      distanceMeasurement.viewModel.newMeasurement()
    } else if (toolType === 'area') {
      view.ui.add(areaMeasurement, 'bottom-right')
      areaMeasurement.viewModel.newMeasurement()
    }
    
    activeTool.value = toolType
  }
}

// Lifecycle hooks
onMounted(() => {
  initMap()
})

onUnmounted(() => {
  if (view) {
    view.destroy()
  }
})

// Watch for tenant changes
watch(() => getTenantId(), (newTenantId, oldTenantId) => {
  if (newTenantId !== oldTenantId) {
    // Tenant changed, re-initialize map with new tenant configuration
    if (view) {
      view.destroy()
    }
    initMap()
  }
})

// Expose methods for parent components
defineExpose({
  zoomIn,
  zoomOut,
  resetView,
  changeBasemap
})
</script>

<style scoped>
.webgis-map-container {
  position: relative;
  width: 100%;
  height: v-bind('props.height');
  overflow: hidden;
  background-color: #f5f5f5;
  border-radius: 4px;
}

.map-view {
  width: 100%;
  height: 100%;
}

.map-loading {
  position: absolute;
  top: 0;
  left: 0;
  z-index: 10;
  display: flex;
  width: 100%;
  height: 100%;
  background-color: rgb(255 255 255 / 70%);
  flex-direction: column;
  justify-content: center;
  align-items: center;
}

.map-loading .el-icon {
  margin-bottom: 10px;
  font-size: 32px;
}

.map-tools {
  position: absolute;
  top: 10px;
  left: 10px;
  z-index: 5;
  display: flex;
  padding: 5px;
  background-color: rgb(255 255 255 / 90%);
  border-radius: 4px;
  box-shadow: 0 2px 12px 0 rgb(0 0 0 / 10%);
  align-items: center;
}

.layer-panel {
  position: absolute;
  top: 10px;
  right: 50px;
  z-index: 5;
  display: flex;
  width: 300px;
  max-height: 80%;
  overflow-y: auto;
  background-color: rgb(255 255 255 / 95%);
  border-radius: 4px;
  box-shadow: 0 2px 12px 0 rgb(0 0 0 / 10%);
  flex-direction: column;
}

.layer-panel-header {
  display: flex;
  padding: 10px;
  border-bottom: 1px solid #eee;
  justify-content: space-between;
  align-items: center;
}

.layer-panel-header .title {
  font-weight: bold;
}

.layer-list {
  padding: 10px;
  flex-grow: 1;
  overflow-y: auto;
}

.toggle-layer-panel {
  position: absolute;
  top: 10px;
  right: 10px;
  z-index: 5;
}

.el-divider--vertical {
  margin: 0 8px;
}
</style>
