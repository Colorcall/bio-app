package cn.iocoder.yudao.module.webgis.biz.util;

import lombok.extern.slf4j.Slf4j;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

/**
 * GeoServer GetCapabilities XML Parser
 * Extracts TIME dimension information from WMS GetCapabilities response
 * 
 * @author Cascade
 */
@Slf4j
public class GeoServerCapabilitiesParser {

    /**
     * TIME dimension information
     */
    public static class TimeDimension {
        private String name;
        private String units;
        private String defaultValue;
        private List<String> extent;
        
        public TimeDimension() {
            this.extent = new ArrayList<>();
        }
        
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        
        public String getUnits() { return units; }
        public void setUnits(String units) { this.units = units; }
        
        public String getDefaultValue() { return defaultValue; }
        public void setDefaultValue(String defaultValue) { this.defaultValue = defaultValue; }
        
        public List<String> getExtent() { return extent; }
        public void setExtent(List<String> extent) { this.extent = extent; }
    }

    /**
     * Parse GetCapabilities XML to extract TIME dimension
     * 
     * @param capabilitiesUrl GetCapabilities URL
     * @param layerName Layer name to search for
     * @param username GeoServer username (optional)
     * @param password GeoServer password (optional)
     * @return TimeDimension or null if not found
     */
    public static TimeDimension parseTimeDimension(String capabilitiesUrl, String layerName, 
                                                   String username, String password) {
        try {
            log.info("[GetCapabilities] Fetching from: {}", capabilitiesUrl);
            
            // Create HTTP connection
            URL url = new URL(capabilitiesUrl);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(10000);
            
            // Add basic auth if credentials provided
            if (username != null && password != null) {
                String auth = username + ":" + password;
                String encodedAuth = Base64.getEncoder().encodeToString(auth.getBytes());
                conn.setRequestProperty("Authorization", "Basic " + encodedAuth);
            }
            
            int responseCode = conn.getResponseCode();
            if (responseCode != 200) {
                log.error("[GetCapabilities] HTTP error: {}", responseCode);
                return null;
            }
            
            // Parse XML
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            DocumentBuilder builder = factory.newDocumentBuilder();
            
            try (InputStream is = conn.getInputStream()) {
                Document doc = builder.parse(is);
                return extractTimeDimension(doc, layerName);
            }
            
        } catch (Exception e) {
            log.error("[GetCapabilities] Failed to parse: {}", e.getMessage(), e);
            return null;
        }
    }

    /**
     * Extract TIME dimension from parsed XML document
     */
    private static TimeDimension extractTimeDimension(Document doc, String targetLayerName) {
        try {
            // Find the target layer
            NodeList layers = doc.getElementsByTagName("Layer");
            
            for (int i = 0; i < layers.getLength(); i++) {
                Element layer = (Element) layers.item(i);
                
                // Get layer name
                NodeList nameNodes = layer.getElementsByTagName("Name");
                if (nameNodes.getLength() == 0) continue;
                
                String layerName = nameNodes.item(0).getTextContent();
                if (!layerName.equals(targetLayerName)) continue;
                
                log.info("[GetCapabilities] Found layer: {}", layerName);
                
                // Look for Dimension element with name="time"
                NodeList dimensions = layer.getElementsByTagName("Dimension");
                
                for (int j = 0; j < dimensions.getLength(); j++) {
                    Element dimension = (Element) dimensions.item(j);
                    String dimName = dimension.getAttribute("name");
                    
                    if ("time".equalsIgnoreCase(dimName)) {
                        TimeDimension timeDim = new TimeDimension();
                        timeDim.setName(dimName);
                        timeDim.setUnits(dimension.getAttribute("units"));
                        timeDim.setDefaultValue(dimension.getAttribute("default"));
                        
                        // Parse extent (can be range or list)
                        String extentText = dimension.getTextContent().trim();
                        parseExtent(extentText, timeDim);
                        
                        log.info("[GetCapabilities] Found TIME dimension: units={}, default={}, extent={}",
                                timeDim.getUnits(), timeDim.getDefaultValue(), extentText);
                        
                        return timeDim;
                    }
                }
            }
            
            log.warn("[GetCapabilities] No TIME dimension found for layer: {}", targetLayerName);
            return null;
            
        } catch (Exception e) {
            log.error("[GetCapabilities] Error extracting TIME dimension: {}", e.getMessage(), e);
            return null;
        }
    }

    /**
     * Parse extent string (can be range or comma-separated list)
     * Examples:
     * - "2020-01-01T00:00:00Z/2024-12-31T23:59:59Z/P1D" (range with period)
     * - "2020-01-01T00:00:00Z,2020-02-01T00:00:00Z,2020-03-01T00:00:00Z" (list)
     */
    private static void parseExtent(String extentText, TimeDimension timeDim) {
        if (extentText == null || extentText.isEmpty()) return;
        
        // Check if it's a range (contains /)
        if (extentText.contains("/")) {
            String[] parts = extentText.split("/");
            if (parts.length >= 2) {
                timeDim.getExtent().add(parts[0]); // start
                timeDim.getExtent().add(parts[1]); // end
                // parts[2] would be the period (e.g., P1D for 1 day)
            }
        } else if (extentText.contains(",")) {
            // Comma-separated list
            String[] times = extentText.split(",");
            for (String time : times) {
                timeDim.getExtent().add(time.trim());
            }
        } else {
            // Single value
            timeDim.getExtent().add(extentText);
        }
    }

    /**
     * Convert ISO8601 string to LocalDateTime
     */
    public static LocalDateTime parseISO8601(String iso8601) {
        try {
            // Remove 'Z' suffix and parse
            String normalized = iso8601.replace("Z", "");
            return LocalDateTime.parse(normalized, DateTimeFormatter.ISO_LOCAL_DATE_TIME);
        } catch (Exception e) {
            log.error("[ISO8601] Failed to parse: {}", iso8601, e);
            return null;
        }
    }
}
