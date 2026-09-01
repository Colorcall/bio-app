#!/bin/bash
# ==========================================
# 数据库完全重置脚本
# 用于全新环境测试
# ==========================================

# 数据库配置
DB_NAME="ruoyi_vue_pro"
DB_USER="root"
DB_PASS="123456"
DB_HOST="127.0.0.1"

# 颜色输出
GREEN='\033[0;32m'
BLUE='\033[0;34m'
RED='\033[0;31m'
YELLOW='\033[1;33m'
NC='\033[0m'

echo -e "${BLUE}========================================${NC}"
echo -e "${BLUE}数据库完全重置 - 全新环境测试${NC}"
echo -e "${BLUE}========================================${NC}"
echo ""

# 确认操作
echo -e "${YELLOW}⚠️  警告：此操作将删除所有数据！${NC}"
echo -e "${YELLOW}数据库: ${DB_NAME}${NC}"
read -p "确认继续？(yes/no): " confirm
if [ "$confirm" != "yes" ]; then
    echo -e "${RED}操作已取消${NC}"
    exit 0
fi

echo ""
echo -e "${GREEN}[1/13] 删除并重建数据库...${NC}"
mysql -h${DB_HOST} -u${DB_USER} -p${DB_PASS} --default-character-set=utf8mb4 -e "DROP DATABASE IF EXISTS \`${DB_NAME}\`;"
mysql -h${DB_HOST} -u${DB_USER} -p${DB_PASS} --default-character-set=utf8mb4 -e "CREATE DATABASE \`${DB_NAME}\` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"
echo -e "${GREEN}✓ 数据库已重建${NC}"
echo ""

# 导入基础系统表
echo -e "${GREEN}[2/13] 导入基础系统表 (ruoyi-vue-pro.sql)...${NC}"
mysql -h${DB_HOST} -u${DB_USER} -p${DB_PASS} --default-character-set=utf8mb4 ${DB_NAME} < sql/mysql/ruoyi-vue-pro.sql
echo -e "${GREEN}✓ 基础系统表导入完成${NC}"
echo ""

# 修复系统表字段约束问题（creator字段允许为空）
echo -e "${GREEN}[3/13] 修复系统表字段约束...${NC}"
mysql -h${DB_HOST} -u${DB_USER} -p${DB_PASS} --default-character-set=utf8mb4 ${DB_NAME} -e "
ALTER TABLE system_tenant_package MODIFY COLUMN creator varchar(64) DEFAULT '' COMMENT '创建者';
ALTER TABLE system_tenant MODIFY COLUMN creator varchar(64) DEFAULT '' COMMENT '创建者';
"
echo -e "${GREEN}✓ 系统表字段约束修复完成${NC}"
echo ""

# 导入Quartz定时任务表
echo -e "${GREEN}[4/13] 导入Quartz定时任务表...${NC}"
mysql -h${DB_HOST} -u${DB_USER} -p${DB_PASS} --default-character-set=utf8mb4 ${DB_NAME} < sql/mysql/quartz.sql
echo -e "${GREEN}✓ Quartz表导入完成${NC}"
echo ""

# 导入Bio模块
echo -e "${GREEN}[5/13] 导入Bio模块核心表结构...${NC}"
mysql -h${DB_HOST} -u${DB_USER} -p${DB_PASS} --default-character-set=utf8mb4 ${DB_NAME} < sql/bio/01_core_schema/01_bio_database_schema.sql
echo -e "${GREEN}✓ Bio模块表结构导入完成${NC}"
echo ""

echo -e "${GREEN}[6/13] 导入Bio模块菜单配置...${NC}"
mysql -h${DB_HOST} -u${DB_USER} -p${DB_PASS} --default-character-set=utf8mb4 ${DB_NAME} < sql/bio/02_menu_config/00_bio_complete_menu_import.sql
echo -e "${GREEN}✓ Bio菜单配置导入完成${NC}"
echo ""

# 导入WebGIS模块
echo -e "${GREEN}[7/13] 导入WebGIS模块...${NC}"
mysql -h${DB_HOST} -u${DB_USER} -p${DB_PASS} --default-character-set=utf8mb4 ${DB_NAME} < sql/webgis/01_core_schema/01_webgis_database_schema.sql
mysql -h${DB_HOST} -u${DB_USER} -p${DB_PASS} --default-character-set=utf8mb4 ${DB_NAME} < sql/webgis/02_menu_config/00_webgis_complete_menu_import.sql
mysql -h${DB_HOST} -u${DB_USER} -p${DB_PASS} --default-character-set=utf8mb4 ${DB_NAME} < sql/webgis/04_force_default_map_setting.sql
echo -e "${GREEN}✓ WebGIS模块导入完成${NC}"
echo ""

# 导入植物监测模块
echo -e "${GREEN}[8/13] 导入植物监测模块...${NC}"
mysql -h${DB_HOST} -u${DB_USER} -p${DB_PASS} --default-character-set=utf8mb4 ${DB_NAME} < sql/plant_monitor/01_core_schema/01_plant_monitor_database_schema.sql
mysql -h${DB_HOST} -u${DB_USER} -p${DB_PASS} --default-character-set=utf8mb4 ${DB_NAME} < sql/plant_monitor/02_menu_config/00_plant_monitor_complete_menu_import.sql
echo -e "${GREEN}✓ 植物监测模块导入完成${NC}"
echo ""

# 导入动物监测模块
echo -e "${GREEN}[9/13] 导入动物监测模块...${NC}"
mysql -h${DB_HOST} -u${DB_USER} -p${DB_PASS} --default-character-set=utf8mb4 ${DB_NAME} < sql/animal_monitor/01_schema/01_mammal_monitor_schema.sql
mysql -h${DB_HOST} -u${DB_USER} -p${DB_PASS} --default-character-set=utf8mb4 ${DB_NAME} < sql/animal_monitor/01_schema/02_bird_monitor_schema.sql
mysql -h${DB_HOST} -u${DB_USER} -p${DB_PASS} --default-character-set=utf8mb4 ${DB_NAME} < sql/animal_monitor/02_menu/00_animal_monitor_menu_import.sql
echo -e "${GREEN}✓ 动物监测模块导入完成${NC}"
echo ""

# 导入环境监测模块
echo -e "${GREEN}[10/13] 导入环境监测模块...${NC}"
mysql -h${DB_HOST} -u${DB_USER} -p${DB_PASS} --default-character-set=utf8mb4 ${DB_NAME} < sql/hjjc/01_environmental_monitoring_station.sql
mysql -h${DB_HOST} -u${DB_USER} -p${DB_PASS} --default-character-set=utf8mb4 ${DB_NAME} < sql/hjjc/02_environmental_monitoring_menu.sql
echo -e "${GREEN}✓ 环境监测模块导入完成${NC}"
echo ""

# 导入Portal门户模块
echo -e "${GREEN}[11/13] 导入Portal门户模块...${NC}"
mysql -h${DB_HOST} -u${DB_USER} -p${DB_PASS} --default-character-set=utf8mb4 ${DB_NAME} < sql/portal/01_core_schema/01_portal_database_schema.sql
mysql -h${DB_HOST} -u${DB_USER} -p${DB_PASS} --default-character-set=utf8mb4 ${DB_NAME} < sql/portal/02_menu_config/01_portal_complete_menu_import.sql
echo -e "${GREEN}✓ Portal门户模块导入完成${NC}"
echo ""

# Portal门户模块导入完成
echo ""

# 统计结果
echo -e "${BLUE}========================================${NC}"
echo -e "${BLUE}[12/13] 验证导入结果${NC}"
echo -e "${BLUE}========================================${NC}"
mysql -h${DB_HOST} -u${DB_USER} -p${DB_PASS} --default-character-set=utf8mb4 ${DB_NAME} -e "
SELECT 
    CASE 
        WHEN table_name LIKE 'bio_%' THEN 'Bio模块'
        WHEN table_name LIKE 'webgis_%' THEN 'WebGIS/环境监测模块'
        WHEN table_name LIKE 'plant_monitor_%' THEN '植物监测模块'
        WHEN table_name LIKE 'monitor_record_%' OR table_name LIKE 'mammal_%' THEN '兽类监测模块'
        WHEN table_name LIKE 'bird_%' THEN '鸟类监测模块'
        WHEN table_name LIKE 'portal_%' THEN 'Portal门户模块'
        WHEN table_name LIKE 'system_%' THEN '系统模块'
        WHEN table_name LIKE 'infra_%' THEN '基础设施模块'
        WHEN table_name LIKE 'ACT_%' THEN 'Flowable工作流'
        WHEN table_name LIKE 'QRTZ_%' THEN 'Quartz定时任务'
        ELSE '其他模块'
    END AS 模块,
    COUNT(*) AS 表数量
FROM information_schema.tables 
WHERE table_schema = '${DB_NAME}'
GROUP BY 模块
ORDER BY 表数量 DESC;
"

echo ""
mysql -h${DB_HOST} -u${DB_USER} -p${DB_PASS} --default-character-set=utf8mb4 ${DB_NAME} -e "
SELECT CONCAT('✓ 总计: ', COUNT(*), ' 张表') AS 状态
FROM information_schema.tables 
WHERE table_schema = '${DB_NAME}';
"

echo ""
echo -e "${GREEN}========================================${NC}"
echo -e "${GREEN}✓ 数据库重置完成！${NC}"
echo -e "${GREEN}========================================${NC}"
echo ""
echo -e "${YELLOW}========================================${NC}"
echo -e "${YELLOW}下一步操作（自动执行）${NC}"
echo -e "${YELLOW}========================================${NC}"

# 清除Redis缓存
echo -e "${GREEN}清除Redis缓存...${NC}"
redis-cli FLUSHALL > /dev/null 2>&1 && echo -e "${GREEN}✓ Redis缓存已清除${NC}" || echo -e "${YELLOW}⚠ Redis未运行或清除失败${NC}"

echo ""
echo -e "${YELLOW}========================================${NC}"
echo -e "${YELLOW}后续部署步骤${NC}"
echo -e "${YELLOW}========================================${NC}"
echo -e "1. ${BLUE}编译后端${NC}:"
echo -e "   mvn clean compile package -Dmaven.test.skip=true"
echo ""
echo -e "2. ${BLUE}启动后端${NC} (端口 48080):"
echo -e "   nohup java -jar yudao-server/target/yudao-server.jar --server.port=48080 > ~/logs/yudao-server.log 2>&1 &"
echo -e "   ${YELLOW}等待约30-40秒后端完全启动${NC}"
echo ""
echo -e "3. ${BLUE}启动Vue3管理后台${NC} (端口 5175):"
echo -e "   cd yudao-ui/yudao-ui-admin-vue3"
echo -e "   npm install  # 首次运行需要安装依赖"
echo -e "   npm run dev"
echo ""
echo -e "4. ${BLUE}启动React门户网站${NC} (端口 3000，可选):"
echo -e "   cd yudao-ui-portal-react"
echo -e "   npm install  # 首次运行需要安装依赖"
echo -e "   npm run dev"
echo ""
echo -e "5. ${BLUE}登录系统${NC}:"
echo -e "   管理后台: ${GREEN}http://localhost:5175${NC}"
echo -e "   门户网站: ${GREEN}http://localhost:3000${NC}"
echo -e "   账号: ${GREEN}admin${NC}"
echo -e "   密码: ${GREEN}admin123${NC}"
echo ""
echo -e "${GREEN}========================================${NC}"
echo -e "${GREEN}✓ 数据库重置完成！${NC}"
echo -e "${GREEN}  数据库: ${DB_NAME}${NC}"
echo -e "${GREEN}  总计: ~150张表${NC}"
echo -e "${GREEN}  包含模块: Bio、WebGIS、植物监测、动物监测、环境监测、Portal${NC}"
echo -e "${GREEN}========================================${NC}"
echo ""
