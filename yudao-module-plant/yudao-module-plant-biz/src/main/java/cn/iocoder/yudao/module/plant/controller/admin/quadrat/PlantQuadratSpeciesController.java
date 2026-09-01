package cn.iocoder.yudao.module.plant.controller.admin.quadrat;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.excel.core.util.ExcelUtils;
import cn.iocoder.yudao.module.plant.controller.admin.quadrat.vo.*;
import cn.iocoder.yudao.module.plant.convert.quadrat.PlantQuadratSpeciesConvert;
import cn.iocoder.yudao.module.plant.dal.dataobject.quadrat.PlantQuadratSpeciesDO;
import cn.iocoder.yudao.module.plant.service.quadrat.PlantQuadratSpeciesService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Parameters;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import javax.validation.Valid;
import java.io.IOException;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@Tag(name = "管理后台 - 植物样方物种清单")
@RestController
@RequestMapping("/plant/quadrat-species")
@Validated
public class PlantQuadratSpeciesController {

    @Resource
    private PlantQuadratSpeciesService quadratSpeciesService;

    @PostMapping("/create")
    @Operation(summary = "创建样方物种清单")
    @PreAuthorize("@ss.hasPermission('plant:quadrat-species:create')")
    public CommonResult<Long> createQuadratSpecies(@Valid @RequestBody PlantQuadratSpeciesCreateReqVO createReqVO) {
        return success(quadratSpeciesService.createQuadratSpecies(createReqVO));
    }

    @PutMapping("/update")
    @Operation(summary = "更新样方物种清单")
    @PreAuthorize("@ss.hasPermission('plant:quadrat-species:update')")
    public CommonResult<Boolean> updateQuadratSpecies(@Valid @RequestBody PlantQuadratSpeciesUpdateReqVO updateReqVO) {
        quadratSpeciesService.updateQuadratSpecies(updateReqVO);
        return success(true);
    }

    @DeleteMapping("/delete")
    @Operation(summary = "删除样方物种清单")
    @Parameter(name = "id", description = "编号", required = true)
    @PreAuthorize("@ss.hasPermission('plant:quadrat-species:delete')")
    public CommonResult<Boolean> deleteQuadratSpecies(@RequestParam("id") Long id) {
        quadratSpeciesService.deleteQuadratSpecies(id);
        return success(true);
    }

    @GetMapping("/get")
    @Operation(summary = "获得样方物种清单")
    @Parameter(name = "id", description = "编号", required = true, example = "1024")
    @PreAuthorize("@ss.hasPermission('plant:quadrat-species:query')")
    public CommonResult<PlantQuadratSpeciesRespVO> getQuadratSpecies(@RequestParam("id") Long id) {
        PlantQuadratSpeciesDO data = quadratSpeciesService.getQuadratSpecies(id);
        return success(PlantQuadratSpeciesConvert.INSTANCE.convert(data));
    }

    @GetMapping("/list")
    @Operation(summary = "获得样方物种清单列表")
    @Parameter(name = "ids", description = "编号列表", required = true, example = "1024,2048")
    @PreAuthorize("@ss.hasPermission('plant:quadrat-species:query')")
    public CommonResult<List<PlantQuadratSpeciesRespVO>> getQuadratSpeciesList(@RequestParam("ids") Collection<Long> ids) {
        List<PlantQuadratSpeciesDO> list = quadratSpeciesService.getQuadratSpeciesList(ids);
        return success(PlantQuadratSpeciesConvert.INSTANCE.convertList(list));
    }

    @GetMapping("/page")
    @Operation(summary = "获得样方物种清单分页")
    @PreAuthorize("@ss.hasPermission('plant:quadrat-species:query')")
    public CommonResult<PageResult<PlantQuadratSpeciesRespVO>> getQuadratSpeciesPage(@Valid PlantQuadratSpeciesPageReqVO pageVO) {
        PageResult<PlantQuadratSpeciesDO> pageResult = quadratSpeciesService.getQuadratSpeciesPage(pageVO);
        return success(PlantQuadratSpeciesConvert.INSTANCE.convertPage(pageResult));
    }

    @GetMapping("/export-excel")
    @Operation(summary = "导出样方物种清单 Excel")
    @PreAuthorize("@ss.hasPermission('plant:quadrat-species:export')")
    public void exportQuadratSpeciesExcel(@Valid PlantQuadratSpeciesExportReqVO exportReqVO,
                                          HttpServletResponse response) throws IOException {
        List<PlantQuadratSpeciesDO> list = quadratSpeciesService.getQuadratSpeciesList(exportReqVO);
        List<PlantQuadratSpeciesExcelVO> datas = PlantQuadratSpeciesConvert.INSTANCE.convertList02(list);
        ExcelUtils.write(response, "样方物种清单.xls", "数据", PlantQuadratSpeciesExcelVO.class, datas);
    }

    @GetMapping("/get-import-template")
    @Operation(summary = "获得导入样方物种清单模板")
    public void importTemplate(HttpServletResponse response) throws IOException {
        List<PlantQuadratSpeciesImportExcelVO> list = Arrays.asList(
                PlantQuadratSpeciesImportExcelVO.builder()
                        .quadratId(1L)
                        .type(1)
                        .plantId(1)
                        .plantNameCn("红松")
                        .plantNameLat("Pinus koraiensis")
                        .remark("基线名录")
                        .build()
        );
        ExcelUtils.write(response, "样方物种清单导入模板.xls", "数据", PlantQuadratSpeciesImportExcelVO.class, list);
    }

    @PostMapping("/import")
    @Operation(summary = "导入样方物种清单")
    @Parameters({
            @Parameter(name = "file", description = "Excel 文件", required = true),
            @Parameter(name = "updateSupport", description = "是否支持更新/恢复，默认为 false", example = "true")
    })
    @PreAuthorize("@ss.hasPermission('plant:quadrat-species:import')")
    public CommonResult<PlantQuadratSpeciesImportRespVO> importExcel(@RequestParam("file") MultipartFile file,
                                                                     @RequestParam(value = "updateSupport", required = false, defaultValue = "false") Boolean updateSupport) throws Exception {
        List<PlantQuadratSpeciesImportExcelVO> list = ExcelUtils.read(file, PlantQuadratSpeciesImportExcelVO.class);
        return success(quadratSpeciesService.importQuadratSpeciesList(list, updateSupport));
    }
}
