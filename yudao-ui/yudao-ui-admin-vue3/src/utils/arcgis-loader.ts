// ArcGIS JS API loader (robust singleton pattern with multi-tenancy support and performance optimization)
let arcgisScriptPromise: Promise<void> | null = null;
let arcgisCssLoaded = false;
const namespace = 'arcgis-loader';

// Cache for faster loading
const ARCGIS_CACHE_KEY = 'arcgis_resources_loaded';
const _ARCGIS_BASEMAP_CACHE_KEY = 'arcgis_basemap_cache'; // unused for now (keep for future basemap caching)

// Connection timeout (ms) - allow more time for first-load over network
const CONNECTION_TIMEOUT = 30000;

export function loadArcGISApi(): Promise<void> {
  if (arcgisScriptPromise) return arcgisScriptPromise;
  
  arcgisScriptPromise = new Promise<void>((resolve, reject) => {
    // Support multi-tenancy by ensuring tenant context is preserved
    const tenantId = localStorage.getItem('tenantId') || '1';
    console.log(`[${namespace}] Loading ArcGIS API for tenant ${tenantId}...`);
    
    // Check if we have cached the API load status
    const cachedLoad = localStorage.getItem(ARCGIS_CACHE_KEY);
    if (cachedLoad === 'true' && window.require) {
      console.log(`[${namespace}] Using cached ArcGIS API load state`);
      resolve();
      return;
    }
    
    if (window.require) {
      // Already loaded and executed
      console.log(`[${namespace}] ArcGIS API already loaded`);
      localStorage.setItem(ARCGIS_CACHE_KEY, 'true');
      resolve();
      return;
    }
    
    const existingScript = document.querySelector('script[src*="js.arcgis.com"]');
    if (existingScript) {
      console.log(`[${namespace}] Found existing ArcGIS script`);
      
      // Add timeout for script loading (shorter timeout for better UX)
      const timeout = setTimeout(() => {
        console.warn(`[${namespace}] ArcGIS script load timed out after ${CONNECTION_TIMEOUT}ms`);
        reject(new Error('ArcGIS script load timeout'));
      }, CONNECTION_TIMEOUT);
      
      existingScript.addEventListener('load', () => {
        clearTimeout(timeout);
        if (window.require) {
          console.log(`[${namespace}] Existing ArcGIS script loaded successfully`);
          localStorage.setItem(ARCGIS_CACHE_KEY, 'true');
          resolve();
        } else {
          console.warn(`[${namespace}] ArcGIS script loaded but window.require missing`);
          reject(new Error('ArcGIS script loaded but require missing'));
        }
      });
      
      existingScript.addEventListener('error', () => {
        clearTimeout(timeout);
        console.error(`[${namespace}] Failed to load existing ArcGIS script`);
        reject(new Error('ArcGIS script load error'));
      });
      
      return;
    }
    
    console.log(`[${namespace}] Creating new ArcGIS script with optimized loading`);
    // Ensure dojoConfig is set before loading the ArcGIS script
    if (!window.dojoConfig) {
      window.dojoConfig = {
        async: true,
        // locale can be set here if needed, e.g., 'zh-cn'
      };
    }
    const script = document.createElement('script');
    script.src = 'https://js.arcgis.com/4.25/'; // Change version if needed
    script.async = true;
    
    // Add preload hint for faster loading
    const preload = document.createElement('link');
    preload.rel = 'preload';
    preload.href = 'https://js.arcgis.com/4.25/esri/themes/light/main.css';
    preload.as = 'style';
    document.head.appendChild(preload);
    
    // Add timeout for script loading (shorter for better UX)
    const timeout = setTimeout(() => {
      console.warn(`[${namespace}] ArcGIS script load timed out after ${CONNECTION_TIMEOUT}ms`);
      reject(new Error('ArcGIS script load timeout'));
    }, CONNECTION_TIMEOUT);
    
    script.onload = () => {
      clearTimeout(timeout);
      if (window.require) {
        console.log(`[${namespace}] New ArcGIS script loaded successfully`);
        localStorage.setItem(ARCGIS_CACHE_KEY, 'true');
        resolve();
      } else {
        console.warn(`[${namespace}] ArcGIS script loaded but window.require missing`);
        reject(new Error('ArcGIS script loaded but require missing'));
      }
    };
    
    script.onerror = () => {
      clearTimeout(timeout);
      console.error(`[${namespace}] Failed to load ArcGIS API`);
      reject(new Error('ArcGIS script load error'));
    };
    
    document.head.appendChild(script);
  });
  
  return arcgisScriptPromise;
}

export function loadArcGISCss(): void {
  if (arcgisCssLoaded) return;
  
  // Check for cached CSS
  if (localStorage.getItem(ARCGIS_CACHE_KEY) === 'true' && document.querySelector('link[href*="arcgis"]')) {
    console.log(`[${namespace}] Using cached ArcGIS CSS`);
    arcgisCssLoaded = true;
    return;
  }
  
  if (document.querySelector('link[href*="arcgis"]')) {
    console.log(`[${namespace}] Found existing ArcGIS CSS`);
    arcgisCssLoaded = true;
    localStorage.setItem(ARCGIS_CACHE_KEY, 'true');
    return;
  }
  
  console.log(`[${namespace}] Loading ArcGIS CSS with optimized approach`);
  
  // Use a more aggressive loading approach for the CSS
  const link = document.createElement('link');
  link.rel = 'stylesheet';
  link.href = 'https://js.arcgis.com/4.25/esri/themes/light/main.css';
  link.onload = () => { 
    arcgisCssLoaded = true; 
    localStorage.setItem(ARCGIS_CACHE_KEY, 'true');
    console.log(`[${namespace}] ArcGIS CSS loaded successfully`);
  };
  
  // Add high priority to CSS loading
  link.setAttribute('importance', 'high');
  
  // Add to head with highest priority
  const head = document.head;
  head.insertBefore(link, head.firstChild);
  
  // Also add basic basemap styles inline for immediate rendering
  const style = document.createElement('style');
  style.textContent = `
    .map-view { background-color: #f2f2f2; } 
    .esri-view { background-color: #f2f2f2; }
  `;
  document.head.appendChild(style);
}
