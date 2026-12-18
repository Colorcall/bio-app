package cn.iocoder.yudao.module.webgis.biz.framework.cache;

/**
 * WebGIS 模块缓存常量定义
 * 
 * <p>定义所有缓存名称和 TTL 配置
 * 
 * @author Cascade
 */
public interface WebGISCacheConstants {

    // ========== 缓存名称 ==========
    
    /**
     * 图层缓存 - 按ID查询
     * 格式: webgis:layer:id:{tenantId}:{layerId}
     */
    String LAYER_BY_ID = "webgis:layer:id";
    
    /**
     * 图层缓存 - 按名称查询
     * 格式: webgis:layer:name:{tenantId}:{layerName}
     */
    String LAYER_BY_NAME = "webgis:layer:name";
    
    /**
     * 图层列表缓存 - 租户级别
     * 格式: webgis:layer:list:{tenantId}
     */
    String LAYER_LIST = "webgis:layer:list";
    
    /**
     * 数据源缓存 - 按ID查询
     * 格式: webgis:datasource:id:{tenantId}:{datasourceId}
     */
    String DATASOURCE_BY_ID = "webgis:datasource:id";
    
    /**
     * 数据源缓存 - 按名称查询
     * 格式: webgis:datasource:name:{tenantId}:{datasourceName}
     */
    String DATASOURCE_BY_NAME = "webgis:datasource:name";
    
    /**
     * 数据源列表缓存 - 租户级别
     * 格式: webgis:datasource:list:{tenantId}
     */
    String DATASOURCE_LIST = "webgis:datasource:list";
    
    /**
     * 地图设置缓存 - 按ID查询
     * 格式: webgis:mapsetting:id:{tenantId}:{mapSettingId}
     */
    String MAP_SETTING_BY_ID = "webgis:mapsetting:id";
    
    /**
     * 地图设置缓存 - 默认设置
     * 格式: webgis:mapsetting:default:{tenantId}
     */
    String MAP_SETTING_DEFAULT = "webgis:mapsetting:default";

    /**
     * GeoServer 瓦片缓存
     * 格式: webgis:geoserver:tile:{tenantId}:{datasourceId}:{service}:{hash}
     */
    String GEOSERVER_TILE = "webgis:geoserver:tile";

    /**
     * GeoServer Capabilities 解析结果缓存
     * 格式: webgis:geoserver:capabilities:{tenantId}:{datasourceId}:{service}
     */
    String GEOSERVER_CAPABILITIES = "webgis:geoserver:capabilities";

    // ========== 缓存 TTL (秒) ==========
    
    /**
     * 图层缓存 TTL: 30 分钟
     * 图层配置相对稳定，可以缓存较长时间
     */
    long LAYER_CACHE_TTL_SECONDS = 30 * 60;
    
    /**
     * 数据源缓存 TTL: 1 小时
     * 数据源配置很少变化，可以缓存更长时间
     */
    long DATASOURCE_CACHE_TTL_SECONDS = 60 * 60;
    
    /**
     * 地图设置缓存 TTL: 1 小时
     * 地图设置很少变化
     */
    long MAP_SETTING_CACHE_TTL_SECONDS = 60 * 60;
    
    /**
     * 列表缓存 TTL: 5 分钟
     * 列表可能因新增/删除而变化，缓存时间较短
     */
    long LIST_CACHE_TTL_SECONDS = 5 * 60;

    /**
     * GeoServer 瓦片缓存 TTL: 5 分钟
     */
    long GEOSERVER_TILE_CACHE_TTL_SECONDS = 5 * 60;

    /**
     * GeoServer Capabilities 缓存 TTL: 10 分钟
     */
    long GEOSERVER_CAPABILITIES_CACHE_TTL_SECONDS = 10 * 60;
}
