package cn.iocoder.yudao.module.plant.controller.admin.site;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.excel.core.util.ExcelUtils;
import cn.iocoder.yudao.module.plant.controller.admin.site.vo.*;
import cn.iocoder.yudao.module.plant.convert.site.PlantMonitorSiteConvert;
import cn.iocoder.yudao.module.plant.dal.dataobject.site.PlantMonitorSiteDO;
import cn.iocoder.yudao.module.plant.service.site.PlantMonitorSiteService;
import com.alibaba.excel.EasyExcel;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import javax.validation.Valid;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@Tag(name = "管理后台 - 植物监测点位")
@RestController
@RequestMapping("/plant/monitor-site")
@Validated
public class PlantMonitorSiteController {

    @Resource
    private PlantMonitorSiteService siteService;

    @PostMapping("/create")
    @Operation(summary = "创建植物监测点位")
    @PreAuthorize("@ss.hasPermission('plant:monitor-site:create')")
    public CommonResult<Long> createSite(@Valid @RequestBody PlantMonitorSiteCreateReqVO createReqVO) {
        return success(siteService.createSite(createReqVO));
    }

    @PutMapping("/update")
    @Operation(summary = "更新植物监测点位")
    @PreAuthorize("@ss.hasPermission('plant:monitor-site:update')")
    public CommonResult<Boolean> updateSite(@Valid @RequestBody PlantMonitorSiteUpdateReqVO updateReqVO) {
        siteService.updateSite(updateReqVO);
        return success(true);
    }

    @DeleteMapping("/delete")
    @Operation(summary = "删除植物监测点位")
    @Parameter(name = "id", description = "编号", required = true)
    @PreAuthorize("@ss.hasPermission('plant:monitor-site:delete')")
    public CommonResult<Boolean> deleteSite(@RequestParam("id") Long id,
                                            @RequestParam(value = "cascade", defaultValue = "false") Boolean cascade) {
        siteService.deleteSite(id, cascade);
        return success(true);
    }

    @GetMapping("/get")
    @Operation(summary = "获得植物监测点位")
    @Parameter(name = "id", description = "编号", required = true, example = "1024")
    @PreAuthorize("@ss.hasPermission('plant:monitor-site:query')")
    public CommonResult<PlantMonitorSiteRespVO> getSite(@RequestParam("id") Long id) {
        PlantMonitorSiteDO site = siteService.getSite(id);
        return success(PlantMonitorSiteConvert.INSTANCE.convert(site));
    }

    @GetMapping("/list")
    @Operation(summary = "获得植物监测点位列表")
    @Parameter(name = "ids", description = "编号列表", required = true, example = "1024,2048")
    @PreAuthorize("@ss.hasPermission('plant:monitor-site:query')")
    public CommonResult<List<PlantMonitorSiteRespVO>> getSiteList(@RequestParam("ids") Collection<Long> ids) {
        List<PlantMonitorSiteDO> list = siteService.getSiteList(ids);
        return success(PlantMonitorSiteConvert.INSTANCE.convertList(list));
    }

    @GetMapping("/page")
    @Operation(summary = "获得植物监测点位分页")
    @PreAuthorize("@ss.hasPermission('plant:monitor-site:query')")
    public CommonResult<PageResult<PlantMonitorSiteRespVO>> getSitePage(@Valid PlantMonitorSitePageReqVO pageVO) {
        PageResult<PlantMonitorSiteRespVO> pageResult = siteService.getSitePage(pageVO);
        return success(pageResult);
    }

    @GetMapping("/next-code")
    @Operation(summary = "获取下一个样地编号")
    public CommonResult<java.util.Map<String, String>> getNextSiteCode(@RequestParam("prefix") String prefix,
                                                                       @RequestParam("type") Integer type,
                                                                       @RequestParam("placeName") String placeName) {
        return success(siteService.getNextSiteCode(prefix, type, placeName));
    }

    @GetMapping("/export-excel")
    @Operation(summary = "导出植物监测点位 Excel")
    @PreAuthorize("@ss.hasPermission('plant:monitor-site:export')")
    public void exportSiteExcel(@Valid PlantMonitorSiteExportReqVO exportReqVO,
              HttpServletResponse response) throws IOException {
        List<PlantMonitorSiteDO> list = siteService.getSiteList(exportReqVO);
        // 导出 Excel
        List<PlantMonitorSiteExcelVO> datas = PlantMonitorSiteConvert.INSTANCE.convertList02(list);
        // 将监测类型数字转为中文
        for (PlantMonitorSiteExcelVO data : datas) {
            if (data.getType() != null) {
                switch (data.getType()) {
                    case "1": data.setType("乔木层"); break;
                    case "2": data.setType("灌木层"); break;
                    case "3": data.setType("草本层"); break;
                }
            }
        }
        ExcelUtils.write(response, "植物监测点位.xls", "数据", PlantMonitorSiteExcelVO.class, datas);
    }

    @GetMapping("/get-import-template")
    @Operation(summary = "获得植物样地导入模板")
    @PreAuthorize("@ss.hasPermission('plant:monitor-site:import')")
    public void importTemplate(HttpServletResponse response) throws IOException {
        List<PlantMonitorSiteImportExcelVO> list = Arrays.asList(
                PlantMonitorSiteImportExcelVO.builder()
                        .type("乔木层")
                        .placeName("样地A")
                        .placeCode("Q-001")
                        .name("样地A")
                        .plotArea("20m×20m")
                        .longitude(116.123456D)
                        .latitude(39.123456D)
                        .altitude(120.5D)
                        .description("示例样地，可删除后填写真实数据")
                        .build(),
                PlantMonitorSiteImportExcelVO.builder()
                        .type("灌木层")
                        .placeName("样地B")
                        .placeCode("G-001")
                        .name("样地B")
                        .plotArea("5m×5m")
                        .longitude(116.223456D)
                        .latitude(39.223456D)
                        .altitude(118.0D)
                        .description("监测类型也支持填写 1/2/3")
                        .build()
        );
        ExcelUtils.write(response, "植物样地导入模板.xls", "数据", PlantMonitorSiteImportExcelVO.class, list);
    }

    @PostMapping("/import")
    @Operation(summary = "导入植物样地")
    @PreAuthorize("@ss.hasPermission('plant:monitor-site:import')")
    public CommonResult<PlantMonitorSiteImportRespVO> importExcel(@RequestParam("file") MultipartFile file,
                                                                  @RequestParam(value = "updateSupport", required = false, defaultValue = "false") Boolean updateSupport) throws Exception {
        List<PlantMonitorSiteImportExcelVO> list = readSiteImportRows(file);
        return success(siteService.importSiteList(list, updateSupport));
    }

    private List<PlantMonitorSiteImportExcelVO> readSiteImportRows(MultipartFile file) throws IOException {
        List<Map<Integer, String>> rows = EasyExcel.read(file.getInputStream())
                .headRowNumber(1)
                .sheet()
                .doReadSync();
        List<PlantMonitorSiteImportExcelVO> list = new ArrayList<>();
        for (Map<Integer, String> row : rows) {
            if (row == null || row.isEmpty()) {
                continue;
            }
            list.add(PlantMonitorSiteImportExcelVO.builder()
                    .type(getCellText(row, 0))
                    .placeName(getCellText(row, 1))
                    .placeCode(getCellText(row, 2))
                    .name(getCellText(row, 3))
                    .plotArea(getCellText(row, 4))
                    .longitude(parseCellDouble(row, 5))
                    .latitude(parseCellDouble(row, 6))
                    .altitude(parseCellDouble(row, 7))
                    .description(getCellText(row, 8))
                    .build());
        }
        return list;
    }

    private String getCellText(Map<Integer, String> row, int index) {
        String value = row.get(index);
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private Double parseCellDouble(Map<Integer, String> row, int index) {
        String value = getCellText(row, index);
        if (value == null) {
            return null;
        }
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    @GetMapping("/simple-list")
    @Operation(summary = "获得植物监测点位简化列表")
    // @PreAuthorize("@ss.hasPermission('plant:monitor-site:query')")
    public CommonResult<List<PlantMonitorSiteRespVO>> getSimpleSiteList() {
        List<PlantMonitorSiteDO> list = siteService.getSimpleSiteList();
        return success(PlantMonitorSiteConvert.INSTANCE.convertList(list));
    }

}
