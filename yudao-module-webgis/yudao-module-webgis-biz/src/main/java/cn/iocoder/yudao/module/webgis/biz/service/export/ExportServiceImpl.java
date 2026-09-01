package cn.iocoder.yudao.module.webgis.biz.service.export;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.module.webgis.biz.controller.admin.datasource.vo.DatasourceRespVO;
import cn.iocoder.yudao.module.webgis.biz.controller.admin.export.vo.ExportRequest;
import cn.iocoder.yudao.module.webgis.biz.controller.admin.export.vo.WfsExportRequest;
import cn.iocoder.yudao.module.webgis.biz.controller.admin.layer.vo.LayerRespVO;
import cn.iocoder.yudao.module.webgis.biz.service.datasource.DatasourceService;
import cn.iocoder.yudao.module.webgis.biz.service.geoserver.GeoServerClient;
import cn.iocoder.yudao.module.webgis.biz.service.layer.LayerService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.nio.charset.StandardCharsets;
import java.util.*;

import static cn.iocoder.yudao.module.webgis.api.enums.ErrorCodeConstants.*;

@Service
@Slf4j
public class ExportServiceImpl implements ExportService {

    @Resource
    private LayerService layerService;

    @Resource
    private DatasourceService datasourceService;

    @Resource
    private GeoServerClient geoServerClient;

    @Resource
    private ObjectMapper objectMapper;

    @Override
    public byte[] exportToGeoJson(ExportRequest request) {
        try {
            Map<String, Object> geoJson = new LinkedHashMap<>();
            geoJson.put("type", "FeatureCollection");
            
            if (request.getCrs() != null && !request.getCrs().isEmpty()) {
                Map<String, Object> crs = new LinkedHashMap<>();
                crs.put("type", "name");
                Map<String, String> crsProps = new LinkedHashMap<>();
                crsProps.put("name", request.getCrs());
                crs.put("properties", crsProps);
                geoJson.put("crs", crs);
            }

            List<Map<String, Object>> features = new ArrayList<>();
            if (request.getFeatures() != null) {
                for (ExportRequest.FeatureData fd : request.getFeatures()) {
                    Map<String, Object> feature = new LinkedHashMap<>();
                    feature.put("type", "Feature");
                    feature.put("id", fd.getId());
                    
                    Map<String, Object> geometry = new LinkedHashMap<>();
                    geometry.put("type", fd.getGeometryType());
                    geometry.put("coordinates", fd.getCoordinates());
                    feature.put("geometry", geometry);
                    
                    if (Boolean.TRUE.equals(request.getIncludeProperties()) && fd.getProperties() != null) {
                        feature.put("properties", fd.getProperties());
                    } else {
                        feature.put("properties", new LinkedHashMap<>());
                    }
                    features.add(feature);
                }
            }
            geoJson.put("features", features);

            String json = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(geoJson);
            return json.getBytes(StandardCharsets.UTF_8);
        } catch (Exception e) {
            log.error("[exportToGeoJson] Error", e);
            return "{}".getBytes(StandardCharsets.UTF_8);
        }
    }

    @Override
    public byte[] exportToKml(ExportRequest request) {
        StringBuilder kml = new StringBuilder();
        kml.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        kml.append("<kml xmlns=\"http://www.opengis.net/kml/2.2\">\n");
        kml.append("  <Document>\n");
        kml.append("    <name>Export</name>\n");

        if (request.getFeatures() != null) {
            for (ExportRequest.FeatureData fd : request.getFeatures()) {
                kml.append("    <Placemark>\n");
                kml.append("      <name>").append(escapeXml(fd.getId())).append("</name>\n");
                
                if (fd.getProperties() != null && Boolean.TRUE.equals(request.getIncludeProperties())) {
                    kml.append("      <ExtendedData>\n");
                    for (Map.Entry<String, Object> entry : fd.getProperties().entrySet()) {
                        kml.append("        <Data name=\"").append(escapeXml(entry.getKey())).append("\">\n");
                        kml.append("          <value>").append(escapeXml(String.valueOf(entry.getValue()))).append("</value>\n");
                        kml.append("        </Data>\n");
                    }
                    kml.append("      </ExtendedData>\n");
                }
                
                appendKmlGeometry(kml, fd);
                kml.append("    </Placemark>\n");
            }
        }

        kml.append("  </Document>\n");
        kml.append("</kml>");
        return kml.toString().getBytes(StandardCharsets.UTF_8);
    }

    @Override
    public byte[] exportToCsv(ExportRequest request) {
        StringBuilder csv = new StringBuilder();
        Set<String> allKeys = new LinkedHashSet<>();
        allKeys.add("id");
        allKeys.add("geometry_type");
        allKeys.add("coordinates");

        if (request.getFeatures() != null && Boolean.TRUE.equals(request.getIncludeProperties())) {
            for (ExportRequest.FeatureData fd : request.getFeatures()) {
                if (fd.getProperties() != null) {
                    allKeys.addAll(fd.getProperties().keySet());
                }
            }
        }

        csv.append(String.join(",", allKeys)).append("\n");

        if (request.getFeatures() != null) {
            for (ExportRequest.FeatureData fd : request.getFeatures()) {
                List<String> values = new ArrayList<>();
                for (String key : allKeys) {
                    String value = "";
                    if ("id".equals(key)) {
                        value = fd.getId() != null ? fd.getId() : "";
                    } else if ("geometry_type".equals(key)) {
                        value = fd.getGeometryType() != null ? fd.getGeometryType() : "";
                    } else if ("coordinates".equals(key)) {
                        value = fd.getCoordinates() != null ? String.valueOf(fd.getCoordinates()) : "";
                    } else if (fd.getProperties() != null && fd.getProperties().containsKey(key)) {
                        Object v = fd.getProperties().get(key);
                        value = v != null ? String.valueOf(v) : "";
                    }
                    values.add(escapeCsv(value));
                }
                csv.append(String.join(",", values)).append("\n");
            }
        }
        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }

    @Override
    public byte[] exportLayerData(Long layerId, String format) {
        LayerRespVO layer = layerService.getLayer(layerId);
        if (layer == null) {
            log.warn("[exportLayerData] Layer not found: {}", layerId);
            return "{}".getBytes(StandardCharsets.UTF_8);
        }

        ExportRequest request = new ExportRequest();
        request.setFileName("layer_" + layerId);
        request.setIncludeProperties(true);
        request.setFeatures(new ArrayList<>());

        if ("kml".equalsIgnoreCase(format)) {
            return exportToKml(request);
        } else if ("csv".equalsIgnoreCase(format)) {
            return exportToCsv(request);
        }
        return exportToGeoJson(request);
    }

    private void appendKmlGeometry(StringBuilder kml, ExportRequest.FeatureData fd) {
        String type = fd.getGeometryType();
        if (type == null) return;

        switch (type.toLowerCase()) {
            case "point":
                kml.append("      <Point>\n");
                kml.append("        <coordinates>").append(formatKmlCoords(fd.getCoordinates())).append("</coordinates>\n");
                kml.append("      </Point>\n");
                break;
            case "linestring":
                kml.append("      <LineString>\n");
                kml.append("        <coordinates>").append(formatKmlCoords(fd.getCoordinates())).append("</coordinates>\n");
                kml.append("      </LineString>\n");
                break;
            case "polygon":
                kml.append("      <Polygon>\n");
                kml.append("        <outerBoundaryIs><LinearRing>\n");
                kml.append("          <coordinates>").append(formatKmlPolygonCoords(fd.getCoordinates())).append("</coordinates>\n");
                kml.append("        </LinearRing></outerBoundaryIs>\n");
                kml.append("      </Polygon>\n");
                break;
        }
    }

    @SuppressWarnings("unchecked")
    private String formatKmlCoords(Object coords) {
        if (coords instanceof List) {
            List<?> list = (List<?>) coords;
            if (list.size() >= 2 && list.get(0) instanceof Number) {
                return list.get(0) + "," + list.get(1) + (list.size() > 2 ? "," + list.get(2) : ",0");
            }
            StringBuilder sb = new StringBuilder();
            for (Object c : list) {
                if (sb.length() > 0) sb.append(" ");
                sb.append(formatKmlCoords(c));
            }
            return sb.toString();
        }
        return String.valueOf(coords);
    }

    @SuppressWarnings("unchecked")
    private String formatKmlPolygonCoords(Object coords) {
        if (coords instanceof List) {
            List<?> list = (List<?>) coords;
            if (!list.isEmpty() && list.get(0) instanceof List) {
                return formatKmlCoords(list.get(0));
            }
        }
        return formatKmlCoords(coords);
    }

    private String escapeXml(Object value) {
        if (value == null) return "";
        return String.valueOf(value)
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }

    private String escapeCsv(String value) {
        if (value == null) return "";
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    @Override
    public byte[] exportFromWfs(WfsExportRequest request) {
        log.info("[exportFromWfs] Exporting from WFS, datasourceId={}, typeName={}, format={}", 
                request.getDatasourceId(), request.getTypeName(), request.getFormat());
        
        // 1. Get datasource configuration
        DatasourceRespVO datasource = datasourceService.getDatasource(request.getDatasourceId());
        if (datasource == null) {
            throw new ServiceException(DATASOURCE_NOT_EXISTS);
        }
        
        // 2. Query features from GeoServer WFS
        ResponseEntity<byte[]> wfsResponse = geoServerClient.getFeature(
                datasource.getUrl(),
                datasource.getUsername(),
                datasource.getPassword(),
                request.getTypeName(),
                "application/json", // Always get GeoJSON from WFS
                request.getCqlFilter(),
                request.getMaxFeatures(),
                request.getBbox()
        );
        
        if (wfsResponse == null || wfsResponse.getBody() == null) {
            throw new ServiceException(500, "Failed to query features from GeoServer WFS");
        }
        
        byte[] geoJsonData = wfsResponse.getBody();
        
        // 3. Convert to requested format if needed
        String format = request.getFormat().toLowerCase();
        if ("geojson".equals(format)) {
            return geoJsonData;
        } else if ("kml".equals(format)) {
            return convertGeoJsonToKml(geoJsonData, request);
        } else if ("csv".equals(format)) {
            return convertGeoJsonToCsv(geoJsonData, request);
        } else {
            throw new ServiceException(400, "Unsupported export format: " + format);
        }
    }
    
    private byte[] convertGeoJsonToKml(byte[] geoJsonData, WfsExportRequest request) {
        try {
            // Parse GeoJSON
            Map<String, Object> geoJson = objectMapper.readValue(geoJsonData, Map.class);
            List<Map<String, Object>> features = (List<Map<String, Object>>) geoJson.get("features");
            
            // Build KML
            StringBuilder kml = new StringBuilder();
            kml.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
            kml.append("<kml xmlns=\"http://www.opengis.net/kml/2.2\">\n");
            kml.append("  <Document>\n");
            kml.append("    <name>").append(escapeXml(request.getFilename() != null ? request.getFilename() : "export")).append("</name>\n");
            
            if (features != null) {
                for (Map<String, Object> feature : features) {
                    kml.append("    <Placemark>\n");
                    
                    // Add properties
                    Map<String, Object> properties = (Map<String, Object>) feature.get("properties");
                    if (properties != null && request.getIncludeProperties() != null && request.getIncludeProperties()) {
                        Object name = properties.get("name");
                        if (name != null) {
                            kml.append("      <name>").append(escapeXml(name)).append("</name>\n");
                        }
                        
                        kml.append("      <ExtendedData>\n");
                        for (Map.Entry<String, Object> prop : properties.entrySet()) {
                            kml.append("        <Data name=\"").append(escapeXml(prop.getKey())).append("\">\n");
                            kml.append("          <value>").append(escapeXml(prop.getValue())).append("</value>\n");
                            kml.append("        </Data>\n");
                        }
                        kml.append("      </ExtendedData>\n");
                    }
                    
                    // Add geometry
                    Map<String, Object> geometry = (Map<String, Object>) feature.get("geometry");
                    if (geometry != null) {
                        String geomType = (String) geometry.get("type");
                        Object coordinates = geometry.get("coordinates");
                        
                        if ("Point".equals(geomType)) {
                            kml.append("      <Point>\n");
                            kml.append("        <coordinates>").append(formatKmlCoords(coordinates)).append("</coordinates>\n");
                            kml.append("      </Point>\n");
                        } else if ("LineString".equals(geomType)) {
                            kml.append("      <LineString>\n");
                            kml.append("        <coordinates>").append(formatKmlCoords(coordinates)).append("</coordinates>\n");
                            kml.append("      </LineString>\n");
                        } else if ("Polygon".equals(geomType)) {
                            kml.append("      <Polygon>\n");
                            kml.append("        <outerBoundaryIs>\n");
                            kml.append("          <LinearRing>\n");
                            kml.append("            <coordinates>").append(formatKmlPolygonCoords(coordinates)).append("</coordinates>\n");
                            kml.append("          </LinearRing>\n");
                            kml.append("        </outerBoundaryIs>\n");
                            kml.append("      </Polygon>\n");
                        }
                    }
                    
                    kml.append("    </Placemark>\n");
                }
            }
            
            kml.append("  </Document>\n");
            kml.append("</kml>");
            
            return kml.toString().getBytes(StandardCharsets.UTF_8);
        } catch (Exception e) {
            log.error("[convertGeoJsonToKml] Error converting GeoJSON to KML", e);
            throw new ServiceException(500, "Failed to convert GeoJSON to KML: " + e.getMessage());
        }
    }
    
    private byte[] convertGeoJsonToCsv(byte[] geoJsonData, WfsExportRequest request) {
        try {
            // Parse GeoJSON
            Map<String, Object> geoJson = objectMapper.readValue(geoJsonData, Map.class);
            List<Map<String, Object>> features = (List<Map<String, Object>>) geoJson.get("features");
            
            if (features == null || features.isEmpty()) {
                return "No features to export".getBytes(StandardCharsets.UTF_8);
            }
            
            // Collect all property keys
            Set<String> allKeys = new LinkedHashSet<>();
            for (Map<String, Object> feature : features) {
                Map<String, Object> properties = (Map<String, Object>) feature.get("properties");
                if (properties != null) {
                    allKeys.addAll(properties.keySet());
                }
            }
            
            // Build CSV
            StringBuilder csv = new StringBuilder();
            
            // Header
            csv.append("id,geometry_type,longitude,latitude");
            if (request.getIncludeProperties() != null && request.getIncludeProperties()) {
                for (String key : allKeys) {
                    csv.append(",").append(escapeCsv(key));
                }
            }
            csv.append("\n");
            
            // Data rows
            for (Map<String, Object> feature : features) {
                Object id = feature.get("id");
                csv.append(escapeCsv(id != null ? id.toString() : ""));
                
                Map<String, Object> geometry = (Map<String, Object>) feature.get("geometry");
                if (geometry != null) {
                    String geomType = (String) geometry.get("type");
                    csv.append(",").append(escapeCsv(geomType));
                    
                    // Extract centroid coordinates
                    Object coordinates = geometry.get("coordinates");
                    double[] centroid = extractCentroid(geomType, coordinates);
                    csv.append(",").append(centroid[0]);
                    csv.append(",").append(centroid[1]);
                } else {
                    csv.append(",,");
                }
                
                if (request.getIncludeProperties() != null && request.getIncludeProperties()) {
                    Map<String, Object> properties = (Map<String, Object>) feature.get("properties");
                    for (String key : allKeys) {
                        Object value = properties != null ? properties.get(key) : null;
                        csv.append(",").append(escapeCsv(value != null ? value.toString() : ""));
                    }
                }
                
                csv.append("\n");
            }
            
            return csv.toString().getBytes(StandardCharsets.UTF_8);
        } catch (Exception e) {
            log.error("[convertGeoJsonToCsv] Error converting GeoJSON to CSV", e);
            throw new ServiceException(500, "Failed to convert GeoJSON to CSV: " + e.getMessage());
        }
    }
    
    @SuppressWarnings("unchecked")
    private double[] extractCentroid(String geomType, Object coordinates) {
        if ("Point".equals(geomType)) {
            if (coordinates instanceof List) {
                List<Number> coords = (List<Number>) coordinates;
                if (coords.size() >= 2) {
                    return new double[]{coords.get(0).doubleValue(), coords.get(1).doubleValue()};
                }
            }
        } else if ("LineString".equals(geomType) || "MultiPoint".equals(geomType)) {
            if (coordinates instanceof List) {
                List<List<Number>> coords = (List<List<Number>>) coordinates;
                if (!coords.isEmpty() && coords.get(0).size() >= 2) {
                    return new double[]{coords.get(0).get(0).doubleValue(), coords.get(0).get(1).doubleValue()};
                }
            }
        } else if ("Polygon".equals(geomType)) {
            if (coordinates instanceof List) {
                List<List<List<Number>>> coords = (List<List<List<Number>>>) coordinates;
                if (!coords.isEmpty() && !coords.get(0).isEmpty() && coords.get(0).get(0).size() >= 2) {
                    return new double[]{coords.get(0).get(0).get(0).doubleValue(), coords.get(0).get(0).get(1).doubleValue()};
                }
            }
        }
        return new double[]{0.0, 0.0};
    }
}
