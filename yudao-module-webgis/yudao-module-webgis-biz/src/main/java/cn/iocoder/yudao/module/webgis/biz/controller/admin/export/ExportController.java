package cn.iocoder.yudao.module.webgis.biz.controller.admin.export;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.module.webgis.biz.controller.admin.export.vo.ExportRequest;
import cn.iocoder.yudao.module.webgis.biz.controller.admin.export.vo.WfsExportRequest;
import cn.iocoder.yudao.module.webgis.biz.service.export.ExportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.validation.Valid;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

/**
 * 管理后台 - WebGIS 数据导出
 */
@Tag(name = "管理后台 - WebGIS 数据导出")
@RestController
@RequestMapping("/webgis/export")
@Validated
@Slf4j
public class ExportController {

    @Resource
    private ExportService exportService;

    @PostMapping("/geojson")
    @Operation(summary = "导出为 GeoJSON 格式")
    @PreAuthorize("@ss.hasPermission('webgis:export:geojson')")
    public ResponseEntity<byte[]> exportGeoJson(@Valid @RequestBody ExportRequest request) {
        log.info("[exportGeoJson] Exporting features, count={}", 
                request.getFeatures() != null ? request.getFeatures().size() : 0);
        
        byte[] data = exportService.exportToGeoJson(request);
        
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setContentDispositionFormData("attachment", 
                getFileName(request.getFileName(), "geojson"));
        
        return ResponseEntity.ok()
                .headers(headers)
                .body(data);
    }

    @PostMapping("/kml")
    @Operation(summary = "导出为 KML 格式")
    @PreAuthorize("@ss.hasPermission('webgis:export:kml')")
    public ResponseEntity<byte[]> exportKml(@Valid @RequestBody ExportRequest request) {
        log.info("[exportKml] Exporting features, count={}", 
                request.getFeatures() != null ? request.getFeatures().size() : 0);
        
        byte[] data = exportService.exportToKml(request);
        
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_XML);
        headers.setContentDispositionFormData("attachment", 
                getFileName(request.getFileName(), "kml"));
        
        return ResponseEntity.ok()
                .headers(headers)
                .body(data);
    }

    @PostMapping("/csv")
    @Operation(summary = "导出为 CSV 格式")
    @PreAuthorize("@ss.hasPermission('webgis:export:csv')")
    public ResponseEntity<byte[]> exportCsv(@Valid @RequestBody ExportRequest request) {
        log.info("[exportCsv] Exporting features, count={}", 
                request.getFeatures() != null ? request.getFeatures().size() : 0);
        
        byte[] data = exportService.exportToCsv(request);
        
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("text/csv"));
        headers.setContentDispositionFormData("attachment", 
                getFileName(request.getFileName(), "csv"));
        
        return ResponseEntity.ok()
                .headers(headers)
                .body(data);
    }

    @GetMapping("/layer/{layerId}")
    @Operation(summary = "导出图层数据为 GeoJSON")
    @PreAuthorize("@ss.hasPermission('webgis:export:layer')")
    public ResponseEntity<byte[]> exportLayer(
            @PathVariable("layerId") Long layerId,
            @RequestParam(value = "format", defaultValue = "geojson") String format) {
        log.info("[exportLayer] Exporting layer, id={}, format={}", layerId, format);
        
        byte[] data = exportService.exportLayerData(layerId, format);
        
        HttpHeaders headers = new HttpHeaders();
        String extension = format.toLowerCase();
        if ("kml".equals(extension)) {
            headers.setContentType(MediaType.APPLICATION_XML);
        } else if ("csv".equals(extension)) {
            headers.setContentType(MediaType.parseMediaType("text/csv"));
        } else {
            headers.setContentType(MediaType.APPLICATION_JSON);
            extension = "geojson";
        }
        headers.setContentDispositionFormData("attachment", "layer_" + layerId + "." + extension);
        
        return ResponseEntity.ok()
                .headers(headers)
                .body(data);
    }

    @PostMapping("/wfs")
    @Operation(summary = "从 GeoServer WFS 服务导出数据")
    @PreAuthorize("@ss.hasPermission('webgis:export:wfs')")
    public ResponseEntity<byte[]> exportFromWfs(@Valid @RequestBody WfsExportRequest request) {
        log.info("[exportFromWfs] Exporting from WFS, typeName={}, format={}", 
                request.getTypeName(), request.getFormat());
        
        byte[] data = exportService.exportFromWfs(request);
        
        HttpHeaders headers = new HttpHeaders();
        String extension = request.getFormat().toLowerCase();
        if ("kml".equals(extension)) {
            headers.setContentType(MediaType.APPLICATION_XML);
        } else if ("csv".equals(extension)) {
            headers.setContentType(MediaType.parseMediaType("text/csv"));
        } else {
            headers.setContentType(MediaType.APPLICATION_JSON);
            extension = "geojson";
        }
        headers.setContentDispositionFormData("attachment", 
                getFileName(request.getFilename(), extension));
        
        return ResponseEntity.ok()
                .headers(headers)
                .body(data);
    }

    private String getFileName(String requestedName, String extension) {
        if (requestedName != null && !requestedName.isEmpty()) {
            if (requestedName.endsWith("." + extension)) {
                return requestedName;
            }
            return requestedName + "." + extension;
        }
        return "export_" + System.currentTimeMillis() + "." + extension;
    }
}
