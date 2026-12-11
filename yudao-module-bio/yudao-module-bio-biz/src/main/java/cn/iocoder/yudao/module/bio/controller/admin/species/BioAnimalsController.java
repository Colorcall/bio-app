package cn.iocoder.yudao.module.bio.controller.admin.species;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.bio.controller.admin.species.vo.*;
import cn.iocoder.yudao.module.bio.convert.species.BioAnimalsConvert;
import cn.iocoder.yudao.module.bio.dal.dataobject.species.BioAnimalsDO;
import cn.iocoder.yudao.module.bio.service.species.BioAnimalsService;
import cn.iocoder.yudao.module.bio.service.search.UnifiedSearchService;
import cn.iocoder.yudao.module.bio.controller.admin.search.vo.UnifiedSearchResultVO;
import cn.iocoder.yudao.module.bio.util.ExcelUtils;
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

@Tag(name = "管理后台 - 动物名录")
@RestController
@RequestMapping("/bio/species/animals")
@Validated
@Slf4j
public class BioAnimalsController {

    @Autowired
    private BioAnimalsService bioAnimalsService;
    
    @Autowired
    private UnifiedSearchService unifiedSearchService;

    @PostMapping("/create")
    @Operation(summary = "创建动物信息")
    @PreAuthorize("@ss.hasPermission('bio:animals:create')")
    public CommonResult<Long> createAnimals(@Valid @RequestBody BioAnimalsCreateReqVO createReqVO) {
        return success(bioAnimalsService.createAnimals(createReqVO));
    }

    @PutMapping("/update")
    @Operation(summary = "更新动物信息")
    @PreAuthorize("@ss.hasPermission('bio:animals:update')")
    public CommonResult<Boolean> updateAnimals(@Valid @RequestBody BioAnimalsUpdateReqVO updateReqVO) {
        log.info("🔍 动物更新请求 - ID: {}, 中文名: {}", updateReqVO.getAnimalId(), updateReqVO.getChineseName());
        log.info("📹 视频字段调试 - videoUrls: {}", updateReqVO.getVideoUrls());
        bioAnimalsService.updateAnimals(updateReqVO);
        return success(true);
    }

    @DeleteMapping("/delete")
    @Operation(summary = "删除动物信息")
    @Parameter(name = "id", description = "编号", required = true)
    @PreAuthorize("@ss.hasPermission('bio:animals:delete')")
    public CommonResult<Boolean> deleteAnimals(@RequestParam("id") Long id) {
        bioAnimalsService.deleteAnimals(id);
        return success(true);
    }

    @GetMapping("/get")
    @Operation(summary = "获得动物信息")
    @Parameter(name = "id", description = "编号", required = true, example = "1024")
    @PreAuthorize("@ss.hasPermission('bio:animals:query')")
    public CommonResult<BioAnimalsRespVO> getAnimals(@RequestParam("id") Long id) {
        BioAnimalsDO animals = bioAnimalsService.getAnimals(id);
        return success(BioAnimalsConvert.INSTANCE.convert(animals));
    }

    @GetMapping("/list")
    @Operation(summary = "获得动物信息列表")
    @Parameter(name = "ids", description = "编号列表", required = true, example = "1024,2048")
    @PreAuthorize("@ss.hasPermission('bio:animals:query')")
    public CommonResult<List<BioAnimalsRespVO>> getAnimalsList(@RequestParam("ids") Collection<Long> ids) {
        List<BioAnimalsDO> list = bioAnimalsService.getAnimalsList(ids);
        return success(BioAnimalsConvert.INSTANCE.convertList(list));
    }

    @GetMapping("/page")
    @Operation(summary = "获得动物信息分页")
    @PreAuthorize("@ss.hasPermission('bio:animals:query')")
    public CommonResult<PageResult<BioAnimalsRespVO>> getAnimalsPage(@Valid BioAnimalsPageReqVO pageVO) {
        PageResult<BioAnimalsDO> pageResult = bioAnimalsService.getAnimalsPage(pageVO);
        return success(BioAnimalsConvert.INSTANCE.convertPage(pageResult));
    }

    @GetMapping("/facets")
    @Operation(summary = "获得动物名录分类及完整数量")
    @PreAuthorize("@ss.hasPermission('bio:animals:query')")
    public CommonResult<List<SpeciesCatalogFacetVO>> getAnimalsFacets(@Valid BioAnimalsPageReqVO req) {
        return success(bioAnimalsService.getAnimalsFacets(req));
    }

    @GetMapping("/export-excel")
    @Operation(summary = "导出动物信息 Excel")
    @PreAuthorize("@ss.hasPermission('bio:animals:export')")
    public void exportAnimalsExcel(@Valid BioAnimalsExportReqVO exportReqVO,
            HttpServletResponse response) throws IOException {
        List<BioAnimalsDO> list = bioAnimalsService.getAnimalsList(exportReqVO);
        // 导出 Excel
        List<BioAnimalsRespVO> datas = BioAnimalsConvert.INSTANCE.convertList(list);
        cn.iocoder.yudao.framework.excel.core.util.ExcelUtils.write(response, "动物信息.xls", "数据", BioAnimalsRespVO.class,
                datas);
    }

    @GetMapping("/download-animals-data")
    @Operation(summary = "导出动物信息 Excel（包含分类层级信息）")
    @PreAuthorize("@ss.hasPermission('bio:animals:export')")
    public void downloadAnimalsData(@Valid BioAnimalsExportReqVO exportReqVO,
            HttpServletResponse response) throws IOException {
        // 获取数据
        List<BioAnimalsDO> list = bioAnimalsService.getAnimalsExportList(exportReqVO);

        // 导出 Excel - 使用专门的导出VO，只包含15个字段
        ExcelUtils.write(response, "动物信息.xls", "数据", BioAnimalsExportVO.class,
                BioAnimalsConvert.INSTANCE.convertExportList(list));
    }

    @PutMapping("/update-display")
    @Operation(summary = "更新动物显示状态")
    @PreAuthorize("@ss.hasPermission('bio:animals:update')")
    public CommonResult<Boolean> updateAnimalsDisplayStatus(@RequestParam("id") Long id,
            @RequestParam("displayed") Boolean displayed) {
        bioAnimalsService.updateAnimalsDisplayStatus(id, displayed);
        return success(true);
    }

    @PostMapping("/import")
    @Operation(summary = "导入动物数据")
    @PreAuthorize("@ss.hasPermission('bio:animals:import')")
    public CommonResult<SpeciesImportResultVO> importAnimals(@RequestParam("file") MultipartFile file)
            throws Exception {
        // 1. 创建Excel解析器
        ExcelUtils.checkExcelIsValid(file);

        // 2. 解析Excel表格，读取数据
        List<Map<String, Object>> dataList = ExcelUtils.parseTempExcel(file.getInputStream(), 0, 1);
        if (dataList.isEmpty()) {
            SpeciesImportResultVO emptyResult = new SpeciesImportResultVO();
            return success(emptyResult);
        }

        // 3. 将解析的数据批量导入，返回详细结果
        SpeciesImportResultVO result = bioAnimalsService.importAnimals(dataList);
        return success(result);
    }

    @GetMapping("/get-import-template")
    @Operation(summary = "下载动物数据导入模板")
    @PreAuthorize("@ss.hasPermission('bio:animals:import')")
    public void getImportTemplate(HttpServletResponse response) throws IOException {
        try {
            // 设置响应头
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setCharacterEncoding("utf-8");
            // 防止中文乱码
            String fileName = java.net.URLEncoder.encode("动物信息导入模板", "UTF-8").replaceAll("\\+", "%20");
            response.setHeader("Content-disposition", "attachment;filename*=utf-8''" + fileName + ".xlsx");

            // 创建空模板，只包含列头
            List<BioAnimalsImportVO> dataList = new ArrayList<>();
            // 不添加示例数据，让EasyExcel自动生成空模板

            // 使用EasyExcel导出
            com.alibaba.excel.EasyExcel.write(response.getOutputStream(), BioAnimalsImportVO.class)
                    .sheet("动物数据")
                    .doWrite(dataList);
        } catch (Exception e) {
            log.error("下载动物导入模板失败", e);
            throw new RuntimeException("下载模板失败: " + e.getMessage());
        }
    }

    @PostMapping("/batch-upload-images")
    @Operation(summary = "批量上传动物图片")
    @PreAuthorize("@ss.hasPermission('bio:animals:batch-upload')")
    public CommonResult<BatchImageUploadResultVO> batchUploadImages(@RequestParam("file") MultipartFile file) {
        return success(bioAnimalsService.batchUploadImages(file));
    }

    @PostMapping("/batch-upload-videos")
    @Operation(summary = "批量上传动物视频")
    @PreAuthorize("@ss.hasPermission('bio:animals:batch-upload-video')")
    public CommonResult<BatchImageUploadResultVO> batchUploadVideos(@RequestParam("file") MultipartFile file) {
        return success(bioAnimalsService.batchUploadVideos(file));
    }

    @GetMapping("/unified-search")
    @Operation(summary = "统一搜索", description = "跨物种搜索，支持动物、植物、真菌")
    @Parameter(name = "keyword", description = "搜索关键词", required = true)
    @Parameter(name = "pageSize", description = "每类物种返回数量，默认10")
    @PreAuthorize("@ss.hasPermission('bio:animals:query')")
    public CommonResult<UnifiedSearchResultVO> unifiedSearch(
            @RequestParam("keyword") String keyword,
            @RequestParam(value = "pageSize", required = false, defaultValue = "10") Integer pageSize) {
        return success(unifiedSearchService.search(keyword, pageSize));
    }
}
