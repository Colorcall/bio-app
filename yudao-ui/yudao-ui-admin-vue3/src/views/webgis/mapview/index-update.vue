<!-- Use this as a reference for your mapview component -->
<template>
  <div class="app-container">
    <div id="mapViewDiv" class="map-view"></div>

    <!-- Controls and other elements -->
    
    <!-- Side Drawer for Map Settings -->
    <el-drawer v-model="sidePanelOpen" title="地图设置" size="360px" direction="rtl" :with-header="true">
      <el-collapse v-model="activeCollapses">
        <!-- Map Configuration -->
        <MapConfig 
          :map-ready="mapReady"
          :map-view="mapView"
          :map="map"
          @apply="handleApplyMapConfig"
          @save="handleMapConfigSaved"
          @delete="handleMapConfigDeleted"
        />
        
        <!-- Datasource Management -->
        <el-collapse-item title="数据源管理" name="datasources">
          <DatasourcePicker
            :datasource-list="datasources"
            :active-datasource-id="activeDatasourceId"
            :map-ready="mapReady"
            @change="handleDatasourceChange"
            @activate="handleActivateDatasource"
            @test="handleDatasourceTest"
          />
        </el-collapse-item>
        
        <!-- Layer Controls -->
        <el-collapse-item title="图层控制" name="layers">
          <!-- Your layer control content -->
        </el-collapse-item>
        
        <!-- Basemap Selector -->
        <el-collapse-item title="底图选择" name="basemaps">
          <!-- Your basemap control content -->
        </el-collapse-item>
      </el-collapse>
    </el-drawer>
  </div>
</template>

<script setup>
// Import statements - make sure these are not duplicated
import { ref, onMounted, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { Setting, Printer, FullScreen, ScaleToOriginal } from '@element-plus/icons-vue'

// API imports
import { getLayerList } from '@/api/webgis/layer'
import { getDatasourceList } from '@/api/webgis/datasource'

// Component imports
import MapConfig from './components/MapConfig.vue'
import DatasourcePicker from './components/DatasourcePicker.vue'
import PrintDialog from './components/PrintDialog.vue'

// ArcGIS loader imports
import { loadArcGISApi, loadArcGISCss } from '@/utils/arcgis-loader'

// ----------------------------------------
// State variables
// ----------------------------------------

// UI state
const sidePanelOpen = ref(false)
const activeCollapses = ref(['mapConfig', 'datasources', 'layers', 'basemaps'])
const mapReady = ref(false)
const loading = ref(true)

// Map references
let map = null
let mapView = null

// Datasource state
const datasources = ref([])
const activeDatasourceId = ref(null)
const activeDataSource = ref(null)

// Layer state
const layers = ref([])

// ----------------------------------------
// Map Configuration handlers
// ----------------------------------------

const handleApplyMapConfig = (config) => {
  if (!mapReady.value || !mapView || !config) {
    ElMessage.warning('地图尚未准备好或配置无效')
    return
  }
  
  try {
    // Set center and zoom
    mapView.goTo({
      center: [config.centerLongitude, config.centerLatitude],
      zoom: config.zoomLevel
    })
    
    // Change basemap if specified
    if (map && config.basemapType) {
      map.basemap = config.basemapType
    }
    
    ElMessage.success('地图配置已应用')
  } catch (error) {
    console.error('Failed to apply map configuration:', error)
    ElMessage.error('应用地图配置失败')
  }
}

const handleMapConfigSaved = (config) => {
  console.log('Map configuration saved:', config)
}

const handleMapConfigDeleted = () => {
  console.log('Map configuration deleted')
}

// ----------------------------------------
// Datasource handlers
// ----------------------------------------

const handleDatasourceChange = (datasource) => {
  console.log('Selected datasource changed:', datasource)
}

const handleActivateDatasource = async (datasource) => {
  if (!datasource || !datasource.id) {
    ElMessage.warning('无效的数据源')
    return
  }
  
  if (!datasource.enabled) {
    ElMessage.warning('不能切换到已禁用的数据源')
    return
  }
  
  try {
    console.log('Switching to datasource:', datasource.name)
    activeDatasourceId.value = datasource.id
    activeDataSource.value = datasource
    
    // Update layers based on new datasource
    await refreshLayers(datasource.id)
    
    ElMessage.success(`已切换到数据源: ${datasource.name}`)
  } catch (error) {
    console.error('Failed to switch datasource:', error)
    ElMessage.error('切换数据源失败')
  }
}

const handleDatasourceTest = (result) => {
  console.log('Datasource connection test result:', result)
}

// ----------------------------------------
// Initialization
// ----------------------------------------

// Initialize map
const initMap = async () => {
  // Your map initialization logic
  
  // Set mapReady when done
  mapReady.value = true
}

// Initialize datasources
const initDatasources = async () => {
  try {
    // Support multi-tenancy
    const tenantId = localStorage.getItem('tenantId') || '1'
    
    const res = await getDatasourceList()
    if (res?.data) {
      datasources.value = res.data
      
      // Set first enabled datasource as active
      if (datasources.value.length > 0) {
        const enabledDatasource = datasources.value.find(ds => ds.enabled)
        if (enabledDatasource) {
          activeDatasourceId.value = enabledDatasource.id
          activeDataSource.value = enabledDatasource
        }
      }
    }
  } catch (error) {
    console.error('Failed to load datasources:', error)
    ElMessage.error('加载数据源失败')
  }
}

// Initialize layers
const initLayers = async () => {
  try {
    const res = await getLayerList()
    if (res?.data) {
      layers.value = res.data
    }
  } catch (error) {
    console.error('Failed to load layers:', error)
    ElMessage.error('加载图层失败')
  }
}

// Refresh layers for a specific datasource
const refreshLayers = async (datasourceId) => {
  // Your logic to refresh layers for the current datasource
}

// Load map on mount
onMounted(async () => {
  try {
    // Load CSS
    await loadArcGISCss()
    
    // Load API
    await loadArcGISApi()
    
    // Initialize map
    await initMap()
    
    // Initialize data
    await Promise.all([
      initDatasources(),
      initLayers()
    ])
  } catch (error) {
    console.error('Failed to initialize mapview:', error)
    ElMessage.error('初始化地图失败')
  } finally {
    loading.value = false
  }
})
</script>

<style>
/* Your CSS styles */
</style>