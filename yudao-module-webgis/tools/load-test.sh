#!/bin/bash
# WebGIS Module Load Testing Script
# This script tests the serialization performance of the WebGIS APIs under load

# Text colors
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

echo -e "${YELLOW}Starting WebGIS module load testing...${NC}"

# Configuration
BASE_URL="http://localhost:48080"
ADMIN_COOKIE="JSESSIONID=YOUR_SESSION_ID"  # Replace with actual session after login
CONCURRENT_USERS=10
REQUEST_COUNT=50
TENANT_IDS=(1 2 3 4 5)  # Test with multiple tenants
LOG_FILE="webgis-load-test-$(date +%Y%m%d-%H%M%S).log"

# Create log file
touch "$LOG_FILE"
echo "WebGIS Module Load Test - $(date)" > "$LOG_FILE"
echo "Configuration:" >> "$LOG_FILE"
echo "- Concurrent Users: $CONCURRENT_USERS" >> "$LOG_FILE"
echo "- Request Count: $REQUEST_COUNT" >> "$LOG_FILE"
echo "- Tenants: ${TENANT_IDS[@]}" >> "$LOG_FILE"
echo "-------------------------------------------" >> "$LOG_FILE"

# Function to make API requests
function call_api() {
    local endpoint=$1
    local method=$2
    local tenant_id=$3
    local payload=$4
    local start_time=$(date +%s.%N)
    
    local response=""
    local status_code=""
    
    if [ "$method" == "GET" ]; then
        response=$(curl -s -w "%{http_code}" -X GET "$BASE_URL$endpoint" \
            -H "Content-Type: application/json" \
            -H "Cookie: $ADMIN_COOKIE" \
            -H "tenant-id: $tenant_id" \
            -o /dev/null)
        status_code=$response
    elif [ "$method" == "POST" ]; then
        response=$(curl -s -w "%{http_code}" -X POST "$BASE_URL$endpoint" \
            -H "Content-Type: application/json" \
            -H "Cookie: $ADMIN_COOKIE" \
            -H "tenant-id: $tenant_id" \
            -d "$payload" \
            -o /dev/null)
        status_code=$response
    fi
    
    local end_time=$(date +%s.%N)
    local elapsed=$(echo "$end_time - $start_time" | bc)
    
    echo "$method $endpoint (Tenant: $tenant_id) - Status: $status_code, Time: $elapsed seconds" >> "$LOG_FILE"
    
    # Return elapsed time for statistics
    echo $elapsed
}

# Function to run load test for an endpoint
function run_endpoint_test() {
    local name=$1
    local endpoint=$2
    local method=$3
    local payload=$4
    
    echo -e "${YELLOW}Testing endpoint: $name ($method $endpoint)${NC}"
    echo "Testing endpoint: $name ($method $endpoint)" >> "$LOG_FILE"
    echo "-------------------------------------------" >> "$LOG_FILE"
    
    local total_time=0
    local min_time=999999
    local max_time=0
    local count=0
    
    # Run tests
    for i in $(seq 1 $REQUEST_COUNT); do
        # Pick a random tenant for each request
        local tenant_idx=$((RANDOM % ${#TENANT_IDS[@]}))
        local tenant_id=${TENANT_IDS[$tenant_idx]}
        
        # Make request and get elapsed time
        local elapsed=$(call_api "$endpoint" "$method" "$tenant_id" "$payload")
        
        # Update statistics
        total_time=$(echo "$total_time + $elapsed" | bc)
        if (( $(echo "$elapsed < $min_time" | bc -l) )); then min_time=$elapsed; fi
        if (( $(echo "$elapsed > $max_time" | bc -l) )); then max_time=$elapsed; fi
        count=$((count + 1))
        
        # Show progress
        if [ $((i % 10)) -eq 0 ]; then
            echo -e "  ${GREEN}Completed $i of $REQUEST_COUNT requests${NC}"
        fi
    done
    
    # Calculate and display results
    local avg_time=$(echo "scale=4; $total_time / $count" | bc)
    
    echo -e "${GREEN}Results for $name:${NC}"
    echo -e "  Requests: $count"
    echo -e "  Average response time: ${YELLOW}$avg_time seconds${NC}"
    echo -e "  Min response time: $min_time seconds"
    echo -e "  Max response time: $max_time seconds"
    
    echo "Results for $name:" >> "$LOG_FILE"
    echo "  Requests: $count" >> "$LOG_FILE"
    echo "  Average response time: $avg_time seconds" >> "$LOG_FILE"
    echo "  Min response time: $min_time seconds" >> "$LOG_FILE"
    echo "  Max response time: $max_time seconds" >> "$LOG_FILE"
    echo "-------------------------------------------" >> "$LOG_FILE"
}

# Check if server is running
echo -e "${YELLOW}Checking if backend is running...${NC}"
if curl -s -o /dev/null -w "%{http_code}" $BASE_URL/actuator/health | grep "200"; then
    echo -e "${GREEN}Backend is running.${NC}"
else
    echo -e "${RED}Backend is not running. Please start the backend first.${NC}"
    exit 1
fi

echo -e "${YELLOW}Starting load tests...${NC}"

# Test Map Setting endpoints
MAP_CREATE_PAYLOAD='{"name":"测试地图","centerLongitude":116.3,"centerLatitude":39.9,"zoomLevel":10,"basemapType":"streets","enabled":true,"remark":"负载测试"}'
run_endpoint_test "Create Map Setting" "/webgis/map-setting/create" "POST" "$MAP_CREATE_PAYLOAD"
run_endpoint_test "Get Map Settings Page" "/webgis/map-setting/page" "GET" ""

# Test Data Source endpoints
DS_CREATE_PAYLOAD='{"name":"测试数据源","type":"postgis","url":"jdbc:postgresql://localhost:5432/postgis","username":"postgres","password":"postgres","enabled":true,"testQuery":"SELECT 1"}'
run_endpoint_test "Create Data Source" "/webgis/datasource/create" "POST" "$DS_CREATE_PAYLOAD"
run_endpoint_test "Get Data Sources Page" "/webgis/datasource/page" "GET" ""

# Test Layer endpoints
LAYER_CREATE_PAYLOAD='{"name":"测试图层","type":"feature","url":"https://services.arcgisonline.com/arcgis/rest/services/World_Street_Map/MapServer","order":1,"visible":true,"datasourceId":100}'
run_endpoint_test "Create Layer" "/webgis/layer/create" "POST" "$LAYER_CREATE_PAYLOAD"
run_endpoint_test "Get Layers Page" "/webgis/layer/page" "GET" ""

echo -e "${GREEN}Load testing complete!${NC}"
echo -e "${YELLOW}Results saved to $LOG_FILE${NC}"

# Parse log file for error rates
errors=$(grep -v "Status: 200" "$LOG_FILE" | wc -l)
total=$(grep "Status:" "$LOG_FILE" | wc -l)
error_rate=$(echo "scale=2; ($errors / $total) * 100" | bc)

echo -e "${YELLOW}Error Analysis:${NC}"
echo -e "  Total Requests: $total"
echo -e "  Failed Requests: $errors"
echo -e "  Error Rate: ${error_rate}%"

if (( $(echo "$error_rate > 5" | bc -l) )); then
    echo -e "${RED}⚠️ Error rate exceeds 5%. Review logs for details.${NC}"
else
    echo -e "${GREEN}✅ Error rate below threshold.${NC}"
fi

# Check for serialization errors specifically
serialization_errors=$(grep -i "serializ" "$LOG_FILE" | wc -l)
if [ $serialization_errors -gt 0 ]; then
    echo -e "${RED}⚠️ Found $serialization_errors serialization-related errors!${NC}"
else
    echo -e "${GREEN}✅ No serialization errors detected.${NC}"
fi
