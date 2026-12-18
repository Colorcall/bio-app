package cn.iocoder.yudao.module.webgis.biz.service.geoserver;

import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;

import java.util.Map;

/**
 * GeoServer 客户端接口
 *
 * 后续将基于此接口实现对 GeoServer WMS/WFS/WMTS 等服务的调用，
 * 当前阶段仅提供最小骨架，方便后续在不破坏结构的情况下逐步扩展。
 */
public interface GeoServerClient {

    /**
     * 调用 GeoServer WMS 服务，返回原始响应。
     *
     * @param baseUrl      GeoServer 基础地址
     * @param username     用户名
     * @param password     密码
     * @param queryParams  请求查询参数
     * @param extraHeaders 附加请求头（可选）
     * @return WMS 响应（例如图片二进制流）
     */
    ResponseEntity<byte[]> invokeWms(String baseUrl, String username, String password, Map<String, String> queryParams,
            HttpHeaders extraHeaders);

    /**
     * 调用 GeoServer WMS 服务（支持workspace虚拟服务），返回原始响应。
     *
     * @param baseUrl      GeoServer 基础地址
     * @param username     用户名
     * @param password     密码
     * @param workspace    工作空间名称（可选，如果提供则使用 /{workspace}/wms 端点）
     * @param queryParams  请求查询参数
     * @param extraHeaders 附加请求头（可选）
     * @return WMS 响应（例如图片二进制流）
     */
    ResponseEntity<byte[]> invokeWms(String baseUrl, String username, String password, String workspace,
            Map<String, String> queryParams, HttpHeaders extraHeaders);

    /**
     * 调用 GeoServer WFS 服务，返回原始响应。
     *
     * @param baseUrl      GeoServer 基础地址
     * @param username     用户名
     * @param password     密码
     * @param queryParams  请求查询参数
     * @param extraHeaders 附加请求头（可选）
     * @return WFS 响应（通常为 XML 或 JSON）
     */
    ResponseEntity<byte[]> invokeWfs(String baseUrl, String username, String password, Map<String, String> queryParams,
            HttpHeaders extraHeaders);

    /**
     * 调用 GeoServer WMS 服务，返回原始响应。
     *
     * 后续实现中会根据数据源与图层配置构建目标 URL 和参数，
     * 并通过代理控制器对外提供访问。
     *
     * @param queryParams  请求查询参数
     * @param extraHeaders 附加请求头（可选）
     * @return WMS 响应（例如图片二进制流）
     */
    ResponseEntity<byte[]> invokeWms(Map<String, String> queryParams, HttpHeaders extraHeaders);

    /**
     * 调用 GeoServer WFS 服务，返回原始响应。
     *
     * @param queryParams  请求查询参数
     * @param extraHeaders 附加请求头（可选）
     * @return WFS 响应（通常为 XML 或 JSON）
     */
    ResponseEntity<byte[]> invokeWfs(Map<String, String> queryParams, HttpHeaders extraHeaders);

    /**
     * 获取 GeoServer 图例图片 (GetLegendGraphic)
     *
     * @param baseUrl      GeoServer 基础地址
     * @param username     用户名
     * @param password     密码
     * @param layer        图层名称 (workspace:layerName 格式)
     * @param style        样式名称（可选）
     * @param width        图例宽度
     * @param height       图例高度
     * @param format       输出格式 (image/png, image/jpeg 等)
     * @return 图例图片二进制数据
     */
    ResponseEntity<byte[]> getLegendGraphic(String baseUrl, String username, String password,
            String layer, String style, Integer width, Integer height, String format);

    /**
     * 获取 GeoServer GetCapabilities
     *
     * @param baseUrl      GeoServer 基础地址
     * @param username     用户名
     * @param password     密码
     * @param service      服务类型 (WMS, WFS, WMTS)
     * @return GetCapabilities XML 响应
     */
    ResponseEntity<byte[]> getCapabilities(String baseUrl, String username, String password, String service);

    /**
     * 获取 WFS GetFeature (查询要素)
     *
     * @param baseUrl      GeoServer 基础地址
     * @param username     用户名
     * @param password     密码
     * @param typeName     图层类型名称
     * @param outputFormat 输出格式 (application/json 等)
     * @param cqlFilter    CQL 过滤条件（可选）
     * @param maxFeatures  最大要素数量
     * @param bbox         边界框（可选）
     * @return GeoJSON 或 GML 响应
     */
    ResponseEntity<byte[]> getFeature(String baseUrl, String username, String password,
            String typeName, String outputFormat, String cqlFilter, Integer maxFeatures, String bbox);

    /**
     * 调用 GeoServer WMTS 服务
     *
     * @param baseUrl      GeoServer 基础地址
     * @param username     用户名
     * @param password     密码
     * @param queryParams  请求查询参数
     * @param extraHeaders 附加请求头（可选）
     * @return WMTS 响应（瓦片图片或 XML）
     */
    ResponseEntity<byte[]> invokeWmts(String baseUrl, String username, String password,
            Map<String, String> queryParams, HttpHeaders extraHeaders);

    /**
     * 获取 GeoServer 图层样式列表
     *
     * @param baseUrl   GeoServer 基础地址
     * @param username  用户名
     * @param password  密码
     * @param workspace 工作空间（可选）
     * @param layer     图层名称
     * @return 样式列表 JSON 响应
     */
    ResponseEntity<byte[]> getLayerStyles(String baseUrl, String username, String password,
            String workspace, String layer);

    /**
     * 获取 SLD 样式内容
     *
     * @param baseUrl   GeoServer 基础地址
     * @param username  用户名
     * @param password  密码
     * @param styleName 样式名称
     * @return SLD XML 内容
     */
    ResponseEntity<byte[]> getStyle(String baseUrl, String username, String password, String styleName);

    /**
     * 快速健康检查：以 3 秒超时调用 GetCapabilities，适用于 /ping 端点。
     *
     * @param baseUrl  GeoServer 基础地址
     * @param username 用户名
     * @param password 密码
     * @return HTTP 状态码（2xx 表示可达）
     */
    int ping(String baseUrl, String username, String password);

    /**
     * 执行空间查询 (WFS GetFeature with spatial filter)
     *
     * @param baseUrl         GeoServer 基础地址
     * @param username        用户名
     * @param password        密码
     * @param typeName        图层类型名称
     * @param spatialOperator 空间操作类型 (INTERSECTS, WITHIN, CONTAINS, DWITHIN)
     * @param geometry        查询几何体 (WKT 格式)
     * @param bufferDistance  缓冲距离 (仅用于 DWITHIN)
     * @param cqlFilter       额外的 CQL 过滤条件
     * @param maxFeatures     最大要素数量
     * @param propertyNames   返回的属性字段
     * @param sortBy          排序字段
     * @param sortOrder       排序方向
     * @param geometryColumn  几何列名称 (默认为 the_geom)
     * @return GeoJSON 响应
     */
    ResponseEntity<byte[]> spatialQuery(String baseUrl, String username, String password,
            String typeName, String spatialOperator, String geometry, Double bufferDistance,
            String cqlFilter, Integer maxFeatures, String propertyNames, String sortBy, String sortOrder,
            String geometryColumn);
}
