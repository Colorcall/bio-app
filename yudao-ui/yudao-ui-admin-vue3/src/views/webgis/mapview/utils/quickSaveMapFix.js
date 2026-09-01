/**
 * Quick Save Map Configuration Fix
 * 
 * This utility provides a fixed implementation of the map configuration quick save
 * functionality to ensure proper API usage with the correct module imports.
 */

import * as MapApi from '@/api/webgis/map';
import { ElMessage, ElMessageBox } from 'element-plus';

/**
 * Creates a fixed quick save map configuration function
 * 
 * @param {Object} options Object containing necessary dependencies
 * @param {Object} options.mapView The ArcGIS MapView instance
 * @param {Object} options.map The ArcGIS Map instance
 * @param {Object} options.sidePanelOpen Vue ref controlling the side panel
 * @param {string} options.namespace Logging namespace (default: 'webgis')
 * @returns {Function} The fixed quick save function
 */
export function createQuickSaveMapFunction({ mapView, map, sidePanelOpen, namespace = 'webgis' }) {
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
        // Refresh the MapConfig component by triggering sidebar toggle
        if (sidePanelOpen && typeof sidePanelOpen.value !== 'undefined') {
          sidePanelOpen.value = true;
        }
      }).catch(error => {
        console.error(`[${namespace}] Failed to save map configuration:`, error);
        ElMessage.error('保存地图配置失败');
      });
    }).catch(() => {
      // User canceled the prompt
    });
  };
}
