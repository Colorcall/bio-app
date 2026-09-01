#!/bin/bash
# This script fixes common issues in the WebGIS map component

# 1. First, make a backup of the current file
cp /Users/yunlongyao/Downloads/BiodiversitySystem/yudao-ui/yudao-ui-admin-vue3/src/views/webgis/mapview/index.vue \
   /Users/yunlongyao/Downloads/BiodiversitySystem/yudao-ui/yudao-ui-admin-vue3/src/views/webgis/mapview/index.vue.backup

# 2. Remove duplicate defaultMapCenter declaration
perl -0777 -i -pe 's/\/\/ Default coordinates for map center \(China by default\)\nconst defaultMapCenter = ref\(\[104\.072, 30\.663\]\); \/\/ Chengdu coordinates\n\n/\/\/ defaultMapCenter is already defined elsewhere\n\n/g' \
   /Users/yunlongyao/Downloads/BiodiversitySystem/yudao-ui/yudao-ui-admin-vue3/src/views/webgis/mapview/index.vue

# 3. Ensure ArcGIS API version is consistently 4.25
perl -i -pe 's/https:\/\/js\.arcgis\.com\/4\.27\//https:\/\/js\.arcgis\.com\/4\.25\//g' \
   /Users/yunlongyao/Downloads/BiodiversitySystem/yudao-ui/yudao-ui-admin-vue3/src/views/webgis/mapview/index.vue

# 4. Add proper tenant header to API calls
perl -i -pe 's/getLayerList\(\)/getLayerList\(\{ headers: \{ "tenant-id": localStorage.getItem\("tenantId"\) || "1" \} \}\)/g' \
   /Users/yunlongyao/Downloads/BiodiversitySystem/yudao-ui/yudao-ui-admin-vue3/src/views/webgis/mapview/index.vue

# 5. Use defensive optional chaining for esriModules
perl -i -pe 's/window\.esriModules\./window\.esriModules\?\./g' \
   /Users/yunlongyao/Downloads/BiodiversitySystem/yudao-ui/yudao-ui-admin-vue3/src/views/webgis/mapview/index.vue

# 6. Fix center initialization to use defaultMapCenter fallback
perl -i -pe 's/center: props.initialCenter,/center: props.initialCenter || defaultMapCenter.value,/g' \
   /Users/yunlongyao/Downloads/BiodiversitySystem/yudao-ui/yudao-ui-admin-vue3/src/views/webgis/mapview/index.vue

# Done!
echo "WebGIS map component fixed successfully!"
