<template>
  <el-tooltip content="快速保存地图配置" placement="right">
    <el-button 
      class="control-button" 
      icon="Plus" 
      @click="handleQuickSave" 
      type="primary" 
      circle 
      :disabled="!mapReady" 
    />
  </el-tooltip>
</template>

<script>
import { defineProps } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import * as MapApi from '@/api/webgis/map';

export default {
  name: 'QuickSaveButton',
  
  props: {
    mapView: Object,
    map: Object,
    mapReady: Boolean,
    mapConfigRef: Object
  },
  
  setup(props) {
    /**
     * Handle quick save map configuration
     * Fully supports multi-tenancy by retrieving current tenant ID
     */
    const handleQuickSave = () => {
      if (!props.mapReady || !props.mapView || !props.map) {
        ElMessage.warning('地图尚未准备好');
        return;
      }
      
      // Support multi-tenancy by getting tenant ID
      const tenantId = localStorage.getItem('tenantId') || '1';
      console.log(`[WebGIS] Quick saving map configuration for tenant ${tenantId}`);
      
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
        
        // Use MapApi with proper module reference
        MapApi.createMapSetting(newConfig).then((response) => {
          console.log(`[WebGIS] Map setting saved successfully:`, response);
          
          // Show success message with guidance
          ElMessage({
            message: '地图配置已保存。可在右侧地图设置面板中查看和应用。',
            type: 'success',
            duration: 5000
          });
          
          // Refresh MapConfig component if reference is available
          if (props.mapConfigRef && props.mapConfigRef.refreshMapSettings) {
            props.mapConfigRef.refreshMapSettings();
          }
          
          // Dispatch event for any components listening
          window.dispatchEvent(new CustomEvent('map-settings-updated', { 
            detail: { timestamp: new Date().getTime(), tenantId }
          }));
          
        }).catch(error => {
          console.error(`[WebGIS] Failed to save map configuration:`, error);
          ElMessage.error('保存地图配置失败');
        });
      }).catch(() => {
        // User canceled the prompt
      });
    };
    
    return {
      handleQuickSave
    };
  }
};
</script>

<style scoped>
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

/* Handle Element Plus icon attribute */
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

/* Handle direct icon attribute styling */
.control-button :deep(i) {
  font-size: 16px !important;
}
</style>
