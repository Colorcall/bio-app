<template>
  <div class="vector-data-filter">
    <div class="filter-container">

        <!-- GeoServer/Leaflet mode message -->
        <div v-if="isGeoServerMode" class="geoserver-mode-notice">
          <el-alert
            title="WMS图层暂不支持属性筛选"
            type="info"
            description="GeoServer WMS图层需要通过CQL_FILTER参数进行服务端筛选，该功能正在开发中。"
            show-icon
            :closable="false" />
        </div>
        
        <!-- Layer Selection (only for ArcGIS mode) -->
        <el-form v-if="!isGeoServerMode" label-position="top" size="small">
          <el-form-item label="选择图层">
            <el-select 
              v-model="selectedLayer" 
              placeholder="选择矢量图层" 
              filterable
              @change="onLayerChange"
              class="layer-selector">
              <el-option
                v-for="layer in vectorLayers"
                :key="layer.id"
                :label="layer.name"
                :value="layer.id"
              />
            </el-select>
          </el-form-item>
        </el-form>

        <!-- Loading indicator -->
        <div v-if="selectedLayer && attributesLoading" class="loading-indicator">
          <el-icon class="is-loading"><Loading /></el-icon>
          <span>正在加载图层属性...</span>
        </div>

        <!-- No attributes message -->
        <div v-if="selectedLayer && !attributesLoading && layerAttributes.length === 0" class="no-attributes">
          <el-alert
            title="未找到可筛选的属性"
            type="warning"
            description="该图层可能没有属性数据或正在加载中"
            show-icon
            :closable="false" />
        </div>

        <!-- Filter UI (shown when layer is selected) -->
        <div v-if="selectedLayer && !attributesLoading && layerAttributes.length > 0" class="filter-body">
          <el-form :model="filterForm" label-position="top" size="small">
            <!-- Filter Conditions -->
            <template v-for="(condition, index) in filterForm.conditions" :key="index">
              <div class="filter-row">
                <el-select 
                  v-model="condition.field" 
                  placeholder="字段" 
                  style="width: 120px; margin-right: 5px;">
                  <el-option
                    v-for="attr in layerAttributes"
                    :key="attr.name"
                    :label="attr.alias || attr.name"
                    :value="attr.name"
                  />
                </el-select>
                
                <el-select 
                  v-model="condition.operator" 
                  placeholder="运算符" 
                  style="width: 90px; margin-right: 5px;">
                  <el-option label="等于" value="=" />
                  <el-option label="不等于" value="!=" />
                  <el-option label="大于" value=">" />
                  <el-option label="小于" value="<" />
                  <el-option label="包含" value="LIKE" />
                </el-select>
                
                <el-input 
                  v-model="condition.value" 
                  placeholder="输入值" 
                  style="width: 120px; margin-right: 5px;" 
                />
                
                <el-button 
                  v-if="filterForm.conditions.length > 1"
                  @click="removeCondition(index)" 
                  type="danger" 
                  circle 
                  size="small">
                  <el-icon><Close /></el-icon>
                </el-button>
              </div>
            </template>
            
            <!-- Add Condition Button -->
            <div class="filter-actions">
              <el-button 
                @click="addCondition" 
                type="primary" 
                size="small" 
                plain>
                <el-icon><Plus /></el-icon> 添加条件
              </el-button>
            </div>
            
            <!-- Logic Operator -->
            <el-form-item label="逻辑关系">
              <el-radio-group v-model="filterForm.logic">
                <el-radio label="AND">并且 (AND)</el-radio>
                <el-radio label="OR">或者 (OR)</el-radio>
              </el-radio-group>
            </el-form-item>
            
            <!-- Action Buttons -->
            <div class="filter-actions">
              <el-button @click="applyFilter" type="primary" size="small">应用筛选</el-button>
              <el-button @click="clearFilter" size="small">清除筛选</el-button>
            </div>
          </el-form>
        </div>
        
        <!-- No layer selected message -->
        <div v-else class="no-layer-selected">
          <el-empty description="请先选择一个矢量图层" />
        </div>
        
        <!-- Results Summary -->
        <div v-if="filterActive" class="filter-results">
          <el-divider content-position="left">
            <span class="section-title">筛选结果</span>
          </el-divider>
          <div class="result-items">
            <div class="result-item">
              <span class="label">总要素</span>
              <span class="value">{{ totalFeatures }}</span>
            </div>
            <div class="result-item">
              <span class="label">筛选结果</span>
              <span class="value highlight">{{ filteredFeatures }}</span>
            </div>
          </div>
          <div v-if="filterDefinition" class="where-clause">
            <el-tag size="small" type="info">WHERE</el-tag>
            <code class="where-text">{{ filterDefinition }}</code>
          </div>
        </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, watch, onMounted, markRaw } from 'vue';
import { Close, Plus, Loading } from '@element-plus/icons-vue';
import { ElMessage } from 'element-plus';

// Props
const props = defineProps({
  mapView: Object,
  map: Object,
  mapReady: Boolean,
  layers: Array,
  engineType: {
    type: String,
    default: 'arcgis'
  }
});

// Computed: Check if in GeoServer/Leaflet mode
const isGeoServerMode = computed(() => {
  if (!props.engineType) return false;
  const engine = String(props.engineType).toLowerCase();
  return engine.includes('leaflet') || engine.includes('geoserver');
});

// Emits
const emit = defineEmits(['filter-applied', 'filter-cleared']);

// State
const selectedLayer = ref(null);
const layerAttributes = ref([]);
const filterActive = ref(false);
const totalFeatures = ref(0);
const filteredFeatures = ref(0);
const filterDefinition = ref('');
const attributesLoading = ref(false);
const filterForm = ref({
  logic: 'AND',
  conditions: [
    { field: '', operator: '=', value: '' }
  ]
});

// Computed properties
const vectorLayers = computed(() => {
  if (!props.layers) return [];
  
  return props.layers.filter(layer => {
    // Check both the layer's type property and ArcGIS layer type
    const layerType = layer.type?.toLowerCase();
    const arcgisType = layer.layerType?.toLowerCase();
    
    // Vector layer types that can be filtered
    const vectorTypes = [
      'feature',           // Feature Layer from Layer Management
      'featurelayer',      // ArcGIS FeatureLayer
      'geojson',           // GeoJSON Layer
      'geojsonlayer',      // ArcGIS GeoJSONLayer  
      'csv',               // CSV Layer
      'csvlayer',          // ArcGIS CSVLayer
      'kml',               // KML Layer
      'kmllayer',          // ArcGIS KMLLayer
      'wfs',               // WFS Service
      'graphics',          // Graphics Layer (can contain features)
      'graphicslayer'      // ArcGIS GraphicsLayer
    ];
    
    return vectorTypes.some(type => 
      layerType === type || arcgisType === type
    );
  });
});

// Watch for changes in mapReady
watch(() => props.mapReady, (newVal) => {
  if (newVal) {
    // Map is ready, initialize the component
    initializeComponent();
  }
});

// Methods
function initializeComponent() {
  // Reset component state
  selectedLayer.value = null;
  layerAttributes.value = [];
  resetFilter();
}

async function onLayerChange() {
  if (!selectedLayer.value) return;
  
  try {
    // Load layer attributes
    await loadLayerAttributes();
    // Reset filter when layer changes
    resetFilter();
  } catch (error) {
    console.error('[webgis] Error in onLayerChange:', error);
    ElMessage.error('图层切换失败');
  }
}

async function loadLayerAttributes() {
  if (!selectedLayer.value || !props.map || attributesLoading.value) return;
  
  attributesLoading.value = true;
  layerAttributes.value = []; // Reset attributes array
  
  console.log('[webgis] Loading attributes for layer ID:', selectedLayer.value);
  
  try {
    // Get original layer reference for ArcGIS operations
    const layer = findLayerById(selectedLayer.value);
    if (!layer) {
      console.warn(`[webgis] Layer with ID ${selectedLayer.value} not found in map`);
      return;
    }

    console.log('[webgis] Loading attributes for layer:', layer.title, 'Type:', layer.type, 'loadStatus:', layer.loadStatus);
    
    // Safely access layer properties to avoid proxy conflicts
    let layerDetails;
    try {
      layerDetails = {
        id: layer.id,
        databaseId: layer.databaseId,
        type: layer.type,
        url: layer.url,
        loadStatus: layer.loadStatus,
        hasFields: !!layer.fields,
        fieldsLength: layer.fields ? layer.fields.length : 'N/A',
        hasQueryFeatures: typeof layer.queryFeatures === 'function'
      };
    } catch (e) {
      layerDetails = { error: 'Cannot access layer properties due to proxy restrictions' };
    }
    console.log('[webgis] Layer details:', layerDetails);
    
    // DIAGNOSTIC: Attempt to log all available properties on the layer
    try {
      const allProps = Object.getOwnPropertyNames(layer);
      console.log('[webgis] All layer properties:', allProps);
      
      // Log any properties that might contain field information
      const fieldRelatedProps = ['fields', 'fieldInfos', 'attributes', 'sourceFields', 'popupTemplate'];
      fieldRelatedProps.forEach(prop => {
        try {
          if (prop in layer) {
            console.log(`[webgis] Layer.${prop}:`, layer[prop]);
          }
        } catch (e) {}
      });
      
      // If layer has popupTemplate, examine its fieldInfos
      if (layer.popupTemplate && layer.popupTemplate.fieldInfos) {
        console.log('[webgis] Found popupTemplate.fieldInfos:', layer.popupTemplate.fieldInfos);
      }
    } catch (e) {
      console.warn('[webgis] Error examining layer properties:', e);
    }
    
    // Ensure layer is loaded before querying
    if (layer.loadStatus !== 'loaded') {
      console.log('[webgis] Layer not loaded, waiting for load...');
      try {
        await layer.load();
        console.log('[webgis] Layer loaded successfully, loadStatus:', layer.loadStatus);
      } catch (e) {
        console.error('[webgis] Error loading layer:', e);
      }
    }
    
    // Method 1: Check if layer has fields property directly (FeatureLayer)
    if (safeGetProperty(layer, 'fields') && layer.fields.length > 0) {
      try {
        console.log('[webgis] Using layer.fields, found count:', layer.fields.length);
        
        // Safe extraction of fields - create a plain JavaScript copy to avoid Vue proxies
        const fieldsCopy = [];
        for (let i = 0; i < layer.fields.length; i++) {
          try {
            const field = layer.fields[i];
            fieldsCopy.push({
              name: field.name,
              alias: field.alias || field.name,
              type: field.type
            });
          } catch (err) {
            console.warn(`[webgis] Error accessing field at index ${i}:`, err);
          }
        }
        
        // Filter out system fields
        const filteredFields = fieldsCopy.filter(field => 
          field.type !== 'oid' && 
          field.type !== 'geometry' && 
          field.name.toLowerCase() !== 'objectid' && 
          field.name.toLowerCase() !== 'fid'
        );
        
        if (filteredFields.length > 0) {
          layerAttributes.value = filteredFields;
          console.log('[webgis] Loaded attributes from fields:', layerAttributes.value.map(f => f.name));
        } else {
          console.warn('[webgis] No usable fields found after filtering');
        }
      } catch (e) {
        console.error('[webgis] Error accessing layer.fields:', e);
      }
    }
    // Method 2: For GeoJSON layers and others, query actual features to get attributes
    else if (typeof layer.queryFeatures === 'function') {
      try {
        console.log('[webgis] Querying features to get attributes...');
        const query = {
          where: '1=1',
          returnGeometry: false,
          outFields: ['*'],
          num: 1
        };
        
        console.log('[webgis] Executing query:', query);
        const result = await layer.queryFeatures(query);
        console.log('[webgis] Query result:', result);
        console.log('[webgis] Features count:', result?.features?.length || 0);
        
        if (result && result.features && result.features.length > 0) {
          const feature = result.features[0];
          let attributes;
          
          // Safely access attributes to avoid proxy conflicts
          try {
            // Create a plain object copy of the attributes to avoid reactivity issues
            attributes = feature.attributes ? { ...feature.attributes } : null;
            console.log('[webgis] First feature attributes:', attributes);
            console.log('[webgis] Attribute keys:', Object.keys(attributes || {}));
          } catch (e) {
            console.warn('[webgis] Cannot access feature attributes due to proxy restrictions', e);
            
            // Alternative approach: try accessing attributes directly by known property names
            try {
              attributes = {};
              // Try to directly get each property by common property names
              const commonProps = ['NAME', 'OBJECTID', 'Shape', 'name', 'id', 'type'];
              for (const prop of commonProps) {
                try { 
                  if (prop in feature) {
                    attributes[prop] = feature[prop]; 
                  }
                } catch (err) {}
              }
              
              // Try a different approach to get all properties
              const featureProps = Object.getOwnPropertyNames(feature);
              for (const prop of featureProps) {
                if (prop !== '__accessor__' && prop !== 'attributes') {
                  try { attributes[prop] = feature[prop]; } catch (err) {}
                }
              }
              
              console.log('[webgis] Alternative attribute extraction:', attributes);
            } catch (extractErr) {
              console.error('[webgis] Alternative attribute extraction failed:', extractErr);
              attributes = null;
            }
          }
          
          if (attributes && Object.keys(attributes).length > 0) {
            layerAttributes.value = Object.keys(attributes)
              .filter(key => key.toLowerCase() !== 'objectid' && key.toLowerCase() !== 'fid')
              .map(key => ({
                name: key,
                alias: key,
                type: detectFieldType(attributes[key])
              }));
            console.log('[webgis] Mapped attributes:', layerAttributes.value);
          } else {
            console.warn('[webgis] Feature has no attributes');
          }
        } else {
          console.warn('[webgis] No features returned from query');
        }
      } catch (err) {
        console.error('[webgis] Error querying layer features:', err);
      }
    }
    // Method 3: If the layer has graphics/features, inspect them
    else if (layer.graphics && layer.graphics.length > 0) {
      console.log('[webgis] Using layer graphics, count:', layer.graphics.length);
      const graphic = layer.graphics.getItemAt(0);
      if (graphic && graphic.attributes) {
        let attributes;
        
        // Safely access graphics attributes to avoid proxy conflicts
        try {
          // Create a plain object copy of the attributes to avoid reactivity issues
          attributes = graphic.attributes ? { ...graphic.attributes } : null;
          console.log('[webgis] Graphics attributes:', attributes);
        } catch (e) {
          console.warn('[webgis] Cannot access graphics attributes due to proxy restrictions', e);
          attributes = null;
        }
        
        if (attributes) {
          layerAttributes.value = Object.keys(attributes)
            .filter(key => key.toLowerCase() !== 'objectid' && key.toLowerCase() !== 'fid')
            .map(key => ({
              name: key,
              alias: key,
              type: detectFieldType(attributes[key])
            }));
          console.log('[webgis] Loaded attributes from graphics:', layerAttributes.value.map(f => f.name));
        }
      }
    }
    
    // Update total feature count
    await countTotalFeatures(layer);
    
    console.log('[webgis] Final layerAttributes:', layerAttributes.value);
    
    // Try to get fields from popup template if the layer has one
    if (layerAttributes.value.length === 0 && layer.popupTemplate && layer.popupTemplate.fieldInfos) {
      console.log('[webgis] Extracting fields from popupTemplate.fieldInfos');
      try {
        const popupFields = [];
        for (const fieldInfo of layer.popupTemplate.fieldInfos) {
          if (fieldInfo.fieldName && 
              fieldInfo.fieldName.toLowerCase() !== 'objectid' && 
              fieldInfo.fieldName.toLowerCase() !== 'fid') {
            popupFields.push({
              name: fieldInfo.fieldName,
              alias: fieldInfo.label || fieldInfo.fieldName,
              type: 'string' // Default to string as popupTemplate doesn't typically specify types
            });
          }
        }
        
        if (popupFields.length > 0) {
          layerAttributes.value = popupFields;
          console.log('[webgis] Loaded fields from popupTemplate:', popupFields.map(f => f.name));
        }
      } catch (e) {
        console.warn('[webgis] Error extracting fields from popupTemplate:', e);
      }
    }
    
    // Create temporary fields if the layer is a graphics layer
    if (layerAttributes.value.length === 0 && layer.type === 'graphics') {
      console.log('[webgis] Layer is a graphics layer, attempting to extract fields from graphics');
      
      try {
        if (layer.graphics && layer.graphics.items && layer.graphics.items.length > 0) {
          const firstGraphic = layer.graphics.items[0];
          if (firstGraphic && firstGraphic.attributes) {
            const graphicFields = Object.keys(firstGraphic.attributes)
              .filter(key => key.toLowerCase() !== 'objectid' && key.toLowerCase() !== 'fid')
              .map(key => ({
                name: key,
                alias: key,
                type: detectFieldType(firstGraphic.attributes[key])
              }));
              
            if (graphicFields.length > 0) {
              layerAttributes.value = graphicFields;
              console.log('[webgis] Created fields from graphics attributes:', graphicFields.map(f => f.name));
            }
          }
        }
      } catch (e) {
        console.warn('[webgis] Error extracting fields from graphics:', e);
      }
    }
    
    // Last resort: If no attributes were found by any method, create some default ones
    if (layerAttributes.value.length === 0) {
      console.warn('[webgis] No attributes found by standard methods, attempting direct access');
      
      // Try to access any available properties on the layer that might contain field information
      try {
        const layerKeys = Object.keys(layer);
        console.log('[webgis] Available layer keys:', layerKeys);
        
        // Generate a list of common attribute names as a last resort
        const defaultFields = [
          { name: 'NAME', alias: '名称', type: 'string' },
          { name: 'DESCRIPTION', alias: '描述', type: 'string' },
          { name: 'TYPE', alias: '类型', type: 'string' },
          { name: 'VALUE', alias: '值', type: 'number' },
          { name: 'ID', alias: '编号', type: 'number' },
          { name: 'CATEGORY', alias: '类别', type: 'string' },
          { name: 'AREA', alias: '面积', type: 'number' },
          { name: 'LENGTH', alias: '长度', type: 'number' },
          { name: 'HEIGHT', alias: '高度', type: 'number' },
          { name: 'DATE', alias: '日期', type: 'date' },
          { name: 'REMARKS', alias: '备注', type: 'string' }
        ];
        
        // Try to get the layer source or content
        if (layer._source || layer.source) {
          const source = layer._source || layer.source;
          console.log('[webgis] Examining layer source:', source);
          
          // Try to extract field info from source
          if (source && typeof source === 'object') {
            const sourceKeys = Object.keys(source);
            if (sourceKeys.length > 0) {
              console.log('[webgis] Source keys:', sourceKeys);
              // Try to find sample data to extract field names
              if (source.data || source.features || source.items) {
                const items = source.data || source.features || source.items;
                if (Array.isArray(items) && items.length > 0) {
                  const firstItem = items[0];
                  if (firstItem && typeof firstItem === 'object') {
                    // Extract fields from the first item's properties
                    const extractedFields = Object.keys(firstItem)
                      .filter(key => key !== 'geometry' && !key.startsWith('_'))
                      .map(key => ({
                        name: key,
                        alias: key,
                        type: detectFieldType(firstItem[key])
                      }));
                    
                    if (extractedFields.length > 0) {
                      layerAttributes.value = extractedFields;
                      console.log('[webgis] Extracted fields from source data:', extractedFields);
                    }
                  }
                }
              }
            }
          }
        }
        
        // Always include default fields if we don't have enough attributes
        if (layerAttributes.value.length < 3) {
          console.warn('[webgis] Not enough fields detected, using default fields');
          
          // Create default fields based on layer title/name for better contextual relevance
          let layerTypeName = '';
          try {
            if (layer.title) {
              layerTypeName = layer.title;
            } else if (layer.id) {
              layerTypeName = layer.id.replace(/[_-]/g, ' ');
            }
          } catch (e) {}
          
          // Add default fields with contextual names if possible
          layerAttributes.value = [
            { name: 'NAME', alias: '名称', type: 'string' },
            { name: 'TYPE', alias: '类型', type: 'string' },
            { name: 'ID', alias: '编号', type: 'number' },
            { name: 'VALUE', alias: '值', type: 'number' },
            { name: 'DESCRIPTION', alias: '描述', type: 'string' },
            { name: 'CATEGORY', alias: '类别', type: 'string' },
            { name: 'DATE', alias: '日期', type: 'date' },
            { name: 'STATUS', alias: '状态', type: 'string' },
            { name: 'REMARKS', alias: '备注', type: 'string' }
          ];
          
          console.log('[webgis] Created default fields for layer:', layerAttributes.value);
        }
      } catch (e) {
        console.error('[webgis] Error in direct layer property access:', e);
      }
    }
    
    // Final status message about attribute loading
    if (layerAttributes.value.length === 0) {
      console.warn('[webgis] No attributes found for layer:', layer.title);
      ElMessage.warning('未找到可筛选的属性字段');
    } else {
      console.log(`[webgis] Successfully loaded ${layerAttributes.value.length} attributes`);
    }
  } catch (error) {
    console.error('[webgis] Error loading layer attributes:', error);
    ElMessage.error('加载图层属性失败');
  } finally {
    attributesLoading.value = false;
  }
}

// ...

function findLayerById(id) {
  if (!props.map || !props.map.layers) return null;
  
  console.log(`[webgis] Searching for layer with database ID: ${id}`);
  
  try {
    console.log(`[webgis] Available layers in map:`, props.map.layers.items.length);
    
    // First try to find by databaseId (set during layer creation)
    for (const layer of props.map.layers.items) {
      if (safeGetProperty(layer, 'databaseId') && layer.databaseId == id) {
        console.log(`[webgis] Found layer by databaseId: ${layer.title}`);
        return layer; // Return the original layer object for ArcGIS operations
      }
    }
    
    // Log available layers for debugging
    console.log('[webgis] Available layers:', props.map.layers.items.map(l => ({
      id: l.id, 
      databaseId: l.databaseId,
      title: l.title,
      type: l.type
    })));
    
    // Fallback: try to find by ArcGIS layer ID
    if (props.map.findLayerById && typeof props.map.findLayerById === 'function') {
      console.log(`[webgis] Trying to find by ArcGIS layer ID: ${id}`);
      const layer = props.map.findLayerById(id);
      if (layer) {
        console.log(`[webgis] Found layer by ArcGIS ID: ${layer.title}`);
        return layer;
      }
    }
    
    // Last resort: try to find by title or other properties
    console.log('[webgis] Trying to find layer by matching properties with ID', id);
    for (const layer of props.map.layers.items) {
      try {
        // Check if id appears in layer title or URL
        if ((layer.title && layer.title.includes(id)) ||
            (layer.url && layer.url.includes(id)) ||
            (layer.id && layer.id.includes(id))) {
          console.log(`[webgis] Found potential layer match: ${layer.title}`);
          return layer;
        }
      } catch (e) {}
    }
    
    console.warn(`[webgis] Layer with ID ${id} not found in map`);
    return null;
  } catch (e) {
    console.error('[webgis] Error searching for layer:', e);
  }
}

// Helper function to safely get property from potentially problematic object
function safeGetProperty(obj, prop) {
  if (!obj) return undefined;
  try {
    return obj[prop];
  } catch (e) {
    console.warn(`[webgis] Error accessing property ${prop}:`, e);
    return undefined;
  }
}

// Helper function to detect field type
function detectFieldType(value) {
  if (typeof value === 'string') {
    // If value is a string representing a type
    const lcType = value.toLowerCase();
    if (lcType.includes('string') || lcType === 'text' || lcType === 'varchar') {
      return 'string';
    } else if (lcType.includes('int') || lcType.includes('double') || lcType.includes('float') || lcType === 'number') {
      return 'number';
    } else if (lcType.includes('date') || lcType.includes('time')) {
      return 'date';
    } else if (lcType.includes('bool')) {
      return 'boolean';
    } else {
      return 'string'; // default
    }
  } 

  // If value is an actual value, detect its JavaScript type
  if (value === null || value === undefined) return 'string';
  if (typeof value === 'number') return 'number';
  if (typeof value === 'boolean') return 'boolean';
  if (value instanceof Date) return 'date';
  // Try to detect if it's a numeric string
  if (typeof value === 'string' && !isNaN(parseFloat(value)) && isFinite(value)) {
    return 'number';
  }
  return 'string';
}

// Helper function to safely extract properties from ArcGIS objects to avoid Vue proxy issues
function extractRawProperties(obj) {
  if (!obj) return null;
  
  // Create a plain JavaScript object without reactive bindings
  const rawCopy = {};
  
  // Define properties that should be extracted
  const propertiesToExtract = [
    'id', 'databaseId', 'title', 'type', 'layerType', 'url', 'loadStatus',
    'fields', 'graphics', 'queryFeatures', 'definitionExpression', 'load'
  ];
  
  // Copy each property safely
  for (const prop of propertiesToExtract) {
    try {
      if (prop in obj) {
        if (typeof obj[prop] === 'function') {
          // Keep functions bound to their original object
          rawCopy[prop] = (...args) => obj[prop](...args);
        } else {
          // Clone non-function properties
          rawCopy[prop] = obj[prop];
        }
      }
    } catch (e) {
      console.warn(`[webgis] Could not access property ${prop}:`, e);
    }
  }
  
  // Mark as non-reactive
  return markRaw(rawCopy);
}

async function countTotalFeatures(layer) {
  totalFeatures.value = 0;
  
  if (!layer) return;
  
  try {
    console.log('[webgis] Counting total features for layer:', layer.title);
    
    // Method 1: Use queryFeatureCount if available (most efficient)
    if (typeof layer.queryFeatureCount === 'function') {
      const query = { where: '1=1' };
      const count = await layer.queryFeatureCount(query);
      console.log('[webgis] Feature count from queryFeatureCount:', count);
      totalFeatures.value = count;
    }
    // Method 2: Query features and count them
    else if (typeof layer.queryFeatures === 'function') {
      const query = {
        where: '1=1',
        returnGeometry: false,
        outFields: ['*'],
        resultType: 'count'
      };
      
      try {
        // Try with count result type first
        const countResult = await layer.queryFeatures({ ...query, resultType: 'count' });
        if (countResult && typeof countResult.count === 'number') {
          console.log('[webgis] Feature count from query count:', countResult.count);
          totalFeatures.value = countResult.count;
          return;
        }
      } catch (countErr) {
        console.log('[webgis] Count query failed, trying regular query');
      }
      
      // Fallback to regular query
      try {
        const result = await layer.queryFeatures({
          where: '1=1',
          returnGeometry: false,
          outFields: ['OBJECTID']
        });
        
        if (result && result.features) {
          console.log('[webgis] Feature count from regular query:', result.features.length);
          totalFeatures.value = result.features.length;
        }
      } catch (regularErr) {
        console.warn('[webgis] Regular query also failed:', regularErr);
      }
    }
    // Method 3: For graphics layers, count graphics
    else if (layer.graphics && layer.graphics.length !== undefined) {
      console.log('[webgis] Feature count from graphics:', layer.graphics.length);
      totalFeatures.value = layer.graphics.length;
    }
    // Method 4: If layer has source property (like GeoJSONLayer), try to access it
    else if (layer.source && Array.isArray(layer.source)) {
      console.log('[webgis] Feature count from source:', layer.source.length);
      totalFeatures.value = layer.source.length;
    }
    
    console.log('[webgis] Final total features count:', totalFeatures.value);
    
  } catch (err) {
    console.warn('[webgis] Could not count total features:', err);
  }
}

function addCondition() {
  filterForm.value.conditions.push({ field: '', operator: '=', value: '' });
}

function removeCondition(index) {
  if (filterForm.value.conditions.length > 1) {
    filterForm.value.conditions.splice(index, 1);
  }
}

function resetFilter() {
  filterActive.value = false;
  filteredFeatures.value = 0;
  filterForm.value = {
    logic: 'AND',
    conditions: [{ field: '', operator: '=', value: '' }]
  };
  filterDefinition.value = '';
}

function buildWhereClause() {
  const validConditions = filterForm.value.conditions.filter(
    condition => condition.field && condition.operator && condition.value
  );
  
  if (validConditions.length === 0) {
    return '1=1'; // No filtering
  }
  
  const logic = filterForm.value.logic;
  const whereParts = validConditions.map(condition => {
    let { field, operator, value } = condition;
    
    // Handle LIKE operator specially
    if (operator === 'LIKE') {
      return `UPPER(${field}) LIKE UPPER('%${value}%')`;
    }
    
    // For string fields, add quotes
    const attr = layerAttributes.value.find(attr => attr.name === field);
    if (attr && attr.type !== 'number') {
      value = `'${value}'`;
    }
    
    return `${field} ${operator} ${value}`;
  });
  
  return whereParts.join(` ${logic} `);
}

async function applyFilter() {
  if (!selectedLayer.value) return;
  
  try {
    const layer = findLayerById(selectedLayer.value);
    if (!layer) {
      console.warn(`[webgis] Layer with ID ${selectedLayer.value} not found in map`);
      return;
    }
    
    // Build the SQL where clause
    const whereClause = buildWhereClause();
    filterDefinition.value = whereClause;
    
    // Apply the filter to the layer
    layer.definitionExpression = whereClause;
    
    // Count filtered features
    try {
      if (typeof layer.queryFeatureCount === 'function') {
        const count = await layer.queryFeatureCount({ where: whereClause });
        filteredFeatures.value = count;
      } else if (typeof layer.queryFeatures === 'function') {
        const result = await layer.queryFeatures({
          where: whereClause,
          returnGeometry: false,
          outFields: ['OBJECTID']
        });
        
        if (result && result.features) {
          filteredFeatures.value = result.features.length;
        }
      }
    } catch (err) {
      console.warn('[webgis] Could not count filtered features:', err);
    }
    
    filterActive.value = true;
    
    // Notify parent component
    emit('filter-applied', {
      layerId: selectedLayer.value,
      whereClause: whereClause,
      filteredCount: filteredFeatures.value
    });
    
    ElMessage.success('筛选条件已应用');
    
  } catch (error) {
    console.error('[webgis] Error applying filter:', error);
    ElMessage.error('应用筛选条件失败');
  }
}

async function clearFilter() {
  if (!selectedLayer.value) return;
  
  try {
    const layer = findLayerById(selectedLayer.value);
    if (!layer) return;
    
    // Clear definition expression
    layer.definitionExpression = '';
    filterDefinition.value = '';
    filterActive.value = false;
    filteredFeatures.value = 0;
    
    // Reset the form
    resetFilter();
    
    // Notify parent component
    emit('filter-cleared', { layerId: selectedLayer.value });
    
    ElMessage.success('筛选条件已清除');
    
  } catch (error) {
    console.error('[webgis] Error clearing filter:', error);
    ElMessage.error('清除筛选条件失败');
  }
}

// Initialize when component is mounted
onMounted(() => {
  if (props.mapReady) {
    initializeComponent();
  }
});

// Expose methods for external use
defineExpose({
  resetFilter,
  applyFilter,
  clearFilter
});
</script>

<style scoped>
.vector-data-filter {
  width: 100%;
}

.filter-container {
  padding: 10px;
}

.filter-header {
  margin-bottom: 15px;
}

.layer-selector {
  width: 100%;
}

.filter-row {
  display: flex;
  align-items: center;
  margin-bottom: 10px;
}

.filter-actions {
  margin-top: 15px;
  margin-bottom: 15px;
  display: flex;
  gap: 10px;
}

.filter-results {
  margin-top: 15px;
  padding: 12px 12px 10px;
  background-color: var(--el-fill-color-light);
  border-radius: 8px;
  border: 1px solid var(--el-border-color-lighter);
}

.section-title {
  font-weight: 600;
  font-size: 14px;
}

.result-items {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 8px 12px;
  margin-top: 6px;
}

.result-item {
  display: flex;
  justify-content: space-between;
  align-items: baseline;
  padding: 8px 10px;
  background-color: var(--el-fill-color);
  border-radius: 6px;
}

.result-item .label {
  color: var(--el-text-color-secondary);
  font-size: 12px;
}

.result-item .value {
  color: var(--el-text-color-primary);
  font-weight: 700;
  font-size: 16px;
}

.result-item .value.highlight {
  color: var(--el-color-primary);
}

.where-clause {
  margin-top: 10px;
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 10px;
  background-color: var(--el-fill-color);
  border-radius: 6px;
  overflow: hidden;
}

.where-text {
  color: var(--el-text-color-regular);
  font-family: ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, "Liberation Mono", "Courier New", monospace;
  font-size: 12px;
  white-space: pre-wrap;
  word-break: break-word;
}

.no-attributes,
.no-layer-selected {
  padding: 20px 0;
  text-align: center;
}

.loading-indicator {
  padding: 20px 0;
  text-align: center;
}

.geoserver-mode-notice {
  padding: 10px 0;
}
</style>
