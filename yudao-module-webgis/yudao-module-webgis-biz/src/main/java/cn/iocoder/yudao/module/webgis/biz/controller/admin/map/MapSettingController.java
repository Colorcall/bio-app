package cn.iocoder.yudao.module.webgis.biz.controller.admin.map;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageParam;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.excel.core.util.ExcelUtils;
import cn.iocoder.yudao.module.webgis.biz.controller.admin.map.vo.*;
import cn.iocoder.yudao.module.webgis.biz.service.map.MapSettingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Parameters;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import javax.validation.Valid;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

/**
 * 管理后台 - 地图设置
 */
@Tag(name = "管理后台 - 地图设置", description = "地图设置API，提供地图基础配置的管理功能，支持多租户")
@RestController
@RequestMapping("/webgis/map-setting")
@Validated
@Slf4j
public class MapSettingController {

    @Resource
    private MapSettingService mapSettingService;

    @PostMapping("/create")
    @Operation(summary = "创建地图设置")
    @PreAuthorize("@ss.hasPermission('webgis:map-setting:create')")
    public CommonResult<Long> createMapSetting(@Valid @RequestBody MapSettingCreateReqVO createReqVO) {
        return success(mapSettingService.createMapSetting(createReqVO));
    }

    @PutMapping("/update")
    @Operation(summary = "更新地图设置")
    @PreAuthorize("@ss.hasPermission('webgis:map-setting:update')")
    public CommonResult<Boolean> updateMapSetting(@Valid @RequestBody MapSettingUpdateReqVO updateReqVO) {
        mapSettingService.updateMapSetting(updateReqVO);
        return success(true);
    }

    @DeleteMapping("/delete")
    @Operation(summary = "删除地图设置")
    @Parameter(name = "id", description = "编号", required = true)
    @PreAuthorize("@ss.hasPermission('webgis:map-setting:delete')")
    public CommonResult<Boolean> deleteMapSetting(@RequestParam("id") Long id) {
        mapSettingService.deleteMapSetting(id);
        return success(true);
    }

    @GetMapping("/get")
    @Operation(summary = "获得地图设置")
    @Parameter(name = "id", description = "编号", required = true, example = "1024")
    @PreAuthorize("@ss.hasPermission('webgis:map-setting:query')")
    public CommonResult<MapSettingRespVO> getMapSetting(@RequestParam("id") Long id) {
        return success(mapSettingService.getMapSetting(id));
    }

    @GetMapping("/page")
    @Operation(summary = "获得地图设置分页")
    @PreAuthorize("@ss.hasPermission('webgis:map-setting:query')")
    public CommonResult<PageResult<MapSettingRespVO>> getMapSettingPage(@Valid MapSettingPageReqVO pageVO) {
        return success(mapSettingService.getMapSettingPage(pageVO));
    }
    
    @GetMapping("/list")
    @Operation(summary = "获得地图设置列表")
    @PreAuthorize("@ss.hasPermission('webgis:map-setting:query')")
    public CommonResult<PageResult<MapSettingRespVO>> getMapSettingList() {
        try {
            return success(mapSettingService.getMapSettingPage(new MapSettingPageReqVO()));
        } catch (Exception e) {
            // If error occurs, log it but don't expose in response
            log.error("[getMapSettingList] Error getting map settings", e);
            // Return empty result instead of error
            return success(new PageResult<>());
        }
    }
    
    @GetMapping("/default")
    @Operation(summary = "获取默认地图设置")
    @PreAuthorize("@ss.hasPermission('webgis:map-setting:query')")
    public CommonResult<MapSettingRespVO> getDefaultMapSetting() {
        try {
            return success(mapSettingService.getDefaultMapSetting());
        } catch (Exception e) {
            log.error("[getDefaultMapSetting] Error getting default map setting", e);
            return success(null);
        }
    }

    @GetMapping("/export-excel")
    @Operation(summary = "导出地图设置 Excel")
    @PreAuthorize("@ss.hasPermission('webgis:map-setting:export')")
    public void exportMapSettingList(@Validated MapSettingPageReqVO exportReqVO,
                                     HttpServletResponse response) throws IOException {
        exportReqVO.setPageSize(PageParam.PAGE_SIZE_NONE);
        List<MapSettingRespVO> list = mapSettingService.getMapSettingPage(exportReqVO).getList();
        ExcelUtils.write(response, "地图设置.xls", "数据", MapSettingRespVO.class, list);
    }

    @GetMapping("/get-import-template")
    @Operation(summary = "获得导入地图设置模板")
    public void importTemplate(HttpServletResponse response) throws IOException {
        List<MapSettingImportExcelVO> list = Arrays.asList(
                MapSettingImportExcelVO.builder().name("示例地图_北京").centerLongitude(116.4074)
                        .centerLatitude(39.9042).zoomLevel(10).basemapType("streets")
                        .engineType("ArcGIS JS").enabled("是").defaultFlag("是").remark("北京地区默认地图").build(),
                MapSettingImportExcelVO.builder().name("示例地图_上海").centerLongitude(121.4737)
                        .centerLatitude(31.2304).zoomLevel(10).basemapType("satellite")
                        .engineType("GeoServer + Leaflet").enabled("是").defaultFlag("否").remark("上海地区地图").build()
        );
        ExcelUtils.write(response, "地图设置导入模板.xls", "地图设置列表", MapSettingImportExcelVO.class, list);
    }

    @PostMapping("/import")
    @Operation(summary = "导入地图设置")
    @Parameters({
            @Parameter(name = "file", description = "Excel 文件", required = true),
            @Parameter(name = "updateSupport", description = "是否支持更新，默认为 false", example = "true")
    })
    @PreAuthorize("@ss.hasPermission('webgis:map-setting:import')")
    public CommonResult<MapSettingImportRespVO> importExcel(@RequestParam("file") MultipartFile file,
                                                            @RequestParam(value = "updateSupport", required = false, defaultValue = "false") Boolean updateSupport) throws Exception {
        List<MapSettingImportExcelVO> list = ExcelUtils.read(file, MapSettingImportExcelVO.class);
        return success(mapSettingService.importMapSettingList(list, updateSupport));
    }
}
