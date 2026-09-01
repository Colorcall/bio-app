# Map Configuration Quick Save Implementation Guide

This guide provides step-by-step instructions for implementing the quick save map configuration functionality with proper side panel refresh.

## Overview

The implementation consists of two main parts:
1. Enhancing the quick save function in the main map view component
2. Modifying the `MapConfig.vue` component to refresh when new settings are saved

## Prerequisites

- The utility file `mapConfigHelper.js` has already been created in the `utils` directory

## Implementation Steps

### Step 1: Update the MapConfig.vue Component

First, we need to make sure the MapConfig component can refresh its data:

1. Open the file `src/views/webgis/mapview/components/MapConfig.vue`

2. Find the component's `setup()` function

3. Add the import for the map config helper:
   ```javascript
   import { setupMapConfigRefresh } from '../utils/mapConfigHelper';
   ```

4. Add a function to refresh the map settings:
   ```javascript
   const refreshMapSettings = () => {
     console.log('[MapConfig] Refreshing map settings');
     loadMapSettings();  // This assumes there's a loadMapSettings function
   };
   ```

5. Set up the event listener for map setting updates in the `onMounted` hook:
   ```javascript
   // Add this inside onMounted()
   const cleanup = setupMapConfigRefresh(refreshMapSettings);
   
   // Add this inside onBeforeUnmount() if it exists, or create it
   onBeforeUnmount(() => {
     if (typeof cleanup === 'function') {
       cleanup();
     }
   });
   ```

6. Expose the refresh function so it can be called by the parent component:
   ```javascript
   // Add this near the end of setup()
   defineExpose({
     refreshMapSettings,
     // Include any other methods you're already exposing
   });
   ```

### Step 2: Update the Main Map View Component

1. Open the file `src/views/webgis/mapview/index.vue`

2. Add the import for the map config helper:
   ```javascript
   import { createQuickSaveMapFunction } from './utils/mapConfigHelper';
   ```

3. Create a ref to the MapConfig component:
   ```javascript
   // Add this with your other refs
   const mapConfigRef = ref(null);
   ```

4. Create the enhanced quick save function:
   ```javascript
   // Replace or add after your existing handleQuickSaveMapConfig function
   const quickSaveMapConfig = createQuickSaveMapFunction({
     mapView, 
     map, 
     sidePanelOpen,
     mapConfigRef, 
     namespace
   });
   ```

5. Update the template to add the ref to MapConfig and update the quick save button:

   Find the MapConfig component in the template:
   ```html
   <MapConfig 
     ref="mapConfigRef"
     :map-ready="mapReady"
     :map-view="mapView"
     :map="map"
     @apply="handleApplyMapConfig"
     @save="handleMapConfigSaved"
     @delete="handleMapConfigDeleted"
   />
   ```

   Find the quick save button and update it:
   ```html
   <el-tooltip content="快速保存地图配置" placement="right">
     <el-button class="control-button" icon="Plus" @click="quickSaveMapConfig" type="primary" circle :disabled="!mapReady" />
   </el-tooltip>
   ```

### Step 3: Testing

1. Start the frontend application:
   ```bash
   cd /Users/yunlongyao/Downloads/BiodiversitySystem/yudao-ui/yudao-ui-admin-vue3
   npm run dev
   ```

2. Open the map view in your browser

3. Test the quick save functionality:
   - Navigate to a specific location on the map
   - Change the zoom level and/or basemap
   - Click the quick save button
   - Enter a name for the map configuration
   - Confirm that the side panel opens
   - Verify that the new map configuration appears in the list

4. Verify multi-tenancy support:
   - Switch to a different tenant if possible
   - Confirm that the tenant-specific map configurations are displayed

## Troubleshooting

If the map configurations don't refresh properly, check the following:

1. Open your browser's developer console to check for errors

2. Verify that the `map-settings-updated` event is being dispatched:
   ```javascript
   // Add this temporary logging code to check events
   window.addEventListener('map-settings-updated', () => {
     console.log('Event received: map-settings-updated');
   });
   ```

3. If the MapConfig component doesn't have a `loadMapSettings` function, look for the actual function that loads the settings (it might be named differently)

4. Ensure that the API requests are completing successfully by checking the network tab in the developer tools

## Additional Enhancement: Add a Toast Notification

To improve user experience, you can add a toast notification that confirms the save and prompts to open the side panel:

```javascript
// After successful save
ElMessage({
  message: '地图配置已保存。点击右侧"地图设置"按钮可查看所有配置。',
  type: 'success',
  duration: 5000  // Show for 5 seconds
});
```

This guide ensures proper implementation with multi-tenancy support as required by the system.
