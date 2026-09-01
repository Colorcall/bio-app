/**
 * Quick Save Map Configuration Implementation
 * 
 * This file provides a complete implementation for the quick save map functionality
 * with proper side panel refresh and multi-tenancy support.
 */

import * as MapApi from '@/api/webgis/map';
import { ElMessage, ElMessageBox } from 'element-plus';

/**
 * Creates a complete quick save map implementation 
 * 
 * @param {Object} options Object containing necessary dependencies
 * @param {Object} options.mapView ArcGIS MapView instance
 * @param {Object} options.map ArcGIS Map instance
 * @param {Object} options.sidePanelOpen Vue ref for side panel visibility
 * @param {Object} options.mapConfigRef Vue ref to MapConfig component
 * @param {string} options.namespace Logging namespace
 * @returns {Function} The quick save function
 */
export function createQuickSaveImplementation({
  mapView,
  map,
  sidePanelOpen,
  mapConfigRef,
  namespace = 'webgis'
}) {
  return () => {
    // Check if map is ready
    if (!mapView || !map) {
      ElMessage.warning('地图尚未准备好');
      return;
    }
    
    // Support multi-tenancy by getting tenant ID
    const tenantId = localStorage.getItem('tenantId') || '1';
    console.log(`[${namespace}] Quick saving map configuration for tenant ${tenantId}`);
    
    // Prompt for map configuration name
    ElMessageBox.prompt('请输入地图配置名称', '保存当前视图', {
      confirmButtonText: '保存',
      cancelButtonText: '取消',
      inputPattern: /^.+$/,
      inputErrorMessage: '配置名称不能为空'
    }).then(({ value }) => {
      // Get current map center, zoom and basemap
      const center = mapView.center;
      
      // Create configuration object
      const newConfig = {
        name: value,
        centerLongitude: center.longitude,
        centerLatitude: center.latitude,
        zoomLevel: mapView.zoom,
        basemapType: map.basemap.id,
        enabled: true
      };
      
      // Use the MapApi to save the configuration
      MapApi.createMapSetting(newConfig).then((response) => {
        console.log(`[${namespace}] Map setting saved successfully:`, response);
        
        // Show success message
        ElMessage({
          message: '地图配置已保存。可在右侧地图设置面板中查看和应用。',
          type: 'success',
          duration: 5000
        });
        
        // Method 1: Open side panel to show the new configuration
        if (sidePanelOpen && typeof sidePanelOpen.value !== 'undefined') {
          sidePanelOpen.value = true;
        }
        
        // Method 2: Directly refresh the MapConfig component if available
        if (mapConfigRef && mapConfigRef.value && typeof mapConfigRef.value.refreshMapSettings === 'function') {
          console.log(`[${namespace}] Refreshing map settings via component ref`);
          mapConfigRef.value.refreshMapSettings();
        }
        
        // Method 3: Dispatch custom event for components to listen to
        window.dispatchEvent(new CustomEvent('map-settings-updated', {
          detail: { 
            timestamp: new Date().getTime(),
            tenantId: tenantId 
          }
        }));
        
      }).catch(error => {
        console.error(`[${namespace}] Failed to save map configuration:`, error);
        ElMessage.error('保存地图配置失败');
      });
    }).catch(() => {
      // User canceled the prompt
    });
  };
}

/**
 * Apply this implementation to an existing component
 * 
 * @param {Object} component The Vue component instance
 * @returns {Object} The enhanced component with fixed quick save functionality
 */
export function applyQuickSaveImplementation(component) {
  // Create the fixed implementation
  const quickSaveMap = createQuickSaveImplementation({
    mapView: component.mapView,
    map: component.map,
    sidePanelOpen: component.sidePanelOpen,
    mapConfigRef: component.mapConfigRef,
    namespace: component.namespace || 'webgis'
  });
  
  // Replace the existing function
  component.handleQuickSaveMapConfig = quickSaveMap;
  
  // Return the enhanced component
  return component;
}
