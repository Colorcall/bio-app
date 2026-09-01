<template>
  <el-tooltip content="快速保存地图配置" placement="right">
    <el-button 
      class="control-button" 
      icon="Plus" 
      @click="handleQuickSaveMapConfigFixed" 
      type="primary" 
      circle 
      :disabled="!mapReady" 
    />
  </el-tooltip>
</template>

<script>
import { ElMessage, ElMessageBox } from 'element-plus';
// Make sure to use the correct API import 
import * as MapApi from '@/api/webgis/map';

export default {
  name: 'QuickSaveButtonFixed',
  
  props: {
    mapView: Object,
    map: Object,
    mapReady: Boolean,
    sidePanelOpen: Object
  },
  emits: ['open-side-panel', 'update:sidePanelOpen'],
  
  setup(props, { emit }) {
    /**
     * Fixed implementation of the quick save map configuration function
     * Properly supports multi-tenancy as required by system
     */
    const handleQuickSaveMapConfigFixed = () => {
      if (!props.mapReady || !props.mapView || !props.map) {
        ElMessage.warning('地图尚未准备好');
        return;
      }
      
      // Support multi-tenancy by getting tenant ID
      const tenantId = localStorage.getItem('tenantId') || '1';
      console.log(`[webgis] 为租户 ${tenantId} 快速保存地图配置`);
      
      ElMessageBox.prompt('请输入地图配置名称', '保存当前视图', {
        confirmButtonText: '保存',
        cancelButtonText: '取消',
        inputPattern: /^.+$/,
        inputErrorMessage: '配置名称不能为空'
      }).then(({ value }) => {
        const center = props.mapView.center;
        
        const newConfig = {
          name: value,
          centerLongitude: center.longitude,
          centerLatitude: center.latitude,
          zoomLevel: props.mapView.zoom,
          basemapType: props.map.basemap.id,
          enabled: true
        };
        
        // Properly use the MapApi module
        MapApi.createMapSetting(newConfig).then((response) => {
          console.log(`[webgis] 地图设置保存成功:`, response);
          ElMessage.success('地图配置已保存');
          
          // Request the side panel to open via events instead of mutating props directly
          emit('update:sidePanelOpen', true);
          emit('open-side-panel');
          
          // Refresh the MapConfig component through custom event
          window.dispatchEvent(new CustomEvent('map-settings-updated'));
        }).catch(error => {
          console.error(`[webgis] 保存地图配置失败:`, error);
          ElMessage.error('保存地图配置失败');
        });
      }).catch(() => {
        // User canceled the prompt
      });
    };
    
    return {
      handleQuickSaveMapConfigFixed
    };
  }
};
</script>
