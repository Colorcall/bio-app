/**
 * MapConfig Component Enhancement for WebGIS Module
 * 
 * This file provides enhanced refresh functionality for the MapConfig component
 * to ensure map settings are properly refreshed after quick save operations.
 * Supports multi-tenancy architecture per system requirements.
 */

import { onMounted, onBeforeUnmount } from 'vue';
import * as MapApi from '@/api/webgis/map';

/**
 * Vue composable to add refresh capability to MapConfig component
 * 
 * @param {Object} options Configuration options
 * @param {Function} options.fetchConfigurations Function to fetch map configurations
 * @param {String} options.namespace Logging namespace
 * @returns {Object} Augmented methods and lifecycle hooks
 */
export function useMapConfigRefresh({ fetchConfigurations, namespace = 'mapconfig' }) {
  /**
   * Refresh map settings list
   * Maintains multi-tenancy by getting current tenant ID
   */
  const refreshMapSettings = async () => {
    const tenantId = localStorage.getItem('tenantId') || '1';
    console.log(`[${namespace}] Refreshing map settings for tenant ${tenantId}`);
    
    try {
      await fetchConfigurations();
      console.log(`[${namespace}] Map settings refreshed successfully`);
      return true;
    } catch (error) {
      console.error(`[${namespace}] Error refreshing map settings:`, error);
      return false;
    }
  };
  
  /**
   * Handler for map-settings-updated custom event
   */
  const handleMapSettingsUpdated = (event) => {
    console.log(`[${namespace}] Received map-settings-updated event`);
    refreshMapSettings();
  };
  
  // Add lifecycle hooks
  onMounted(() => {
    // Add event listener for map settings updates
    window.addEventListener('map-settings-updated', handleMapSettingsUpdated);
    
    // Log setup completion
    console.log(`[${namespace}] MapConfig refresh enhancement mounted`);
  });
  
  onBeforeUnmount(() => {
    // Clean up event listener
    window.removeEventListener('map-settings-updated', handleMapSettingsUpdated);
    console.log(`[${namespace}] MapConfig refresh enhancement unmounted`);
  });
  
  return {
    refreshMapSettings
  };
}
