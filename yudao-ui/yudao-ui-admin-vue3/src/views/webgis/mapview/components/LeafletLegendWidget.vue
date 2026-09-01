<template>
  <div class="leaflet-legend-widget">
    <div class="legend-header" @click="togglePanel">
      <span class="legend-title">图例</span>
      <el-icon :class="{ 'rotate-icon': !isExpanded }">
        <ArrowDown />
      </el-icon>
    </div>
    
    <div v-show="isExpanded" class="legend-content">
      <div v-if="loading" class="legend-loading">
        <el-icon class="is-loading"><Loading /></el-icon>
        <span>加载中...</span>
      </div>
      
      <div v-else-if="legendItems.length === 0" class="legend-empty">
        <span>暂无图例</span>
      </div>
      
      <div v-else class="legend-items">
        <div 
          v-for="item in legendItems" 
          :key="item.layerId" 
          class="legend-item"
        >
          <div class="legend-item-header">
            <el-checkbox 
              v-model="item.visible" 
              @change="(val) => toggleLayerVisibility(item, val)"
              size="small"
            />
            <span class="layer-name">{{ item.layerName }}</span>
          </div>
          
          <div class="legend-symbol-container">
            <img 
              v-if="item.legendUrl" 
              :src="item.legendUrl" 
              :alt="item.layerName"
              class="legend-image"
              @error="handleImageError(item)"
              @load="item.imageLoaded = true"
            />
            <div v-else class="legend-symbol-fallback">
              <div class="fallback-symbol" :style="getFallbackStyle(item)"></div>
            </div>
          </div>
          
          <div class="legend-item-controls">
            <span class="opacity-label">透明度:</span>
            <el-slider
              v-model="item.opacity"
              :min="0"
              :max="100"
              :step="10"
              size="small"
              @change="(val) => updateLayerOpacity(item, val)"
            />
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, watch, onMounted } from 'vue'
import { ArrowDown, Loading } from '@element-plus/icons-vue'
import { getTenantId } from '@/utils/auth'

interface LegendItem {
  layerId: number
  layerName: string
  legendUrl: string | null
  visible: boolean
  opacity: number
  imageLoaded: boolean
  layerType: string
  leafletLayer?: any
}

const props = defineProps<{
  layers: any[]
  mapReady: boolean
}>()

const emit = defineEmits(['toggle-visibility', 'update-opacity'])

const isExpanded = ref(true)
const loading = ref(false)
const legendItems = ref<LegendItem[]>([])

const togglePanel = () => {
  isExpanded.value = !isExpanded.value
}

const buildLegendUrl = (layer: any): string | null => {
  if (!layer || !layer.id) return null
  
  const tenantId = getTenantId()
  const baseUrl = import.meta.env.VITE_BASE_URL || ''
  
  // Build legend URL using backend proxy
  // Include datasourceId for dynamically added layers from Layer Browser
  const datasourceParam = layer.datasourceId ? `&datasourceId=${layer.datasourceId}` : ''
  const layerParam = layer.workspace && layer.layerName ? `&layer=${encodeURIComponent(layer.workspace + ':' + layer.layerName)}` : ''
  return `${baseUrl}/admin-api/webgis/geoserver/legend?layerId=${layer.id}${datasourceParam}${layerParam}&tenant-id=${tenantId}&width=20&height=20&format=image/png`
}

const loadLegendItems = async () => {
  if (!props.layers || props.layers.length === 0) {
    legendItems.value = []
    return
  }
  
  loading.value = true
  
  try {
    const items: LegendItem[] = []
    
    for (const layer of props.layers) {
      // Only include GeoServer layers (WMS/WFS)
      const isGeoServerLayer = layer.providerType === 'geoserver' || 
                               layer.serviceType === 'wms' || 
                               layer.serviceType === 'wfs'
      
      const legendUrl = isGeoServerLayer ? buildLegendUrl(layer) : null
      
      items.push({
        layerId: layer.id,
        layerName: layer.name || layer.layerName || 'Unknown Layer',
        legendUrl: legendUrl,
        visible: layer.visible !== false,
        opacity: layer.opacity ?? 100,
        imageLoaded: false,
        layerType: layer.serviceType || layer.type || 'unknown',
        leafletLayer: layer.leaflet
      })
    }
    
    legendItems.value = items
  } catch (error) {
    console.error('[LeafletLegendWidget] Error loading legend items:', error)
  } finally {
    loading.value = false
  }
}

const toggleLayerVisibility = (item: LegendItem, visible: boolean) => {
  emit('toggle-visibility', { layerId: item.layerId, visible })
}

const updateLayerOpacity = (item: LegendItem, opacity: number) => {
  emit('update-opacity', { layerId: item.layerId, opacity: opacity / 100 })
}

const handleImageError = (item: LegendItem) => {
  console.warn(`[LeafletLegendWidget] Legend image failed to load for layer: ${item.layerName}`)
  item.legendUrl = null
  item.imageLoaded = false
}

const getFallbackStyle = (item: LegendItem) => {
  // Generate a consistent color based on layer type
  const colors: Record<string, string> = {
    'wms': '#3388ff',
    'wfs': '#33ff88',
    'wmts': '#ff8833',
    'geojson': '#8833ff',
    'default': '#888888'
  }
  
  const color = colors[item.layerType] || colors['default']
  
  return {
    backgroundColor: color,
    opacity: item.visible ? 1 : 0.5
  }
}

// Watch for layer changes
watch(() => props.layers, () => {
  if (props.mapReady) {
    loadLegendItems()
  }
}, { deep: true })

watch(() => props.mapReady, (ready) => {
  if (ready) {
    loadLegendItems()
  }
})

onMounted(() => {
  if (props.mapReady && props.layers?.length > 0) {
    loadLegendItems()
  }
})
</script>

<style scoped lang="scss">
.leaflet-legend-widget {
  background: var(--el-bg-color);
  border-radius: 8px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.1);
  margin-bottom: 10px;
  overflow: hidden;
  border: 1px solid var(--el-border-color);
}

.legend-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 10px 12px;
  background: var(--el-fill-color-light);
  cursor: pointer;
  border-bottom: 1px solid var(--el-border-color);
  
  &:hover {
    background: var(--el-fill-color);
  }
  
  .legend-title {
    font-weight: 600;
    font-size: 14px;
    color: var(--el-text-color-primary);
  }
  
  .rotate-icon {
    transform: rotate(-90deg);
  }
  
  .el-icon {
    transition: transform 0.3s;
  }
}

.legend-content {
  padding: 10px;
  max-height: 300px;
  overflow-y: auto;
}

.legend-loading,
.legend-empty {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  padding: 20px;
  color: var(--el-text-color-secondary);
  font-size: 13px;
}

.legend-items {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.legend-item {
  border: 1px solid var(--el-border-color);
  border-radius: 6px;
  padding: 10px;
  background: var(--el-bg-color);
  
  &:hover {
    border-color: var(--el-color-primary-light-5);
    background: var(--el-fill-color-light);
  }
}

.legend-item-header {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
  
  .layer-name {
    font-size: 13px;
    font-weight: 500;
    color: var(--el-text-color-primary);
    flex: 1;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
}

.legend-symbol-container {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 24px;
  margin-bottom: 8px;
  
  .legend-image {
    max-width: 100%;
    max-height: 60px;
    object-fit: contain;
  }
}

.legend-symbol-fallback {
  display: flex;
  align-items: center;
  gap: 6px;
  
  .fallback-symbol {
    width: 20px;
    height: 20px;
    border-radius: 4px;
    border: 1px solid var(--el-border-color);
  }
}

.legend-item-controls {
  display: flex;
  align-items: center;
  gap: 8px;
  
  .opacity-label {
    font-size: 12px;
    color: var(--el-text-color-secondary);
    white-space: nowrap;
  }
  
  .el-slider {
    flex: 1;
  }
}
</style>
