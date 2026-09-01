package cn.iocoder.yudao.module.webgis.biz.controller.admin.layer;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.module.webgis.biz.controller.admin.datasource.vo.DatasourceRespVO;
import cn.iocoder.yudao.module.webgis.biz.controller.admin.proxy.vo.GeoServerLayerRespVO;
import cn.iocoder.yudao.module.webgis.biz.service.datasource.DatasourceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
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
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

/**
 * 管理后台 - WebGIS GeoServer 图层能力接口
 *
 * 由于 LayerController 已经确认被扫描，这里提供 /webgis/geoserver/layers 能力查询接口
 */
@Tag(name = "管理后台 - WebGIS GeoServer 图层能力")
@RestController
@RequestMapping("/webgis/geoserver")
@Validated
@Slf4j
public class GeoserverLayerController {

    @Resource
    private DatasourceService datasourceService;

    @GetMapping("/layers")
    @Operation(summary = "根据 GeoServer 数据源获取图层列表（支持 WMS/WFS）")
    @PreAuthorize("@ss.hasPermission('webgis:layer:query')")
    public CommonResult<List<GeoServerLayerRespVO>> listLayers(
            @RequestParam("datasourceId") Long datasourceId,
            @RequestParam(value = "serviceType", defaultValue = "wms") String serviceType) {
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

            String normalizedServiceType = StringUtils.defaultIfBlank(serviceType, "wms").toLowerCase();
            String capabilitiesUrl;
            if (baseUrl.contains("?")) {
                // 已有查询参数，追加
                capabilitiesUrl = baseUrl + "&service=" + normalizedServiceType.toUpperCase() + "&request=GetCapabilities" +
                        ("wfs".equals(normalizedServiceType) ? "&version=1.1.0" : "&version=1.3.0");
            } else {
                capabilitiesUrl = baseUrl + "?service=" + normalizedServiceType.toUpperCase() + "&request=GetCapabilities" +
                        ("wfs".equals(normalizedServiceType) ? "&version=1.1.0" : "&version=1.3.0");
            }

            log.info("[GeoServer] Fetching capabilities from url={}, datasourceId={}, serviceType={}",
                    capabilitiesUrl, datasourceId, normalizedServiceType);

            URL url = new URL(capabilitiesUrl);
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(5000);
            connection.setReadTimeout(10000);

            // 基本认证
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
                    // WFS: FeatureTypeList/FeatureType
                    XPathExpression expr = xPath.compile("//FeatureTypeList/FeatureType");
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
                    // WMS: Layer/Name
                    XPathExpression expr = xPath.compile("//Layer[Name]");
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
                        vo.setServiceType("wms");
                        int idx = name.indexOf(':');
                        if (idx > 0) {
                            vo.setWorkspace(name.substring(0, idx));
                        }
                        result.add(vo);
                    }
                }
            } finally {
                connection.disconnect();
            }
        } catch (Exception e) {
            log.error("[GeoServer] listLayers error, datasourceId={}, serviceType={}", datasourceId, serviceType, e);
        }
        return success(result);
    }

    /**
     * 获取元素子节点文本内容的简单工具方法
     */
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
}
