<template>
  <div class="legend-widget">
    <!-- Legend Toggle Button -->
    <div class="button-container">
      <el-tooltip content="图例" placement="right">
        <el-button 
          class="control-button" 
          @click="toggleLegend" 
          type="primary" 
          :class="{ 'tool-active': legendVisible }" 
          circle 
          :disabled="!mapReady"
        >
          <el-icon><List /></el-icon>
        </el-button>
      </el-tooltip>
    </div>

    <!-- Legend Panel -->
    <el-drawer 
      v-model="legendVisible" 
      title="图层图例" 
      size="320px" 
      direction="ltr"
      :with-header="true"
      class="legend-drawer"
    >
      <div class="legend-content">
        <!-- Loading indicator -->
        <div v-if="loading" class="legend-loading">
          <el-icon class="is-loading"><Loading /></el-icon>
          <span>加载图例中...</span>
        </div>

        <!-- No layers message -->
        <div v-else-if="!visibleLayers.length" class="no-legends">
          <el-empty description="暂无可显示的图层图例" />
        </div>

        <!-- Legend items -->
        <div v-else class="legend-items">
          <div 
            v-for="layer in visibleLayers" 
            :key="layer.id" 
            class="legend-item"
          >
            <div class="legend-header">
              <div class="layer-info">
                <span class="layer-name">{{ layer.title || layer.name || `图层 ${layer.id}` }}</span>
                <el-tag 
                  :type="getLayerTypeTag(layer.type) as any" 
                  size="small" 
                  class="layer-type-tag"
                >
                  {{ getLayerTypeLabel(layer.type) }}
                </el-tag>
              </div>
              <el-switch 
                v-model="layer.visible" 
                @change="(val: boolean) => toggleLayerVisibility(layer.id, val)"
                size="small"
              />
            </div>

            <!-- Layer Legend Content -->
            <div v-if="layer.visible" class="legend-body">
              <!-- Real Legend Elements (from our enhanced fetching) -->
              <div v-if="layer.legendElements && layer.legendElements.length" class="real-legend">
                <div 
                  v-for="(element, index) in layer.legendElements" 
                  :key="index" 
                  class="legend-element"
                >

                  <!-- Base64 Image Symbol -->
                  <img 
                    v-if="element.imageData" 
                    :src="`data:image/png;base64,${element.imageData}`" 
                    :alt="element.label"
                    class="legend-symbol"
                  />
                  <!-- HTML Symbol Preview -->
                  <div 
                    v-else-if="element.symbolPreview" 
                    v-html="typeof element.symbolPreview === 'string' ? element.symbolPreview : ''"
                    class="legend-symbol-preview"
                  ></div>
                  <!-- Fallback Symbol -->
                  <div 
                    v-else
                    class="legend-symbol-fallback"
                  ></div>
                  <span class="legend-label">{{ element.label }}</span>
                </div>
              </div>

              <!-- Fallback: Try to extract from layer renderer -->
              <div v-else-if="getLayerRenderer(layer)" class="renderer-legend">
                <div class="legend-element">
                  <div 
                    class="legend-symbol-renderer" 
                    :style="getRendererSymbolStyle(getLayerRenderer(layer))"
                  ></div>
                  <span class="legend-label">{{ layer.title || '要素' }}</span>
                </div>
              </div>

              <!-- Vector Data Legend -->
              <div v-else-if="layer.type === 'geojson' || layer.type === 'csv'" class="vector-legend">
                <div class="legend-element">
                  <div class="legend-symbol-vector"></div>
                  <span class="legend-label">矢量数据</span>
                </div>
              </div>

              <!-- Default Legend -->
              <div v-else class="default-legend">
                <div class="legend-element">
                  <div class="legend-symbol-default"></div>
                  <span class="legend-label">{{ layer.title || '图层' }}</span>
                </div>
              </div>


            </div>
          </div>
        </div>

        <!-- Refresh Button -->
        <div class="legend-actions">
          <el-button @click="refreshLegends" :loading="loading" size="small" type="primary">
            <el-icon><Refresh /></el-icon>
            刷新图例
          </el-button>
        </div>
      </div>
    </el-drawer>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, watch, nextTick } from 'vue';
import { List, Loading, Refresh } from '@element-plus/icons-vue';

const props = defineProps<{
  map: any;
  mapView: any;
  mapReady: boolean;
  layers: any[];
  loadModulePromise: Function;
  toggleLayerVisibility: Function;
}>();

const legendVisible = ref(false);
const loading = ref(false);
const legendData = ref<any[]>([]);

// Computed property for visible layers
const visibleLayers = computed(() => {
  if (!props.map || !props.layers) return [];
  
  return props.layers
    .filter(layer => layer && layer.visible !== false)
    .map(layer => ({
      ...layer,
      opacity: layer.opacity || 1,
      legendElements: legendData.value.find(l => l.layerId === layer.id)?.elements || []
    }));
});

// Toggle legend panel
const toggleLegend = () => {
  legendVisible.value = !legendVisible.value;
  if (legendVisible.value && !legendData.value.length) {
    refreshLegends();
  }
};

// Get layer type tag color
const getLayerTypeTag = (type: string) => {
  const typeMap: Record<string, string> = {
    'feature': 'success',
    'map-image': 'primary',
    'tile': 'info',
    'geojson': 'warning',
    'csv': 'warning',
    'kml': 'warning',
    'graphics': 'danger'
  };
  return typeMap[type] || 'info';
};

// Get layer type label
const getLayerTypeLabel = (type: string) => {
  const labelMap: Record<string, string> = {
    'feature': '要素图层',
    'map-image': '地图服务',
    'tile': '瓦片图层',
    'geojson': 'GeoJSON',
    'csv': 'CSV数据',
    'kml': 'KML数据',
    'graphics': '图形图层'
  };
  return labelMap[type] || '未知类型';
};

// Get layer renderer from map layer
const getLayerRenderer = (layer: any) => {
  if (!props.map) return null;
  
  const arcgisLayer = props.map.layers.find((l: any) => 
    l.databaseId === layer.id || l.id === layer.id
  );
  
  return arcgisLayer?.renderer || null;
};

// Get renderer symbol style
const getRendererSymbolStyle = (renderer: any) => {
  if (!renderer || !renderer.symbol) return {};
  
  const symbol = renderer.symbol;
  const style: any = {};
  
  if (symbol.color) {
    const color = symbol.color;
    if (Array.isArray(color)) {
      style.backgroundColor = `rgba(${color[0]}, ${color[1]}, ${color[2]}, ${color[3] / 255})`;
    } else if (typeof color === 'string') {
      style.backgroundColor = color;
    }
  }
  
  if (symbol.outline && symbol.outline.color) {
    const outlineColor = symbol.outline.color;
    if (Array.isArray(outlineColor)) {
      style.border = `1px solid rgba(${outlineColor[0]}, ${outlineColor[1]}, ${outlineColor[2]}, ${outlineColor[3] / 255})`;
    }
  }
  
  return style;
};

// Refresh legends
const refreshLegends = async () => {
  if (!props.mapReady || !props.map) return;
  
  loading.value = true;
  legendData.value = [];
  
  try {
    // Load only the Legend widget module (the other modules don't exist in ArcGIS 4.25)
    if (!(window.esriModules as any)?.Legend) {
      const modules = await props.loadModulePromise(['esri/widgets/Legend']);
      if (!window.esriModules) window.esriModules = {} as any;
      (window.esriModules as any).Legend = modules[0];
    }
    
    // Get legend data for each layer
    console.log('[Legend] Starting legend data fetch for layers:', props.layers);
    const legendPromises = props.layers.map(async (layer) => {
      try {
        if (!layer || !layer.visible) {
          console.log('[Legend] Skipping layer (not visible or null):', layer);
          return null;
        }
        
        const arcgisLayer = props.map.layers.find((l: any) => 
          l.databaseId === layer.id || l.id === layer.id
        );
        
        if (!arcgisLayer) {
          return { layerId: layer.id, elements: [] };
        }
        
        console.log(`[Legend] Processing layer: ${layer.title || layer.name}, type: ${layer.type}`);
        
        // Method 1: Try to get legend from layer renderer (for FeatureLayer)
        if (arcgisLayer.renderer) {
          console.log(`[Legend] Trying renderer method for layer: ${layer.title || layer.name}`, arcgisLayer.renderer);
          const elements = await extractLegendFromRenderer(arcgisLayer);
          if (elements.length > 0) {
            console.log(`[Legend] Found ${elements.length} legend elements from renderer for layer: ${layer.title || layer.name}`, elements);
            return { layerId: layer.id, elements };
          }
        }
        
        // Method 2: Try to get legend from service (for MapImageLayer)
        if (layer.type === 'map-image' && arcgisLayer.url) {
          const elements = await fetchLegendFromService(arcgisLayer);
          if (elements.length > 0) {
            console.log(`[Legend] Found ${elements.length} legend elements from service for layer: ${layer.title}`);
            return { layerId: layer.id, elements };
          }
        }
        
        // Method 3: Try sublayers approach (for complex layers)
        if (arcgisLayer.allSublayers) {
          const elements = await extractLegendFromSublayers(arcgisLayer);
          if (elements.length > 0) {
            console.log(`[Legend] Found ${elements.length} legend elements from sublayers for layer: ${layer.title}`);
            return { layerId: layer.id, elements };
          }
        }
        
        // Method 4: Try to get legend from layer directly
        if (arcgisLayer.fetchLegendElements) {
          try {
            const legendElements = await arcgisLayer.fetchLegendElements();
            if (legendElements && legendElements.length) {
              console.log(`[Legend] Found ${legendElements.length} legend elements from layer.fetchLegendElements for layer: ${layer.title}`);
              return { layerId: layer.id, elements: legendElements };
            }
          } catch (e) {
            console.warn(`[Legend] Failed to fetch legend elements directly for layer: ${layer.title}`, e);
          }
        }
        
        console.log(`[Legend] No legend elements found for layer: ${layer.title}`);
        return { layerId: layer.id, elements: [] };
        
      } catch (error) {
        console.error('Error processing layer legend:', layer.title, error);
        return { layerId: layer.id, elements: [] };
      }
    });
    
    const results = await Promise.all(legendPromises);
    legendData.value = results.filter(result => result !== null);
    
    console.log('[Legend] Final legend data:', legendData.value);
    
  } catch (error) {
    console.error('Failed to refresh legends:', error);
  } finally {
    loading.value = false;
  }
};

// Helper function to extract legend from renderer
const extractLegendFromRenderer = async (layer: any) => {
  const elements: any[] = [];
  
  try {
    const renderer = layer.renderer;
    if (!renderer) return elements;
    
    // Handle different renderer types
    if (renderer.type === 'simple') {
      // Simple renderer - single symbol
      const symbol = renderer.symbol;
      if (symbol) {
        const legendElement = await createLegendElementFromSymbol(symbol, layer.title || 'Layer');
        if (legendElement) {
          elements.push(legendElement);
        }
      }
    } else if (renderer.type === 'unique-value') {
      // Unique value renderer - multiple symbols
      const infos = renderer.uniqueValueInfos || [];
      for (const info of infos) {
        if (info.symbol) {
          const legendElement = await createLegendElementFromSymbol(info.symbol, info.label || info.value);
          if (legendElement) {
            elements.push(legendElement);
          }
        }
      }
    } else if (renderer.type === 'class-breaks') {
      // Class breaks renderer - multiple symbols
      const infos = renderer.classBreakInfos || [];
      for (const info of infos) {
        if (info.symbol) {
          const legendElement = await createLegendElementFromSymbol(info.symbol, info.label || `${info.minValue} - ${info.maxValue}`);
          if (legendElement) {
            elements.push(legendElement);
          }
        }
      }
    }
  } catch (error) {
    console.warn('Error extracting legend from renderer:', error);
  }
  
  return elements;
};

// Helper function to create legend element from symbol
const createLegendElementFromSymbol = async (symbol: any, label: string) => {
  try {
    // Load required modules for symbol rendering
    if (!(window.esriModules as any)?.symbolUtils) {
      const modules = await props.loadModulePromise(['esri/symbols/support/symbolUtils']);
      (window.esriModules as any).symbolUtils = modules[0];
    }
    
    const symbolUtils = (window.esriModules as any).symbolUtils;
    
    // Try to create symbol preview using different methods
    let symbolPreview: string | null = null;
    let imageData = null;
    
    try {
      // Method 1: Try renderPreviewHTML if available
      if (symbolUtils.renderPreviewHTML) {
        symbolPreview = await symbolUtils.renderPreviewHTML(symbol, {
          size: 20,
          opacity: symbol.color?.a !== undefined ? symbol.color.a / 255 : 1
        });
      }
    } catch (e) {
      console.warn('renderPreviewHTML failed, trying alternative method:', e);
    }
    
    // Method 2: Always create HTML symbol as fallback
    if (!symbolPreview) {
      console.log('[Legend] Creating HTML symbol for:', symbol);
      const htmlSymbol = createSymbolHTML(symbol);
      console.log('[Legend] Created HTML symbol:', htmlSymbol);
      symbolPreview = htmlSymbol;
    }
    
    console.log('[Legend] Created legend element:', {
      label: label,
      imageData: imageData ? 'present' : 'null',
      symbolPreview: typeof symbolPreview,
      symbolPreviewValue: symbolPreview
    });
    
    // Ensure we always have a symbolPreview
    const finalSymbolPreview = typeof symbolPreview === 'string' ? symbolPreview : createSymbolHTML(symbol);
    
    return {
      label: label,
      imageData: imageData || null,
      symbolPreview: finalSymbolPreview
    };
  } catch (error) {
    console.warn('Error creating legend element from symbol:', error);
    // Return a fallback element
    return {
      label: label,
      imageData: null,
      symbolPreview: createSymbolHTML(symbol) || '<div class="legend-symbol-fallback"></div>'
    };
  }
};

// Helper function to create HTML representation of symbol
const createSymbolHTML = (symbol: any) => {
  if (!symbol) return '<div class="legend-symbol-fallback"></div>';
  
  console.log('[Legend] Creating symbol HTML for:', symbol);
  
  const size = 16;
  let html = '';
  
  try {
    if (symbol.type === 'simple-fill') {
      // Fill symbol
      const color = symbol.color || { r: 128, g: 128, b: 128, a: 1 };
      const outline = symbol.outline || {};
      const outlineColor = outline.color || { r: 0, g: 0, b: 0, a: 1 };
      const outlineWidth = outline.width || 1;
      
      // Handle different alpha value formats (0-1 or 0-255)
      const normalizeAlpha = (alpha: any) => {
        if (alpha === undefined || alpha === null) return 1;
        if (typeof alpha === 'number') {
          return alpha > 1 ? alpha / 255 : alpha;
        }
        return 1;
      };
      
      const fillColor = `rgba(${color.r || 128}, ${color.g || 128}, ${color.b || 128}, ${normalizeAlpha(color.a)})`;
      const strokeColor = `rgba(${outlineColor.r || 0}, ${outlineColor.g || 0}, ${outlineColor.b || 0}, ${normalizeAlpha(outlineColor.a)})`;
      console.log('[Legend] Fill symbol colors:', { color, fillColor, outlineColor, strokeColor });
      html = `<div style="width: ${size}px; height: ${size}px; background-color: ${fillColor}; border: ${outlineWidth}px solid ${strokeColor}; display: inline-block;"></div>`;
    } else if (symbol.type === 'simple-line') {
      // Line symbol
      const color = symbol.color || { r: 0, g: 0, b: 255, a: 1 };
      const width = symbol.width || 2;
      
      // Handle different alpha value formats (0-1 or 0-255)
      const normalizeAlpha = (alpha: any) => {
        if (alpha === undefined || alpha === null) return 1;
        if (typeof alpha === 'number') {
          return alpha > 1 ? alpha / 255 : alpha;
        }
        return 1;
      };
      
      const lineColor = `rgba(${color.r || 0}, ${color.g || 0}, ${color.b || 255}, ${normalizeAlpha(color.a)})`;
      console.log('[Legend] Line symbol colors:', { color, lineColor });
      html = `<div style="width: ${size}px; height: ${width}px; background-color: ${lineColor}; display: inline-block; margin: ${(size-width)/2}px 0;"></div>`;
    } else if (symbol.type === 'simple-marker') {
      // Point symbol
      const color = symbol.color || { r: 255, g: 0, b: 0, a: 1 };
      const markerSize = symbol.size || size;
      const outline = symbol.outline || {};
      const outlineColor = outline.color || { r: 0, g: 0, b: 0, a: 1 };
      const outlineWidth = outline.width || 1;
      
      // Handle different alpha value formats (0-1 or 0-255)
      const normalizeAlpha = (alpha: any) => {
        if (alpha === undefined || alpha === null) return 1;
        if (typeof alpha === 'number') {
          return alpha > 1 ? alpha / 255 : alpha;
        }
        return 1;
      };
      
      const fillColor = `rgba(${color.r || 255}, ${color.g || 0}, ${color.b || 0}, ${normalizeAlpha(color.a)})`;
      const strokeColor = `rgba(${outlineColor.r || 0}, ${outlineColor.g || 0}, ${outlineColor.b || 0}, ${normalizeAlpha(outlineColor.a)})`;
      console.log('[Legend] Marker symbol colors:', { color, fillColor, outlineColor, strokeColor });
      
      if (symbol.style === 'square') {
        html = `<div style="width: ${markerSize}px; height: ${markerSize}px; background-color: ${fillColor}; border: ${outlineWidth}px solid ${strokeColor}; display: inline-block;"></div>`;
      } else {
        // Default to circle
        html = `<div style="width: ${markerSize}px; height: ${markerSize}px; background-color: ${fillColor}; border: ${outlineWidth}px solid ${strokeColor}; border-radius: 50%; display: inline-block;"></div>`;
      }
    } else {
      // Unknown symbol type - create a generic colored square
      const color = symbol.color || { r: 128, g: 128, b: 128, a: 1 };
      const fillColor = `rgba(${color.r || 128}, ${color.g || 128}, ${color.b || 128}, ${(color.a !== undefined ? color.a : 255) / 255})`;
      html = `<div style="width: ${size}px; height: ${size}px; background-color: ${fillColor}; display: inline-block;"></div>`;
    }
  } catch (error) {
    console.error('[Legend] Error creating symbol HTML:', error);
    html = '<div class="legend-symbol-fallback"></div>';
  }
  
  console.log('[Legend] Generated HTML:', html);
  return html;
};

// Helper function to fetch legend from service
const fetchLegendFromService = async (layer: any) => {
  const elements: any[] = [];
  
  try {
    if (!layer.url) return elements;
    
    // Try to use the legend REST endpoint
    const legendUrl = `${layer.url}/legend?f=json`;
    const response = await fetch(legendUrl);
    
    if (response.ok) {
      const legendData = await response.json();
      if (legendData.layers) {
        for (const layerInfo of legendData.layers) {
          if (layerInfo.legend) {
            for (const legendItem of layerInfo.legend) {
              elements.push({
                label: legendItem.label || 'Legend Item',
                imageData: legendItem.imageData,
                symbolPreview: null
              });
            }
          }
        }
      }
    }
  } catch (error) {
    console.warn('Error fetching legend from service:', error);
  }
  
  return elements;
};

// Helper function to extract legend from sublayers
const extractLegendFromSublayers = async (layer: any) => {
  const elements: any[] = [];
  
  try {
    const sublayers = layer.allSublayers?.toArray() || [];
    
    for (const sublayer of sublayers) {
      if (sublayer.visible && sublayer.legendEnabled !== false) {
        try {
          // Try different methods to get sublayer legend
          if (sublayer.fetchLegendElements) {
            const legendElements = await sublayer.fetchLegendElements();
            if (legendElements && legendElements.length) {
              elements.push(...legendElements);
            }
          } else if (sublayer.renderer) {
            const rendererElements = await extractLegendFromRenderer(sublayer);
            elements.push(...rendererElements);
          }
        } catch (e) {
          console.warn('Failed to fetch legend for sublayer:', sublayer.title, e);
        }
      }
    }
  } catch (error) {
    console.warn('Error extracting legend from sublayers:', error);
  }
  
  return elements;
};

// Watch for map changes
watch(() => props.mapReady, (ready) => {
  if (ready && legendVisible.value) {
    nextTick(() => {
      refreshLegends();
    });
  }
});

// Watch for layer changes
watch(() => props.layers, () => {
  if (legendVisible.value) {
    nextTick(() => {
      refreshLegends();
    });
  }
}, { deep: true });

defineExpose({
  toggleLegend,
  refreshLegends
});
</script>

<style scoped>
.legend-widget {
  position: relative;
}

.button-container {
  margin-bottom: 8px;
}

.control-button {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.3s ease;
}

.control-button:hover {
  transform: scale(1.05);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
}

.tool-active {
  background-color: var(--el-color-primary) !important;
  border-color: var(--el-color-primary) !important;
  box-shadow: 0 0 10px rgba(64, 158, 255, 0.35);
}

.legend-drawer :deep(.el-drawer__header) {
  padding: 16px 20px;
  border-bottom: 1px solid var(--el-border-color);
  margin-bottom: 0;
}

.legend-content {
  padding: 16px;
  height: 100%;
  display: flex;
  flex-direction: column;
}

.legend-loading {
  display: flex;
  align-items: center;
  justify-content: center;
  flex-direction: column;
  gap: 8px;
  padding: 40px 20px;
  color: var(--el-text-color-secondary);
}

.no-legends {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
}

.legend-items {
  flex: 1;
  overflow-y: auto;
}

.legend-item {
  margin-bottom: 16px;
  border: 1px solid var(--el-border-color);
  border-radius: 8px;
  overflow: hidden;
  background: var(--el-bg-color);
}

.legend-item:hover {
  border-color: var(--el-color-primary-light-5);
}

.legend-header {
  padding: 12px 16px;
  background: var(--el-fill-color-light);
  border-bottom: 1px solid var(--el-border-color);
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.layer-info {
  flex: 1;
  display: flex;
  align-items: center;
  gap: 8px;
}

.layer-name {
  font-weight: 500;
  color: var(--el-text-color-primary);
  font-size: 14px;
}

.layer-type-tag {
  font-size: 11px;
}

.legend-body {
  padding: 12px 16px;
}

.legend-element {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
  min-height: 24px;
}

.legend-element:last-child {
  margin-bottom: 0;
}

.legend-symbol {
  width: 20px;
  height: 20px;
  object-fit: contain;
  border: 1px solid var(--el-border-color);
  border-radius: 2px;
}

.legend-symbol-preview {
  width: 20px;
  height: 20px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 2px;
}

.legend-symbol-preview :deep(canvas) {
  max-width: 20px;
  max-height: 20px;
}

.legend-symbol-preview :deep(svg) {
  max-width: 20px;
  max-height: 20px;
}

.legend-symbol-fallback {
  width: 16px;
  height: 16px;
  border-radius: 2px;
  border: 1px solid var(--el-border-color);
  background-color: var(--el-text-color-secondary);
}

.legend-symbol-renderer {
  width: 16px;
  height: 16px;
  border-radius: 2px;
  border: 1px solid var(--el-border-color);
  background-color: var(--el-color-primary);
}

.legend-symbol-vector {
  width: 16px;
  height: 16px;
  border-radius: 2px;
  background: linear-gradient(45deg, #67c23a, #85ce61);
  border: 1px solid var(--el-border-color);
}

.legend-symbol-default {
  width: 16px;
  height: 16px;
  border-radius: 2px;
  background: var(--el-text-color-secondary);
  border: 1px solid var(--el-border-color);
}

.legend-label {
  font-size: 13px;
  color: var(--el-text-color-regular);
  flex: 1;
}

.layer-controls {
  margin-top: 12px;
  padding-top: 12px;
  border-top: 1px solid var(--el-border-color);
}

.opacity-control {
  display: flex;
  align-items: center;
  gap: 8px;
}

.control-label {
  font-size: 12px;
  color: var(--el-text-color-secondary);
  white-space: nowrap;
}

.opacity-control :deep(.el-slider) {
  flex: 1;
}

.opacity-value {
  font-size: 12px;
  color: var(--el-text-color-regular);
  min-width: 35px;
  text-align: right;
}

.legend-actions {
  margin-top: 16px;
  padding-top: 16px;
  border-top: 1px solid var(--el-border-color);
  display: flex;
  justify-content: center;
}

/* Responsive adjustments */
@media (max-width: 768px) {
  .legend-drawer {
    width: 280px !important;
  }
  
  .legend-content {
    padding: 12px;
  }
  
  .legend-header {
    padding: 10px 12px;
  }
  
  .legend-body {
    padding: 10px 12px;
  }
}
</style>
