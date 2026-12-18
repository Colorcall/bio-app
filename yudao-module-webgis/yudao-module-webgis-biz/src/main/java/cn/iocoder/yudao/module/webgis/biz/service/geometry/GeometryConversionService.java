package cn.iocoder.yudao.module.webgis.biz.service.geometry;

import lombok.extern.slf4j.Slf4j;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.Geometry;
import org.locationtech.jts.io.WKTWriter;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * CRS-aware geometry conversion service.
 *
 * <p>Replaces the manual string-based GeoJSON→WKT conversion that was embedded in
 * {@code GeoserverProxyController}. Key improvements:
 * <ul>
 *   <li>Axis-order is controlled by the {@code swapAxes} flag instead of always swapping.</li>
 *   <li>Delegates coordinate building to JTS {@link org.locationtech.jts.geom.GeometryFactory}
 *       so complex types (MultiPolygon, GeometryCollection, etc.) are handled correctly.</li>
 *   <li>Security: input size is bounded before parsing.</li>
 * </ul>
 *
 * <h3>Axis-order convention</h3>
 * <ul>
 *   <li>GeoJSON always stores coordinates as [longitude, latitude] (OGC easting-first).</li>
 *   <li>WFS 1.1.0 with EPSG:4326 expects [latitude, longitude] in CQL WKT — pass {@code swapAxes=true}.</li>
 *   <li>WFS 2.0 / EPSG:3857 / EPSG:4490 keep easting-first — pass {@code swapAxes=false}.</li>
 * </ul>
 */
@Service
@Slf4j
public class GeometryConversionService {

    private static final int MAX_GEOJSON_SIZE = 1024 * 1024; // 1 MB

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final org.locationtech.jts.geom.GeometryFactory factory =
            new org.locationtech.jts.geom.GeometryFactory();

    /**
     * Convert a GeoJSON geometry string to WKT.
     *
     * @param geoJson   GeoJSON geometry object (not a Feature/FeatureCollection)
     * @param swapAxes  true → swap [lon,lat] to [lat,lon] (WFS 1.1.0 / EPSG:4326),
     *                  false → keep [lon,lat] as-is (WFS 2.0 / projected CRS)
     * @return WKT string, or the original {@code geoJson} string if conversion fails
     */
    public String geoJsonToWkt(String geoJson, boolean swapAxes) {
        if (geoJson == null || geoJson.isEmpty()) {
            return geoJson;
        }
        if (geoJson.length() > MAX_GEOJSON_SIZE) {
            log.warn("[GeometryConversion] GeoJSON input too large: {} bytes (max: {})", geoJson.length(), MAX_GEOJSON_SIZE);
            throw new IllegalArgumentException("GeoJSON input exceeds maximum allowed size");
        }
        try {
            JsonNode node = objectMapper.readTree(geoJson);
            Geometry geom = parseGeometry(node, swapAxes);
            if (geom == null) {
                log.warn("[GeometryConversion] Could not parse GeoJSON geometry");
                return geoJson;
            }
            WKTWriter writer = new WKTWriter();
            String wkt = writer.write(geom);
            log.debug("[GeometryConversion] {} → WKT (swapAxes={}): {}", node.path("type").asText(), swapAxes, wkt);
            return wkt;
        } catch (Exception e) {
            log.error("[GeometryConversion] Error converting GeoJSON to WKT", e);
            return geoJson;
        }
    }

    /**
     * Convenience: convert with the WFS 1.1.0 / EPSG:4326 axis swap (backward-compatible default).
     */
    public String geoJsonToWkt(String geoJson) {
        return geoJsonToWkt(geoJson, true);
    }

    // ── internal parsing ──────────────────────────────────────────────────────

    private Geometry parseGeometry(JsonNode node, boolean swap) {
        if (node == null || !node.has("type")) {
            return null;
        }
        String type = node.get("type").asText();
        JsonNode coords = node.get("coordinates");

        switch (type.toUpperCase()) {
            case "POINT":
                return factory.createPoint(readCoord(coords, swap));
            case "LINESTRING":
                return factory.createLineString(readCoordArray(coords, swap));
            case "POLYGON":
                return buildPolygon(coords, swap);
            case "MULTIPOINT": {
                org.locationtech.jts.geom.Point[] pts = new org.locationtech.jts.geom.Point[coords.size()];
                for (int i = 0; i < coords.size(); i++) {
                    pts[i] = factory.createPoint(readCoord(coords.get(i), swap));
                }
                return factory.createMultiPoint(pts);
            }
            case "MULTILINESTRING": {
                org.locationtech.jts.geom.LineString[] lines = new org.locationtech.jts.geom.LineString[coords.size()];
                for (int i = 0; i < coords.size(); i++) {
                    lines[i] = factory.createLineString(readCoordArray(coords.get(i), swap));
                }
                return factory.createMultiLineString(lines);
            }
            case "MULTIPOLYGON": {
                org.locationtech.jts.geom.Polygon[] polys = new org.locationtech.jts.geom.Polygon[coords.size()];
                for (int i = 0; i < coords.size(); i++) {
                    polys[i] = buildPolygon(coords.get(i), swap);
                }
                return factory.createMultiPolygon(polys);
            }
            case "GEOMETRYCOLLECTION": {
                JsonNode geoms = node.get("geometries");
                if (geoms == null) return null;
                Geometry[] children = new Geometry[geoms.size()];
                for (int i = 0; i < geoms.size(); i++) {
                    children[i] = parseGeometry(geoms.get(i), swap);
                }
                return factory.createGeometryCollection(children);
            }
            default:
                log.warn("[GeometryConversion] Unknown geometry type: {}", type);
                return null;
        }
    }

    private org.locationtech.jts.geom.Polygon buildPolygon(JsonNode rings, boolean swap) {
        if (rings == null || rings.size() == 0) {
            return factory.createPolygon();
        }
        org.locationtech.jts.geom.LinearRing shell =
                factory.createLinearRing(readCoordArray(rings.get(0), swap));
        org.locationtech.jts.geom.LinearRing[] holes =
                new org.locationtech.jts.geom.LinearRing[rings.size() - 1];
        for (int i = 1; i < rings.size(); i++) {
            holes[i - 1] = factory.createLinearRing(readCoordArray(rings.get(i), swap));
        }
        return factory.createPolygon(shell, holes);
    }

    private Coordinate readCoord(JsonNode c, boolean swap) {
        double x = c.get(0).asDouble();
        double y = c.get(1).asDouble();
        return swap ? new Coordinate(y, x) : new Coordinate(x, y);
    }

    private Coordinate[] readCoordArray(JsonNode arr, boolean swap) {
        Coordinate[] coords = new Coordinate[arr.size()];
        for (int i = 0; i < arr.size(); i++) {
            coords[i] = readCoord(arr.get(i), swap);
        }
        return coords;
    }
}
