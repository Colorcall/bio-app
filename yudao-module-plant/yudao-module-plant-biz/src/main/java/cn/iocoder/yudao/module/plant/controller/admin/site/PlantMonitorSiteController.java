package cn.iocoder.yudao.module.plant.controller.admin.site;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.excel.core.util.ExcelUtils;
import cn.iocoder.yudao.module.plant.controller.admin.site.vo.*;
import cn.iocoder.yudao.module.plant.convert.site.PlantMonitorSiteConvert;
import cn.iocoder.yudao.module.plant.dal.dataobject.site.PlantMonitorSiteDO;
import cn.iocoder.yudao.module.plant.service.site.PlantMonitorSiteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import javax.validation.Valid;
import java.io.IOException;
import java.util.Collection;
import java.util.List;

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
    public CommonResult<Boolean> deleteSite(@RequestParam("id") Long id) {
        siteService.deleteSite(id);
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

    @GetMapping("/simple-list")
    @Operation(summary = "获得植物监测点位简化列表")
    // @PreAuthorize("@ss.hasPermission('plant:monitor-site:query')")
    public CommonResult<List<PlantMonitorSiteRespVO>> getSimpleSiteList() {
        List<PlantMonitorSiteDO> list = siteService.getSimpleSiteList();
        return success(PlantMonitorSiteConvert.INSTANCE.convertList(list));
    }

}
