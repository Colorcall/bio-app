package cn.iocoder.yudao.module.bio.controller.admin.species;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.bio.controller.admin.species.vo.*;
import cn.iocoder.yudao.module.bio.convert.species.BioPlantsConvert;
import cn.iocoder.yudao.module.bio.dal.dataobject.species.BioPlantsDO;
import cn.iocoder.yudao.module.bio.service.species.BioPlantsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import lombok.extern.slf4j.Slf4j;

import javax.servlet.http.HttpServletResponse;
import javax.validation.Valid;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;
import cn.iocoder.yudao.module.bio.controller.admin.species.vo.BatchImageUploadResultVO;
import cn.iocoder.yudao.module.bio.controller.admin.species.vo.BioPlantsImportVO;
import cn.iocoder.yudao.module.bio.util.ExcelUtils;

@Tag(name = "管理后台 - 植物名录")
@RestController
@RequestMapping("/bio/species/plants")
@Validated
@Slf4j
public class BioPlantsController {

    @Autowired
    private BioPlantsService bioPlantsService;

    @PostMapping("/create")
    @Operation(summary = "创建植物信息")
    @PreAuthorize("@ss.hasPermission('bio:plants:create')")
    public CommonResult<Long> createPlants(@Valid @RequestBody BioPlantsCreateReqVO createReqVO) {
        return success(bioPlantsService.createPlants(createReqVO));
    }

    @PutMapping("/update")
    @Operation(summary = "更新植物信息")
    @PreAuthorize("@ss.hasPermission('bio:plants:update')")
    public CommonResult<Boolean> updatePlants(@Valid @RequestBody BioPlantsUpdateReqVO updateReqVO) {
        bioPlantsService.updatePlants(updateReqVO);
        return success(true);
    }

    @DeleteMapping("/delete")
    @Operation(summary = "删除植物信息")
    @Parameter(name = "id", description = "编号", required = true)
    @PreAuthorize("@ss.hasPermission('bio:plants:delete')")
    public CommonResult<Boolean> deletePlants(@RequestParam("id") Integer id) {
        bioPlantsService.deletePlants(id);
        return success(true);
    }

    @GetMapping("/get")
    @Operation(summary = "获得植物信息")
    @Parameter(name = "id", description = "编号", required = true, example = "1024")
    @PreAuthorize("@ss.hasPermission('bio:plants:query')")
    public CommonResult<BioPlantsRespVO> getPlants(@RequestParam("id") Integer id) {
        BioPlantsDO plants = bioPlantsService.getPlants(id);
        return success(BioPlantsConvert.INSTANCE.convert(plants));
    }

    @GetMapping("/list")
    @Operation(summary = "获得植物信息列表")
    @Parameter(name = "ids", description = "编号列表", required = true, example = "1024,2048")
    @PreAuthorize("@ss.hasPermission('bio:plants:query')")
    public CommonResult<List<BioPlantsRespVO>> getPlantsList(@RequestParam("ids") Collection<Integer> ids) {
        List<BioPlantsDO> list = bioPlantsService.getPlantsList(ids);
        return success(BioPlantsConvert.INSTANCE.convertList(list));
    }

    @GetMapping("/page")
    @Operation(summary = "获得植物信息分页")
    @PreAuthorize("@ss.hasPermission('bio:plants:query')")
    public CommonResult<PageResult<BioPlantsRespVO>> getPlantsPage(@Valid BioPlantsPageReqVO pageVO) {
        PageResult<BioPlantsDO> pageResult = bioPlantsService.getPlantsPage(pageVO);
        return success(BioPlantsConvert.INSTANCE.convertPage(pageResult));
    }

    @GetMapping("/facets")
    @Operation(summary = "获得植物名录分类及完整数量")
    @PreAuthorize("@ss.hasPermission('bio:plants:query')")
    public CommonResult<List<SpeciesCatalogFacetVO>> getPlantsFacets(@Valid BioPlantsPageReqVO req) {
        return success(bioPlantsService.getPlantsFacets(req));
    }

    @GetMapping("/export-excel")
    @Operation(summary = "导出植物信息 Excel")
    @PreAuthorize("@ss.hasPermission('bio:plants:export')")
    public void exportPlantsExcel(@Valid BioPlantsExportReqVO exportReqVO,
            HttpServletResponse response) throws IOException {
        List<BioPlantsDO> list = bioPlantsService.getPlantsList(exportReqVO);
        // 导出 Excel
        List<BioPlantsRespVO> datas = BioPlantsConvert.INSTANCE.convertList(list);
        ExcelUtils.write(response, "植物信息.xls", "数据", BioPlantsRespVO.class, datas);
    }

    @GetMapping("/download-plants-data")
    @Operation(summary = "导出植物信息 Excel（包含分类层级信息）")
    @PreAuthorize("@ss.hasPermission('bio:plants:export')")
    public void downloadPlantsData(@Valid BioPlantsExportReqVO exportReqVO,
            HttpServletResponse response) throws IOException {
        // 获取数据
        List<BioPlantsDO> list = bioPlantsService.getPlantsExportList(exportReqVO);

        // 导出 Excel - 使用专门的导出VO，只包含15个字段
        ExcelUtils.write(response, "植物信息.xls", "数据", BioPlantsExportVO.class,
                BioPlantsConvert.INSTANCE.convertExportList(list));
    }

    @PutMapping("/update-display")
    @Operation(summary = "更新植物显示状态")
    @PreAuthorize("@ss.hasPermission('bio:plants:update')")
    public CommonResult<Boolean> updatePlantsDisplayStatus(@RequestParam("id") Long id,
            @RequestParam("displayed") Boolean displayed) {
        bioPlantsService.updatePlantsDisplayStatus(id, displayed);
        return success(true);
    }

    @PostMapping("/import")
    @Operation(summary = "导入植物数据")
    @PreAuthorize("@ss.hasPermission('bio:plants:import')")
    public CommonResult<SpeciesImportResultVO> importPlants(@RequestParam("file") MultipartFile file) throws Exception {
        // 1. 创建Excel解析器
        ExcelUtils.checkExcelIsValid(file);

        // 2. 解析Excel表格，读取数据
        List<Map<String, Object>> dataList = ExcelUtils.parseTempExcel(file.getInputStream(), 0, 1);
        if (dataList.isEmpty()) {
            SpeciesImportResultVO emptyResult = new SpeciesImportResultVO();
            return success(emptyResult);
        }

        // 3. 将解析的数据批量导入，返回详细结果
        SpeciesImportResultVO result = bioPlantsService.importPlants(dataList);
        return success(result);
    }

    @GetMapping("/test-template")
    @Operation(summary = "测试模板下载")
    public String testTemplate() {
        return "Template download test successful";
    }

    @GetMapping("/get-import-template")
    @Operation(summary = "下载植物数据导入模板")
    @PreAuthorize("@ss.hasPermission('bio:plants:import')")
    public void getImportTemplate(HttpServletResponse response) throws IOException {
        try {
            // 设置响应头
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setCharacterEncoding("utf-8");
            // 防止中文乱码
            String fileName = java.net.URLEncoder.encode("植物信息导入模板", "UTF-8").replaceAll("\\+", "%20");
            response.setHeader("Content-disposition", "attachment;filename*=utf-8''" + fileName + ".xlsx");

            // 创建空模板，只包含列头
            List<BioPlantsImportVO> dataList = new ArrayList<>();
            // 不添加示例数据，让EasyExcel自动生成空模板

            // 使用EasyExcel导出
            com.alibaba.excel.EasyExcel.write(response.getOutputStream(), BioPlantsImportVO.class)
                    .sheet("植物数据")
                    .doWrite(dataList);
        } catch (Exception e) {
            org.slf4j.LoggerFactory.getLogger(BioPlantsController.class).error("生成导入模板失败: {}", e.getMessage(), e);
            throw new RuntimeException("生成导入模板失败", e);
        }
    }

    @PostMapping("/batch-upload-images")
    @Operation(summary = "批量上传图片并自动匹配到物种")
    @PreAuthorize("@ss.hasPermission('bio:plants:batch-upload')")
    public CommonResult<BatchImageUploadResultVO> batchUploadImages(@RequestParam("file") MultipartFile file) {
        log.info("开始批量上传图片, 文件名: {}, 大小: {}bytes", file.getOriginalFilename(), file.getSize());
        BatchImageUploadResultVO result = bioPlantsService.batchUploadImages(file);
        return success(result);
    }
}
