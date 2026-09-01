<template>
  <!-- 只需复制此按钮替换原有的快速保存按钮 -->
  <el-tooltip content="快速保存地图配置" placement="right">
    <el-button 
      class="control-button" 
      icon="Plus" 
      @click="saveMapConfig" 
      type="primary" 
      circle 
      :disabled="!mapReady" 
    />
  </el-tooltip>
</template>

<script>
// 注意：确保导入正确的API路径
import * as MapApi from '@/api/webgis/map';
import { ElMessage, ElMessageBox } from 'element-plus';

export default {
  name: 'QuickSavePatch',
  
  props: {
    mapView: {
      type: Object,
      required: true
    },
    map: {
      type: Object,
      required: true
    },
    mapReady: {
      type: Boolean,
      default: false
    }
  },
  
  emits: ['config-saved'],
  
  setup(props, { emit }) {
    // 修复后的保存地图配置方法 - 支持多租户架构
    const saveMapConfig = () => {
      if (!props.mapReady || !props.mapView || !props.map) {
        ElMessage.warning('地图尚未准备好');
        return;
      }
      
      // 获取当前租户ID（多租户支持）
      const tenantId = localStorage.getItem('tenantId') || '1';
      console.log(`[WebGIS] 为租户 ${tenantId} 保存地图配置`);
      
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
        
        // 正确使用MapApi模块
        MapApi.createMapSetting(newConfig).then((response) => {
          console.log(`[WebGIS] 地图配置保存成功:`, response);
          
          // 显示成功消息
          ElMessage.success('地图配置已保存，请打开侧面板查看');
          
          // 发出事件通知父组件配置已保存
          emit('config-saved', response);
          
          // 触发自定义事件用于更新其他组件
          window.dispatchEvent(new CustomEvent('map-config-saved', {
            detail: { config: response, timestamp: new Date().getTime() }
          }));
        }).catch(error => {
          console.error(`[WebGIS] 保存地图配置失败:`, error);
          ElMessage.error('保存地图配置失败');
        });
      }).catch(() => {
        // 用户取消输入
      });
    };
    
    return {
      saveMapConfig
    };
  }
};
</script>

<style scoped>
/* 使用与原按钮相同的样式 */
</style>
