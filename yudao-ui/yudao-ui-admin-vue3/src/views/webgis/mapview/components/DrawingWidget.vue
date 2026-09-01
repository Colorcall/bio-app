<script setup lang="ts">
import { ref, onUnmounted } from 'vue';
import { Edit } from '@element-plus/icons-vue';
import { ElMessage } from 'element-plus';

interface MapModule {
  map: __esri.Map;
  mapView: __esri.MapView;
  mapReady: boolean;
  clearMeasurementWidgets: () => void;
  loadModulePromise: (modules: string[]) => Promise<any[]>;
  setActiveWidget: (widget: any) => void;
}

const props = defineProps<{
  map: __esri.Map;
  mapView: __esri.MapView;
  mapReady: boolean;
  clearMeasurementWidgets: () => void;
  loadModulePromise: (modules: string[]) => Promise<any[]>;
  setActiveWidget: (widget: any) => void;
}>();

const isDrawing = ref<boolean>(false);
let graphicsLayer: any = null;
let sketchWidget: any = null;
// Track pending timers so we can clear them on unmount
const timers = ref<number[]>([]);

// Function to start the drawing tool
const startDrawing = async () => {
  try {
    // Check if map and view are ready
    if (!props.map || !props.mapView || !props.mapReady) {
      ElMessage.info('地图正在加载，请稍候再试');
      return;
    }
    
    console.log('[webgis] Starting draw tool...');
    
    // Make sure we clean up any existing measurement widgets
    props.clearMeasurementWidgets();
    
    // Get tenant ID for multi-tenancy support
    const tenantId = localStorage.getItem('tenantId') || '1';
    console.log(`[webgis] Initializing draw tool for tenant ${tenantId}`);
    
    // Use the existing loadModulePromise function to load modules
    console.log('[webgis] Loading Sketch and GraphicsLayer modules...');
    
    try {
      // Load the required modules
      const [SketchClass, GraphicsLayerClass] = await props.loadModulePromise([
        'esri/widgets/Sketch',
        'esri/layers/GraphicsLayer'
      ]);
      
      // Verify modules loaded successfully
      if (!SketchClass || !GraphicsLayerClass) {
        throw new Error('Failed to load one or more required modules');
      }
      
      console.log('[webgis] Successfully loaded modules');
      
      // Create a graphics layer specifically for this tenant
      const layerId = `drawing-layer-tenant-${tenantId}`;
      console.log(`[webgis] Setting up graphics layer with ID: ${layerId}`);
      
      // First try to find an existing layer
      graphicsLayer = props.map.findLayerById(layerId);
      
      if (graphicsLayer) {
        // Use existing layer
        console.log(`[webgis] Using existing graphics layer with ID: ${layerId}`);
      } else {
        // Create new graphics layer
        try {
          graphicsLayer = new GraphicsLayerClass({
            id: layerId,
            title: '绘图图层 (' + tenantId + ')',
            listMode: 'show'
          });
          
          // Add to map
          props.map.add(graphicsLayer);
          console.log('[webgis] Created and added new graphics layer to map');
        } catch (layerError) {
          console.error('[webgis] Error creating graphics layer:', layerError);
          ElMessage.error('创建绘图图层失败');
          return; // Exit if layer creation fails
        }
      }
      
      // Create sketch widget with enhanced error handling
      console.log('[webgis] Creating sketch widget...');
      
      try {
        // Create the sketch widget with appropriate settings
        sketchWidget = new SketchClass({
          view: props.mapView,
          layer: graphicsLayer,
          creationMode: 'single',
          defaultCreateOptions: { hasZ: false },
          defaultUpdateOptions: {
            tool: 'reshape',
            enableRotation: true,
            enableScaling: true
          },
          visibleElements: {
            createTools: {
              point: true,
              polyline: true,
              polygon: true,
              rectangle: true,
              circle: true
            },
            selectionTools: {
              'lasso-selection': true,
              'rectangle-selection': true
            },
            settingsMenu: true,
            undoRedoMenu: true
          }
        });
        
        // Verify widget was created
        if (!sketchWidget) {
          throw new Error('Failed to create sketch widget instance');
        }
        
        console.log('[webgis] Sketch widget created successfully');
      } catch (widgetError) {
        console.error('[webgis] Error creating sketch widget:', widgetError);
        ElMessage.error('创建绘图控件失败');
        return; // Exit if widget creation fails
      }

      // Add the widget to the view
      console.log('[webgis] Adding sketch widget to view UI...');
      props.mapView.ui.add(sketchWidget, 'top-left');
      props.setActiveWidget(sketchWidget);
      isDrawing.value = true;
      
      // Apply visibility fix to ensure widget is visible
      const timer = setTimeout(applySketchWidgetVisibilityFix, 100);
      timers.value.push(timer);
      
      // Add event listeners for sketch actions
      sketchWidget.on('create', (event) => {
        if (event.state === 'complete') {
          // Add tenant ID to the graphic attributes for multi-tenancy support
          if (event.graphic && !event.graphic.attributes) {
            event.graphic.attributes = {};
          }
          if (event.graphic && event.graphic.attributes) {
            event.graphic.attributes.tenantId = tenantId;
            event.graphic.attributes.createdAt = new Date().toISOString();
          }
          console.log(`[webgis] Created new graphic for tenant ${tenantId}`);
          ElMessage.success('绘图完成');
        }
      });
      
      sketchWidget.on('update', (event) => {
        if (event.state === 'complete') {
          console.log('[webgis] Updated graphic');
        }
      });
      
      sketchWidget.on('delete', (event) => {
        console.log('[webgis] Deleted graphics:', event.graphics?.length || 0);
      });
      
      console.log(`[webgis] Drawing tool successfully activated for tenant ${tenantId}`);
      ElMessage.success('绘图工具已激活，请在地图上绘制');
      
    } catch (moduleError) {
      console.error('[webgis] Failed to load modules:', moduleError);
      ElMessage.error('加载绘图模块失败，请刷新页面重试');
      return; // Exit early if modules failed to load
    }
  } catch (error) {
    console.error('[webgis] Error starting sketch widget:', error);
    ElMessage.error('启动绘图工具时出错，请稍后再试');
  }
};

// Helper function to ensure sketch widget is visible
const applySketchWidgetVisibilityFix = () => {
  try {
    // Find sketch widget containers
    const sketchElements = document.querySelectorAll('.esri-sketch.esri-widget');
    console.log(`[webgis] Found ${sketchElements.length} sketch elements to fix visibility`);
    
    sketchElements.forEach((element, index) => {
      if (element instanceof HTMLElement) {
        // Apply visibility fixes
        element.style.display = 'flex';
        element.style.visibility = 'visible';
        element.style.opacity = '1';
        element.style.zIndex = '1000';
        element.style.position = 'relative';
        element.style.pointerEvents = 'auto';
        
        // Add close button if it doesn't already exist
        if (!element.querySelector('.sketch-close-button')) {
          const closeButton = document.createElement('button');
          closeButton.className = 'sketch-close-button';
          closeButton.innerHTML = 'X';
          closeButton.title = '关闭绘图工具';
          closeButton.setAttribute('aria-label', '关闭绘图工具');
          
          closeButton.onclick = (e) => {
            e.preventDefault();
            e.stopPropagation();
            closeDrawingTool();
          };
          
          // Create a container for better positioning
          const container = document.createElement('div');
          container.className = 'sketch-close-button-container';
          container.appendChild(closeButton);
          
          element.appendChild(container);
        }
      }
    });
  } catch (error) {
    console.error('[webgis] Error applying sketch widget visibility fix:', error);
  }
};

// Function to close drawing tool
const closeDrawingTool = () => {
  try {
    console.log('[webgis] Closing drawing tool...');
    
    // Remove the sketch widget from UI if it exists
    if (sketchWidget && props.mapView) {
      props.mapView.ui.remove(sketchWidget);
      
      // Reset active widget tracking
      props.setActiveWidget(null);
      
      // Clear the reference
      sketchWidget = null;
      
      // Update drawing state
      isDrawing.value = false;
      
      console.log('[webgis] Drawing tool closed successfully');
      ElMessage.success('绘图工具已关闭');
    } else {
      console.warn('[webgis] Attempted to close drawing tool but widget not found');
      isDrawing.value = false;
    }
  } catch (error) {
    console.error('[webgis] Error closing drawing tool:', error);
    ElMessage.error('关闭绘图工具时出错');
    isDrawing.value = false;
  }
};

// Expose methods to parent component
defineExpose({ 
  startDrawing,
  closeDrawingTool,
  isDrawing
});

// Cleanup when component is destroyed
onUnmounted(() => {
  // Clear any pending timers
  timers.value.forEach(timer => clearTimeout(timer));
  
  // Close drawing tool if still active
  if (isDrawing.value) {
    closeDrawingTool();
  }
  
  console.log('[webgis] DrawingWidget component unmounted and cleaned up');
});
</script>

<template>
  <div class="button-container">
    <el-tooltip content="绘图工具" placement="right">
      <el-button
        class="control-button"
        type="primary"
        circle
        :disabled="!mapReady"
        :class="{ 'tool-active': isDrawing }"
        @click="startDrawing"
      >
        <el-icon><Edit /></el-icon>
      </el-button>
    </el-tooltip>
  </div>
</template>

<style scoped>
/* Using the exact same styles as in the parent component */
.button-container {
  margin-bottom: 5px;
  width: 40px !important;
  height: 40px !important;
  display: flex;
  justify-content: center;
  align-items: center;
}

.control-button {
  font-size: 16px !important;
  width: 40px !important;
  height: 40px !important;
  min-width: 40px !important;
  min-height: 40px !important;
  max-width: 40px !important;
  max-height: 40px !important;
  padding: 0 !important;
  margin: 0 !important;
  border-radius: 50% !important;
  display: flex !important;
  justify-content: center !important;
  align-items: center !important;
  box-sizing: border-box !important;
}

.control-button :deep(.el-icon) {
  font-size: 16px !important;
  width: 16px !important;
  height: 16px !important;
  line-height: 1 !important;
  margin: 0 !important;
}

.control-button :deep(.el-icon svg) {
  width: 16px !important;
  height: 16px !important;
  margin: 0 !important;
}

.tool-active {
  background-color: #409eff;
  color: white;
  border-color: #409eff;
  box-shadow: 0 0 10px rgba(64, 158, 255, 0.5);
}

/* Additional styles for sketch widget close button */
:deep(.sketch-close-button-container) {
  position: absolute;
  top: 5px;
  right: 5px;
  z-index: 10;
}

:deep(.sketch-close-button) {
  background-color: #f56c6c;
  border: none;
  color: white;
  width: 20px;
  height: 20px;
  border-radius: 50%;
  font-size: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  opacity: 0.8;
}

:deep(.sketch-close-button:hover) {
  opacity: 1;
}
</style>
