package cn.iocoder.yudao.module.webgis.biz.controller.admin.proxy;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.module.webgis.biz.service.geoserver.GeoServerClient;
import cn.iocoder.yudao.module.webgis.biz.service.geoserver.GeoServerCapabilitiesService;
import cn.iocoder.yudao.module.webgis.biz.service.geoserver.GeoServerCapabilitiesService.CapabilitiesResult;
import cn.iocoder.yudao.module.webgis.biz.controller.admin.datasource.vo.DatasourceRespVO;
import cn.iocoder.yudao.module.webgis.biz.controller.admin.layer.vo.LayerRespVO;
import cn.iocoder.yudao.module.webgis.biz.framework.audit.WebGISAuditLogger;
import cn.iocoder.yudao.module.webgis.biz.framework.metrics.WebGISMetrics;
import cn.iocoder.yudao.module.webgis.biz.service.datasource.DatasourceService;
import cn.iocoder.yudao.module.webgis.biz.service.layer.LayerService;
import cn.iocoder.yudao.module.webgis.biz.service.security.CqlFilterValidator;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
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

    @GetMapping(value = "/wms", produces = MediaType.APPLICATION_OCTET_STREAM_VALUE)
    @Operation(summary = "代理调用 GeoServer WMS 接口")
    public ResponseEntity<byte[]> proxyWms(@RequestParam Map<String, String> allParams) {
        long startTime = System.currentTimeMillis();
        webGISMetrics.recordGeoserverWmsRequest();
        log.debug("[proxyWms] Received request with params: {}", allParams);
        
        // 1. 提取并验证租户上下文
        Long tenantId = extractAndValidateTenant(allParams);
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
        
        // 3. 验证图层权限
        String[] layerNames = layersParam.split(",");
        LayerRespVO firstLayer = null;
        for (String layerName : layerNames) {
            LayerRespVO layer = validateLayerAccess(layerName.trim(), tenantId);
            if (firstLayer == null) {
                firstLayer = layer;
            }
        }
        
        // 4. 获取图层关联的数据源
        DatasourceRespVO datasource = getDatasourceForLayer(firstLayer);
        log.debug("[proxyWfs] Using datasource: id={}, name={}, url={}", 
                datasource.getId(), datasource.getName(), datasource.getUrl());
        
        // 5. 审计日志记录
        auditLogger.logGeoServerProxyRequest("WFS", layersParam, datasource.getId(), request);
        
        // 6. 路由到正确的 GeoServer 实例
        HttpHeaders headers = new HttpHeaders();
        try {
            webGISMetrics.incrementActiveConnections();
            ResponseEntity<byte[]> response = geoServerClient.invokeWfs(
                    datasource.getUrl(),
                    datasource.getUsername(),
                    datasource.getPassword(),
                    new HashMap<>(allParams),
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
    public CommonResult<Boolean> ping() {
        // 目前仅返回 true，后续可以通过 GeoServerClient 做一次轻量调用
        return success(Boolean.TRUE);
    }

    @GetMapping(value = "/legend", produces = MediaType.IMAGE_PNG_VALUE)
    @Operation(summary = "获取 GeoServer 图例图片 (GetLegendGraphic)")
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
        
        // 1. Extract and validate tenant
        Long tenantId = extractAndValidateTenant(allParams);
        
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
        
        // 3. Call GeoServer
        return geoServerClient.getLegendGraphic(
                datasource.getUrl(),
                datasource.getUsername(),
                datasource.getPassword(),
                layerName,
                style,
                width,
                height,
                format
        );
    }

    @GetMapping(value = "/capabilities", produces = MediaType.APPLICATION_XML_VALUE)
    @Operation(summary = "获取 GeoServer GetCapabilities")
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
        return geoServerClient.getCapabilities(
                datasource.getUrl(),
                datasource.getUsername(),
                datasource.getPassword(),
                service
        );
    }

    @GetMapping(value = "/wfs/query", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "WFS GetFeature 查询")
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
            geometryForCql = convertGeoJsonToWkt(geometryForCql);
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

    /**
     * Convert GeoJSON geometry to WKT format for CQL filter
     * Simple implementation - for complex cases, consider using JTS
     */
    private static final int MAX_GEOJSON_SIZE = 1024 * 1024; // 1MB limit for GeoJSON input
    
    private String convertGeoJsonToWkt(String geoJson) {
        try {
            // Parse GeoJSON - simple extraction
            // Expected format: {"type": "Polygon", "coordinates": [[[x,y], ...]]}
            if (geoJson == null || geoJson.isEmpty()) {
                return geoJson;
            }
            
            // Security: Validate input size to prevent DoS attacks
            if (geoJson.length() > MAX_GEOJSON_SIZE) {
                log.warn("[convertGeoJsonToWkt] GeoJSON input too large: {} bytes (max: {})", 
                         geoJson.length(), MAX_GEOJSON_SIZE);
                throw new IllegalArgumentException("GeoJSON input exceeds maximum allowed size");
            }
            
            // Use basic JSON parsing
            com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
            com.fasterxml.jackson.databind.JsonNode node = mapper.readTree(geoJson);
            
            String type = node.has("type") ? node.get("type").asText() : "";
            com.fasterxml.jackson.databind.JsonNode coords = node.get("coordinates");
            
            if (coords == null) {
                log.warn("[convertGeoJsonToWkt] No coordinates found in GeoJSON");
                return geoJson;
            }
            
            StringBuilder wkt = new StringBuilder();
            switch (type.toUpperCase()) {
                case "POINT":
                    // Swap from GeoJSON [lon, lat] to WKT [lat, lon] for WFS 1.1.0 EPSG:4326
                    wkt.append("POINT(")
                       .append(coords.get(1).asDouble()).append(" ")
                       .append(coords.get(0).asDouble()).append(")");
                    break;
                case "LINESTRING":
                    wkt.append("LINESTRING(");
                    appendCoordinates(wkt, coords);
                    wkt.append(")");
                    break;
                case "POLYGON":
                    wkt.append("POLYGON((");
                    // Polygon has an extra level of nesting for rings
                    if (coords.isArray() && coords.size() > 0) {
                        appendCoordinates(wkt, coords.get(0));
                    }
                    wkt.append("))");
                    break;
                case "MULTIPOINT":
                    wkt.append("MULTIPOINT(");
                    appendCoordinates(wkt, coords);
                    wkt.append(")");
                    break;
                case "MULTILINESTRING":
                    wkt.append("MULTILINESTRING(");
                    for (int i = 0; i < coords.size(); i++) {
                        if (i > 0) wkt.append(", ");
                        wkt.append("(");
                        appendCoordinates(wkt, coords.get(i));
                        wkt.append(")");
                    }
                    wkt.append(")");
                    break;
                case "MULTIPOLYGON":
                    wkt.append("MULTIPOLYGON(");
                    for (int i = 0; i < coords.size(); i++) {
                        if (i > 0) wkt.append(", ");
                        wkt.append("((");
                        if (coords.get(i).isArray() && coords.get(i).size() > 0) {
                            appendCoordinates(wkt, coords.get(i).get(0));
                        }
                        wkt.append("))");
                    }
                    wkt.append(")");
                    break;
                default:
                    log.warn("[convertGeoJsonToWkt] Unknown geometry type: {}", type);
                    return geoJson;
            }
            
            log.debug("[convertGeoJsonToWkt] Converted {} to WKT: {}", type, wkt);
            return wkt.toString();
        } catch (Exception e) {
            log.error("[convertGeoJsonToWkt] Error converting GeoJSON to WKT", e);
            return geoJson;
        }
    }

    /**
     * Append coordinates to WKT string.
     * GeoJSON uses [longitude, latitude] (X,Y) order, but WFS 1.1.0 with EPSG:4326
     * expects [latitude, longitude] (Y,X) order in WKT for CQL filters.
     * So we swap the coordinate order here.
     */
    private void appendCoordinates(StringBuilder sb, com.fasterxml.jackson.databind.JsonNode coords) {
        for (int i = 0; i < coords.size(); i++) {
            if (i > 0) sb.append(", ");
            com.fasterxml.jackson.databind.JsonNode coord = coords.get(i);
            // Swap from GeoJSON [lon, lat] to WKT [lat, lon] for WFS 1.1.0 EPSG:4326
            double lon = coord.get(0).asDouble();
            double lat = coord.get(1).asDouble();
            sb.append(lat).append(" ").append(lon);
        }
    }

    @GetMapping(value = "/capabilities/parsed", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "获取解析后的 GeoServer Capabilities (JSON)")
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
     * 从框架上下文中获取租户ID（框架的TenantContextWebFilter已从header中提取并设置）
     * 如果未设置，则默认使用租户1
     */
    private Long extractAndValidateTenant(Map<String, String> allParams) {
        // Framework's TenantContextWebFilter already extracts tenant-id from header and sets it
        // But for WMS tile requests (like from Leaflet), tenant-id comes as URL parameter
        Long tenantId = TenantContextHolder.getTenantId();
        
        // Priority 1: Check URL parameters first (for WMS tile requests from Leaflet)
        String tenantIdStr = allParams.get("tenant-id");
        if (StringUtils.isBlank(tenantIdStr)) {
            tenantIdStr = allParams.get("TENANT-ID");
        }
        if (StringUtils.isNotBlank(tenantIdStr)) {
            try {
                Long paramTenantId = Long.valueOf(tenantIdStr);
                // URL parameter takes priority, update context
                tenantId = paramTenantId;
                TenantContextHolder.setTenantId(tenantId);
                log.debug("[extractAndValidateTenant] Using tenant from URL param: {}", tenantId);
                return tenantId;
            } catch (NumberFormatException e) {
                log.warn("[extractAndValidateTenant] Invalid tenant-id format in URL param: {}", tenantIdStr);
            }
        }
        
        // Priority 2: Use existing context from header (set by TenantContextWebFilter)
        if (tenantId != null && tenantId != 0L) {
            log.debug("[extractAndValidateTenant] Using tenant from context: {}", tenantId);
            return tenantId;
        }
        
        // Priority 3: Fallback to request header directly
        tenantIdStr = request.getHeader("tenant-id");
        if (StringUtils.isNotBlank(tenantIdStr)) {
            try {
                tenantId = Long.valueOf(tenantIdStr);
                TenantContextHolder.setTenantId(tenantId);
                log.debug("[extractAndValidateTenant] Using tenant from header: {}", tenantId);
                return tenantId;
            } catch (NumberFormatException e) {
                log.warn("[extractAndValidateTenant] Invalid tenant-id format in header: {}", tenantIdStr);
            }
        }
        
        // Default to tenant 1
        tenantId = 1L;
        TenantContextHolder.setTenantId(tenantId);
        log.debug("[extractAndValidateTenant] Using default tenant: 1");
        return tenantId;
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
        // 尝试通过layerName查找图层（支持 workspace:layerName 格式）
        String actualLayerName = layerName;
        if (layerName.contains(":")) {
            actualLayerName = layerName.substring(layerName.indexOf(":") + 1);
        }
        
        // 查询图层
        LayerRespVO layer = layerService.getLayerByName(actualLayerName);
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
}
