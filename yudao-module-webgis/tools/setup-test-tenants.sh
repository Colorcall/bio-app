#!/bin/bash
# Setup multiple test tenants for WebGIS module testing
# This script creates test tenants and populates them with sample data

# Text colors
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

echo -e "${YELLOW}Setting up multiple test tenants for WebGIS module...${NC}"

# Database connection details
DB_USER="root"
DB_PASS="123456"
DB_NAME="ruoyi_vue_pro"

# Create tenants and sample data
create_tenant() {
    local tenant_id=$1
    local tenant_name=$2
    
    echo -e "${YELLOW}Creating tenant: ${tenant_name} (ID: ${tenant_id})${NC}"
    
    # Insert tenant record (assuming system_tenant table exists)
    mysql -u${DB_USER} -p${DB_PASS} ${DB_NAME} -e "
        INSERT IGNORE INTO system_tenant (id, name, contact_user_id, contact_name, status, package_id, expire_time, 
            account_count, creator, create_time, updater, update_time, deleted) 
        VALUES (${tenant_id}, '${tenant_name}', 1, 'Admin User', 0, 1, '2099-12-31 23:59:59', 
            20, 'admin', NOW(), 'admin', NOW(), 0);
    "
    
    # Create WebGIS data for this tenant
    
    # 1. Map Settings
    echo -e "  Creating map settings..."
    mysql -u${DB_USER} -p${DB_PASS} ${DB_NAME} -e "
        INSERT INTO webgis_map_setting (name, center_longitude, center_latitude, zoom_level, basemap_type, 
            enabled, remark, tenant_id, creator, create_time, updater, update_time, deleted) 
        VALUES 
            ('测试地图 1', 116.3, 39.9, 10, 'streets', 1, '${tenant_name} 测试地图1', ${tenant_id}, 'admin', 
                NOW(), 'admin', NOW(), 0),
            ('测试地图 2', 121.4, 31.2, 12, 'satellite', 1, '${tenant_name} 测试地图2', ${tenant_id}, 'admin', 
                NOW(), 'admin', NOW(), 0);
    "
    
    # 2. Data Sources
    echo -e "  Creating data sources..."
    mysql -u${DB_USER} -p${DB_PASS} ${DB_NAME} -e "
        INSERT INTO webgis_datasource (name, type, url, username, password, 
            enabled, test_query, tenant_id, creator, create_time, updater, update_time, deleted) 
        VALUES 
            ('PostGIS测试', 'postgis', 'jdbc:postgresql://localhost:5432/postgis', 'postgres', 'postgres', 
                1, 'SELECT 1', ${tenant_id}, 'admin', NOW(), 'admin', NOW(), 0),
            ('MySQL测试', 'mysql', 'jdbc:mysql://localhost:3306/test', 'root', '123456', 
                1, 'SELECT 1', ${tenant_id}, 'admin', NOW(), 'admin', NOW(), 0);
    "
    
    # Get the data source IDs 
    local ds_ids=$(mysql -u${DB_USER} -p${DB_PASS} ${DB_NAME} -s -N -e "
        SELECT id FROM webgis_datasource WHERE tenant_id = ${tenant_id} ORDER BY id;
    ")
    
    # Convert to array
    read -r -a ds_array <<< "$ds_ids"
    
    # 3. Layers
    echo -e "  Creating layers..."
    mysql -u${DB_USER} -p${DB_PASS} ${DB_NAME} -e "
        INSERT INTO webgis_layer (name, type, url, \`order\`, visible, 
            datasource_id, tenant_id, creator, create_time, updater, update_time, deleted) 
        VALUES 
            ('基础底图', 'basemap', 'https://services.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer', 
                0, 1, NULL, ${tenant_id}, 'admin', NOW(), 'admin', NOW(), 0),
            ('卫星影像', 'imagery', 'https://services.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer', 
                1, 1, NULL, ${tenant_id}, 'admin', NOW(), 'admin', NOW(), 0),
            ('POI数据', 'feature', 'https://services.arcgisonline.com/arcgis/rest/services/Specialty/Soil_Survey_Map/MapServer/0', 
                2, 1, ${ds_array[0]}, ${tenant_id}, 'admin', NOW(), 'admin', NOW(), 0),
            ('行政区', 'feature', 'https://services.arcgisonline.com/arcgis/rest/services/Reference/World_Boundaries_and_Places/MapServer', 
                3, 1, ${ds_array[1]}, ${tenant_id}, 'admin', NOW(), 'admin', NOW(), 0);
    "
    
    echo -e "${GREEN}✅ Tenant ${tenant_name} (ID: ${tenant_id}) created successfully with WebGIS data!${NC}"
}

# Clear existing test data first
echo -e "${YELLOW}Cleaning up existing test data...${NC}"
mysql -u${DB_USER} -p${DB_PASS} ${DB_NAME} -e "
    DELETE FROM webgis_layer WHERE tenant_id IN (2, 3, 4, 5);
    DELETE FROM webgis_datasource WHERE tenant_id IN (2, 3, 4, 5);
    DELETE FROM webgis_map_setting WHERE tenant_id IN (2, 3, 4, 5);
    DELETE FROM system_tenant WHERE id IN (2, 3, 4, 5);
"

# Create multiple test tenants
create_tenant 2 "测试租户A"
create_tenant 3 "测试租户B"
create_tenant 4 "测试租户C"
create_tenant 5 "测试租户D"

echo -e "${GREEN}✅ Multi-tenant test environment setup complete!${NC}"
echo -e "${YELLOW}Created 4 test tenants with sample WebGIS data.${NC}"
