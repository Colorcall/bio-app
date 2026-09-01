<script setup lang="ts">
import { ref } from 'vue';
import { ScaleToOriginal, FullScreen } from '@element-plus/icons-vue';
const props = defineProps<{
  map: any,
  mapView: any,
  mapReady: any,
  clearMeasurementWidgets: Function,
  loadModulePromise: Function,
  translateAllWidgets: Function,
  startUiTranslationTimer: Function,
  elMessage: any,
  setActiveWidget: Function,
  setIsMeasuringDistance: Function,
  setIsMeasuringArea: Function
}>();

const mode = ref<'distance' | 'area'>('distance');

const startMeasure = async () => {
  try {
    if (!props.mapReady) {
      props.elMessage.info('地图正在加载，请稍候再试');
      return;
    }
    props.clearMeasurementWidgets();
    
    // Check if we are in ArcGIS mode (mapView has ui property)
    const isArcGIS = props.mapView && props.mapView.ui;
    
    if (!isArcGIS) {
      // Leaflet mode: Just set the state
      if (mode.value === 'distance') {
        if (typeof props.setIsMeasuringDistance === 'function') props.setIsMeasuringDistance(true);
        if (typeof props.setIsMeasuringArea === 'function') props.setIsMeasuringArea(false);
        props.elMessage.success('请在地图上选择两点测量距离');
      } else {
        if (typeof props.setIsMeasuringDistance === 'function') props.setIsMeasuringDistance(false);
        if (typeof props.setIsMeasuringArea === 'function') props.setIsMeasuringArea(true);
        props.elMessage.success('请在地图上绘制多边形测量面积');
      }
      return;
    }

    if (mode.value === 'distance') {
      // Distance Measurement
      if (!window.esriModules || !window.esriModules.DistanceMeasurement2D) {
        try {
          const modules = await props.loadModulePromise(['esri/widgets/DistanceMeasurement2D']) as any[];
          if (!window.esriModules) window.esriModules = {} as any;
          window.esriModules.DistanceMeasurement2D = modules[0];
        } catch (error) {
          console.error('[webgis] Failed to load DistanceMeasurement2D module:', error);
          props.elMessage.error('无法加载距离测量工具，请刷新页面后重试');
          return;
        }
      }
      const DistanceMeasurement2D = window.esriModules!.DistanceMeasurement2D;
      const distanceMeasurement = new DistanceMeasurement2D({
        view: props.mapView,
        unit: 'kilometers'
      });
      const distanceObserver = new MutationObserver(() => {
        const translations = [
          { en: 'Distance', zh: '距离' },
          { en: 'New measurement', zh: '新测量' },
          { en: 'Unit', zh: '单位' },
          { en: 'Kilometers', zh: '公里' },
          { en: 'Meters', zh: '米' },
          { en: 'Miles', zh: '英里' },
          { en: 'Feet', zh: '英尺' },
          { en: 'Yards', zh: '码' },
          { en: 'Start to measure by clicking in the map to place your first point', zh: '点击地图放置第一个点开始测量' },
          { en: 'Double-click to complete measurement', zh: '双击完成测量' },
          { en: 'Click to continue measurement', zh: '点击继续测量' },
          { en: 'Find address or place', zh: '搜索地址或地点' },
          { en: 'There are currently no items to display', zh: '当前没有要显示的内容' }
        ];
        const measurementContainer = document.querySelector('.esri-distance-measurement-2d');
        if (!measurementContainer) return;
        Array.from(measurementContainer.querySelectorAll('*')).forEach(element => {
          if (element.childNodes && element.childNodes.length > 0) {
            for (const node of Array.from(element.childNodes)) {
              if (node.nodeType === Node.TEXT_NODE && node.textContent) {
                for (const translation of translations) {
                  if (node.textContent.includes(translation.en)) {
                    node.textContent = node.textContent.replace(
                      new RegExp(translation.en, 'gi'),
                      translation.zh
                    );
                  }
                }
              }
            }
          }
          if (element.tagName === 'OPTION' && element.textContent) {
            for (const translation of translations) {
              if (element.textContent.includes(translation.en)) {
                element.textContent = element.textContent.replace(
                  new RegExp(translation.en, 'gi'),
                  translation.zh
                );
              }
            }
          }
        });
      });
      setTimeout(() => {
        const containers = [
          document.querySelector('.esri-ui-top-right'),
          document.querySelector('.esri-search'),
          document.querySelector('.esri-view-root'),
          document.querySelector('.esri-ui')
        ];
        containers.forEach(container => {
          if (container) {
            distanceObserver.observe(container, {
              childList: true,
              subtree: true,
              characterData: true,
              attributes: true
            });
            console.log(`[webgis] Distance measurement localization observer started for ${container.className}`);
          }
        });
        props.translateAllWidgets();
      }, 200);
      // props.mapView.__distanceObserver = distanceObserver;
// Store observer locally if needed, or emit event to parent if you need cleanup.
      props.mapView.ui.add(distanceMeasurement, 'top-right');
      distanceMeasurement.viewModel.start();
      props.setActiveWidget(distanceMeasurement);
      
      // Safe state setting with error handling
      try {
        if (typeof props.setIsMeasuringDistance === 'function') {
          props.setIsMeasuringDistance(true);
        }
        if (typeof props.setIsMeasuringArea === 'function') {
          props.setIsMeasuringArea(false);
        }
      } catch (stateError) {
        console.warn('[webgis] Error setting measurement state:', stateError);
      }
      
      props.elMessage.success('请在地图上选择两点测量距离');
      props.startUiTranslationTimer();
    } else {
      // Area Measurement
      if (!window.esriModules || !window.esriModules.AreaMeasurement2D) {
        try {
          const modules = await props.loadModulePromise(['esri/widgets/AreaMeasurement2D']) as any[];
          if (!window.esriModules) window.esriModules = {} as any;
          window.esriModules.AreaMeasurement2D = modules[0];
        } catch (error) {
          console.error('[webgis] Failed to load AreaMeasurement2D module:', error);
          props.elMessage.error('无法加载面积测量工具，请刷新页面后重试');
          return;
        }
      }
      const AreaMeasurement2D = window.esriModules!.AreaMeasurement2D;
      const areaMeasurement = new AreaMeasurement2D({
        view: props.mapView,
        unit: 'square-kilometers'
      });
      const areaObserver = new MutationObserver(() => {
        const translations = [
          { en: 'Area', zh: '面积' },
          { en: 'Perimeter', zh: '周长' },
          { en: 'New measurement', zh: '新测量' },
          { en: 'Unit', zh: '单位' },
          { en: 'Square kilometers', zh: '平方公里' },
          { en: 'Square meters', zh: '平方米' },
          { en: 'Square miles', zh: '平方英里' },
          { en: 'Acres', zh: '英亩' },
          { en: 'Hectares', zh: '公顷' },
          { en: 'Kilometers', zh: '公里' },
          { en: 'Meters', zh: '米' },
          { en: 'Miles', zh: '英里' },
          { en: 'Feet', zh: '英尺' },
          { en: 'Yards', zh: '码' },
          { en: 'Start to measure by clicking in the map to place your first point', zh: '点击地图放置第一个点开始测量' },
          { en: 'Double-click to complete measurement', zh: '双击完成测量' },
          { en: 'Click to continue measurement', zh: '点击继续测量' },
          { en: 'Find address or place', zh: '搜索地址或地点' },
          { en: 'There are currently no items to display', zh: '当前没有要显示的内容' }
        ];
        const measurementContainer = document.querySelector('.esri-area-measurement-2d');
        if (!measurementContainer) return;
        Array.from(measurementContainer.querySelectorAll('*')).forEach(element => {
          if (element.childNodes && element.childNodes.length > 0) {
            for (const node of Array.from(element.childNodes)) {
              if (node.nodeType === Node.TEXT_NODE && node.textContent) {
                for (const translation of translations) {
                  if (node.textContent.includes(translation.en)) {
                    node.textContent = node.textContent.replace(
                      new RegExp(translation.en, 'gi'),
                      translation.zh
                    );
                  }
                }
              }
            }
          }
          if (element.tagName === 'OPTION' && element.textContent) {
            for (const translation of translations) {
              if (element.textContent.includes(translation.en)) {
                element.textContent = element.textContent.replace(
                  new RegExp(translation.en, 'gi'),
                  translation.zh
                );
              }
            }
          }
        });
      });
      setTimeout(() => {
        const containers = [
          document.querySelector('.esri-ui-top-right'),
          document.querySelector('.esri-search'),
          document.querySelector('.esri-view-root'),
          document.querySelector('.esri-ui')
        ];
        containers.forEach(container => {
          if (container) {
            areaObserver.observe(container, {
              childList: true,
              subtree: true,
              characterData: true,
              attributes: true
            });
            console.log(`[webgis] Area measurement localization observer started for ${container.className}`);
          }
        });
        props.translateAllWidgets();
      }, 200);
      // props.mapView.__areaObserver = areaObserver;
// Store observer locally if needed, or emit event to parent if you need cleanup.
      props.mapView.ui.add(areaMeasurement, 'top-right');
      areaMeasurement.viewModel.start();
      props.setActiveWidget(areaMeasurement);
      
      // Safe state setting with error handling
      try {
        if (typeof props.setIsMeasuringDistance === 'function') {
          props.setIsMeasuringDistance(false);
        }
        if (typeof props.setIsMeasuringArea === 'function') {
          props.setIsMeasuringArea(true);
        }
      } catch (stateError) {
        console.warn('[webgis] Error setting measurement state:', stateError);
      }
      
      props.elMessage.success('请在地图上绘制多边形测量面积');
      props.startUiTranslationTimer();
    }
  } catch (error) {
    console.error('[webgis] Error starting measurement:', error);
    props.elMessage.error('启动测量工具时出错');
  }
};

defineExpose({ startMeasure });
</script>

<template>
  <div class="control-group">
  <div class="button-container">
    <el-tooltip content="距离测量" placement="right">
      <el-button
        class="control-button"
        type="primary"
        circle
        :disabled="!mapReady"
        @click="mode = 'distance'; startMeasure()"
      >
        <el-icon><ScaleToOriginal /></el-icon>
      </el-button>
    </el-tooltip>
  </div>
  <div class="button-container">
    <el-tooltip content="面积测量" placement="right">
      <el-button
        class="control-button"
        type="primary"
        circle
        :disabled="!mapReady"
        @click="mode = 'area'; startMeasure()"
      >
        <el-icon><FullScreen /></el-icon>
      </el-button>
    </el-tooltip>
  </div>
</div>
</template>

<style scoped>
/* Using the exact same styles as in the parent component */
.control-group {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
}

.button-container {
  margin-bottom: 10px;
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
</style>

