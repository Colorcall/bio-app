<template>
  <div class="leaflet-layer-control-widget">
    <div class="widget-header" @click="togglePanel">
      <span class="widget-title">图层控制</span>
      <el-icon :class="{ 'rotate-icon': !isExpanded }">
        <ArrowDown />
      </el-icon>
    </div>
    
    <div v-show="isExpanded" class="widget-content">
      <div v-if="loading" class="widget-loading">
        <el-icon class="is-loading"><Loading /></el-icon>
        <span>加载中...</span>
      </div>
      
      <div v-else-if="layerItems.length === 0" class="widget-empty">
        <span>暂无图层</span>
      </div>
      
      <draggable 
        v-else
        v-model="layerItems" 
        item-key="id"
        handle=".drag-handle"
        @end="onDragEnd"
        class="layer-list"
      >
        <template #item="{ element }">
          <div class="layer-item" :class="{ 'layer-hidden': !element.visible }">
            <div class="layer-item-header">
              <el-icon class="drag-handle"><Rank /></el-icon>
              <el-checkbox 
                v-model="element.visible" 
                @change="(val) => toggleVisibility(element, val)"
                size="small"
              />
              <span class="layer-name" :title="element.name">{{ element.name }}</span>
              <el-dropdown trigger="click" size="small">
                <el-icon class="more-icon"><MoreFilled /></el-icon>
                <template #dropdown>
                  <el-dropdown-menu>
                    <el-dropdown-item @click="zoomToLayer(element)">
                      <el-icon><Aim /></el-icon>缩放至图层
                    </el-dropdown-item>
                    <el-dropdown-item @click="showLayerInfo(element)">
                      <el-icon><InfoFilled /></el-icon>图层信息
                    </el-dropdown-item>
                  </el-dropdown-menu>
                </template>
              </el-dropdown>
            </div>
            
            <div class="layer-item-controls">
              <span class="opacity-label">透明度</span>
              <el-slider
                v-model="element.opacity"
                :min="0"
                :max="100"
                :step="5"
                size="small"
                @change="(val) => updateOpacity(element, val)"
              />
              <span class="opacity-value">{{ element.opacity }}%</span>
            </div>
          </div>
        </template>
      </draggable>
    </div>
    
    <!-- Layer Info Dialog -->
    <el-dialog
      v-model="infoDialogVisible"
      title="图层信息"
      width="400px"
      :close-on-click-modal="true"
    >
      <div v-if="selectedLayerInfo" class="layer-info-content">
        <div class="info-row">
          <span class="info-label">名称:</span>
          <span class="info-value">{{ selectedLayerInfo.name }}</span>
        </div>
        <div class="info-row">
          <span class="info-label">类型:</span>
          <span class="info-value">{{ selectedLayerInfo.type || selectedLayerInfo.serviceType || '-' }}</span>
        </div>
        <div class="info-row">
          <span class="info-label">服务:</span>
          <span class="info-value">{{ selectedLayerInfo.serviceType || '-' }}</span>
        </div>
        <div class="info-row">
          <span class="info-label">工作空间:</span>
          <span class="info-value">{{ selectedLayerInfo.workspace || '-' }}</span>
        </div>
        <div class="info-row">
          <span class="info-label">图层名:</span>
          <span class="info-value">{{ selectedLayerInfo.layerName || '-' }}</span>
        </div>
        <div class="info-row">
          <span class="info-label">URL:</span>
          <span class="info-value url-value">{{ selectedLayerInfo.url || '-' }}</span>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, watch, onMounted } from 'vue'
import { ArrowDown, Loading, Rank, MoreFilled, Aim, InfoFilled } from '@element-plus/icons-vue'
import draggable from 'vuedraggable'
import { ElMessage } from 'element-plus'

interface LayerItem {
  id: number
  name: string
  visible: boolean
  opacity: number
  type?: string
  serviceType?: string
  workspace?: string
  layerName?: string
  url?: string
  leafletLayer?: any
  bounds?: any
}

const props = defineProps<{
  layers: any[]
  map: any
  mapReady: boolean
}>()

const emit = defineEmits(['toggle-visibility', 'update-opacity', 'reorder-layers', 'zoom-to-layer'])

const isExpanded = ref(true)
const loading = ref(false)
const layerItems = ref<LayerItem[]>([])
const infoDialogVisible = ref(false)
const selectedLayerInfo = ref<LayerItem | null>(null)

const togglePanel = () => {
  isExpanded.value = !isExpanded.value
}

const loadLayerItems = () => {
  if (!props.layers || props.layers.length === 0) {
    layerItems.value = []
    return
  }
  
  loading.value = true
  
  try {
    layerItems.value = props.layers.map((layer, index) => ({
      id: layer.id || index,
      name: layer.name || layer.layerName || 'Unknown Layer',
      visible: layer.visible !== false,
      opacity: layer.opacity ?? 100,
      type: layer.type,
      serviceType: layer.serviceType,
      workspace: layer.workspace,
      layerName: layer.layerName,
      url: layer.url,
      leafletLayer: layer.leaflet,
      bounds: layer.bounds
    }))
  } catch (error) {
    console.error('[LeafletLayerControlWidget] Error loading layers:', error)
  } finally {
    loading.value = false
  }
}

const toggleVisibility = (item: LayerItem, visible: boolean) => {
  emit('toggle-visibility', { layerId: item.id, visible })
  
  // Also update the Leaflet layer directly if available
  if (item.leafletLayer && props.map) {
    if (visible) {
      if (!props.map.hasLayer(item.leafletLayer)) {
        props.map.addLayer(item.leafletLayer)
      }
    } else {
      if (props.map.hasLayer(item.leafletLayer)) {
        props.map.removeLayer(item.leafletLayer)
      }
    }
  }
}

const updateOpacity = (item: LayerItem, opacity: number) => {
  emit('update-opacity', { layerId: item.id, opacity: opacity / 100 })
  
  // Also update the Leaflet layer directly if available
  if (item.leafletLayer) {
    if (typeof item.leafletLayer.setOpacity === 'function') {
      item.leafletLayer.setOpacity(opacity / 100)
    } else if (typeof item.leafletLayer.setStyle === 'function') {
      item.leafletLayer.setStyle({ opacity: opacity / 100, fillOpacity: opacity / 100 * 0.5 })
    }
  }
}

const onDragEnd = () => {
  const newOrder = layerItems.value.map((item, index) => ({
    layerId: item.id,
    order: index
  }))
  emit('reorder-layers', newOrder)
  
  // Update z-index in Leaflet
  if (props.map) {
    layerItems.value.forEach((item, index) => {
      if (item.leafletLayer && typeof item.leafletLayer.setZIndex === 'function') {
        item.leafletLayer.setZIndex(1000 - index) // Higher index = on top
      }
    })
  }
}

const zoomToLayer = (item: LayerItem) => {
  if (!props.map) {
    ElMessage.warning('地图尚未准备好')
    return
  }
  
  emit('zoom-to-layer', { layerId: item.id })
  
  // Try to zoom to layer bounds
  if (item.leafletLayer) {
    if (typeof item.leafletLayer.getBounds === 'function') {
      try {
        const bounds = item.leafletLayer.getBounds()
        if (bounds && bounds.isValid()) {
          props.map.fitBounds(bounds, { padding: [20, 20] })
          ElMessage.success(`已缩放至图层: ${item.name}`)
          return
        }
      } catch (e) {
        console.warn('[LeafletLayerControlWidget] Error getting layer bounds:', e)
      }
    }
  }
  
  // Fallback: use stored bounds if available
  if (item.bounds) {
    try {
      props.map.fitBounds(item.bounds, { padding: [20, 20] })
      ElMessage.success(`已缩放至图层: ${item.name}`)
      return
    } catch (e) {
      console.warn('[LeafletLayerControlWidget] Error fitting to stored bounds:', e)
    }
  }
  
  ElMessage.warning('无法获取图层范围')
}

const showLayerInfo = (item: LayerItem) => {
  selectedLayerInfo.value = item
  infoDialogVisible.value = true
}

// Watch for layer changes
watch(() => props.layers, () => {
  if (props.mapReady) {
    loadLayerItems()
  }
}, { deep: true })

watch(() => props.mapReady, (ready) => {
  if (ready) {
    loadLayerItems()
  }
})

onMounted(() => {
  if (props.mapReady && props.layers?.length > 0) {
    loadLayerItems()
  }
})
</script>

<style scoped lang="scss">
.leaflet-layer-control-widget {
  background: var(--el-bg-color);
  border-radius: 8px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.1);
  margin-bottom: 10px;
  overflow: hidden;
  border: 1px solid var(--el-border-color);
}

.widget-header {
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
  
  .widget-title {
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

.widget-content {
  padding: 10px;
  max-height: 350px;
  overflow-y: auto;
}

.widget-loading,
.widget-empty {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  padding: 20px;
  color: var(--el-text-color-secondary);
  font-size: 13px;
}

.layer-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.layer-item {
  border: 1px solid var(--el-border-color);
  border-radius: 6px;
  padding: 10px;
  background: var(--el-bg-color);
  transition: all 0.2s;
  
  &:hover {
    border-color: var(--el-color-primary-light-5);
    box-shadow: 0 2px 8px rgba(64, 158, 255, 0.08);
  }
  
  &.layer-hidden {
    opacity: 0.6;
    background: var(--el-fill-color-light);
  }
}

.layer-item-header {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
  
  .drag-handle {
    cursor: grab;
    color: var(--el-text-color-placeholder);
    
    &:hover {
      color: var(--el-color-primary);
    }
    
    &:active {
      cursor: grabbing;
    }
  }
  
  .layer-name {
    flex: 1;
    font-size: 13px;
    font-weight: 500;
    color: var(--el-text-color-primary);
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
  
  .more-icon {
    cursor: pointer;
    color: var(--el-text-color-secondary);
    
    &:hover {
      color: var(--el-color-primary);
    }
  }
}

.layer-item-controls {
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
  
  .opacity-value {
    font-size: 11px;
    color: var(--el-text-color-secondary);
    min-width: 35px;
    text-align: right;
  }
}

.layer-info-content {
  .info-row {
    display: flex;
    padding: 8px 0;
    border-bottom: 1px solid var(--el-border-color-lighter);
    
    &:last-child {
      border-bottom: none;
    }
    
    .info-label {
      width: 80px;
      font-weight: 500;
      color: var(--el-text-color-secondary);
    }
    
    .info-value {
      flex: 1;
      color: var(--el-text-color-primary);
      word-break: break-all;
      
      &.url-value {
        font-size: 12px;
        color: var(--el-text-color-secondary);
      }
    }
  }
}
</style>
