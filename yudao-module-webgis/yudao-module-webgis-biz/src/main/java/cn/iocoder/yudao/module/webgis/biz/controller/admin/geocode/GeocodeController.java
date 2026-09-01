package cn.iocoder.yudao.module.webgis.biz.controller.admin.geocode;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.module.webgis.biz.controller.admin.geocode.vo.GeocodeResultVO;
import cn.iocoder.yudao.module.webgis.biz.service.geocode.GeocodeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.List;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

/**
 * 管理后台 - WebGIS 地理编码
 */
@Tag(name = "管理后台 - WebGIS 地理编码")
@RestController
@RequestMapping("/webgis/geocode")
@Validated
@Slf4j
public class GeocodeController {

    @Resource
    private GeocodeService geocodeService;

    @GetMapping("/search")
    @Operation(summary = "地址搜索")
    @Parameter(name = "query", description = "搜索关键词", required = true)
    @PreAuthorize("@ss.hasPermission('webgis:geocode:search')")
    public CommonResult<List<GeocodeResultVO>> search(
            @RequestParam("query") String query,
            @RequestParam(value = "limit", defaultValue = "10") Integer limit) {
        log.info("[search] Geocoding query: {}, limit: {}", query, limit);
        return success(geocodeService.search(query, limit));
    }

    @GetMapping("/reverse")
    @Operation(summary = "逆地理编码")
    @PreAuthorize("@ss.hasPermission('webgis:geocode:reverse')")
    public CommonResult<GeocodeResultVO> reverse(
            @RequestParam("longitude") Double longitude,
            @RequestParam("latitude") Double latitude) {
        log.info("[reverse] Reverse geocoding: lon={}, lat={}", longitude, latitude);
        return success(geocodeService.reverse(longitude, latitude));
    }

    @GetMapping("/coordinates")
    @Operation(summary = "坐标定位（跳转到指定坐标）")
    @PreAuthorize("@ss.hasPermission('webgis:geocode:search')")
    public CommonResult<GeocodeResultVO> locateCoordinates(
            @RequestParam("longitude") Double longitude,
            @RequestParam("latitude") Double latitude,
            @RequestParam(value = "label", required = false) String label) {
        log.info("[locateCoordinates] Locate: lon={}, lat={}, label={}", longitude, latitude, label);
        GeocodeResultVO result = new GeocodeResultVO();
        result.setLongitude(longitude);
        result.setLatitude(latitude);
        result.setDisplayName(label != null ? label : String.format("%.6f, %.6f", longitude, latitude));
        result.setType("coordinate");
        return success(result);
    }
}
