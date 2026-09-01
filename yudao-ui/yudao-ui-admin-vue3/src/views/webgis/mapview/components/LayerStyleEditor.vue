<template>
  <div class="layer-style-editor">
    <!-- Layer Selection -->
    <div class="widget-section">
      <div class="section-label">选择图层</div>
      <el-select v-model="selectedLayerId" placeholder="请选择图层" @change="handleLayerChange" class="full-width">
        <el-option
          v-for="layer in editableLayers"
          :key="layer.id"
          :label="layer.name"
          :value="layer.id"
        />
      </el-select>
    </div>

    <template v-if="selectedLayer">
      <el-divider content-position="left">
        <span class="divider-text">填充样式</span>
      </el-divider>
      
      <!-- Fill Color -->
      <div class="widget-section">
        <div class="section-label">填充颜色</div>
          <div class="color-picker-row">
            <el-color-picker 
              v-model="styleForm.fillColor" 
              show-alpha
              @change="applyStyleChanges"
            />
            <span class="color-value">{{ styleForm.fillColor }}</span>
          </div>
      </div>

      <!-- Fill Opacity -->
      <div class="widget-section">
        <div class="section-label">填充透明度</div>
          <el-slider
            v-model="styleForm.fillOpacity"
            :min="0"
            :max="1"
            :step="0.05"
            :format-tooltip="(val) => `${Math.round(val * 100)}%`"
            @change="applyStyleChanges"
          />
      </div>

      <el-divider content-position="left">
        <span class="divider-text">边框样式</span>
      </el-divider>

      <!-- Stroke Color -->
      <div class="widget-section">
        <div class="section-label">边框颜色</div>
          <div class="color-picker-row">
            <el-color-picker 
              v-model="styleForm.strokeColor" 
              show-alpha
              @change="applyStyleChanges"
            />
            <span class="color-value">{{ styleForm.strokeColor }}</span>
          </div>
      </div>

      <!-- Stroke Width -->
      <div class="widget-section">
        <div class="section-label">边框宽度</div>
          <el-slider
            v-model="styleForm.strokeWidth"
            :min="0"
            :max="10"
            :step="0.5"
            :format-tooltip="(val) => `${val}px`"
            @change="applyStyleChanges"
          />
      </div>

      <!-- Stroke Opacity -->
      <div class="widget-section">
        <div class="section-label">边框透明度</div>
          <el-slider
            v-model="styleForm.strokeOpacity"
            :min="0"
            :max="1"
            :step="0.05"
            :format-tooltip="(val) => `${Math.round(val * 100)}%`"
            @change="applyStyleChanges"
          />
      </div>

      <!-- Line Dash Pattern -->
      <div class="widget-section">
        <div class="section-label">线条样式</div>
          <el-select v-model="styleForm.dashArray" @change="applyStyleChanges">
            <el-option label="实线" value="" />
            <el-option label="虚线" value="5,5" />
            <el-option label="点线" value="1,5" />
            <el-option label="点划线" value="10,5,1,5" />
          </el-select>
      </div>

      <el-divider content-position="left">
        <span class="divider-text">点样式</span>
      </el-divider>

      <!-- Point Radius -->
      <div class="widget-section">
        <div class="section-label">点大小</div>
          <el-slider
            v-model="styleForm.pointRadius"
            :min="2"
            :max="20"
            :step="1"
            :format-tooltip="(val) => `${val}px`"
            @change="applyStyleChanges"
          />
      </div>

      <!-- Predefined Color Ramps -->
      <el-divider content-position="left">
        <span class="divider-text">预设配色方案</span>
      </el-divider>
        <div class="color-ramps">
          <div 
            v-for="ramp in colorRamps" 
            :key="ramp.name"
            class="color-ramp-item"
            :title="ramp.name"
            @click="applyColorRamp(ramp)"
          >
            <div 
              class="ramp-preview"
              :style="{ background: `linear-gradient(to right, ${ramp.colors.join(', ')})` }"
            ></div>
            <span class="ramp-name">{{ ramp.name }}</span>
          </div>
        </div>

      <!-- Action Buttons -->
      <div class="style-actions">
        <el-button size="small" @click="resetStyle">重置样式</el-button>
        <el-button size="small" type="primary" @click="saveStyle">保存样式</el-button>
      </div>
    </template>

    <div v-else class="empty-state">
        <el-icon class="empty-icon" :size="48"><EditPen /></el-icon>
      <p class="empty-text">请选择图层</p>
      <p class="empty-hint">选择一个矢量图层进行样式编辑</p>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { EditPen } from '@element-plus/icons-vue'

interface LayerInfo {
  id: number
  name: string
  type?: string
  leaflet?: any
  serviceType?: string
}

interface StyleForm {
  fillColor: string
  fillOpacity: number
  strokeColor: string
  strokeWidth: number
  strokeOpacity: number
  dashArray: string
  pointRadius: number
}

interface ColorRamp {
  name: string
  colors: string[]
}

const props = defineProps<{
  layers: LayerInfo[]
  map?: any
}>()

const emit = defineEmits<{
  (e: 'style-changed', layerId: number, style: StyleForm): void
}>()

const selectedLayerId = ref<number | null>(null)

const styleForm = ref<StyleForm>({
  fillColor: 'rgba(64, 158, 255, 0.6)',
  fillOpacity: 0.6,
  strokeColor: '#409EFF',
  strokeWidth: 2,
  strokeOpacity: 1,
  dashArray: '',
  pointRadius: 6
})

const defaultStyle: StyleForm = {
  fillColor: 'rgba(64, 158, 255, 0.6)',
  fillOpacity: 0.6,
  strokeColor: '#409EFF',
  strokeWidth: 2,
  strokeOpacity: 1,
  dashArray: '',
  pointRadius: 6
}

const colorRamps: ColorRamp[] = [
  { name: '蓝色渐变', colors: ['#e3f2fd', '#2196f3', '#0d47a1'] },
  { name: '绿色渐变', colors: ['#e8f5e9', '#4caf50', '#1b5e20'] },
  { name: '红色渐变', colors: ['#ffebee', '#f44336', '#b71c1c'] },
  { name: '橙色渐变', colors: ['#fff3e0', '#ff9800', '#e65100'] },
  { name: '紫色渐变', colors: ['#f3e5f5', '#9c27b0', '#4a148c'] },
  { name: '生态色系', colors: ['#c8e6c9', '#81c784', '#388e3c'] },
  { name: '海洋色系', colors: ['#b3e5fc', '#03a9f4', '#01579b'] },
  { name: '热力图', colors: ['#fff59d', '#ff9800', '#d32f2f'] }
]

// Filter to only show vector/GeoJSON layers that can be styled
const editableLayers = computed(() => {
  return props.layers.filter(layer => {
    // Include GeoJSON layers and WFS layers
    return layer.serviceType === 'wfs' || 
           layer.type === 'geojson' ||
           (layer.leaflet && typeof layer.leaflet.setStyle === 'function')
  })
})

const selectedLayer = computed(() => {
  if (!selectedLayerId.value) return null
  return props.layers.find(l => l.id === selectedLayerId.value)
})

const handleLayerChange = () => {
  if (!selectedLayer.value) return
  
  // Try to extract current style from the layer
  const layer = selectedLayer.value
  if (layer.leaflet && layer.leaflet.options) {
    const opts = layer.leaflet.options
    if (opts.style) {
      const s = typeof opts.style === 'function' ? opts.style({}) : opts.style
      styleForm.value = {
        fillColor: s.fillColor || defaultStyle.fillColor,
        fillOpacity: s.fillOpacity ?? defaultStyle.fillOpacity,
        strokeColor: s.color || defaultStyle.strokeColor,
        strokeWidth: s.weight ?? defaultStyle.strokeWidth,
        strokeOpacity: s.opacity ?? defaultStyle.strokeOpacity,
        dashArray: s.dashArray || '',
        pointRadius: s.radius ?? defaultStyle.pointRadius
      }
    }
  }
}

const applyStyleChanges = () => {
  if (!selectedLayer.value || !selectedLayer.value.leaflet) return
  
  const leafletLayer = selectedLayer.value.leaflet
  
  // Build Leaflet style object
  const leafletStyle = {
    fillColor: styleForm.value.fillColor,
    fillOpacity: styleForm.value.fillOpacity,
    color: styleForm.value.strokeColor,
    weight: styleForm.value.strokeWidth,
    opacity: styleForm.value.strokeOpacity,
    dashArray: styleForm.value.dashArray || undefined,
    radius: styleForm.value.pointRadius
  }
  
  try {
    if (typeof leafletLayer.setStyle === 'function') {
      leafletLayer.setStyle(leafletStyle)
      console.log('[LayerStyleEditor] Applied style to layer:', selectedLayer.value.name, leafletStyle)
    }
    
    // For point layers with circleMarkers
    if (leafletLayer.eachLayer) {
      leafletLayer.eachLayer((layer: any) => {
        if (layer.setRadius && styleForm.value.pointRadius) {
          layer.setRadius(styleForm.value.pointRadius)
        }
        if (layer.setStyle) {
          layer.setStyle(leafletStyle)
        }
      })
    }
    
    emit('style-changed', selectedLayerId.value!, { ...styleForm.value })
  } catch (error) {
    console.error('[LayerStyleEditor] Error applying style:', error)
    ElMessage.warning('样式应用失败，该图层可能不支持此样式')
  }
}

const applyColorRamp = (ramp: ColorRamp) => {
  // Use the middle color as fill and last color as stroke
  styleForm.value.fillColor = ramp.colors[1] || ramp.colors[0]
  styleForm.value.strokeColor = ramp.colors[ramp.colors.length - 1]
  applyStyleChanges()
  ElMessage.success(`已应用 "${ramp.name}" 配色方案`)
}

const resetStyle = () => {
  styleForm.value = { ...defaultStyle }
  applyStyleChanges()
  ElMessage.info('已重置为默认样式')
}

const saveStyle = () => {
  if (!selectedLayer.value) return
  
  // Store style in layer config (could be persisted to backend)
  const layerConfig = {
    layerId: selectedLayerId.value,
    style: { ...styleForm.value }
  }
  
  // Save to localStorage for now
  const savedStyles = JSON.parse(localStorage.getItem('webgis_layer_styles') || '{}')
  savedStyles[selectedLayerId.value!] = styleForm.value
  localStorage.setItem('webgis_layer_styles', JSON.stringify(savedStyles))
  
  ElMessage.success('样式已保存')
  emit('style-changed', selectedLayerId.value!, { ...styleForm.value })
}

// Load saved style on layer selection
watch(selectedLayerId, (newId) => {
  if (newId) {
    const savedStyles = JSON.parse(localStorage.getItem('webgis_layer_styles') || '{}')
    if (savedStyles[newId]) {
      styleForm.value = { ...savedStyles[newId] }
    }
  }
})
</script>

<style lang="scss" scoped>
.layer-style-editor {
  padding: 10px;
  
  .widget-section {
    margin-bottom: 16px;
    
    .section-label {
      font-size: 13px;
      color: rgba(255, 255, 255, 0.7);
      margin-bottom: 8px;
      font-weight: 500;
    }
    
    .full-width {
      width: 100%;
    }
  }
  
  .divider-text {
    font-size: 12px;
    color: rgba(255, 255, 255, 0.5);
  }
  
  .color-picker-row {
    display: flex;
    align-items: center;
    gap: 12px;
    
    .color-value {
      font-size: 12px;
      color: rgba(255, 255, 255, 0.7);
      font-family: monospace;
    }
  }
  
  .color-ramps {
    display: grid;
    grid-template-columns: repeat(2, 1fr);
    gap: 8px;
    margin-top: 12px;
    
    .color-ramp-item {
      cursor: pointer;
      border-radius: 6px;
      padding: 6px;
      background: rgba(255, 255, 255, 0.05);
      transition: all 0.2s ease;
      
      &:hover {
        background: rgba(255, 255, 255, 0.1);
        transform: translateY(-1px);
      }
      
      .ramp-preview {
        height: 20px;
        border-radius: 4px;
        margin-bottom: 4px;
      }
      
      .ramp-name {
        font-size: 11px;
        color: rgba(255, 255, 255, 0.7);
        display: block;
        text-align: center;
      }
    }
  }
  
  .style-actions {
    display: flex;
    gap: 8px;
    margin-top: 20px;
    justify-content: flex-end;
  }
  
  .empty-state {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    padding: 40px 20px;
    text-align: center;
    
    .empty-icon {
      color: rgba(255, 255, 255, 0.3);
      margin-bottom: 16px;
    }
    
    .empty-text {
      font-size: 14px;
      font-weight: 500;
      color: rgba(255, 255, 255, 0.85);
      margin: 0 0 8px 0;
    }
    
    .empty-hint {
      font-size: 12px;
      color: rgba(255, 255, 255, 0.5);
      margin: 0;
      line-height: 1.5;
    }
  }
}
</style>
