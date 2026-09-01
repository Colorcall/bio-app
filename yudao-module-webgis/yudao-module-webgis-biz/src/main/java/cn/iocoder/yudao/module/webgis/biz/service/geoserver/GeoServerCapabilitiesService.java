package cn.iocoder.yudao.module.webgis.biz.service.geoserver;

import cn.iocoder.yudao.module.webgis.biz.controller.admin.datasource.vo.DatasourceRespVO;
import cn.iocoder.yudao.module.webgis.biz.service.datasource.DatasourceService;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.annotation.Resource;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * GeoServer GetCapabilities 解析服务
 * 
 * 解析 WMS/WFS/WMTS GetCapabilities XML，返回简化的 JSON 结构
 */
@Service
@Slf4j
public class GeoServerCapabilitiesService {

    @Resource
    private GeoServerClient geoServerClient;

    @Resource
    private DatasourceService datasourceService;

    /**
     * 获取并解析 WMS Capabilities
     */
    public CapabilitiesResult getWmsCapabilities(Long datasourceId, Long tenantId) {
        DatasourceRespVO datasource = getDatasource(datasourceId, tenantId);
        if (datasource == null) {
            CapabilitiesResult errorResult = new CapabilitiesResult();
            errorResult.setService("WMS");
            errorResult.setError("数据源不存在或租户不匹配");
            errorResult.setLayers(new ArrayList<>());
            errorResult.setCrsList(new ArrayList<>());
            return errorResult;
        }

        ResponseEntity<byte[]> response;
        try {
            response = geoServerClient.getCapabilities(
                    datasource.getUrl(),
                    datasource.getUsername(),
                    datasource.getPassword(),
                    "WMS"
            );
        } catch (Exception e) {
            log.error("[getWmsCapabilities] Error calling GeoServer: {}", e.getMessage());
            CapabilitiesResult errorResult = new CapabilitiesResult();
            errorResult.setService("WMS");
            errorResult.setError("无法连接到 GeoServer: " + e.getMessage());
            errorResult.setLayers(new ArrayList<>());
            errorResult.setCrsList(new ArrayList<>());
            return errorResult;
        }

        if (response.getBody() == null) {
            log.error("[getWmsCapabilities] Empty response from GeoServer");
            CapabilitiesResult errorResult = new CapabilitiesResult();
            errorResult.setService("WMS");
            errorResult.setError("GeoServer 返回空响应");
            errorResult.setLayers(new ArrayList<>());
            errorResult.setCrsList(new ArrayList<>());
            return errorResult;
        }

        String xmlContent = new String(response.getBody(), StandardCharsets.UTF_8);
        
        // Check for error responses from GeoServer
        if (xmlContent.contains("ServiceException") || xmlContent.contains("Error")) {
            log.error("[getWmsCapabilities] GeoServer returned error: {}", xmlContent.substring(0, Math.min(500, xmlContent.length())));
            CapabilitiesResult errorResult = new CapabilitiesResult();
            errorResult.setService("WMS");
            String errorMsg = extractGeoServerError(xmlContent);
            errorResult.setError("GeoServer 错误: " + errorMsg);
            errorResult.setLayers(new ArrayList<>());
            errorResult.setCrsList(new ArrayList<>());
            return errorResult;
        }

        return parseWmsCapabilities(xmlContent);
    }
    
    /**
     * Extract error message from GeoServer error response
     */
    private String extractGeoServerError(String xml) {
        try {
            // Try to extract ServiceException content
            int start = xml.indexOf("<ServiceException");
            if (start >= 0) {
                int contentStart = xml.indexOf(">", start) + 1;
                int end = xml.indexOf("</ServiceException>", contentStart);
                if (end > contentStart) {
                    return xml.substring(contentStart, end).trim();
                }
            }
        } catch (Exception e) {
            log.debug("Could not extract error message from XML");
        }
        return "未知错误";
    }

    /**
     * 获取并解析 WFS Capabilities
     */
    public CapabilitiesResult getWfsCapabilities(Long datasourceId, Long tenantId) {
        DatasourceRespVO datasource = getDatasource(datasourceId, tenantId);
        if (datasource == null) {
            CapabilitiesResult errorResult = new CapabilitiesResult();
            errorResult.setService("WFS");
            errorResult.setError("数据源不存在或租户不匹配");
            errorResult.setLayers(new ArrayList<>());
            errorResult.setCrsList(new ArrayList<>());
            return errorResult;
        }

        ResponseEntity<byte[]> response;
        try {
            response = geoServerClient.getCapabilities(
                    datasource.getUrl(),
                    datasource.getUsername(),
                    datasource.getPassword(),
                    "WFS"
            );
        } catch (Exception e) {
            log.error("[getWfsCapabilities] Error calling GeoServer: {}", e.getMessage());
            CapabilitiesResult errorResult = new CapabilitiesResult();
            errorResult.setService("WFS");
            errorResult.setError("无法连接到 GeoServer: " + e.getMessage());
            errorResult.setLayers(new ArrayList<>());
            errorResult.setCrsList(new ArrayList<>());
            return errorResult;
        }

        if (response.getBody() == null) {
            log.error("[getWfsCapabilities] Empty response from GeoServer");
            CapabilitiesResult errorResult = new CapabilitiesResult();
            errorResult.setService("WFS");
            errorResult.setError("GeoServer 返回空响应");
            errorResult.setLayers(new ArrayList<>());
            errorResult.setCrsList(new ArrayList<>());
            return errorResult;
        }

        String xmlContent = new String(response.getBody(), StandardCharsets.UTF_8);
        
        // Check for error responses from GeoServer
        if (xmlContent.contains("ServiceException") || xmlContent.contains("Error")) {
            log.error("[getWfsCapabilities] GeoServer returned error: {}", xmlContent.substring(0, Math.min(500, xmlContent.length())));
            CapabilitiesResult errorResult = new CapabilitiesResult();
            errorResult.setService("WFS");
            String errorMsg = extractGeoServerError(xmlContent);
            errorResult.setError("GeoServer 错误: " + errorMsg);
            errorResult.setLayers(new ArrayList<>());
            errorResult.setCrsList(new ArrayList<>());
            return errorResult;
        }

        return parseWfsCapabilities(xmlContent);
    }

    /**
     * 获取并解析 WMTS Capabilities
     */
    public CapabilitiesResult getWmtsCapabilities(Long datasourceId, Long tenantId) {
        DatasourceRespVO datasource = getDatasource(datasourceId, tenantId);
        if (datasource == null) {
            CapabilitiesResult errorResult = new CapabilitiesResult();
            errorResult.setService("WMTS");
            errorResult.setError("数据源不存在或租户不匹配");
            errorResult.setLayers(new ArrayList<>());
            errorResult.setCrsList(new ArrayList<>());
            return errorResult;
        }

        ResponseEntity<byte[]> response;
        try {
            response = geoServerClient.getCapabilities(
                    datasource.getUrl(),
                    datasource.getUsername(),
                    datasource.getPassword(),
                    "WMTS"
            );
        } catch (Exception e) {
            log.error("[getWmtsCapabilities] Error calling GeoServer: {}", e.getMessage());
            CapabilitiesResult errorResult = new CapabilitiesResult();
            errorResult.setService("WMTS");
            errorResult.setError("无法连接到 GeoServer: " + e.getMessage());
            errorResult.setLayers(new ArrayList<>());
            errorResult.setCrsList(new ArrayList<>());
            return errorResult;
        }

        if (response.getBody() == null) {
            log.error("[getWmtsCapabilities] Empty response from GeoServer");
            CapabilitiesResult errorResult = new CapabilitiesResult();
            errorResult.setService("WMTS");
            errorResult.setError("GeoServer 返回空响应");
            errorResult.setLayers(new ArrayList<>());
            errorResult.setCrsList(new ArrayList<>());
            return errorResult;
        }

        String xmlContent = new String(response.getBody(), StandardCharsets.UTF_8);
        
        // Check for error responses from GeoServer
        if (xmlContent.contains("ServiceException") || xmlContent.contains("Error")) {
            log.error("[getWmtsCapabilities] GeoServer returned error: {}", xmlContent.substring(0, Math.min(500, xmlContent.length())));
            CapabilitiesResult errorResult = new CapabilitiesResult();
            errorResult.setService("WMTS");
            String errorMsg = extractGeoServerError(xmlContent);
            errorResult.setError("GeoServer 错误: " + errorMsg);
            errorResult.setLayers(new ArrayList<>());
            errorResult.setCrsList(new ArrayList<>());
            return errorResult;
        }

        return parseWmtsCapabilities(xmlContent);
    }

    private DatasourceRespVO getDatasource(Long datasourceId, Long tenantId) {
        DatasourceRespVO datasource = datasourceService.getDatasource(datasourceId);
        if (datasource == null) {
            log.warn("[getDatasource] Datasource not found: {}", datasourceId);
            return null;
        }
        if (!tenantId.equals(datasource.getTenantId())) {
            log.warn("[getDatasource] Tenant mismatch for datasourceId={}", datasourceId);
            return null;
        }
        return datasource;
    }

    /**
     * 解析 WMS GetCapabilities XML
     */
    private CapabilitiesResult parseWmsCapabilities(String xml) {
        CapabilitiesResult result = new CapabilitiesResult();
        result.setService("WMS");
        result.setLayers(new ArrayList<>());
        result.setCrsList(new ArrayList<>());

        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            DocumentBuilder builder = factory.newDocumentBuilder();
            Document doc = builder.parse(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)));

            // Get service info
            NodeList serviceNodes = doc.getElementsByTagName("Service");
            if (serviceNodes.getLength() > 0) {
                Element service = (Element) serviceNodes.item(0);
                result.setTitle(getElementText(service, "Title"));
                result.setAbstractText(getElementText(service, "Abstract"));
            }

            // Get layers
            NodeList layerNodes = doc.getElementsByTagName("Layer");
            for (int i = 0; i < layerNodes.getLength(); i++) {
                Element layerEl = (Element) layerNodes.item(i);
                String name = getElementText(layerEl, "Name");
                if (name != null && !name.isEmpty()) {
                    LayerInfo layerInfo = new LayerInfo();
                    layerInfo.setName(name);
                    layerInfo.setTitle(getElementText(layerEl, "Title"));
                    layerInfo.setAbstractText(getElementText(layerEl, "Abstract"));
                    
                    // Get bounding box
                    NodeList bboxNodes = layerEl.getElementsByTagName("BoundingBox");
                    if (bboxNodes.getLength() > 0) {
                        Element bbox = (Element) bboxNodes.item(0);
                        layerInfo.setCrs(bbox.getAttribute("CRS"));
                        layerInfo.setMinx(parseDouble(bbox.getAttribute("minx")));
                        layerInfo.setMiny(parseDouble(bbox.getAttribute("miny")));
                        layerInfo.setMaxx(parseDouble(bbox.getAttribute("maxx")));
                        layerInfo.setMaxy(parseDouble(bbox.getAttribute("maxy")));
                    }
                    
                    // Get styles
                    NodeList styleNodes = layerEl.getElementsByTagName("Style");
                    List<String> styles = new ArrayList<>();
                    for (int j = 0; j < styleNodes.getLength(); j++) {
                        Element styleEl = (Element) styleNodes.item(j);
                        String styleName = getElementText(styleEl, "Name");
                        if (styleName != null) {
                            styles.add(styleName);
                        }
                    }
                    layerInfo.setStyles(styles);
                    
                    result.getLayers().add(layerInfo);
                }
            }

            // Get CRS list
            NodeList crsNodes = doc.getElementsByTagName("CRS");
            for (int i = 0; i < crsNodes.getLength(); i++) {
                String crs = crsNodes.item(i).getTextContent();
                if (crs != null && !crs.isEmpty() && !result.getCrsList().contains(crs)) {
                    result.getCrsList().add(crs);
                }
            }

        } catch (Exception e) {
            log.error("[parseWmsCapabilities] Error parsing WMS capabilities", e);
        }

        return result;
    }

    /**
     * 解析 WFS GetCapabilities XML
     */
    private CapabilitiesResult parseWfsCapabilities(String xml) {
        CapabilitiesResult result = new CapabilitiesResult();
        result.setService("WFS");
        result.setLayers(new ArrayList<>());
        result.setCrsList(new ArrayList<>());

        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            DocumentBuilder builder = factory.newDocumentBuilder();
            Document doc = builder.parse(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)));

            // Get feature types
            NodeList featureTypeNodes = doc.getElementsByTagNameNS("*", "FeatureType");
            for (int i = 0; i < featureTypeNodes.getLength(); i++) {
                Element featureEl = (Element) featureTypeNodes.item(i);
                LayerInfo layerInfo = new LayerInfo();
                layerInfo.setName(getElementTextNS(featureEl, "Name"));
                layerInfo.setTitle(getElementTextNS(featureEl, "Title"));
                layerInfo.setAbstractText(getElementTextNS(featureEl, "Abstract"));
                layerInfo.setCrs(getElementTextNS(featureEl, "DefaultCRS"));
                
                // Get bounding box
                NodeList bboxNodes = featureEl.getElementsByTagNameNS("*", "WGS84BoundingBox");
                if (bboxNodes.getLength() > 0) {
                    Element bbox = (Element) bboxNodes.item(0);
                    String lowerCorner = getElementTextNS(bbox, "LowerCorner");
                    String upperCorner = getElementTextNS(bbox, "UpperCorner");
                    if (lowerCorner != null && upperCorner != null) {
                        String[] lower = lowerCorner.split(" ");
                        String[] upper = upperCorner.split(" ");
                        if (lower.length >= 2 && upper.length >= 2) {
                            layerInfo.setMinx(parseDouble(lower[0]));
                            layerInfo.setMiny(parseDouble(lower[1]));
                            layerInfo.setMaxx(parseDouble(upper[0]));
                            layerInfo.setMaxy(parseDouble(upper[1]));
                        }
                    }
                }
                
                result.getLayers().add(layerInfo);
            }

        } catch (Exception e) {
            log.error("[parseWfsCapabilities] Error parsing WFS capabilities", e);
        }

        return result;
    }

    /**
     * 解析 WMTS GetCapabilities XML
     */
    private CapabilitiesResult parseWmtsCapabilities(String xml) {
        CapabilitiesResult result = new CapabilitiesResult();
        result.setService("WMTS");
        result.setLayers(new ArrayList<>());
        result.setCrsList(new ArrayList<>());
        result.setTileMatrixSets(new ArrayList<>());

        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            DocumentBuilder builder = factory.newDocumentBuilder();
            Document doc = builder.parse(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)));

            // Get layers
            NodeList layerNodes = doc.getElementsByTagNameNS("*", "Layer");
            for (int i = 0; i < layerNodes.getLength(); i++) {
                Element layerEl = (Element) layerNodes.item(i);
                LayerInfo layerInfo = new LayerInfo();
                layerInfo.setName(getElementTextNS(layerEl, "Identifier"));
                layerInfo.setTitle(getElementTextNS(layerEl, "Title"));
                layerInfo.setAbstractText(getElementTextNS(layerEl, "Abstract"));
                
                // Get bounding box
                NodeList bboxNodes = layerEl.getElementsByTagNameNS("*", "WGS84BoundingBox");
                if (bboxNodes.getLength() > 0) {
                    Element bbox = (Element) bboxNodes.item(0);
                    String lowerCorner = getElementTextNS(bbox, "LowerCorner");
                    String upperCorner = getElementTextNS(bbox, "UpperCorner");
                    if (lowerCorner != null && upperCorner != null) {
                        String[] lower = lowerCorner.split(" ");
                        String[] upper = upperCorner.split(" ");
                        if (lower.length >= 2 && upper.length >= 2) {
                            layerInfo.setMinx(parseDouble(lower[0]));
                            layerInfo.setMiny(parseDouble(lower[1]));
                            layerInfo.setMaxx(parseDouble(upper[0]));
                            layerInfo.setMaxy(parseDouble(upper[1]));
                        }
                    }
                }
                
                // Get styles
                NodeList styleNodes = layerEl.getElementsByTagNameNS("*", "Style");
                List<String> styles = new ArrayList<>();
                for (int j = 0; j < styleNodes.getLength(); j++) {
                    Element styleEl = (Element) styleNodes.item(j);
                    String styleName = getElementTextNS(styleEl, "Identifier");
                    if (styleName != null) {
                        styles.add(styleName);
                    }
                }
                layerInfo.setStyles(styles);
                
                // Get tile matrix set links
                NodeList tmsLinks = layerEl.getElementsByTagNameNS("*", "TileMatrixSetLink");
                List<String> tileMatrixSets = new ArrayList<>();
                for (int j = 0; j < tmsLinks.getLength(); j++) {
                    Element tmsLink = (Element) tmsLinks.item(j);
                    String tms = getElementTextNS(tmsLink, "TileMatrixSet");
                    if (tms != null) {
                        tileMatrixSets.add(tms);
                    }
                }
                layerInfo.setTileMatrixSets(tileMatrixSets);
                
                result.getLayers().add(layerInfo);
            }

            // Get tile matrix sets
            NodeList tmsNodes = doc.getElementsByTagNameNS("*", "TileMatrixSet");
            for (int i = 0; i < tmsNodes.getLength(); i++) {
                Element tmsEl = (Element) tmsNodes.item(i);
                TileMatrixSetInfo tmsInfo = new TileMatrixSetInfo();
                tmsInfo.setIdentifier(getElementTextNS(tmsEl, "Identifier"));
                tmsInfo.setCrs(getElementTextNS(tmsEl, "SupportedCRS"));
                
                result.getTileMatrixSets().add(tmsInfo);
                
                // Add CRS to list
                if (tmsInfo.getCrs() != null && !result.getCrsList().contains(tmsInfo.getCrs())) {
                    result.getCrsList().add(tmsInfo.getCrs());
                }
            }

        } catch (Exception e) {
            log.error("[parseWmtsCapabilities] Error parsing WMTS capabilities", e);
        }

        return result;
    }

    private String getElementText(Element parent, String tagName) {
        NodeList nodes = parent.getElementsByTagName(tagName);
        if (nodes.getLength() > 0) {
            return nodes.item(0).getTextContent();
        }
        return null;
    }

    private String getElementTextNS(Element parent, String localName) {
        NodeList nodes = parent.getElementsByTagNameNS("*", localName);
        if (nodes.getLength() > 0) {
            return nodes.item(0).getTextContent();
        }
        return null;
    }

    private Double parseDouble(String value) {
        if (value == null || value.isEmpty()) {
            return null;
        }
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    // ========== Response DTOs ==========

    @Data
    public static class CapabilitiesResult {
        private String service;
        private String title;
        private String abstractText;
        private List<LayerInfo> layers;
        private List<String> crsList;
        private List<TileMatrixSetInfo> tileMatrixSets;
        /** Error message if GeoServer returned an error or is unreachable */
        private String error;
    }

    @Data
    public static class LayerInfo {
        private String name;
        private String title;
        private String abstractText;
        private String crs;
        private Double minx;
        private Double miny;
        private Double maxx;
        private Double maxy;
        private List<String> styles;
        private List<String> tileMatrixSets;
    }

    @Data
    public static class TileMatrixSetInfo {
        private String identifier;
        private String crs;
    }
}
