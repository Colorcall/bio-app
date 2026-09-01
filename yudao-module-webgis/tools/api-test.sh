#!/bin/bash
# WebGIS Module API Testing Script
# This script tests the WebGIS module APIs to verify serialization and error handling

BASE_URL="http://localhost:48080"
ADMIN_COOKIE="JSESSIONID=YOUR_SESSION_ID"  # Replace with actual session after login

# Text colors
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

# Helper function for HTTP requests
function call_api() {
    echo -e "${YELLOW}Testing: $1${NC}"
    echo -e "${YELLOW}Endpoint: $2${NC}"
    echo -e "${YELLOW}Method: $3${NC}"
    echo -e "${YELLOW}Payload: $4${NC}"
    
    RESPONSE=""
    if [ "$3" == "GET" ]; then
        RESPONSE=$(curl -s -X GET "$BASE_URL$2" \
            -H "Content-Type: application/json" \
            -H "Cookie: $ADMIN_COOKIE" \
            -H "tenant-id: 1")
    elif [ "$3" == "POST" ]; then
        RESPONSE=$(curl -s -X POST "$BASE_URL$2" \
            -H "Content-Type: application/json" \
            -H "Cookie: $ADMIN_COOKIE" \
            -H "tenant-id: 1" \
            -d "$4")
    elif [ "$3" == "PUT" ]; then
        RESPONSE=$(curl -s -X PUT "$BASE_URL$2" \
            -H "Content-Type: application/json" \
            -H "Cookie: $ADMIN_COOKIE" \
            -H "tenant-id: 1" \
            -d "$4")
    elif [ "$3" == "DELETE" ]; then
        RESPONSE=$(curl -s -X DELETE "$BASE_URL$2" \
            -H "Content-Type: application/json" \
            -H "Cookie: $ADMIN_COOKIE" \
            -H "tenant-id: 1")
    fi
    
    # Check if response contains error
    if [[ $RESPONSE == *"\"code\":0"* ]]; then
        echo -e "${GREEN}✅ Test passed${NC}"
    else
        echo -e "${RED}❌ Test failed${NC}"
        echo "Response: $RESPONSE"
    fi
    echo ""
    
    # Return the response for further processing
    echo $RESPONSE
}

# 0. Check backend is running
echo -e "${YELLOW}Checking if backend is running...${NC}"
if curl -s -o /dev/null -w "%{http_code}" $BASE_URL/actuator/health | grep "200"; then
    echo -e "${GREEN}Backend is running.${NC}"
else
    echo -e "${RED}Backend is not running. Please start the backend first.${NC}"
    exit 1
fi

# 1. Test map setting API
echo -e "\n${YELLOW}=== Testing Map Setting API ===${NC}"

# 1.1 Create a new map setting
MAP_CREATE_PAYLOAD='{"name":"测试地图","centerLongitude":116.3,"centerLatitude":39.9,"zoomLevel":10,"basemapType":"streets","enabled":true,"remark":"API测试"}'
MAP_RESP=$(call_api "Create map setting" "/webgis/map-setting/create" "POST" "$MAP_CREATE_PAYLOAD")
MAP_ID=$(echo $MAP_RESP | sed -n 's/.*"data":\([0-9]*\).*/\1/p')

# 1.2 Get the map setting
call_api "Get map setting" "/webgis/map-setting/get?id=$MAP_ID" "GET"

# 1.3 Update the map setting
MAP_UPDATE_PAYLOAD="{\"id\":$MAP_ID,\"name\":\"更新的地图\",\"centerLongitude\":116.4,\"centerLatitude\":39.8,\"zoomLevel\":11,\"basemapType\":\"satellite\",\"enabled\":true,\"remark\":\"API测试更新\"}"
call_api "Update map setting" "/webgis/map-setting/update" "PUT" "$MAP_UPDATE_PAYLOAD"

# 1.4 Get map settings page
call_api "Get map settings page" "/webgis/map-setting/page" "GET"

# 2. Test data source API
echo -e "\n${YELLOW}=== Testing Data Source API ===${NC}"

# 2.1 Create a new data source
DS_CREATE_PAYLOAD='{"name":"测试数据源","type":"postgis","url":"jdbc:postgresql://localhost:5432/postgis","username":"postgres","password":"postgres","enabled":true,"testQuery":"SELECT 1"}'
DS_RESP=$(call_api "Create data source" "/webgis/datasource/create" "POST" "$DS_CREATE_PAYLOAD")
DS_ID=$(echo $DS_RESP | sed -n 's/.*"data":\([0-9]*\).*/\1/p')

# 2.2 Get the data source
call_api "Get data source" "/webgis/datasource/get?id=$DS_ID" "GET"

# 3. Test layer API
echo -e "\n${YELLOW}=== Testing Layer API ===${NC}"

# 3.1 Create a new layer
LAYER_CREATE_PAYLOAD="{\"name\":\"测试图层\",\"type\":\"feature\",\"url\":\"https://services.arcgisonline.com/arcgis/rest/services/World_Street_Map/MapServer\",\"order\":1,\"visible\":true,\"datasourceId\":$DS_ID}"
LAYER_RESP=$(call_api "Create layer" "/webgis/layer/create" "POST" "$LAYER_CREATE_PAYLOAD")
LAYER_ID=$(echo $LAYER_RESP | sed -n 's/.*"data":\([0-9]*\).*/\1/p')

# 3.2 Get the layer
call_api "Get layer" "/webgis/layer/get?id=$LAYER_ID" "GET"

# 4. Test multi-tenant isolation
echo -e "\n${YELLOW}=== Testing Multi-Tenant Isolation ===${NC}"

# 4.1 Try to access tenant 1's map setting with tenant 2's context
echo -e "${YELLOW}Attempting to access tenant 1's map setting with tenant 2's context${NC}"
TENANT2_RESP=$(curl -s -X GET "$BASE_URL/webgis/map-setting/get?id=$MAP_ID" \
    -H "Content-Type: application/json" \
    -H "Cookie: $ADMIN_COOKIE" \
    -H "tenant-id: 2")

if [[ $TENANT2_RESP == *"\"code\":0"* && $TENANT2_RESP == *"\"data\":null"* ]]; then
    echo -e "${GREEN}✅ Multi-tenant isolation working correctly (tenant 2 couldn't access tenant 1's data)${NC}"
else
    echo -e "${RED}❌ Multi-tenant isolation failed (tenant 2 accessed tenant 1's data)${NC}"
    echo "Response: $TENANT2_RESP"
fi

# 5. Test error handling
echo -e "\n${YELLOW}=== Testing Error Handling ===${NC}"

# 5.1 Test with invalid JSON
echo -e "${YELLOW}Testing with invalid JSON payload${NC}"
INVALID_JSON="{invalid:json}"
INVALID_RESP=$(curl -s -X POST "$BASE_URL/webgis/map-setting/create" \
    -H "Content-Type: application/json" \
    -H "Cookie: $ADMIN_COOKIE" \
    -H "tenant-id: 1" \
    -d "$INVALID_JSON")

if [[ $INVALID_RESP == *"\"code\":500"* ]]; then
    echo -e "${GREEN}✅ Error handling for invalid JSON working correctly${NC}"
else
    echo -e "${RED}❌ Error handling for invalid JSON failed${NC}"
    echo "Response: $INVALID_RESP"
fi

# 5.2 Test with missing required field
echo -e "${YELLOW}Testing with missing required field${NC}"
MISSING_FIELD="{\"name\":\"Missing Fields Map\"}"
MISSING_RESP=$(curl -s -X POST "$BASE_URL/webgis/map-setting/create" \
    -H "Content-Type: application/json" \
    -H "Cookie: $ADMIN_COOKIE" \
    -H "tenant-id: 1" \
    -d "$MISSING_FIELD")

if [[ $MISSING_RESP == *"\"code\":400"* ]]; then
    echo -e "${GREEN}✅ Error handling for missing required field working correctly${NC}"
else
    echo -e "${RED}❌ Error handling for missing required field failed${NC}"
    echo "Response: $MISSING_RESP"
fi

echo -e "\n${GREEN}=== Testing Complete ===${NC}"
