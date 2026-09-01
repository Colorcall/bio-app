package cn.iocoder.yudao.module.webgis.biz.controller.admin.layer;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageParam;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.excel.core.util.ExcelUtils;
import cn.iocoder.yudao.module.webgis.biz.controller.admin.layer.vo.LayerCreateReqVO;
import cn.iocoder.yudao.module.webgis.biz.controller.admin.layer.vo.LayerImportExcelVO;
import cn.iocoder.yudao.module.webgis.biz.controller.admin.layer.vo.LayerImportRespVO;
import cn.iocoder.yudao.module.webgis.biz.controller.admin.layer.vo.LayerPageReqVO;
import cn.iocoder.yudao.module.webgis.biz.controller.admin.layer.vo.LayerRespVO;
import cn.iocoder.yudao.module.webgis.biz.controller.admin.layer.vo.LayerUpdateReqVO;
import cn.iocoder.yudao.module.webgis.biz.controller.admin.proxy.vo.GeoServerLayerRespVO;
import cn.iocoder.yudao.module.webgis.biz.controller.admin.datasource.vo.DatasourceRespVO;
import cn.iocoder.yudao.module.webgis.biz.service.datasource.DatasourceService;
import cn.iocoder.yudao.module.webgis.biz.service.layer.LayerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Parameters;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Arrays;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

import org.apache.commons.lang3.StringUtils;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.xpath.XPath;
import javax.xml.xpath.XPathConstants;
import javax.xml.xpath.XPathExpression;
import javax.xml.xpath.XPathFactory;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

/**
 * 管理后台 - 图层管理
 */
@Tag(name = "管理后台 - 图层管理")
@RestController
@RequestMapping("/webgis/layer")
@Validated
@Slf4j
public class LayerController {

    @Resource
    private LayerService layerService;

    @Resource
    private DatasourceService datasourceService;

    @PostMapping("/create")
    @Operation(summary = "创建图层")
    @PreAuthorize("@ss.hasPermission('webgis:layer:create')")
    public CommonResult<Long> createLayer(@Valid @RequestBody LayerCreateReqVO createReqVO) {
        return success(layerService.createLayer(createReqVO));
    }

    @PutMapping("/update")
    @Operation(summary = "更新图层")
    @PreAuthorize("@ss.hasPermission('webgis:layer:update')")
    public CommonResult<Boolean> updateLayer(@Valid @RequestBody LayerUpdateReqVO updateReqVO) {
        layerService.updateLayer(updateReqVO);
        return success(true);
    }

    @DeleteMapping("/delete")
    @Operation(summary = "删除图层")
    @Parameter(name = "id", description = "编号", required = true)
    @PreAuthorize("@ss.hasPermission('webgis:layer:delete')")
    public CommonResult<Boolean> deleteLayer(@RequestParam("id") Long id) {
        layerService.deleteLayer(id);
        return success(true);
    }

    @GetMapping("/get")
    @Operation(summary = "获得图层")
    @Parameter(name = "id", description = "编号", required = true, example = "1024")
    @PreAuthorize("@ss.hasPermission('webgis:layer:query')")
    public CommonResult<LayerRespVO> getLayer(@RequestParam("id") Long id) {
        return success(layerService.getLayer(id));
    }

    @GetMapping("/page")
    @Operation(summary = "获得图层分页")
    @PreAuthorize("@ss.hasPermission('webgis:layer:query')")
    public CommonResult<PageResult<LayerRespVO>> getLayerPage(@Valid LayerPageReqVO pageVO) {
        return success(layerService.getLayerPage(pageVO));
    }
    
    @GetMapping("/list")
    @Operation(summary = "获得图层列表")
    @PreAuthorize("@ss.hasPermission('webgis:layer:query')")
    public CommonResult<List<LayerRespVO>> getLayerList() {
        try {
            // Try to use the service first to get actual data
            return success(layerService.getLayerList());
        } catch (Exception e) {
            // Log detailed error information but don't expose in response
            log.error("[getLayerList] Error fetching layer list", e);
            
            // Return empty list instead of error
            return success(new ArrayList<>());
        }
    }

    @GetMapping("/geoserver-workspaces")
    @Operation(summary = "获取 GeoServer 数据源的工作空间列表")
    @PreAuthorize("@ss.hasPermission('webgis:layer:query')")
    public CommonResult<List<String>> getGeoServerWorkspaces(@RequestParam("datasourceId") Long datasourceId) {
        List<String> result = new ArrayList<>();
        try {
            DatasourceRespVO datasource = datasourceService.getDatasource(datasourceId);
            if (datasource == null) {
                log.warn("[GeoServer] datasource not found, id={}", datasourceId);
                return CommonResult.error(404, "数据源不存在");
            }
            if (!"geoserver".equalsIgnoreCase(datasource.getType())) {
                log.warn("[GeoServer] datasource type is not geoserver, id={}, type={}", datasourceId, datasource.getType());
                return CommonResult.error(400, "数据源类型不是 GeoServer");
            }

            String baseUrl = StringUtils.defaultString(datasource.getUrl()).replaceAll("/$", "");
            if (StringUtils.isBlank(baseUrl)) {
                log.warn("[GeoServer] datasource url is blank, id={}", datasourceId);
                return CommonResult.error(400, "数据源URL为空");
            }

            // 使用 GeoServer REST API 获取 workspace 列表
            String restUrl = baseUrl + "/rest/workspaces.json";
            log.info("[GeoServer] Fetching workspaces from url={}, datasourceId={}", restUrl, datasourceId);

            URL url = new URL(restUrl);
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(5000);
            connection.setReadTimeout(10000);

            if (StringUtils.isNotBlank(datasource.getUsername())) {
                String auth = datasource.getUsername() + ":" + StringUtils.defaultString(datasource.getPassword());
                String encoded = Base64.getEncoder().encodeToString(auth.getBytes(StandardCharsets.UTF_8));
                connection.setRequestProperty("Authorization", "Basic " + encoded);
            }

            int responseCode = connection.getResponseCode();
            if (responseCode == 403) {
                log.warn("[GeoServer] workspaces request failed with 403 Forbidden, url={}", restUrl);
                connection.disconnect();
                // Return error with helpful message - REST API access may be restricted
                return CommonResult.error(403, "GeoServer REST API 访问被拒绝(403)。请检查用户权限或使用 WMS 获取图层");
            }
            if (responseCode < 200 || responseCode >= 400) {
                log.warn("[GeoServer] workspaces request failed, statusCode={}, url={}", responseCode, restUrl);
                connection.disconnect();
                return CommonResult.error(responseCode, "GeoServer 返回错误: HTTP " + responseCode);
            }

            try (InputStream is = connection.getInputStream()) {
                java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.InputStreamReader(is, StandardCharsets.UTF_8));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line);
                }
                String json = sb.toString();
                
                // 简单解析 JSON: {"workspaces":{"workspace":[{"name":"xxx","href":"..."},...]}}
                java.util.regex.Pattern pattern = java.util.regex.Pattern.compile("\"name\"\\s*:\\s*\"([^\"]+)\"");
                java.util.regex.Matcher matcher = pattern.matcher(json);
                while (matcher.find()) {
                    String wsName = matcher.group(1);
                    if (!wsName.contains("/") && !wsName.contains(".json")) {
                        result.add(wsName);
                    }
                }
                log.info("[GeoServer] Found {} workspaces: {}", result.size(), result);
            } finally {
                connection.disconnect();
            }
        } catch (java.net.ConnectException e) {
            log.error("[GeoServer] Connection failed, datasourceId={}", datasourceId, e);
            return CommonResult.error(503, "无法连接到 GeoServer: " + e.getMessage());
        } catch (java.net.SocketTimeoutException e) {
            log.error("[GeoServer] Request timeout, datasourceId={}", datasourceId, e);
            return CommonResult.error(504, "连接 GeoServer 超时");
        } catch (Exception e) {
            log.error("[GeoServer] getGeoServerWorkspaces error, datasourceId={}", datasourceId, e);
            return CommonResult.error(500, "获取工作空间失败: " + e.getMessage());
        }
        return success(result);
    }

    @GetMapping("/geoserver-layers")
    @Operation(summary = "根据 GeoServer 数据源获取图层列表（支持 WMS/WFS）")
    @PreAuthorize("@ss.hasPermission('webgis:layer:query')")
    public CommonResult<List<GeoServerLayerRespVO>> getGeoServerLayers(
            @RequestParam("datasourceId") Long datasourceId,
            @RequestParam(value = "serviceType", defaultValue = "wms") String serviceType,
            @RequestParam(value = "workspace", required = false) String workspace) {
        List<GeoServerLayerRespVO> result = new ArrayList<>();
        try {
            DatasourceRespVO datasource = datasourceService.getDatasource(datasourceId);
            if (datasource == null) {
                log.warn("[GeoServer] datasource not found, id={}", datasourceId);
                return success(result);
            }
            if (!"geoserver".equalsIgnoreCase(datasource.getType())) {
                log.warn("[GeoServer] datasource type is not geoserver, id={}, type={}", datasourceId, datasource.getType());
                return success(result);
            }

            String baseUrl = StringUtils.defaultString(datasource.getUrl());
            if (StringUtils.isBlank(baseUrl)) {
                log.warn("[GeoServer] datasource url is blank, id={}", datasourceId);
                return success(result);
            }

            // 标准化服务类型
            String normalizedServiceType = StringUtils.defaultIfBlank(serviceType, "wms").toLowerCase();
            
            // 移除 baseUrl 末尾的斜杠（如果有）
            baseUrl = baseUrl.replaceAll("/$", "");
            
            // 构建正确的 GeoServer 服务端点 URL
            // 如果指定了workspace，使用workspace-specific端点: /{workspace}/wms
            // 否则使用全局端点: /wms
            String serviceEndpoint;
            if (StringUtils.isNotBlank(workspace)) {
                serviceEndpoint = baseUrl + "/" + workspace + "/" + normalizedServiceType;
            } else {
                serviceEndpoint = baseUrl + "/" + normalizedServiceType;
            }
            String capabilitiesUrl = serviceEndpoint + "?service=" + normalizedServiceType.toUpperCase() + 
                    "&request=GetCapabilities" +
                    ("wfs".equals(normalizedServiceType) ? "&version=1.1.0" : "&version=1.3.0");

            log.info("[GeoServer] Fetching capabilities from url={}, datasourceId={}, serviceType={}, workspace={}",
                    capabilitiesUrl, datasourceId, normalizedServiceType, workspace);

            URL url = new URL(capabilitiesUrl);
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(5000);
            connection.setReadTimeout(10000);

            if (StringUtils.isNotBlank(datasource.getUsername())) {
                String auth = datasource.getUsername() + ":" + StringUtils.defaultString(datasource.getPassword());
                String encoded = Base64.getEncoder().encodeToString(auth.getBytes(StandardCharsets.UTF_8));
                connection.setRequestProperty("Authorization", "Basic " + encoded);
            }

            int responseCode = connection.getResponseCode();
            if (responseCode < 200 || responseCode >= 400) {
                log.warn("[GeoServer] capabilities request failed, statusCode={}, url={}", responseCode, capabilitiesUrl);
                connection.disconnect();
                return success(result);
            }

            try (InputStream is = connection.getInputStream()) {
                DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
                factory.setNamespaceAware(true);
                DocumentBuilder builder = factory.newDocumentBuilder();
                org.w3c.dom.Document doc = builder.parse(is);

                XPathFactory xPathFactory = XPathFactory.newInstance();
                XPath xPath = xPathFactory.newXPath();

                if ("wfs".equals(normalizedServiceType)) {
                    // Use local-name() to handle namespaced XML
                    XPathExpression expr = xPath.compile("//*[local-name()='FeatureTypeList']/*[local-name()='FeatureType']");
                    org.w3c.dom.NodeList nodes = (org.w3c.dom.NodeList) expr.evaluate(doc, XPathConstants.NODESET);
                    for (int i = 0; i < nodes.getLength(); i++) {
                        org.w3c.dom.Element el = (org.w3c.dom.Element) nodes.item(i);
                        String name = getChildText(el, "Name");
                        if (StringUtils.isBlank(name)) {
                            continue;
                        }
                        String title = getChildText(el, "Title");
                        GeoServerLayerRespVO vo = new GeoServerLayerRespVO();
                        vo.setName(name);
                        vo.setTitle(StringUtils.defaultIfBlank(title, name));
                        vo.setServiceType("wfs");
                        int idx = name.indexOf(':');
                        if (idx > 0) {
                            vo.setWorkspace(name.substring(0, idx));
                        }
                        result.add(vo);
                    }
                } else {
                    // Use local-name() to handle namespaced XML - find all Layer elements that have a Name child
                    XPathExpression expr = xPath.compile("//*[local-name()='Layer' and *[local-name()='Name']]");
                    org.w3c.dom.NodeList nodes = (org.w3c.dom.NodeList) expr.evaluate(doc, XPathConstants.NODESET);
                    log.info("[GeoServer] Found {} Layer nodes with Name element", nodes.getLength());
                    for (int i = 0; i < nodes.getLength(); i++) {
                        org.w3c.dom.Element el = (org.w3c.dom.Element) nodes.item(i);
                        String name = getChildText(el, "Name");
                        log.info("[GeoServer] Layer {}: name={}", i, name);
                        if (StringUtils.isBlank(name)) {
                            log.warn("[GeoServer] Layer {} has blank name, skipping", i);
                            continue;
                        }
                        String title = getChildText(el, "Title");
                        GeoServerLayerRespVO vo = new GeoServerLayerRespVO();
                        vo.setName(name);
                        vo.setTitle(StringUtils.defaultIfBlank(title, name));
                        vo.setServiceType("wms");
                        // 设置workspace: 优先从图层名称解析，如果没有则使用请求参数中的workspace
                        int idx = name.indexOf(':');
                        if (idx > 0) {
                            vo.setWorkspace(name.substring(0, idx));
                        } else if (StringUtils.isNotBlank(workspace)) {
                            vo.setWorkspace(workspace);
                        }
                        log.info("[GeoServer] Added layer: name={}, title={}, workspace={}", name, title, vo.getWorkspace());
                        result.add(vo);
                    }
                    log.info("[GeoServer] Total layers added to result: {}", result.size());
                }
            } finally {
                connection.disconnect();
            }
        } catch (Exception e) {
            log.error("[GeoServer] getGeoServerLayers error, datasourceId={}, serviceType={}", datasourceId, serviceType, e);
        }
        return success(result);
    }

    private String getChildText(org.w3c.dom.Element parent, String tagName) {
        if (parent == null || StringUtils.isBlank(tagName)) {
            return null;
        }
        org.w3c.dom.NodeList list = parent.getElementsByTagName(tagName);
        if (list.getLength() == 0) {
            return null;
        }
        org.w3c.dom.Node node = list.item(0);
        return node != null ? node.getTextContent() : null;
    }

    @GetMapping("/export-excel")
    @Operation(summary = "导出图层 Excel")
    @PreAuthorize("@ss.hasPermission('webgis:layer:export')")
    public void exportLayerList(@Validated LayerPageReqVO exportReqVO,
                                HttpServletResponse response) throws IOException {
        exportReqVO.setPageSize(PageParam.PAGE_SIZE_NONE);
        List<LayerRespVO> list = layerService.getLayerPage(exportReqVO).getList();
        // 导出 Excel
        ExcelUtils.write(response, "图层.xls", "数据", LayerRespVO.class, list);
    }

    @GetMapping("/get-import-template")
    @Operation(summary = "获得导入图层模板")
    public void importTemplate(HttpServletResponse response) throws IOException {
        // 手动创建导出 demo
        List<LayerImportExcelVO> list = Arrays.asList(
                LayerImportExcelVO.builder().name("示例图层_WMS").type("wms").providerType("geoserver")
                        .serviceType("wms").workspace("biodiversity").layerName("species_points")
                        .url("").order(1).visible("是").config("").datasourceId(null).build(),
                LayerImportExcelVO.builder().name("示例图层_要素").type("feature").providerType("arcgis")
                        .serviceType("rest").workspace("").layerName("")
                        .url("https://services.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer")
                        .order(2).visible("是").config("").datasourceId(null).build()
        );
        // 输出
        ExcelUtils.write(response, "图层导入模板.xls", "图层列表", LayerImportExcelVO.class, list);
    }

    @PostMapping("/import")
    @Operation(summary = "导入图层")
    @Parameters({
            @Parameter(name = "file", description = "Excel 文件", required = true),
            @Parameter(name = "updateSupport", description = "是否支持更新，默认为 false", example = "true")
    })
    @PreAuthorize("@ss.hasPermission('webgis:layer:import')")
    public CommonResult<LayerImportRespVO> importExcel(@RequestParam("file") MultipartFile file,
                                                       @RequestParam(value = "updateSupport", required = false, defaultValue = "false") Boolean updateSupport) throws Exception {
        List<LayerImportExcelVO> list = ExcelUtils.read(file, LayerImportExcelVO.class);
        return success(layerService.importLayerList(list, updateSupport));
    }

    // ==================== Temporal Layer Support ====================

    @GetMapping("/temporal/list")
    @Operation(summary = "获取支持时序的图层列表")
    @PreAuthorize("@ss.hasPermission('webgis:layer:query')")
    public CommonResult<List<LayerRespVO>> getTemporalLayers() {
        return success(layerService.getTemporalLayers());
    }

    @GetMapping("/temporal/extent")
    @Operation(summary = "获取图层的时间范围")
    @Parameter(name = "layerId", description = "图层ID", required = true)
    @PreAuthorize("@ss.hasPermission('webgis:layer:query')")
    public CommonResult<LayerRespVO> getLayerTemporalExtent(@RequestParam("layerId") Long layerId) {
        return success(layerService.getLayerTemporalExtent(layerId));
    }

    @PostMapping("/temporal/sync")
    @Operation(summary = "从GeoServer同步图层时间维度信息")
    @Parameter(name = "layerId", description = "图层ID", required = true)
    @PreAuthorize("@ss.hasPermission('webgis:layer:update')")
    public CommonResult<Boolean> syncTemporalInfo(@RequestParam("layerId") Long layerId) {
        layerService.syncTemporalInfoFromGeoServer(layerId);
        return success(true);
    }

    @PutMapping("/temporal/update")
    @Operation(summary = "更新图层时序配置")
    @PreAuthorize("@ss.hasPermission('webgis:layer:update')")
    public CommonResult<Boolean> updateTemporalConfig(@Valid @RequestBody LayerUpdateReqVO updateReqVO) {
        layerService.updateLayer(updateReqVO);
        return success(true);
    }
}
