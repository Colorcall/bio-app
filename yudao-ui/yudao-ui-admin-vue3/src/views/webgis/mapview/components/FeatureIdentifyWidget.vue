<template>
  <div class="feature-identify-widget">
    <el-collapse v-if="mapReady">
      <el-collapse-item title="点击查询" name="featureIdentify">
        <div class="identify-controls">
          <el-switch 
            v-model="identifyActive" 
            @change="toggleIdentify"
            active-text="启用点击查询"
            inactive-text="关闭点击查询"
          />
          <div v-if="identifyActive" class="identify-help-text">
            点击地图上的要素（点、线、面）获取其属性信息
          </div>
        </div>
      </el-collapse-item>
    </el-collapse>

    <!-- Popup for displaying feature attributes -->
    <el-dialog
      v-model="attributePopupVisible"
      :title="popupTitle"
      width="500px"
      destroy-on-close
    >
      <div v-if="loading" class="loading-container">
        <el-icon class="is-loading"><Loading /></el-icon>
        <span>加载中...</span>
      </div>
      <div v-else-if="popupContent.length === 0" class="no-attributes">
        未找到要素属性
      </div>
      <el-tabs v-else type="border-card">
        <el-tab-pane 
          v-for="(feature, featureIndex) in popupContent" 
          :key="featureIndex" 
          :label="feature.layerName || '要素 ' + (featureIndex + 1)"
        >
          <el-table :data="feature.attributes" stripe style="width: 100%">
            <el-table-column prop="fieldName" label="字段名称" width="180" />
            <el-table-column prop="fieldValue" label="字段值" />
          </el-table>
        </el-tab-pane>
      </el-tabs>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, watch, onUnmounted } from 'vue';
import { ElMessage } from 'element-plus';
import { Loading } from '@element-plus/icons-vue';

// Define component props with defaults using TypeScript to allow nulls before map initializes
interface IdentifyProps {
  map: any | null;
  mapView: any | null;
  mapReady: boolean;
  layers: any[];
}

const props = withDefaults(defineProps<IdentifyProps>(), {
  map: null,
  mapView: null,
  mapReady: false,
  layers: () => []
});

// Define component state
const identifyActive = ref(false);
const clickHandler = ref<any>(null);
const attributePopupVisible = ref(false);
const popupTitle = ref('要素属性信息');
const popupContent = ref<any[]>([]);
const loading = ref(false);

// Function to toggle identify mode
const toggleIdentify = (value: boolean) => {
  if (value) {
    activateIdentify();
  } else {
    deactivateIdentify();
  }
};

// Track if we've already shown the "not ready" warning to avoid spam
const hasWarnedNotReady = ref(false);

// Function to activate identify mode
const activateIdentify = () => {
  if (!props.mapView || !props.mapReady || !props.map) {
    // Only warn once per session to avoid console spam
    if (!hasWarnedNotReady.value) {
      console.debug('[FeatureIdentifyWidget] Cannot activate identify: Map not ready (will retry when ready)');
      hasWarnedNotReady.value = true;
    }
    identifyActive.value = false;
    return;
  }
  // Reset warning flag once map is ready
  hasWarnedNotReady.value = false;
  
  // Check if there are any visible layers to identify
  const visibleLayers = props.map.layers.items.filter(layer => layer.visible);
  if (visibleLayers.length === 0) {
    console.warn('[FeatureIdentifyWidget] No visible layers to identify');
    ElMessage.warning('没有可见图层可供查询，请先添加或显示图层');
    // Don't disable the identify toggle - user may add layers later
  }

  try {
    // Remove any existing click handler
    deactivateIdentify();
    
    // Create new click handler
    clickHandler.value = props.mapView.on('click', handleMapClick);
    
    // Change cursor to indicate clickable state
    const mapContainer = props.mapView.container;
    if (mapContainer) {
      // Create a data attribute instead of directly modifying the style
      mapContainer.setAttribute('data-identify-cursor', 'active');
      document.documentElement.style.setProperty('--identify-cursor', 'pointer');
    }
    
    console.log('[FeatureIdentifyWidget] Identify mode activated');
    ElMessage.success('点击查询功能已启用，请点击地图上的要素');
  } catch (error) {
    console.error('[FeatureIdentifyWidget] Error activating identify:', error);
    ElMessage.error('启用点击查询功能失败');
    identifyActive.value = false;
  }
};

// Function to deactivate identify mode
const deactivateIdentify = () => {
  if (clickHandler.value) {
    try {
      // Remove click handler
      clickHandler.value.remove();
      clickHandler.value = null;
      
      // Reset cursor
      if (props.mapView && props.mapView.container) {
        const mapContainer = props.mapView.container;
        mapContainer.removeAttribute('data-identify-cursor');
        document.documentElement.style.setProperty('--identify-cursor', 'default');
      }
      
      console.log('[FeatureIdentifyWidget] Identify mode deactivated');
    } catch (error) {
      console.error('[FeatureIdentifyWidget] Error deactivating identify:', error);
    }
  }
};

// (removed) findLayerById was unused

// Function to format attributes for display
const formatAttributes = (attributes: any) => {
  if (!attributes) return [];
  
  return Object.entries(attributes).map(([key, value]) => ({
    fieldName: key,
    fieldValue: value !== null && value !== undefined ? String(value) : ''
  }));
};

// Function to handle map click events
const handleMapClick = async (event: any) => {
  try {
    // Start loading first, but don't show popup yet
    loading.value = true;
    popupContent.value = [];
    popupTitle.value = '要素属性信息';
    
    console.log('[FeatureIdentifyWidget] Map clicked at:', event.mapPoint);
    
    // Create hit test options with enhanced detection settings
    const hitTestOptions = {
      include: props.map.layers.items.filter(layer => layer.visible),
      // Adding these options increases detection accuracy
      returnGeometry: true,
      tolerance: 10  // Increase the hitTest tolerance to make clicking easier
    };
    
    const hitTestResponse = await props.mapView.hitTest(event, hitTestOptions);
    
    // Process hit test results
    if (hitTestResponse && hitTestResponse.results && hitTestResponse.results.length > 0) {
      console.log('[FeatureIdentifyWidget] Hit test results:', hitTestResponse.results);
      // Now show the popup since we have results
      attributePopupVisible.value = true;
      
      // Process each result
      // Add more detailed logging and handling
      console.log('Hit test results count:', hitTestResponse.results.length);
      
      const processedResults = await Promise.all(
        hitTestResponse.results.map(async (result: any, index: number) => {
          console.log(`Processing hit test result ${index}:`, result);
          
          if (!result.graphic) {
            console.log(`Result ${index} has no graphic`);
            return null;
          }
          
          const { graphic, layer } = result;
          
          // Ensure the graphic is valid
          if (!graphic) {
            console.log(`Result ${index} has undefined graphic`);
            return null;
          }
          
          console.log(`Result ${index} graphic:`, graphic);
          console.log(`Result ${index} layer:`, layer ? layer.title || layer.id : 'No layer');
          
          // Get layer name with multi-tenant support
          let layerName = 'Unknown Layer';
          if (layer) {
            // Check for layer.databaseId for multi-tenancy support
            if (layer.databaseId) {
              console.log(`Layer has databaseId: ${layer.databaseId}`);
            }
            layerName = layer.title || String(layer.id);
          }
          
          // Get attributes from graphic
          const attributes = graphic.attributes || {};
          let fullAttributes = attributes;
          
          // Support for multi-tenant attribute identification
          if (layer && layer.databaseId) {
            console.log(`Processing layer with databaseId ${layer.databaseId}`);
          }
          
          // If this is a feature layer, query to get full attributes
          if (layer && layer.queryFeatures && attributes.OBJECTID) {
            try {
              const query = {
                objectIds: [attributes.OBJECTID],
                outFields: ['*'],
                returnGeometry: false
              };
              
              const featureSet = await layer.queryFeatures(query);
              if (featureSet && featureSet.features && featureSet.features.length > 0) {
                fullAttributes = featureSet.features[0].attributes;
              }
            } catch (queryError) {
              console.warn('[FeatureIdentifyWidget] Error querying full attributes:', queryError);
              // Continue with the original attributes
            }
          }
          
          // Include databaseId in the result if available (for multi-tenant support)
          return {
            layerId: layer ? layer.id : null,
            databaseId: layer && layer.databaseId ? layer.databaseId : null,
            layerName,
            attributes: formatAttributes(fullAttributes),
            geometry: graphic.geometry
          };
        })
      );
      
      // Filter out null results
      popupContent.value = processedResults.filter(result => result !== null);
      
      if (popupContent.value.length > 0) {
        popupTitle.value = `要素属性信息 (${popupContent.value.length} 个要素)`;
        // Ensure popup is visible when we have content
        attributePopupVisible.value = true;
      } else {
        popupTitle.value = '要素属性信息';
        ElMessage.info('点击位置未找到要素');
        attributePopupVisible.value = false;
      }
    } else {
      console.log('[FeatureIdentifyWidget] No features found at click location');
      ElMessage.info('点击位置未找到要素');
      attributePopupVisible.value = false;
    }
  } catch (error) {
    const err = error as any;
    console.error('[FeatureIdentifyWidget] Error processing map click:', err);
    ElMessage.error('获取要素属性信息失败: ' + (err?.message || '未知错误'));
    attributePopupVisible.value = false;
  } finally {
    loading.value = false;
  }
};

// Watch for changes to mapReady
watch(() => props.mapReady, (newValue) => {
  if (!newValue && identifyActive.value) {
    // If map becomes not ready, deactivate identify
    identifyActive.value = false;
    deactivateIdentify();
  }
});

// Clean up when component is unmounted
onUnmounted(() => {
  deactivateIdentify();
});
</script>

<style>
/* Use a global style to define the cursor variable */
:root {
  --identify-cursor: default;
}

/* Apply the cursor style to elements with the data attribute */
[data-identify-cursor='active'] {
  cursor: var(--identify-cursor) !important;
}
</style>

<style scoped>
.feature-identify-widget {
  width: 100%;
}

.identify-controls {
  padding: 10px 0;
}

.identify-help-text {
  margin-top: 8px;
  font-size: 12px;
  color: #909399;
}

.loading-container {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 20px;
}

.no-attributes {
  text-align: center;
  padding: 20px;
  color: #909399;
}
</style>
