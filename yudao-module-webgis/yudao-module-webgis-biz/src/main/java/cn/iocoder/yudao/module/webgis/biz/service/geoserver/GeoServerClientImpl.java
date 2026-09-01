package cn.iocoder.yudao.module.webgis.biz.service.geoserver;

import cn.iocoder.yudao.module.webgis.biz.config.WebgisGeoServerProperties;
import lombok.extern.slf4j.Slf4j;
import org.apache.http.client.config.RequestConfig;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClientBuilder;
import org.apache.http.impl.conn.PoolingHttpClientConnectionManager;
import org.springframework.http.*;
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import javax.annotation.PostConstruct;
import javax.annotation.PreDestroy;
import javax.annotation.Resource;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * GeoServer 客户端实现（优化版）
 *
 * 功能特性：
 * - HTTP 连接池：复用连接，减少 TCP 握手开销
 * - 超时配置：连接超时、读取超时可配置
 * - 自动重试：连接失败时自动清理过期连接
 * - 支持 Basic Auth
 * - 支持多数据源路由
 *
 * 连接池配置：
 * - 最大连接数：100
 * - 每个路由最大连接数：20
 * - 空闲连接存活时间：30秒
 *
 * @author Cascade
 */
@Service
@Slf4j
public class GeoServerClientImpl implements GeoServerClient {

    // ========== 连接池配置常量 ==========
    
    /** 连接池最大连接数 */
    private static final int MAX_TOTAL_CONNECTIONS = 100;
    
    /** 每个路由（目标主机）最大连接数 */
    private static final int MAX_CONNECTIONS_PER_ROUTE = 20;
    
    /** 空闲连接存活时间（秒） */
    private static final int IDLE_CONNECTION_TIMEOUT_SECONDS = 30;
    
    /** 默认连接超时（毫秒） */
    private static final int DEFAULT_CONNECT_TIMEOUT_MS = 5000;
    
    /** 默认读取超时（毫秒） */
    private static final int DEFAULT_READ_TIMEOUT_MS = 30000;
    
    /** 从连接池获取连接的超时（毫秒） */
    private static final int CONNECTION_REQUEST_TIMEOUT_MS = 2000;

    @Resource
    private WebgisGeoServerProperties geoServerProperties;

    private RestTemplate restTemplate;
    private PoolingHttpClientConnectionManager connectionManager;
    private CloseableHttpClient httpClient;

    /**
     * 初始化 HTTP 连接池
     */
    @PostConstruct
    public void init() {
        log.info("[GeoServerClient] Initializing HTTP connection pool: maxTotal={}, maxPerRoute={}", 
                MAX_TOTAL_CONNECTIONS, MAX_CONNECTIONS_PER_ROUTE);
        
        // 1. 创建连接池管理器
        connectionManager = new PoolingHttpClientConnectionManager();
        connectionManager.setMaxTotal(MAX_TOTAL_CONNECTIONS);
        connectionManager.setDefaultMaxPerRoute(MAX_CONNECTIONS_PER_ROUTE);
        
        // 2. 配置请求参数（超时）
        int connectTimeout = geoServerProperties.getConnectTimeoutMs() != null 
                ? geoServerProperties.getConnectTimeoutMs() : DEFAULT_CONNECT_TIMEOUT_MS;
        int readTimeout = geoServerProperties.getReadTimeoutMs() != null 
                ? geoServerProperties.getReadTimeoutMs() : DEFAULT_READ_TIMEOUT_MS;
        
        RequestConfig requestConfig = RequestConfig.custom()
                .setConnectTimeout(connectTimeout)
                .setSocketTimeout(readTimeout)
                .setConnectionRequestTimeout(CONNECTION_REQUEST_TIMEOUT_MS)
                .build();
        
        // 3. 创建 HttpClient
        httpClient = HttpClientBuilder.create()
                .setConnectionManager(connectionManager)
                .setDefaultRequestConfig(requestConfig)
                .evictIdleConnections(IDLE_CONNECTION_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .build();
        
        // 4. 创建 RestTemplate
        HttpComponentsClientHttpRequestFactory requestFactory = 
                new HttpComponentsClientHttpRequestFactory(httpClient);
        restTemplate = new RestTemplate(requestFactory);
        
        log.info("[GeoServerClient] HTTP connection pool initialized: connectTimeout={}ms, readTimeout={}ms", 
                connectTimeout, readTimeout);
    }

    /**
     * 关闭连接池
     */
    @PreDestroy
    public void destroy() {
        log.info("[GeoServerClient] Shutting down HTTP connection pool");
        try {
            if (httpClient != null) {
                httpClient.close();
            }
            if (connectionManager != null) {
                connectionManager.close();
            }
        } catch (Exception e) {
            log.error("[GeoServerClient] Error closing HTTP connection pool", e);
        }
    }

    /**
     * 获取连接池状态（用于监控）
     */
    public String getPoolStats() {
        if (connectionManager != null) {
            return String.format("Total: %d, Available: %d, Leased: %d, Pending: %d",
                    connectionManager.getTotalStats().getMax(),
                    connectionManager.getTotalStats().getAvailable(),
                    connectionManager.getTotalStats().getLeased(),
                    connectionManager.getTotalStats().getPending());
        }
        return "Pool not initialized";
    }

    @Override
    public ResponseEntity<byte[]> invokeWms(String baseUrl, String username, String password,
            Map<String, String> queryParams, HttpHeaders extraHeaders) {
        return invokeGeoServer(baseUrl, username, password, "/wms", queryParams, extraHeaders);
    }

    @Override
    public ResponseEntity<byte[]> invokeWms(String baseUrl, String username, String password, String workspace,
            Map<String, String> queryParams, HttpHeaders extraHeaders) {
        // 如果指定了workspace，使用workspace-specific端点: /{workspace}/wms
        String path = (workspace != null && !workspace.isEmpty()) ? "/" + workspace + "/wms" : "/wms";
        return invokeGeoServer(baseUrl, username, password, path, queryParams, extraHeaders);
    }

    @Override
    public ResponseEntity<byte[]> invokeWfs(String baseUrl, String username, String password,
            Map<String, String> queryParams, HttpHeaders extraHeaders) {
        return invokeGeoServer(baseUrl, username, password, "/wfs", queryParams, extraHeaders);
    }

    @Override
    public ResponseEntity<byte[]> invokeWms(Map<String, String> queryParams, HttpHeaders extraHeaders) {
        return invokeWms(geoServerProperties.getBaseUrl(), geoServerProperties.getUsername(),
                geoServerProperties.getPassword(), queryParams, extraHeaders);
    }

    @Override
    public ResponseEntity<byte[]> invokeWfs(Map<String, String> queryParams, HttpHeaders extraHeaders) {
        return invokeWfs(geoServerProperties.getBaseUrl(), geoServerProperties.getUsername(),
                geoServerProperties.getPassword(), queryParams, extraHeaders);
    }

    private ResponseEntity<byte[]> invokeGeoServer(String baseUrl, String username, String password, String path,
            Map<String, String> queryParams, HttpHeaders extraHeaders) {
        if (baseUrl == null || baseUrl.isEmpty()) {
            log.error("[GeoServerClient] baseUrl is not configured");
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(null);
        }

        // 构建完整 URL，手动编码查询参数以正确处理中文字符
        String baseUrlWithPath = trimTrailingSlash(baseUrl) + path;
        URI uri;
        if (queryParams != null && !queryParams.isEmpty()) {
            // 手动构建查询字符串，使用 URLEncoder 编码每个参数
            String queryString = queryParams.entrySet().stream()
                    .map(e -> {
                        try {
                            return URLEncoder.encode(e.getKey(), StandardCharsets.UTF_8.name()) 
                                   + "=" 
                                   + URLEncoder.encode(e.getValue() != null ? e.getValue() : "", StandardCharsets.UTF_8.name());
                        } catch (Exception ex) {
                            return e.getKey() + "=" + (e.getValue() != null ? e.getValue() : "");
                        }
                    })
                    .collect(Collectors.joining("&"));
            uri = URI.create(baseUrlWithPath + "?" + queryString);
        } else {
            uri = URI.create(baseUrlWithPath);
        }

        // 构建请求头
        HttpHeaders headers = new HttpHeaders();
        if (extraHeaders != null) {
            headers.addAll(extraHeaders);
        }
        // Basic Auth
        if (username != null && !username.isEmpty()) {
            String auth = username + ":" + (password == null ? "" : password);
            String encodedAuth = Base64.getEncoder().encodeToString(auth.getBytes(StandardCharsets.UTF_8));
            headers.set("Authorization", "Basic " + encodedAuth);
        }

        HttpEntity<MultiValueMap<String, String>> entity = new HttpEntity<>(new LinkedMultiValueMap<>(), headers);

        try {
            log.debug("[GeoServerClient] Requesting URI: {}", uri);
            ResponseEntity<byte[]> response = restTemplate.exchange(uri, HttpMethod.GET, entity, byte[].class);
            // 重新构建响应，确保设置Content-Length避免chunked encoding导致Nginx 502
            byte[] body = response.getBody();
            HttpHeaders responseHeaders = new HttpHeaders();
            responseHeaders.addAll(response.getHeaders());
            if (body != null) {
                responseHeaders.setContentLength(body.length);
            }
            // 移除Transfer-Encoding头，避免chunked
            responseHeaders.remove("Transfer-Encoding");
            return new ResponseEntity<>(body, responseHeaders, response.getStatusCode());
        } catch (Exception ex) {
            log.error("[GeoServerClient] Error invoking GeoServer path={}, uri={}", path, uri, ex);
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(null);
        }
    }

    private String trimTrailingSlash(String url) {
        if (url == null) {
            return "";
        }
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }

    @Override
    public ResponseEntity<byte[]> getLegendGraphic(String baseUrl, String username, String password,
            String layer, String style, Integer width, Integer height, String format) {
        if (baseUrl == null || baseUrl.isEmpty()) {
            log.error("[GeoServerClient] baseUrl is not configured for getLegendGraphic");
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(null);
        }

        // Build GetLegendGraphic URL with proper encoding for Chinese characters
        String baseUrlWithPath = trimTrailingSlash(baseUrl) + "/wms";
        StringBuilder queryBuilder = new StringBuilder();
        try {
            queryBuilder.append("SERVICE=WMS");
            queryBuilder.append("&VERSION=1.1.1");
            queryBuilder.append("&REQUEST=GetLegendGraphic");
            queryBuilder.append("&LAYER=").append(URLEncoder.encode(layer, StandardCharsets.UTF_8.name()));
            queryBuilder.append("&FORMAT=").append(URLEncoder.encode(format != null ? format : "image/png", StandardCharsets.UTF_8.name()));
            queryBuilder.append("&WIDTH=").append(width != null ? width : 20);
            queryBuilder.append("&HEIGHT=").append(height != null ? height : 20);
            if (style != null && !style.isEmpty()) {
                queryBuilder.append("&STYLE=").append(URLEncoder.encode(style, StandardCharsets.UTF_8.name()));
            }
        } catch (Exception e) {
            log.error("[GeoServerClient] Error encoding legend URL parameters", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(null);
        }
        URI uri = URI.create(baseUrlWithPath + "?" + queryBuilder.toString());

        // Build request headers with Basic Auth
        HttpHeaders headers = new HttpHeaders();
        if (username != null && !username.isEmpty()) {
            String auth = username + ":" + (password == null ? "" : password);
            String encodedAuth = Base64.getEncoder().encodeToString(auth.getBytes(StandardCharsets.UTF_8));
            headers.set("Authorization", "Basic " + encodedAuth);
        }

        HttpEntity<MultiValueMap<String, String>> entity = new HttpEntity<>(new LinkedMultiValueMap<>(), headers);

        try {
            log.debug("[GeoServerClient] GetLegendGraphic URI: {}", uri);
            ResponseEntity<byte[]> response = restTemplate.exchange(uri, HttpMethod.GET, entity, byte[].class);
            // 重新构建响应，确保设置Content-Length避免chunked encoding导致Nginx 502
            byte[] body = response.getBody();
            HttpHeaders responseHeaders = new HttpHeaders();
            responseHeaders.addAll(response.getHeaders());
            if (body != null) {
                responseHeaders.setContentLength(body.length);
            }
            responseHeaders.remove("Transfer-Encoding");
            return new ResponseEntity<>(body, responseHeaders, response.getStatusCode());
        } catch (Exception ex) {
            log.error("[GeoServerClient] Error getting legend graphic for layer={}, uri={}", layer, uri, ex);
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(null);
        }
    }

    @Override
    public ResponseEntity<byte[]> getCapabilities(String baseUrl, String username, String password, String service) {
        if (baseUrl == null || baseUrl.isEmpty()) {
            log.error("[GeoServerClient] baseUrl is not configured for getCapabilities");
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(null);
        }

        String servicePath = "/wms";
        if ("WFS".equalsIgnoreCase(service)) {
            servicePath = "/wfs";
        } else if ("WMTS".equalsIgnoreCase(service)) {
            servicePath = "/gwc/service/wmts";
        }

        UriComponentsBuilder builder = UriComponentsBuilder
                .fromHttpUrl(trimTrailingSlash(baseUrl) + servicePath)
                .queryParam("SERVICE", service.toUpperCase())
                .queryParam("REQUEST", "GetCapabilities");

        URI uri = builder.build(true).toUri();

        HttpHeaders headers = new HttpHeaders();
        if (username != null && !username.isEmpty()) {
            String auth = username + ":" + (password == null ? "" : password);
            String encodedAuth = Base64.getEncoder().encodeToString(auth.getBytes(StandardCharsets.UTF_8));
            headers.set("Authorization", "Basic " + encodedAuth);
        }

        HttpEntity<MultiValueMap<String, String>> entity = new HttpEntity<>(new LinkedMultiValueMap<>(), headers);

        try {
            log.debug("[GeoServerClient] GetCapabilities URI: {}", uri);
            ResponseEntity<byte[]> response = restTemplate.exchange(uri, HttpMethod.GET, entity, byte[].class);
            return response;
        } catch (Exception ex) {
            log.error("[GeoServerClient] Error getting capabilities for service={}, uri={}", service, uri, ex);
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(null);
        }
    }

    @Override
    public ResponseEntity<byte[]> getFeature(String baseUrl, String username, String password,
            String typeName, String outputFormat, String cqlFilter, Integer maxFeatures, String bbox) {
        if (baseUrl == null || baseUrl.isEmpty()) {
            log.error("[GeoServerClient] baseUrl is not configured for getFeature");
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(null);
        }

        UriComponentsBuilder builder = UriComponentsBuilder
                .fromHttpUrl(trimTrailingSlash(baseUrl) + "/wfs")
                .queryParam("SERVICE", "WFS")
                .queryParam("VERSION", "1.1.0")
                .queryParam("REQUEST", "GetFeature")
                .queryParam("typeName", typeName)
                .queryParam("outputFormat", outputFormat != null ? outputFormat : "application/json");

        if (maxFeatures != null && maxFeatures > 0) {
            builder.queryParam("maxFeatures", maxFeatures);
        }
        if (cqlFilter != null && !cqlFilter.isEmpty()) {
            builder.queryParam("CQL_FILTER", cqlFilter);
        }
        if (bbox != null && !bbox.isEmpty()) {
            builder.queryParam("BBOX", bbox);
        }

        URI uri = builder.build(true).toUri();

        HttpHeaders headers = new HttpHeaders();
        if (username != null && !username.isEmpty()) {
            String auth = username + ":" + (password == null ? "" : password);
            String encodedAuth = Base64.getEncoder().encodeToString(auth.getBytes(StandardCharsets.UTF_8));
            headers.set("Authorization", "Basic " + encodedAuth);
        }

        HttpEntity<MultiValueMap<String, String>> entity = new HttpEntity<>(new LinkedMultiValueMap<>(), headers);

        try {
            log.debug("[GeoServerClient] GetFeature URI: {}", uri);
            ResponseEntity<byte[]> response = restTemplate.exchange(uri, HttpMethod.GET, entity, byte[].class);
            return response;
        } catch (Exception ex) {
            log.error("[GeoServerClient] Error getting features for typeName={}, uri={}", typeName, uri, ex);
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(null);
        }
    }

    @Override
    public ResponseEntity<byte[]> invokeWmts(String baseUrl, String username, String password,
            Map<String, String> queryParams, HttpHeaders extraHeaders) {
        return invokeGeoServer(baseUrl, username, password, "/gwc/service/wmts", queryParams, extraHeaders);
    }

    @Override
    public ResponseEntity<byte[]> getLayerStyles(String baseUrl, String username, String password,
            String workspace, String layer) {
        if (baseUrl == null || baseUrl.isEmpty()) {
            log.error("[GeoServerClient] baseUrl is not configured for getLayerStyles");
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(null);
        }

        // GeoServer REST API endpoint for layer styles
        String path;
        if (workspace != null && !workspace.isEmpty()) {
            path = "/rest/workspaces/" + workspace + "/layers/" + layer + ".json";
        } else {
            path = "/rest/layers/" + layer + ".json";
        }

        UriComponentsBuilder builder = UriComponentsBuilder.fromHttpUrl(trimTrailingSlash(baseUrl) + path);
        URI uri = builder.build(true).toUri();

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("Accept", MediaType.APPLICATION_JSON_VALUE);
        if (username != null && !username.isEmpty()) {
            String auth = username + ":" + (password == null ? "" : password);
            String encodedAuth = Base64.getEncoder().encodeToString(auth.getBytes(StandardCharsets.UTF_8));
            headers.set("Authorization", "Basic " + encodedAuth);
        }

        HttpEntity<MultiValueMap<String, String>> entity = new HttpEntity<>(new LinkedMultiValueMap<>(), headers);

        try {
            log.debug("[GeoServerClient] GetLayerStyles URI: {}", uri);
            ResponseEntity<byte[]> response = restTemplate.exchange(uri, HttpMethod.GET, entity, byte[].class);
            return response;
        } catch (Exception ex) {
            log.error("[GeoServerClient] Error getting layer styles for layer={}, uri={}", layer, uri, ex);
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(null);
        }
    }

    @Override
    public ResponseEntity<byte[]> getStyle(String baseUrl, String username, String password, String styleName) {
        if (baseUrl == null || baseUrl.isEmpty()) {
            log.error("[GeoServerClient] baseUrl is not configured for getStyle");
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(null);
        }

        // GeoServer REST API endpoint for SLD style
        String path = "/rest/styles/" + styleName + ".sld";
        UriComponentsBuilder builder = UriComponentsBuilder.fromHttpUrl(trimTrailingSlash(baseUrl) + path);
        URI uri = builder.build(true).toUri();

        HttpHeaders headers = new HttpHeaders();
        headers.set("Accept", "application/vnd.ogc.sld+xml");
        if (username != null && !username.isEmpty()) {
            String auth = username + ":" + (password == null ? "" : password);
            String encodedAuth = Base64.getEncoder().encodeToString(auth.getBytes(StandardCharsets.UTF_8));
            headers.set("Authorization", "Basic " + encodedAuth);
        }

        HttpEntity<MultiValueMap<String, String>> entity = new HttpEntity<>(new LinkedMultiValueMap<>(), headers);

        try {
            log.debug("[GeoServerClient] GetStyle URI: {}", uri);
            ResponseEntity<byte[]> response = restTemplate.exchange(uri, HttpMethod.GET, entity, byte[].class);
            return response;
        } catch (Exception ex) {
            log.error("[GeoServerClient] Error getting style={}, uri={}", styleName, uri, ex);
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(null);
        }
    }

    @Override
    public ResponseEntity<byte[]> spatialQuery(String baseUrl, String username, String password,
            String typeName, String spatialOperator, String geometry, Double bufferDistance,
            String cqlFilter, Integer maxFeatures, String propertyNames, String sortBy, String sortOrder,
            String geometryColumn) {
        if (baseUrl == null || baseUrl.isEmpty()) {
            log.error("[GeoServerClient] baseUrl is not configured for spatialQuery");
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(null);
        }

        // Use provided geometry column or default to common names
        String geomCol = (geometryColumn != null && !geometryColumn.isEmpty()) ? geometryColumn : "the_geom";
        log.debug("[GeoServerClient] Using geometry column: {}", geomCol);

        // Build CQL spatial filter based on operator
        StringBuilder spatialCql = new StringBuilder();
        if (geometry != null && !geometry.isEmpty() && spatialOperator != null) {
            String op = spatialOperator.toUpperCase();
            switch (op) {
                case "INTERSECTS":
                    spatialCql.append("INTERSECTS(").append(geomCol).append(", ").append(geometry).append(")");
                    break;
                case "WITHIN":
                    spatialCql.append("WITHIN(").append(geomCol).append(", ").append(geometry).append(")");
                    break;
                case "CONTAINS":
                    spatialCql.append("CONTAINS(").append(geomCol).append(", ").append(geometry).append(")");
                    break;
                case "DWITHIN":
                    // DWITHIN requires distance and units
                    double dist = bufferDistance != null ? bufferDistance : 0;
                    spatialCql.append("DWITHIN(").append(geomCol).append(", ").append(geometry)
                            .append(", ").append(dist).append(", meters)");
                    break;
                case "BBOX":
                    // BBOX filter - geometry should be in format: minx,miny,maxx,maxy
                    spatialCql.append("BBOX(").append(geomCol).append(", ").append(geometry).append(")");
                    break;
                default:
                    log.warn("[GeoServerClient] Unknown spatial operator: {}", spatialOperator);
                    spatialCql.append("INTERSECTS(").append(geomCol).append(", ").append(geometry).append(")");
            }
        }

        // Combine with additional CQL filter if provided
        String finalCqlFilter = spatialCql.toString();
        if (cqlFilter != null && !cqlFilter.isEmpty()) {
            if (finalCqlFilter.isEmpty()) {
                finalCqlFilter = cqlFilter;
            } else {
                finalCqlFilter = "(" + finalCqlFilter + ") AND (" + cqlFilter + ")";
            }
        }

        // Extract workspace from typeName (format: workspace:layerName)
        String workspace = null;
        if (typeName != null && typeName.contains(":")) {
            workspace = typeName.split(":")[0];
        }
        
        // Build WFS GetFeature request - use workspace-specific endpoint if available
        String wfsPath = (workspace != null && !workspace.isEmpty()) ? "/" + workspace + "/wfs" : "/wfs";
        StringBuilder urlBuilder = new StringBuilder(trimTrailingSlash(baseUrl) + wfsPath);
        urlBuilder.append("?SERVICE=WFS");
        urlBuilder.append("&VERSION=1.1.0");
        urlBuilder.append("&REQUEST=GetFeature");
        try {
            urlBuilder.append("&typeName=").append(URLEncoder.encode(typeName, StandardCharsets.UTF_8.name()));
            urlBuilder.append("&outputFormat=").append(URLEncoder.encode("application/json", StandardCharsets.UTF_8.name()));
            
            if (maxFeatures != null && maxFeatures > 0) {
                urlBuilder.append("&maxFeatures=").append(maxFeatures);
            }
            if (!finalCqlFilter.isEmpty()) {
                // URL-encode the CQL filter to handle spaces and special characters in WKT geometry
                urlBuilder.append("&CQL_FILTER=").append(URLEncoder.encode(finalCqlFilter, StandardCharsets.UTF_8.name()));
            }
            if (propertyNames != null && !propertyNames.isEmpty()) {
                urlBuilder.append("&propertyName=").append(URLEncoder.encode(propertyNames, StandardCharsets.UTF_8.name()));
            }
            if (sortBy != null && !sortBy.isEmpty()) {
                String sortParam = sortBy;
                if (sortOrder != null && "DESC".equalsIgnoreCase(sortOrder)) {
                    sortParam = sortBy + "+D";
                } else {
                    sortParam = sortBy + "+A";
                }
                urlBuilder.append("&sortBy=").append(URLEncoder.encode(sortParam, StandardCharsets.UTF_8.name()));
            }
        } catch (Exception e) {
            log.error("[GeoServerClient] Error encoding URL parameters", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(null);
        }

        URI uri = URI.create(urlBuilder.toString());

        HttpHeaders headers = new HttpHeaders();
        if (username != null && !username.isEmpty()) {
            String auth = username + ":" + (password == null ? "" : password);
            String encodedAuth = Base64.getEncoder().encodeToString(auth.getBytes(StandardCharsets.UTF_8));
            headers.set("Authorization", "Basic " + encodedAuth);
        }

        HttpEntity<MultiValueMap<String, String>> entity = new HttpEntity<>(new LinkedMultiValueMap<>(), headers);

        try {
            log.debug("[GeoServerClient] SpatialQuery URI: {}", uri);
            log.debug("[GeoServerClient] SpatialQuery CQL: {}", finalCqlFilter);
            ResponseEntity<byte[]> response = restTemplate.exchange(uri, HttpMethod.GET, entity, byte[].class);
            return response;
        } catch (Exception ex) {
            log.error("[GeoServerClient] Error executing spatial query for typeName={}, uri={}", typeName, uri, ex);
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(null);
        }
    }
}
