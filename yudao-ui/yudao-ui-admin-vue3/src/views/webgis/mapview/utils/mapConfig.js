/**
 * Enhanced map configuration utilities for WebGIS component
 * Features improved basemap and view handling with proper sequencing
 */

/**
 * Apply map configuration with proper sequencing to ensure zoom and basemap are correctly applied
 * @param {Object} mapView - The ArcGIS MapView instance
 * @param {Object} map - The ArcGIS Map instance
 * @param {Object} config - The map configuration to apply
 * @param {string} namespace - The logging namespace
 * @param {Function} switchBasemapFn - Function to switch basemap 
 * @param {Object} currentBasemap - Ref to the current basemap state
 * @returns {Promise} - Promise that resolves when configuration is applied
 */
export function applyMapConfigWithSequencing(mapView, map, config, namespace, switchBasemapFn, currentBasemap) {
  return new Promise((resolve, reject) => {
    try {
      console.log(`[${namespace}] Applying map configuration with improved sequencing:`, config);
      
      // Step 1: Change basemap first - this is critical to do before changing the zoom
      if (map && config.basemapType) {
        console.log(`[${namespace}] First changing basemap from ${map.basemap.id} to ${config.basemapType}`);
        try {
          if (switchBasemapFn) {
            switchBasemapFn(config.basemapType);
          } else {
            map.basemap = config.basemapType;
            if (currentBasemap && currentBasemap.value !== undefined) {
              currentBasemap.value = config.basemapType;
            }
          }
        } catch (e) {
          console.warn(`[${namespace}] Error during basemap switch, using direct assignment:`, e);
          map.basemap = config.basemapType;
        }
      }
      
      // Step 2: After basemap change, set center and zoom with a delay
      console.log(`[${namespace}] Now setting map center to [${config.centerLongitude}, ${config.centerLatitude}] and zoom to ${config.zoomLevel}`);
      
      // Critical: Using a longer timeout ensures the basemap has time to load before changing the view
      setTimeout(() => {
        mapView.goTo({
          center: [config.centerLongitude, config.centerLatitude],
          zoom: config.zoomLevel
        }, {
          duration: 1000,  // Smooth animation for better user experience
          easing: "ease-in-out" // Smooth easing function
        }).then(() => {
          console.log(`[${namespace}] Map view updated successfully to zoom level ${config.zoomLevel}`);
          
          // Double-check zoom level to ensure it was actually applied
          if (mapView.zoom !== config.zoomLevel) {
            console.warn(`[${namespace}] Zoom level mismatch after goTo. Expected: ${config.zoomLevel}, Actual: ${mapView.zoom}. Applying directly.`);
            mapView.zoom = config.zoomLevel;
          }
          
          resolve(true);
        }).catch(e => {
          console.error(`[${namespace}] Error updating map view:`, e);
          
          // Fallback approach for zoom if animation fails
          try {
            console.log(`[${namespace}] Attempting direct zoom setting as fallback`);
            // Direct property assignment as last resort
            mapView.zoom = config.zoomLevel;
            mapView.center = [config.centerLongitude, config.centerLatitude];
            resolve(true);
          } catch (err) {
            reject(err);
          }
        });
      }, 1000); // Increased delay for more reliable basemap loading
    } catch (error) {
      console.error(`[${namespace}] Failed to apply map configuration:`, error);
      reject(error);
    }
  });
}

/**
 * Apply a patch to fix the issue with zoom levels not being properly applied after basemap changes
 * This should be called in the onMounted hook of the main component
 * 
 * @param {Object} context - The component context containing map, mapView, namespace
 * @param {Function} handleApplyMapConfig - The original handleApplyMapConfig function
 * @returns {Function} - A patched version of handleApplyMapConfig that correctly sequences operations
 */
export function patchZoomHandling(context, handleApplyMapConfig) {
  const { map, mapView, namespace } = context;
  
  // Return a patched version of the function that properly sequences operations
  return (config) => {
    if (!map || !mapView || !config) {
      console.warn(`[${namespace}] Cannot apply map config: map or view not ready`);
      return;
    }
    
    // Instead of directly using handleApplyMapConfig, use our sequenced version
    applyMapConfigWithSequencing(
      mapView, 
      map, 
      config, 
      namespace,
      (basemapId) => {
        try {
          // Attempt to use the component's switchBasemap if available
          if (context.switchBasemap) {
            context.switchBasemap(basemapId);
          } else {
            // Fallback to direct assignment
            map.basemap = basemapId;
          }
        } catch (e) {
          console.error(`[${namespace}] Error switching basemap:`, e);
          map.basemap = basemapId;
        }
      },
      context.currentBasemap
    ).then(() => {
      console.log(`[${namespace}] Map configuration applied successfully`);
    }).catch(error => {
      console.error(`[${namespace}] Error applying map configuration:`, error);
    });
  };
}
