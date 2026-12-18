package cn.iocoder.yudao.module.webgis.biz.controller.admin.proxy;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.framework.web.core.util.WebFrameworkUtils;
import cn.iocoder.yudao.module.webgis.biz.service.geoserver.GeoServerClient;
import cn.iocoder.yudao.module.webgis.biz.service.geoserver.GeoServerCapabilitiesService;
import cn.iocoder.yudao.module.webgis.biz.service.geoserver.GeoServerTileCacheService;
import cn.iocoder.yudao.module.webgis.biz.service.geoserver.GeoServerCapabilitiesService.CapabilitiesResult;
import cn.iocoder.yudao.module.webgis.biz.controller.admin.datasource.vo.DatasourceRespVO;
import cn.iocoder.yudao.module.webgis.biz.controller.admin.layer.vo.LayerRespVO;
import cn.iocoder.yudao.module.webgis.biz.framework.audit.WebGISAuditLogger;
import cn.iocoder.yudao.module.webgis.biz.framework.metrics.WebGISMetrics;
import cn.iocoder.yudao.module.webgis.biz.service.datasource.DatasourceService;
import cn.iocoder.yudao.module.webgis.biz.service.layer.LayerService;
import cn.iocoder.yudao.module.webgis.biz.config.WebgisGeoServerProperties;
import cn.iocoder.yudao.module.webgis.biz.service.geometry.GeometryConversionService;
import cn.iocoder.yudao.module.webgis.biz.service.security.CqlFilterValidator;
import cn.iocoder.yudao.module.webgis.biz.service.security.GeoServerTileTicketService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import cn.iocoder.yudao.module.webgis.biz.controller.admin.proxy.vo.SpatialQueryReqVO;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.webgis.api.enums.ErrorCodeConstants.*;

/**
 * 管理后台 - GeoServer 代理控制器（骨架）
 *
 * 当前阶段仅提供最小结构：
 * - /webgis/geoserver/wms
 * - /webgis/geoserver/wfs
 *
 * 后续会在此基础上增加数据源/图层校验、租户隔离、以及更丰富的参数支持。
 */
@Tag(name = "管理后台 - WebGIS GeoServer 代理")
@RestController
@RequestMapping("/webgis/geoserver")
@Validated
@Slf4j
public class GeoserverProxyController {

    @Resource
    private GeoServerClient geoServerClient;

    @Resource
    private GeoServerCapabilitiesService capabilitiesService;

    @Resource
    private GeoServerTileCacheService tileCacheService;

    @Resource
    private LayerService layerService;

    @Resource
    private DatasourceService datasourceService;

    @Resource
    private WebGISAuditLogger auditLogger;

    @Resource
    private HttpServletRequest request;

    @Resource
    private WebGISMetrics webGISMetrics;

    @Resource
    private CqlFilterValidator cqlFilterValidator;

    @Resource
    private WebgisGeoServerProperties geoServerProperties;

    @Resource
    private GeometryConversionService geometryConversionService;

    @Resource
    private GeoServerTileTicketService tileTicketService;

    @PostMapping("/tile-ticket")
    @Operation(summary = "创建 GeoServer 图层短期访问票据")
    @PreAuthorize("@ss.hasPermission('webgis:geoserver:proxy')")
    public CommonResult<Map<String, Object>> createTileTicket(
            @RequestParam(value = "layerId", required = false) Long layerId,
            @RequestParam(value = "datasourceId", required = false) Long datasourceId) {
        Long tenantId = TenantContextHolder.getRequiredTenantId();
        Long userId = WebFrameworkUtils.getLoginUserId(request);
        if (userId == null) {
            throw new org.springframework.security.access.AccessDeniedException("登录用户信息缺失");
        }

        if (layerId != null) {
            LayerRespVO layer = layerService.getLayer(layerId);
            if (layer == null || !tenantId.equals(layer.getTenantId())) {
                throw exception(GEOSERVER_LAYER_NOT_FOUND);
            }
            datasourceId = layer.getDatasourceId();
        }
        if (datasourceId == null) {
            throw exception(GEOSERVER_DATASOURCE_NOT_CONFIGURED);
        }
        DatasourceRespVO datasource = datasourceService.getDatasource(datasourceId);
        if (datasource == null || !tenantId.equals(datasource.getTenantId())) {
            throw exception(DATASOURCE_NOT_EXISTS);
        }

        String ticket = tileTicketService.issue(tenantId, userId, layerId, datasourceId);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("ticket", ticket);
        result.put("expiresInSeconds", geoServerProperties.getTileTicketTtlSeconds());
        return success(result);
    }

    @GetMapping(value = "/wms", produces = MediaType.APPLICATION_OCTET_STREAM_VALUE)
    @Operation(summary = "代理调用 GeoServer WMS 接口")
    // WMS tiles are loaded by browser image requests, so they cannot carry the
    // normal Axios Authorization header. URL-level security still whitelists
    // this proxy and tenant/layer validation below keeps requests scoped.
    public ResponseEntity<byte[]> proxyWms(@RequestParam Map<String, String> allParams) {
        long startTime = System.currentTimeMillis();
        webGISMetrics.recordGeoserverWmsRequest();
        log.debug("[proxyWms] Received request with params: {}", allParams);
        
        // Browser image requests cannot carry Authorization. Resolve the tenant
        // exclusively from the short-lived ticket instead of a client supplied ID.
        GeoServerTileTicketService.TileTicket tileTicket = requireTileTicket(allParams);
        Long tenantId = tileTicket.getTenantId();
        TenantContextHolder.setTenantId(tenantId);
        log.debug("[proxyWms] Validated tenant context: {}", tenantId);

        // 2. 提前提取 datasourceId（支持动态添加的图层：不一定存在于数据库）
        String datasourceIdStr = allParams.get("datasourceId");
        if (datasourceIdStr == null) {
            datasourceIdStr = allParams.get("DATASOURCEID");
        }
        if (datasourceIdStr == null) {
            for (Map.Entry<String, String> entry : allParams.entrySet()) {
                if ("datasourceid".equalsIgnoreCase(entry.getKey()) || "datasourceId".equalsIgnoreCase(entry.getKey())) {
                    datasourceIdStr = entry.getValue();
                    break;
                }
            }
        }
        
        // 3. 提取图层参数
        String layersParam = extractLayerParameter(allParams);
        log.debug("[proxyWms] Layer parameter: {}", layersParam);
        
        // 4. 优先使用 layerId 参数验证图层权限（更可靠）
        LayerRespVO firstLayer = null;
        String layerIdStr = allParams.get("LAYERID");
        if (layerIdStr == null) {
            layerIdStr = allParams.get("layerId");
        }
        
        if (StringUtils.isNotBlank(layerIdStr)) {
            // 使用 layerId 直接查找图层
            try {
                Long layerId = Long.valueOf(layerIdStr);
                firstLayer = layerService.getLayer(layerId);
                if (firstLayer != null) {
                    // 验证租户匹配
                    if (!tenantId.equals(firstLayer.getTenantId())) {
                        log.warn("[proxyWms] Tenant mismatch for layerId: {}", layerId);
                        throw exception(GEOSERVER_TENANT_MISMATCH);
                    }
                    log.debug("[proxyWms] Found layer by ID: id={}, name={}", firstLayer.getId(), firstLayer.getName());
                }
            } catch (NumberFormatException e) {
                log.warn("[proxyWms] Invalid layerId format: {}", layerIdStr);
            }
        }
        
        // 如果通过 layerId 没找到：
        // - 若携带 datasourceId，则认为是动态图层（不一定存在于数据库），跳过数据库图层校验
        // - 否则回退到通过 layer name 查找并校验权限
        if (firstLayer == null) {
            if (StringUtils.isNotBlank(datasourceIdStr)) {
                log.debug("[proxyWms] Dynamic layer request detected (no DB layer found), will use datasourceId={} without DB layer validation", datasourceIdStr);
            } else {
                String[] layerNames = layersParam.split(",");
                for (String layerName : layerNames) {
                    LayerRespVO layer = validateLayerAccess(layerName.trim(), tenantId);
                    if (firstLayer == null) {
                        firstLayer = layer;
                    }
                }
            }
        }
        
        // 5. 获取数据源 - 支持直接通过 datasourceId 参数指定（用于动态添加的图层）
        DatasourceRespVO datasource = null;
        
        if (StringUtils.isNotBlank(datasourceIdStr) && firstLayer == null) {
            // 直接通过 datasourceId 获取数据源（用于从 Layer Browser 动态添加的图层）
            try {
                Long datasourceId = Long.valueOf(datasourceIdStr);
                datasource = datasourceService.getDatasource(datasourceId);
                if (datasource != null) {
                    // 验证租户匹配
                    if (!tenantId.equals(datasource.getTenantId())) {
                        log.warn("[proxyWms] Tenant mismatch for datasourceId: {}", datasourceId);
                        throw exception(GEOSERVER_TENANT_MISMATCH);
                    }
                    log.debug("[proxyWms] Found datasource by ID: id={}, name={}", datasource.getId(), datasource.getName());
                }
            } catch (NumberFormatException e) {
                log.warn("[proxyWms] Invalid datasourceId format: {}", datasourceIdStr);
            }
        }
        
        // 5. 如果没有通过 datasourceId 获取到数据源，则通过图层获取
        if (datasource == null) {
            if (firstLayer == null) {
                log.warn("[proxyWms] No valid layer or datasource found for request");
                throw exception(GEOSERVER_LAYER_NOT_FOUND);
            }
            datasource = getDatasourceForLayer(firstLayer);
        }
        tileTicketService.validateResource(tileTicket,
                firstLayer == null ? null : firstLayer.getId(), datasource.getId());
        log.debug("[proxyWms] Using datasource: id={}, name={}, url={}", 
                datasource.getId(), datasource.getName(), datasource.getUrl());
        
        // 6. 使用数据库中的 workspace:layerName 替换请求中的 LAYERS 参数（仅当通过图层查找时）
        // 这确保即使前端缓存了旧的图层名，也能使用正确的图层名访问 GeoServer
        Map<String, String> correctedParams = new HashMap<>(allParams);
        if (firstLayer != null && firstLayer.getWorkspace() != null && firstLayer.getLayerName() != null) {
            String correctLayerName = firstLayer.getWorkspace() + ":" + firstLayer.getLayerName();
            correctedParams.put("LAYERS", correctLayerName);
            correctedParams.put("layers", correctLayerName);
            log.debug("[proxyWms] Corrected LAYERS parameter: {} -> {}", layersParam, correctLayerName);
        }
        
        // 7. 移除自定义参数，这些参数仅用于代理逻辑，不应转发到 GeoServer
        correctedParams.remove("layerId");
        correctedParams.remove("LAYERID");
        correctedParams.remove("datasourceId");
        correctedParams.remove("DATASOURCEID");
        correctedParams.remove("tenant-id");
        correctedParams.remove("TENANT-ID");
        correctedParams.remove("ticket");
        
        // 6. 审计日志记录
        auditLogger.logGeoServerProxyRequest("WMS", layersParam, datasource.getId(), request);
        
        // 7. 提取workspace用于路由到workspace-specific端点
        String workspace = null;
        String correctedLayersParam = correctedParams.get("LAYERS");
        if (correctedLayersParam == null) {
            correctedLayersParam = correctedParams.get("layers");
        }
        if (correctedLayersParam != null && correctedLayersParam.contains(":")) {
            workspace = correctedLayersParam.split(":")[0];
        }

        String cacheKey = null;
        if (isCacheableWmsTile(correctedParams)) {
            cacheKey = tileCacheService.buildKey(tenantId, datasource.getId(), "wms", correctedParams);
            byte[] cachedBody = tileCacheService.get(cacheKey);
            if (cachedBody != null) {
                webGISMetrics.recordGeoserverSuccess();
                webGISMetrics.recordGeoserverResponseTime(System.currentTimeMillis() - startTime);
                return cachedTileResponse(cachedBody, correctedParams);
            }
        }
        
        // 8. 路由到正确的 GeoServer 实例（使用workspace-specific端点）
        HttpHeaders headers = new HttpHeaders();
        try {
            webGISMetrics.incrementActiveConnections();
            ResponseEntity<byte[]> response = geoServerClient.invokeWms(
                    datasource.getUrl(),
                    datasource.getUsername(),
                    datasource.getPassword(),
                    workspace,
                    correctedParams,
                    headers
            );
            webGISMetrics.recordGeoserverSuccess();
            webGISMetrics.recordGeoserverResponseTime(System.currentTimeMillis() - startTime);
            if (cacheKey != null && response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                tileCacheService.put(cacheKey, response.getBody());
                return withCacheHeaders(response, "MISS");
            }
            return response;
        } catch (Exception e) {
            webGISMetrics.recordGeoserverFailure();
            webGISMetrics.recordGeoserverResponseTime(System.currentTimeMillis() - startTime);
            throw e;
        } finally {
            webGISMetrics.decrementActiveConnections();
        }
    }

    @GetMapping(value = "/wfs", produces = MediaType.APPLICATION_OCTET_STREAM_VALUE)
    @Operation(summary = "代理调用 GeoServer WFS 接口")
    @PreAuthorize("@ss.hasPermission('webgis:geoserver:proxy')")
    public ResponseEntity<byte[]> proxyWfs(@RequestParam Map<String, String> allParams) {
        long startTime = System.currentTimeMillis();
        webGISMetrics.recordGeoserverWfsRequest();
        log.debug("[proxyWfs] Received request with params: {}", allParams);
        
        // 1. 提取并验证租户上下文
        Long tenantId = extractAndValidateTenant(allParams);
        log.debug("[proxyWfs] Validated tenant context: {}", tenantId);
        
        // 2. 提取图层参数 (WFS uses typeName parameter)
        String layersParam = extractWfsTypeNameParameter(allParams);
        log.debug("[proxyWfs] TypeName parameter: {}", layersParam);
        
        // 2.5 提取 datasourceId (支持动态图层，和 WMS 代理一致)
        String datasourceIdStr = allParams.get("datasourceId");
        if (datasourceIdStr == null) {
            datasourceIdStr = allParams.get("DATASOURCEID");
        }
        if (datasourceIdStr == null) {
            for (Map.Entry<String, String> entry : allParams.entrySet()) {
                if ("datasourceid".equalsIgnoreCase(entry.getKey())) {
                    datasourceIdStr = entry.getValue();
                    break;
                }
            }
        }

        // 3. 验证图层权限 — 若有 datasourceId 且图层不在 DB 中，跳过 DB 校验
        LayerRespVO firstLayer = null;
        String[] layerNames = layersParam.split(",");
        if (StringUtils.isNotBlank(datasourceIdStr)) {
            // Try DB lookup but don't throw if not found (dynamic layer)
            for (String layerName : layerNames) {
                try {
                    LayerRespVO layer = validateLayerAccess(layerName.trim(), tenantId);
                    if (firstLayer == null) {
                        firstLayer = layer;
                    }
                } catch (Exception e) {
                    log.debug("[proxyWfs] Layer {} not in DB, will use datasourceId={}", layerName.trim(), datasourceIdStr);
                }
            }
        } else {
            for (String layerName : layerNames) {
                LayerRespVO layer = validateLayerAccess(layerName.trim(), tenantId);
                if (firstLayer == null) {
                    firstLayer = layer;
                }
            }
        }
        
        // 4. 获取数据源 — 支持通过 datasourceId 直接指定（用于动态图层）
        DatasourceRespVO datasource = null;
        if (StringUtils.isNotBlank(datasourceIdStr) && firstLayer == null) {
            try {
                Long datasourceId = Long.valueOf(datasourceIdStr);
                datasource = datasourceService.getDatasource(datasourceId);
                if (datasource != null && !tenantId.equals(datasource.getTenantId())) {
                    log.warn("[proxyWfs] Tenant mismatch for datasourceId: {}", datasourceId);
                    throw exception(GEOSERVER_TENANT_MISMATCH);
                }
            } catch (NumberFormatException e) {
                log.warn("[proxyWfs] Invalid datasourceId format: {}", datasourceIdStr);
            }
        }
        if (datasource == null) {
            if (firstLayer == null) {
                log.warn("[proxyWfs] No valid layer or datasource found for request");
                throw exception(GEOSERVER_LAYER_NOT_FOUND);
            }
            datasource = getDatasourceForLayer(firstLayer);
        }
        log.debug("[proxyWfs] Using datasource: id={}, name={}, url={}", 
                datasource.getId(), datasource.getName(), datasource.getUrl());
        
        // 5. 移除自定义参数，不应转发到 GeoServer
        Map<String, String> forwardParams = new HashMap<>(allParams);
        forwardParams.remove("datasourceId");
        forwardParams.remove("DATASOURCEID");
        forwardParams.remove("tenant-id");
        forwardParams.remove("TENANT-ID");

        // 6. 审计日志记录
        auditLogger.logGeoServerProxyRequest("WFS", layersParam, datasource.getId(), request);
        
        // 7. 路由到正确的 GeoServer 实例
        HttpHeaders headers = new HttpHeaders();
        try {
            webGISMetrics.incrementActiveConnections();
            ResponseEntity<byte[]> response = geoServerClient.invokeWfs(
                    datasource.getUrl(),
                    datasource.getUsername(),
                    datasource.getPassword(),
                    forwardParams,
                    headers
            );
            webGISMetrics.recordGeoserverSuccess();
            webGISMetrics.recordGeoserverResponseTime(System.currentTimeMillis() - startTime);
            return response;
        } catch (Exception e) {
            webGISMetrics.recordGeoserverFailure();
            webGISMetrics.recordGeoserverResponseTime(System.currentTimeMillis() - startTime);
            throw e;
        } finally {
            webGISMetrics.decrementActiveConnections();
        }
    }

    @GetMapping("/ping")
    @Operation(summary = "GeoServer 代理健康检查")
    @PreAuthorize("@ss.hasPermission('webgis:geoserver:proxy')")
    public CommonResult<Map<String, Object>> ping() {
        Map<String, Object> result = new LinkedHashMap<>();
        String baseUrl = geoServerProperties.getBaseUrl();
        if (baseUrl == null || baseUrl.isEmpty()) {
            result.put("ok", false);
            result.put("details", "GeoServer baseUrl not configured");
            return success(result);
        }
        long start = System.currentTimeMillis();
        try {
            int status = geoServerClient.ping(
                    baseUrl,
                    geoServerProperties.getUsername(),
                    geoServerProperties.getPassword()
            );
            long elapsed = System.currentTimeMillis() - start;
            boolean ok = status >= 200 && status < 300;
            result.put("ok", ok);
            result.put("status", status);
            result.put("elapsedMs", elapsed);
            result.put("details", ok ? "GeoServer reachable" : "GeoServer returned " + status);
        } catch (Exception e) {
            long elapsed = System.currentTimeMillis() - start;
            result.put("ok", false);
            result.put("elapsedMs", elapsed);
            result.put("details", e.getMessage());
            log.warn("[ping] GeoServer health check failed after {}ms: {}", elapsed, e.getMessage());
        }
        return success(result);
    }

    @GetMapping(value = "/legend", produces = MediaType.IMAGE_PNG_VALUE)
    @Operation(summary = "获取 GeoServer 图例图片 (GetLegendGraphic)")
    // Legend graphics are also loaded as images and must follow the same auth
    // model as WMS tiles.
    public ResponseEntity<byte[]> getLegendGraphic(
            @RequestParam("layerId") Long layerId,
            @RequestParam(value = "datasourceId", required = false) Long datasourceId,
            @RequestParam(value = "layer", required = false) String layerParam,
            @RequestParam(value = "style", required = false) String style,
            @RequestParam(value = "width", required = false, defaultValue = "20") Integer width,
            @RequestParam(value = "height", required = false, defaultValue = "20") Integer height,
            @RequestParam(value = "format", required = false, defaultValue = "image/png") String format,
            @RequestParam Map<String, String> allParams) {
        
        log.debug("[getLegendGraphic] Request for layerId={}, datasourceId={}, layer={}, style={}, width={}, height={}", 
                layerId, datasourceId, layerParam, style, width, height);
        
        // Legend images follow the same ticket-only boundary as WMS tiles.
        GeoServerTileTicketService.TileTicket tileTicket = requireTileTicket(allParams);
        Long tenantId = tileTicket.getTenantId();
        TenantContextHolder.setTenantId(tenantId);
        
        // 2. Try to get layer from database first
        LayerRespVO layer = layerService.getLayer(layerId);
        DatasourceRespVO datasource = null;
        String layerName = null;
        
        if (layer != null) {
            // Layer found in database - validate access
            if (!tenantId.equals(layer.getTenantId())) {
                log.warn("[getLegendGraphic] Tenant mismatch for layerId={}", layerId);
                return ResponseEntity.status(403).build();
            }
            
            // Get datasource from layer
            datasource = getDatasourceForLayer(layer);
            
            // Build layer name (workspace:layerName format)
            layerName = layer.getWorkspace() != null && !layer.getWorkspace().isEmpty()
                    ? layer.getWorkspace() + ":" + layer.getLayerName()
                    : layer.getLayerName();
            if (layerName == null || layerName.isEmpty()) {
                layerName = layer.getName();
            }
        } else if (datasourceId != null && layerParam != null) {
            // Dynamic layer from Layer Browser - use datasourceId directly
            log.debug("[getLegendGraphic] Layer not in DB, using datasourceId={} and layerParam={}", datasourceId, layerParam);
            
            datasource = datasourceService.getDatasource(datasourceId);
            if (datasource == null) {
                log.warn("[getLegendGraphic] Datasource not found: {}", datasourceId);
                return ResponseEntity.notFound().build();
            }
            if (!tenantId.equals(datasource.getTenantId())) {
                log.warn("[getLegendGraphic] Tenant mismatch for datasourceId={}", datasourceId);
                return ResponseEntity.status(403).build();
            }
            
            layerName = layerParam;
        } else {
            log.warn("[getLegendGraphic] Layer not found and no datasourceId provided: {}", layerId);
            return ResponseEntity.notFound().build();
        }
        tileTicketService.validateResource(tileTicket, layer == null ? null : layer.getId(), datasource.getId());
        
        // 3. Call GeoServer
        ResponseEntity<byte[]> response = geoServerClient.getLegendGraphic(
                datasource.getUrl(),
                datasource.getUsername(),
                datasource.getPassword(),
                layerName,
                style,
                width,
                height,
                format
        );
        return withCacheHeaders(response, "BYPASS");
    }

    @GetMapping(value = "/capabilities", produces = MediaType.APPLICATION_XML_VALUE)
    @Operation(summary = "获取 GeoServer GetCapabilities")
    @PreAuthorize("@ss.hasPermission('webgis:geoserver:proxy')")
    public ResponseEntity<byte[]> getCapabilities(
            @RequestParam("datasourceId") Long datasourceId,
            @RequestParam(value = "service", required = false, defaultValue = "WMS") String service,
            @RequestParam Map<String, String> allParams) {
        
        log.debug("[getCapabilities] Request for datasourceId={}, service={}", datasourceId, service);
        
        // 1. Extract and validate tenant
        Long tenantId = extractAndValidateTenant(allParams);
        
        // 2. Get datasource and validate access
        DatasourceRespVO datasource = datasourceService.getDatasource(datasourceId);
        if (datasource == null) {
            log.warn("[getCapabilities] Datasource not found: {}", datasourceId);
            return ResponseEntity.notFound().build();
        }
        if (!tenantId.equals(datasource.getTenantId())) {
            log.warn("[getCapabilities] Tenant mismatch for datasourceId={}", datasourceId);
            return ResponseEntity.status(403).build();
        }
        
        // 3. Call GeoServer
        ResponseEntity<byte[]> response = geoServerClient.getCapabilities(
                datasource.getUrl(),
                datasource.getUsername(),
                datasource.getPassword(),
                service
        );
        return withCacheHeaders(response, "BYPASS");
    }

    @GetMapping(value = "/wfs/query", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "WFS GetFeature 查询")
    @PreAuthorize("@ss.hasPermission('webgis:geoserver:proxy')")
    public ResponseEntity<byte[]> queryFeatures(
            @RequestParam("layerId") Long layerId,
            @RequestParam(value = "cqlFilter", required = false) String cqlFilter,
            @RequestParam(value = "maxFeatures", required = false, defaultValue = "1000") Integer maxFeatures,
            @RequestParam(value = "bbox", required = false) String bbox,
            @RequestParam Map<String, String> allParams) {
        
        long startTime = System.currentTimeMillis();
        webGISMetrics.recordGeoserverWfsRequest();
        log.debug("[queryFeatures] Request for layerId={}, cqlFilter={}, maxFeatures={}", 
                layerId, cqlFilter, maxFeatures);
        
        // 0. Validate and sanitize CQL filter (security check)
        String sanitizedCqlFilter = cqlFilterValidator.validateAndSanitize(cqlFilter);
        
        // 1. Extract and validate tenant
        Long tenantId = extractAndValidateTenant(allParams);
        
        // 2. Get layer and validate access
        LayerRespVO layer = layerService.getLayer(layerId);
        if (layer == null) {
            log.warn("[queryFeatures] Layer not found: {}", layerId);
            webGISMetrics.recordGeoserverFailure();
            return ResponseEntity.notFound().build();
        }
        if (!tenantId.equals(layer.getTenantId())) {
            log.warn("[queryFeatures] Tenant mismatch for layerId={}", layerId);
            webGISMetrics.recordGeoserverFailure();
            return ResponseEntity.status(403).build();
        }
        
        // 3. Get datasource
        DatasourceRespVO datasource = getDatasourceForLayer(layer);
        
        // 4. Build type name (workspace:layerName format)
        String typeName = layer.getWorkspace() != null && !layer.getWorkspace().isEmpty()
                ? layer.getWorkspace() + ":" + layer.getLayerName()
                : layer.getLayerName();
        if (typeName == null || typeName.isEmpty()) {
            typeName = layer.getName();
        }
        
        // 5. Audit log
        auditLogger.logGeoServerProxyRequest("WFS_QUERY", typeName, datasource.getId(), request);
        
        // 6. Call GeoServer
        try {
            webGISMetrics.incrementActiveConnections();
            ResponseEntity<byte[]> response = geoServerClient.getFeature(
                    datasource.getUrl(),
                    datasource.getUsername(),
                    datasource.getPassword(),
                    typeName,
                    "application/json",
                    sanitizedCqlFilter,
                    maxFeatures,
                    bbox
            );
            webGISMetrics.recordGeoserverSuccess();
            webGISMetrics.recordGeoserverResponseTime(System.currentTimeMillis() - startTime);
            return response;
        } catch (Exception e) {
            webGISMetrics.recordGeoserverFailure();
            webGISMetrics.recordGeoserverResponseTime(System.currentTimeMillis() - startTime);
            throw e;
        } finally {
            webGISMetrics.decrementActiveConnections();
        }
    }

    @GetMapping(value = "/wmts", produces = MediaType.APPLICATION_OCTET_STREAM_VALUE)
    @Operation(summary = "代理调用 GeoServer WMTS 接口")
    @PreAuthorize("@ss.hasPermission('webgis:geoserver:proxy')")
    public ResponseEntity<byte[]> proxyWmts(@RequestParam Map<String, String> allParams) {
        long startTime = System.currentTimeMillis();
        log.debug("[proxyWmts] Received request with params: {}", allParams);
        
        // 1. Extract and validate tenant
        Long tenantId = extractAndValidateTenant(allParams);
        
        // 2. Extract layer parameter
        String layer = allParams.get("layer");
        if (layer == null) {
            layer = allParams.get("LAYER");
        }
        if (StringUtils.isBlank(layer)) {
            log.warn("[proxyWmts] Missing layer parameter");
            throw exception(GEOSERVER_LAYER_PARAMETER_MISSING);
        }
        
        // 3. Try to get layerId from params for direct lookup
        String layerIdStr = allParams.get("layerId");
        LayerRespVO layerInfo = null;
        if (StringUtils.isNotBlank(layerIdStr)) {
            try {
                Long layerId = Long.parseLong(layerIdStr);
                layerInfo = layerService.getLayer(layerId);
            } catch (NumberFormatException e) {
                log.debug("[proxyWmts] Invalid layerId format: {}", layerIdStr);
            }
        }
        
        // 4. Fallback to layer name lookup
        if (layerInfo == null) {
            layerInfo = validateLayerAccess(layer, tenantId);
        }
        
        // 5. Get datasource
        DatasourceRespVO datasource = getDatasourceForLayer(layerInfo);
        
        // 6. Audit log
        String layerName = layerInfo.getWorkspace() != null && !layerInfo.getWorkspace().isEmpty()
                ? layerInfo.getWorkspace() + ":" + layerInfo.getLayerName()
                : layerInfo.getLayerName();
        auditLogger.logGeoServerProxyRequest("WMTS", layerName, datasource.getId(), request);
        
        // 7. Update layer parameter to use correct name
        Map<String, String> wmtsParams = new HashMap<>(allParams);
        wmtsParams.put("layer", layerName);
        
        // 8. Route to GeoServer
        HttpHeaders headers = new HttpHeaders();
        try {
            webGISMetrics.incrementActiveConnections();
            ResponseEntity<byte[]> response = geoServerClient.invokeWmts(
                    datasource.getUrl(),
                    datasource.getUsername(),
                    datasource.getPassword(),
                    wmtsParams,
                    headers
            );
            webGISMetrics.recordGeoserverSuccess();
            webGISMetrics.recordGeoserverResponseTime(System.currentTimeMillis() - startTime);
            return response;
        } catch (Exception e) {
            webGISMetrics.recordGeoserverFailure();
            webGISMetrics.recordGeoserverResponseTime(System.currentTimeMillis() - startTime);
            throw e;
        } finally {
            webGISMetrics.decrementActiveConnections();
        }
    }

    @GetMapping(value = "/styles", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "获取图层可用样式列表")
    @PreAuthorize("@ss.hasPermission('webgis:geoserver:proxy')")
    public ResponseEntity<byte[]> getLayerStyles(
            @RequestParam("layerId") Long layerId,
            @RequestParam Map<String, String> allParams) {
        
        log.debug("[getLayerStyles] Request for layerId={}", layerId);
        
        // 1. Extract and validate tenant
        Long tenantId = extractAndValidateTenant(allParams);
        
        // 2. Get layer and validate access
        LayerRespVO layer = layerService.getLayer(layerId);
        if (layer == null) {
            log.warn("[getLayerStyles] Layer not found: {}", layerId);
            return ResponseEntity.notFound().build();
        }
        if (!tenantId.equals(layer.getTenantId())) {
            log.warn("[getLayerStyles] Tenant mismatch for layerId={}", layerId);
            return ResponseEntity.status(403).build();
        }
        
        // 3. Get datasource
        DatasourceRespVO datasource = getDatasourceForLayer(layer);
        
        // 4. Call GeoServer REST API
        return geoServerClient.getLayerStyles(
                datasource.getUrl(),
                datasource.getUsername(),
                datasource.getPassword(),
                layer.getWorkspace(),
                layer.getLayerName()
        );
    }

    @GetMapping(value = "/style", produces = "application/vnd.ogc.sld+xml")
    @Operation(summary = "获取 SLD 样式内容")
    @PreAuthorize("@ss.hasPermission('webgis:geoserver:proxy')")
    public ResponseEntity<byte[]> getStyle(
            @RequestParam("styleName") String styleName,
            @RequestParam("datasourceId") Long datasourceId,
            @RequestParam Map<String, String> allParams) {
        
        log.debug("[getStyle] Request for styleName={}, datasourceId={}", styleName, datasourceId);
        
        // 1. Extract and validate tenant
        Long tenantId = extractAndValidateTenant(allParams);
        
        // 2. Get datasource and validate access
        DatasourceRespVO datasource = datasourceService.getDatasource(datasourceId);
        if (datasource == null) {
            log.warn("[getStyle] Datasource not found: {}", datasourceId);
            return ResponseEntity.notFound().build();
        }
        if (!tenantId.equals(datasource.getTenantId())) {
            log.warn("[getStyle] Tenant mismatch for datasourceId={}", datasourceId);
            return ResponseEntity.status(403).build();
        }
        
        // 3. Call GeoServer REST API
        return geoServerClient.getStyle(
                datasource.getUrl(),
                datasource.getUsername(),
                datasource.getPassword(),
                styleName
        );
    }

    @PostMapping(value = "/spatial-query", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "空间查询 - 基于绘制几何体查询要素")
    @PreAuthorize("@ss.hasPermission('webgis:geoserver:proxy')")
    public CommonResult<String> spatialQuery(
            @RequestBody @Validated SpatialQueryReqVO req,
            @RequestParam Map<String, String> allParams) {
        
        long startTime = System.currentTimeMillis();
        webGISMetrics.recordGeoserverWfsRequest();
        log.debug("[spatialQuery] Request: datasourceId={}, typeName={}, operator={}, bufferDistance={}, geometryColumn={}", 
                req.getDatasourceId(), req.getTypeName(), req.getSpatialOperator(), req.getBufferDistance(), req.getGeometryColumn());
        
        // 1. Extract and validate tenant
        Long tenantId = extractAndValidateTenant(allParams);
        
        // 2. Get datasource and validate access
        DatasourceRespVO datasource = datasourceService.getDatasource(req.getDatasourceId());
        if (datasource == null) {
            log.warn("[spatialQuery] Datasource not found: {}", req.getDatasourceId());
            webGISMetrics.recordGeoserverFailure();
            return CommonResult.error(404, "数据源不存在");
        }
        if (!tenantId.equals(datasource.getTenantId())) {
            log.warn("[spatialQuery] Tenant mismatch for datasourceId={}", req.getDatasourceId());
            webGISMetrics.recordGeoserverFailure();
            return CommonResult.error(403, "无权访问该数据源");
        }
        
        // 3. Convert GeoJSON geometry to WKT if needed
        String geometryForCql = req.getGeometry();
        if ("geojson".equalsIgnoreCase(req.getGeometryFormat()) && geometryForCql != null) {
            geometryForCql = geometryConversionService.geoJsonToWkt(geometryForCql);
            if (geometryForCql == null || geometryForCql.isEmpty()) {
                log.warn("[spatialQuery] Failed to convert GeoJSON to WKT");
                return CommonResult.error(400, "几何体格式转换失败");
            }
        }
        
        // 4. Audit log
        auditLogger.logGeoServerProxyRequest("SPATIAL_QUERY", req.getTypeName(), datasource.getId(), request);
        
        // 5. Determine geometry column name - use provided or default to common names
        String geometryColumn = req.getGeometryColumn();
        if (geometryColumn == null || geometryColumn.isEmpty()) {
            geometryColumn = "the_geom"; // Default, will be overridden by auto-detection in client
        }
        
        // 6. Execute spatial query
        try {
            webGISMetrics.incrementActiveConnections();
            ResponseEntity<byte[]> response = geoServerClient.spatialQuery(
                    datasource.getUrl(),
                    datasource.getUsername(),
                    datasource.getPassword(),
                    req.getTypeName(),
                    req.getSpatialOperator(),
                    geometryForCql,
                    req.getBufferDistance(),
                    req.getCqlFilter(),
                    req.getMaxFeatures(),
                    req.getPropertyNames(),
                    req.getSortBy(),
                    req.getSortOrder(),
                    geometryColumn
            );
            webGISMetrics.recordGeoserverSuccess();
            webGISMetrics.recordGeoserverResponseTime(System.currentTimeMillis() - startTime);
            
            // Convert response to string and return wrapped in CommonResult
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                String jsonResponse = new String(response.getBody(), java.nio.charset.StandardCharsets.UTF_8);
                return success(jsonResponse);
            } else {
                log.warn("[spatialQuery] GeoServer returned error status: {}", response.getStatusCode());
                return CommonResult.error(response.getStatusCodeValue(), "GeoServer查询失败: " + response.getStatusCode());
            }
        } catch (Exception e) {
            log.error("[spatialQuery] Error executing spatial query", e);
            webGISMetrics.recordGeoserverFailure();
            webGISMetrics.recordGeoserverResponseTime(System.currentTimeMillis() - startTime);
            return CommonResult.error(500, "空间查询执行失败: " + e.getMessage());
        } finally {
            webGISMetrics.decrementActiveConnections();
        }
    }


    @GetMapping(value = "/capabilities/parsed", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "获取解析后的 GeoServer Capabilities (JSON)")
    @PreAuthorize("@ss.hasPermission('webgis:geoserver:proxy')")
    public CommonResult<CapabilitiesResult> getParsedCapabilities(
            @RequestParam("datasourceId") Long datasourceId,
            @RequestParam(value = "service", required = false, defaultValue = "WMS") String service,
            @RequestParam Map<String, String> allParams) {
        
        log.debug("[getParsedCapabilities] Request for datasourceId={}, service={}", datasourceId, service);
        
        // 1. Extract and validate tenant
        Long tenantId = extractAndValidateTenant(allParams);
        
        // 2. Get parsed capabilities based on service type
        CapabilitiesResult result;
        switch (service.toUpperCase()) {
            case "WFS":
                result = capabilitiesService.getWfsCapabilities(datasourceId, tenantId);
                break;
            case "WMTS":
                result = capabilitiesService.getWmtsCapabilities(datasourceId, tenantId);
                break;
            case "WMS":
            default:
                result = capabilitiesService.getWmsCapabilities(datasourceId, tenantId);
                break;
        }
        
        if (result == null) {
            return CommonResult.error(500, "Failed to get capabilities from GeoServer");
        }
        
        return success(result);
    }

    // ========== 私有辅助方法 ==========

    /**
     * 只使用认证过滤器建立的租户上下文。
     *
     * 请求参数和控制器内的请求头都属于客户端输入，不能覆盖认证上下文；WMS/图例
     * 的匿名图片请求则使用短期票据在各自端点建立该上下文。
     */
    private Long extractAndValidateTenant(Map<String, String> allParams) {
        Long tenantId = TenantContextHolder.getTenantId();
        if (tenantId != null && tenantId != 0L) {
            log.debug("[extractAndValidateTenant] Using tenant from context: {}", tenantId);
            return tenantId;
        }

        log.warn("[extractAndValidateTenant] Unable to determine tenant from request; rejecting");
        throw new org.springframework.security.access.AccessDeniedException("租户信息缺失，拒绝访问");
    }

    private GeoServerTileTicketService.TileTicket requireTileTicket(Map<String, String> allParams) {
        String ticket = allParams.get("ticket");
        if (StringUtils.isBlank(ticket)) {
            ticket = allParams.get("TICKET");
        }
        return tileTicketService.require(ticket);
    }

    /**
     * 从WMS请求参数中提取LAYERS参数
     */
    private String extractLayerParameter(Map<String, String> allParams) {
        String layers = allParams.get("LAYERS");
        if (layers == null) {
            layers = allParams.get("layers");
        }
        if (StringUtils.isBlank(layers)) {
            log.warn("[extractLayerParameter] Missing LAYERS parameter");
            throw exception(GEOSERVER_LAYER_PARAMETER_MISSING);
        }
        return layers;
    }

    /**
     * 从WFS请求参数中提取typeName参数
     */
    private String extractWfsTypeNameParameter(Map<String, String> allParams) {
        String typeName = allParams.get("typeName");
        if (typeName == null) {
            typeName = allParams.get("TYPENAME");
        }
        if (StringUtils.isBlank(typeName)) {
            log.warn("[extractWfsTypeNameParameter] Missing typeName parameter");
            throw exception(GEOSERVER_LAYER_PARAMETER_MISSING);
        }
        return typeName;
    }

    /**
     * 验证图层访问权限
     */
    private LayerRespVO validateLayerAccess(String layerName, Long tenantId) {
        // 解析 workspace:layerName 格式，使用组合键精确查找避免同名图层冲突
        String workspace = null;
        String actualLayerName = layerName;
        if (layerName.contains(":")) {
            int idx = layerName.indexOf(":");
            workspace = layerName.substring(0, idx);
            actualLayerName = layerName.substring(idx + 1);
        }

        // 优先用组合键查找，降级到 name 字段
        LayerRespVO layer = layerService.getLayerByWorkspaceAndLayerName(workspace, actualLayerName);
        if (layer == null) {
            layer = layerService.getLayerByName(actualLayerName);
        }
        if (layer == null) {
            log.warn("[validateLayerAccess] Layer not found: {}", layerName);
            auditLogger.logLayerAccessDenied(layerName, "Layer not found", request);
            throw exception(GEOSERVER_LAYER_NOT_FOUND);
        }
        
        // 验证租户匹配
        if (!tenantId.equals(layer.getTenantId())) {
            log.warn("[validateLayerAccess] Tenant mismatch. Requested layer: {}, Expected tenant: {}, Actual tenant: {}",
                    layerName, tenantId, layer.getTenantId());
            auditLogger.logTenantMismatch(tenantId, layer.getTenantId(), layerName, request);
            throw exception(GEOSERVER_TENANT_MISMATCH);
        }
        
        log.debug("[validateLayerAccess] Layer validated: id={}, name={}, tenant={}", 
                layer.getId(), layer.getName(), layer.getTenantId());
        return layer;
    }

    /**
     * 获取图层关联的数据源
     */
    private DatasourceRespVO getDatasourceForLayer(LayerRespVO layer) {
        if (layer.getDatasourceId() == null) {
            log.warn("[getDatasourceForLayer] Layer has no datasource configured: layerId={}", layer.getId());
            throw exception(GEOSERVER_DATASOURCE_NOT_CONFIGURED);
        }
        
        DatasourceRespVO datasource = datasourceService.getDatasource(layer.getDatasourceId());
        if (datasource == null) {
            log.warn("[getDatasourceForLayer] Datasource not found: datasourceId={}", layer.getDatasourceId());
            throw exception(DATASOURCE_NOT_EXISTS);
        }
        
        return datasource;
    }

    private boolean isCacheableWmsTile(Map<String, String> params) {
        String requestType = StringUtils.defaultIfBlank(params.get("REQUEST"), params.get("request"));
        return "GetMap".equalsIgnoreCase(requestType);
    }

    private ResponseEntity<byte[]> cachedTileResponse(byte[] body, Map<String, String> params) {
        MediaType mediaType = resolveImageMediaType(StringUtils.defaultIfBlank(params.get("FORMAT"), params.get("format")));
        return ResponseEntity.ok()
                .contentType(mediaType)
                .cacheControl(CacheControl.noStore())
                .header("X-WebGIS-Cache", "HIT")
                .body(body);
    }

    private ResponseEntity<byte[]> withCacheHeaders(ResponseEntity<byte[]> response, String cacheStatus) {
        HttpHeaders headers = new HttpHeaders();
        headers.putAll(response.getHeaders());
        headers.setCacheControl(CacheControl.noStore().getHeaderValue());
        headers.set("X-WebGIS-Cache", cacheStatus);
        return ResponseEntity.status(response.getStatusCode()).headers(headers).body(response.getBody());
    }

    private MediaType resolveImageMediaType(String format) {
        if ("image/jpeg".equalsIgnoreCase(format) || "image/jpg".equalsIgnoreCase(format)) {
            return MediaType.IMAGE_JPEG;
        }
        if ("image/gif".equalsIgnoreCase(format)) {
            return MediaType.IMAGE_GIF;
        }
        return MediaType.IMAGE_PNG;
    }
}
