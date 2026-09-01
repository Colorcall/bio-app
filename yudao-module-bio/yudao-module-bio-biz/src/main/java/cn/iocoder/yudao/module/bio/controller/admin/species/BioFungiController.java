package cn.iocoder.yudao.module.bio.controller.admin.species;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.bio.controller.admin.species.vo.*;
import cn.iocoder.yudao.module.bio.convert.species.BioFungiConvert;
import cn.iocoder.yudao.module.bio.dal.dataobject.species.BioFungiDO;
import cn.iocoder.yudao.module.bio.service.species.BioFungiService;
import cn.iocoder.yudao.module.bio.util.ExcelUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import javax.validation.Valid;
import java.io.IOException;
import java.util.*;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@Tag(name = "管理后台 - 真菌名录")
@RestController
@RequestMapping("/bio/species/fungi")
@Validated
@Slf4j
public class BioFungiController {

    @Autowired
    private BioFungiService bioFungiService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    public BioFungiController() {
        log.info("BioFungiController initialized");
    }

    @GetMapping("/debug")
    @Operation(summary = "调试真菌名录API")
    public CommonResult<Map<String, Object>> debug() {
        Map<String, Object> result = new HashMap<>();
        try {
            // 检查bio_fungi表结构
            List<Map<String, Object>> columns = jdbcTemplate.queryForList("SHOW COLUMNS FROM bio_fungi");
            result.put("bio_fungi_columns", columns);

            // 基本查询测试
            try {
                List<Map<String, Object>> data = jdbcTemplate
                        .queryForList("SELECT * FROM bio_fungi WHERE deleted = 0 LIMIT 5");
                result.put("bio_fungi_data", data);
            } catch (Exception e) {
                result.put("query_error", e.getMessage());
            }
            return success(result);
        } catch (Exception e) {
            result.put("error", e.getMessage());
            return CommonResult.error(500, "数据库检查失败: " + e.getMessage());
        }
    }

    @PostMapping("/create")
    @Operation(summary = "创建真菌信息")
    @PreAuthorize("@ss.hasPermission('bio:fungi:create')")
    public CommonResult<Long> createFungi(@Valid @RequestBody BioFungiCreateReqVO createReqVO) {
        return success(bioFungiService.createFungi(createReqVO));
    }

    @PutMapping("/update")
    @Operation(summary = "更新真菌信息")
    @PreAuthorize("@ss.hasPermission('bio:fungi:update')")
    public CommonResult<Boolean> updateFungi(@Valid @RequestBody BioFungiUpdateReqVO updateReqVO) {
        bioFungiService.updateFungi(updateReqVO);
        return success(true);
    }

    @DeleteMapping("/delete")
    @Operation(summary = "删除真菌信息")
    @Parameter(name = "id", description = "编号", required = true)
    @PreAuthorize("@ss.hasPermission('bio:fungi:delete')")
    public CommonResult<Boolean> deleteFungi(@RequestParam("id") Long id) {
        bioFungiService.deleteFungi(id);
        return success(true);
    }

    @GetMapping("/get")
    @Operation(summary = "获得真菌信息")
    @Parameter(name = "id", description = "编号", required = true, example = "1024")
    @PreAuthorize("@ss.hasPermission('bio:fungi:query')")
    public CommonResult<BioFungiRespVO> getFungi(@RequestParam("id") Long id) {
        BioFungiDO fungi = bioFungiService.getFungi(id);
        return success(BioFungiConvert.INSTANCE.convert(fungi));
    }

    @GetMapping("/list")
    @Operation(summary = "获得真菌信息列表")
    @Parameter(name = "ids", description = "编号列表", required = true, example = "1024,2048")
    @PreAuthorize("@ss.hasPermission('bio:fungi:query')")
    public CommonResult<List<BioFungiRespVO>> getFungiList(@RequestParam("ids") Collection<Long> ids) {
        List<BioFungiDO> list = bioFungiService.getFungiList(ids);
        return success(BioFungiConvert.INSTANCE.convertList(list));
    }

    @GetMapping("/page")
    @Operation(summary = "获得真菌信息分页")
    @PreAuthorize("@ss.hasPermission('bio:fungi:query')")
    public CommonResult<PageResult<BioFungiRespVO>> getFungiPage(@Valid BioFungiPageReqVO pageVO) {
        PageResult<BioFungiDO> pageResult = bioFungiService.getFungiPage(pageVO);
        return success(BioFungiConvert.INSTANCE.convertPage(pageResult));
    }

    @GetMapping("/export-excel")
    @Operation(summary = "导出真菌信息 Excel")
    @PreAuthorize("@ss.hasPermission('bio:fungi:export')")
    public void exportFungiExcel(@Valid BioFungiExportReqVO exportReqVO,
            HttpServletResponse response) throws IOException {
        List<BioFungiDO> list = bioFungiService.getFungiList(exportReqVO);
        List<BioFungiRespVO> datas = BioFungiConvert.INSTANCE.convertList(list);
        cn.iocoder.yudao.framework.excel.core.util.ExcelUtils.write(response, "真菌信息.xls", "数据", BioFungiRespVO.class,
                datas);
    }

    @GetMapping("/download-fungi-data")
    @Operation(summary = "导出真菌信息 Excel（包含分类层级信息）")
    // @PreAuthorize("@ss.hasPermission('bio:fungi:export')")
    public void downloadFungiData(@Valid BioFungiExportReqVO exportReqVO,
            HttpServletResponse response) throws IOException {
        List<BioFungiDO> list = bioFungiService.getFungiExportList(exportReqVO);
        ExcelUtils.write(response, "真菌信息.xls", "数据", BioFungiExportVO.class,
                BioFungiConvert.INSTANCE.convertExportList(list));
    }

    @PutMapping("/update-display")
    @Operation(summary = "更新真菌显示状态")
    @PreAuthorize("@ss.hasPermission('bio:fungi:update')")
    public CommonResult<Boolean> updateFungiDisplayStatus(@RequestParam("id") Long id,
            @RequestParam("displayed") Boolean displayed) {
        bioFungiService.updateFungiDisplayStatus(id, displayed);
        return success(true);
    }

    @PostMapping("/import")
    @Operation(summary = "导入真菌数据")
    @PreAuthorize("@ss.hasPermission('bio:fungi:import')")
    public CommonResult<SpeciesImportResultVO> importFungi(@RequestParam("file") MultipartFile file) throws Exception {
        ExcelUtils.checkExcelIsValid(file);
        List<Map<String, Object>> dataList = ExcelUtils.parseTempExcel(file.getInputStream(), 0, 1);
        if (dataList.isEmpty()) {
            SpeciesImportResultVO emptyResult = new SpeciesImportResultVO();
            return success(emptyResult);
        }
        SpeciesImportResultVO result = bioFungiService.importFungi(dataList);
        return success(result);
    }

    @GetMapping("/get-import-template")
    @Operation(summary = "下载真菌数据导入模板")
    @PreAuthorize("@ss.hasPermission('bio:fungi:import')")
    public void getImportTemplate(HttpServletResponse response) throws IOException {
        try {
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setCharacterEncoding("utf-8");
            String fileName = java.net.URLEncoder.encode("真菌信息导入模板", "UTF-8").replaceAll("\\+", "%20");
            response.setHeader("Content-disposition", "attachment;filename*=utf-8''" + fileName + ".xlsx");
            List<BioFungiImportVO> dataList = new ArrayList<>();
            com.alibaba.excel.EasyExcel.write(response.getOutputStream(), BioFungiImportVO.class)
                    .sheet("真菌数据").doWrite(dataList);
        } catch (Exception e) {
            log.error("生成真菌导入模板失败", e);
            throw new RuntimeException("生成导入模板失败", e);
        }
    }

    @PostMapping("/batch-upload-images")
    @Operation(summary = "批量上传真菌图片")
    @PreAuthorize("@ss.hasPermission('bio:fungi:batch-upload')")
    public CommonResult<BatchImageUploadResultVO> batchUploadImages(@RequestParam("file") MultipartFile file) {
        return success(bioFungiService.batchUploadImages(file));
    }
}
