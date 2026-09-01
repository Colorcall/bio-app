#!/bin/bash

# Phase 5 API Testing Script
# Tests Export, Geocoding, and Bookmark APIs

BASE_URL="http://localhost:48080"
TENANT_ID="1"
TOKEN=""

echo "=========================================="
echo "Phase 5 WebGIS API Testing"
echo "=========================================="

# Login to get token
echo -e "\n1. Logging in to get access token..."
LOGIN_RESPONSE=$(curl -s -X POST "${BASE_URL}/admin-api/system/auth/login" \
  -H "Content-Type: application/json" \
  -H "tenant-id: ${TENANT_ID}" \
  -d '{
    "username": "admin",
    "password": "admin123"
  }')

TOKEN=$(echo $LOGIN_RESPONSE | grep -o '"accessToken":"[^"]*' | cut -d'"' -f4)

if [ -z "$TOKEN" ]; then
    echo "❌ Login failed! Response: $LOGIN_RESPONSE"
    exit 1
fi

echo "✅ Login successful! Token: ${TOKEN:0:20}..."

# Test Bookmark APIs
echo -e "\n=========================================="
echo "Testing Bookmark APIs"
echo "=========================================="

# Create Bookmark
echo -e "\n2. Creating a bookmark..."
CREATE_BOOKMARK=$(curl -s -X POST "${BASE_URL}/admin-api/webgis/bookmark/create" \
  -H "Content-Type: application/json" \
  -H "tenant-id: ${TENANT_ID}" \
  -H "Authorization: Bearer ${TOKEN}" \
  -d '{
    "name": "Beijing Tiananmen",
    "centerLongitude": 116.397428,
    "centerLatitude": 39.90923,
    "zoomLevel": 15,
    "description": "Tiananmen Square, Beijing",
    "isShared": false
  }')

echo "Response: $CREATE_BOOKMARK"
BOOKMARK_ID=$(echo $CREATE_BOOKMARK | grep -o '"data":[0-9]*' | grep -o '[0-9]*')

if [ -n "$BOOKMARK_ID" ]; then
    echo "✅ Bookmark created successfully! ID: $BOOKMARK_ID"
else
    echo "❌ Failed to create bookmark"
fi

# Get Bookmark
if [ -n "$BOOKMARK_ID" ]; then
    echo -e "\n3. Getting bookmark details..."
    GET_BOOKMARK=$(curl -s -X GET "${BASE_URL}/admin-api/webgis/bookmark/get?id=${BOOKMARK_ID}" \
      -H "tenant-id: ${TENANT_ID}" \
      -H "Authorization: Bearer ${TOKEN}")
    echo "Response: $GET_BOOKMARK"
    
    if echo "$GET_BOOKMARK" | grep -q "Beijing Tiananmen"; then
        echo "✅ Bookmark retrieved successfully!"
    else
        echo "❌ Failed to retrieve bookmark"
    fi
fi

# Update Bookmark
if [ -n "$BOOKMARK_ID" ]; then
    echo -e "\n4. Updating bookmark..."
    UPDATE_BOOKMARK=$(curl -s -X PUT "${BASE_URL}/admin-api/webgis/bookmark/update" \
      -H "Content-Type: application/json" \
      -H "tenant-id: ${TENANT_ID}" \
      -H "Authorization: Bearer ${TOKEN}" \
      -d "{
        \"id\": ${BOOKMARK_ID},
        \"name\": \"Beijing Tiananmen Updated\",
        \"description\": \"Updated description\",
        \"isShared\": true
      }")
    echo "Response: $UPDATE_BOOKMARK"
    
    if echo "$UPDATE_BOOKMARK" | grep -q '"code":0'; then
        echo "✅ Bookmark updated successfully!"
    else
        echo "❌ Failed to update bookmark"
    fi
fi

# Get Bookmark Page
echo -e "\n5. Getting bookmark page..."
GET_PAGE=$(curl -s -X GET "${BASE_URL}/admin-api/webgis/bookmark/page?pageNo=1&pageSize=10" \
  -H "tenant-id: ${TENANT_ID}" \
  -H "Authorization: Bearer ${TOKEN}")
echo "Response: $GET_PAGE"

if echo "$GET_PAGE" | grep -q '"code":0'; then
    echo "✅ Bookmark page retrieved successfully!"
else
    echo "❌ Failed to retrieve bookmark page"
fi

# Test Geocoding APIs
echo -e "\n=========================================="
echo "Testing Geocoding APIs"
echo "=========================================="

# Search Address
echo -e "\n6. Searching for 'Beijing'..."
GEOCODE_SEARCH=$(curl -s -X GET "${BASE_URL}/admin-api/webgis/geocode/search?query=Beijing&limit=5" \
  -H "tenant-id: ${TENANT_ID}" \
  -H "Authorization: Bearer ${TOKEN}")
echo "Response: $GEOCODE_SEARCH"

if echo "$GEOCODE_SEARCH" | grep -q '"code":0'; then
    echo "✅ Geocoding search successful!"
else
    echo "❌ Geocoding search failed"
fi

# Reverse Geocoding
echo -e "\n7. Reverse geocoding (116.397428, 39.90923)..."
REVERSE_GEOCODE=$(curl -s -X GET "${BASE_URL}/admin-api/webgis/geocode/reverse?longitude=116.397428&latitude=39.90923" \
  -H "tenant-id: ${TENANT_ID}" \
  -H "Authorization: Bearer ${TOKEN}")
echo "Response: $REVERSE_GEOCODE"

if echo "$REVERSE_GEOCODE" | grep -q '"code":0'; then
    echo "✅ Reverse geocoding successful!"
else
    echo "❌ Reverse geocoding failed"
fi

# Test Export APIs
echo -e "\n=========================================="
echo "Testing Export APIs"
echo "=========================================="

# Export GeoJSON
echo -e "\n8. Testing GeoJSON export..."
EXPORT_GEOJSON=$(curl -s -X POST "${BASE_URL}/admin-api/webgis/export/geojson" \
  -H "Content-Type: application/json" \
  -H "tenant-id: ${TENANT_ID}" \
  -H "Authorization: Bearer ${TOKEN}" \
  -d '{
    "fileName": "test_export",
    "features": [
      {
        "id": "1",
        "geometry": "{\"type\":\"Point\",\"coordinates\":[116.397428,39.90923]}",
        "properties": {"name": "Beijing", "type": "capital"}
      }
    ],
    "crs": "EPSG:4326",
    "includeProperties": true
  }' -w "\nHTTP Status: %{http_code}\n")

echo "Response: $EXPORT_GEOJSON"

if echo "$EXPORT_GEOJSON" | grep -q "FeatureCollection"; then
    echo "✅ GeoJSON export successful!"
else
    echo "⚠️  GeoJSON export response received (check format)"
fi

# Export KML
echo -e "\n9. Testing KML export..."
EXPORT_KML=$(curl -s -X POST "${BASE_URL}/admin-api/webgis/export/kml" \
  -H "Content-Type: application/json" \
  -H "tenant-id: ${TENANT_ID}" \
  -H "Authorization: Bearer ${TOKEN}" \
  -d '{
    "fileName": "test_export",
    "features": [
      {
        "id": "1",
        "geometry": "{\"type\":\"Point\",\"coordinates\":[116.397428,39.90923]}",
        "properties": {"name": "Beijing"}
      }
    ]
  }' -w "\nHTTP Status: %{http_code}\n")

echo "Response: $EXPORT_KML"

if echo "$EXPORT_KML" | grep -q "kml"; then
    echo "✅ KML export successful!"
else
    echo "⚠️  KML export response received (check format)"
fi

# Export CSV
echo -e "\n10. Testing CSV export..."
EXPORT_CSV=$(curl -s -X POST "${BASE_URL}/admin-api/webgis/export/csv" \
  -H "Content-Type: application/json" \
  -H "tenant-id: ${TENANT_ID}" \
  -H "Authorization: Bearer ${TOKEN}" \
  -d '{
    "fileName": "test_export",
    "features": [
      {
        "id": "1",
        "geometry": "{\"type\":\"Point\",\"coordinates\":[116.397428,39.90923]}",
        "properties": {"name": "Beijing", "population": "21540000"}
      }
    ]
  }' -w "\nHTTP Status: %{http_code}\n")

echo "Response: $EXPORT_CSV"

if echo "$EXPORT_CSV" | grep -q "name,population"; then
    echo "✅ CSV export successful!"
else
    echo "⚠️  CSV export response received (check format)"
fi

# Delete Bookmark (cleanup)
if [ -n "$BOOKMARK_ID" ]; then
    echo -e "\n11. Cleaning up - deleting bookmark..."
    DELETE_BOOKMARK=$(curl -s -X DELETE "${BASE_URL}/admin-api/webgis/bookmark/delete?id=${BOOKMARK_ID}" \
      -H "tenant-id: ${TENANT_ID}" \
      -H "Authorization: Bearer ${TOKEN}")
    echo "Response: $DELETE_BOOKMARK"
    
    if echo "$DELETE_BOOKMARK" | grep -q '"code":0'; then
        echo "✅ Bookmark deleted successfully!"
    else
        echo "❌ Failed to delete bookmark"
    fi
fi

echo -e "\n=========================================="
echo "Phase 5 API Testing Complete!"
echo "=========================================="
