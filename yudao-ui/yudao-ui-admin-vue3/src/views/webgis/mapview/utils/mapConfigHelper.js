/**
 * Map Configuration Helper
 * 
 * This utility provides improved map configuration handling with proper
 * refresh functionality to ensure new settings appear in the side panel.
 */

import * as MapApi from '@/api/webgis/map';
import { ElMessage, ElMessageBox } from 'element-plus';

/**
 * Creates a function to save map configuration and refresh the list
 * 
 * @param {Object} options Object containing necessary dependencies
 * @param {Object} options.mapView The ArcGIS MapView instance
 * @param {Object} options.map The ArcGIS Map instance
 * @param {Object} options.sidePanelOpen Vue ref controlling the side panel visibility
 * @param {Object} options.mapConfigRef Vue ref to the MapConfig component (if available)
 * @param {Function} options.emitter Event emitter for component communication (if available)
 * @param {string} options.namespace Logging namespace (default: 'webgis')
 * @returns {Function} The quick save function
 */
export function createQuickSaveMapFunction({ 
  mapView, 
  map, 
  sidePanelOpen, 
  mapConfigRef = null,
  emitter = null,
  namespace = 'webgis' 
}) {
  return () => {
    if (!mapView) {
      ElMessage.warning('地图尚未准备好');
      return;
    }
    
    // Support multi-tenancy by getting tenant ID
    const tenantId = localStorage.getItem('tenantId') || '1';
    console.log(`[${namespace}] Quick saving map configuration for tenant ${tenantId}`);
    
    ElMessageBox.prompt('请输入地图配置名称', '保存当前视图', {
      confirmButtonText: '保存',
      cancelButtonText: '取消',
      inputPattern: /^.+$/,
      inputErrorMessage: '配置名称不能为空'
    }).then(({ value }) => {
      const center = mapView.center;
      
      const newConfig = {
        name: value,
        centerLongitude: center.longitude,
        centerLatitude: center.latitude,
        zoomLevel: mapView.zoom,
        basemapType: map.basemap.id,
        enabled: true
      };
      
      // Correctly use the MapApi module to make the API call
      MapApi.createMapSetting(newConfig).then((response) => {
        console.log(`[${namespace}] Map setting saved successfully:`, response);
        ElMessage.success('地图配置已保存');
        
        // Multiple approaches to refresh the MapConfig component
        
        // Approach 1: Open side panel
        if (sidePanelOpen && typeof sidePanelOpen.value !== 'undefined') {
          sidePanelOpen.value = true;
        }
        
        // Approach 2: If we have access to the MapConfig component ref, call its refresh method
        if (mapConfigRef && mapConfigRef.value && typeof mapConfigRef.value.refreshMapSettings === 'function') {
          console.log(`[${namespace}] Refreshing map settings via component ref`);
          mapConfigRef.value.refreshMapSettings();
        }
        
        // Approach 3: If we have an event emitter, emit a refresh event
        if (emitter && typeof emitter.emit === 'function') {
          console.log(`[${namespace}] Emitting map-settings-updated event`);
          emitter.emit('map-settings-updated');
        }
        
        // Approach 4: Trigger a custom event that the MapConfig component can listen for
        window.dispatchEvent(new CustomEvent('map-settings-updated', {
          detail: { timestamp: new Date().getTime() }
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
 * Creates a function to modify the MapConfig component to listen for updates
 * This should be called inside the MapConfig component
 * 
 * @param {Function} refreshFunction The function to call when map settings are updated
 * @returns {Function} A cleanup function to remove the event listener
 */
export function setupMapConfigRefresh(refreshFunction) {
  const handleMapSettingsUpdated = () => {
    console.log('[MapConfig] Received map-settings-updated event, refreshing');
    if (typeof refreshFunction === 'function') {
      refreshFunction();
    }
  };
  
  // Add event listener
  window.addEventListener('map-settings-updated', handleMapSettingsUpdated);
  
  // Return cleanup function
  return () => {
    window.removeEventListener('map-settings-updated', handleMapSettingsUpdated);
  };
}
