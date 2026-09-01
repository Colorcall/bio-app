package cn.iocoder.yudao.module.bio.controller.admin.classification;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.excel.core.util.ExcelUtils;

import cn.iocoder.yudao.module.bio.controller.admin.classification.vo.*;
import cn.iocoder.yudao.module.bio.convert.classification.BioClassificationConvert;
import cn.iocoder.yudao.module.bio.dal.dataobject.classification.BioClassificationDO;
import cn.iocoder.yudao.module.bio.service.classification.BioClassificationService;
import cn.iocoder.yudao.module.bio.service.admin.classification.BioClassificationImportService;
import com.alibaba.excel.EasyExcel;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import lombok.extern.slf4j.Slf4j;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import javax.validation.Valid;
import java.io.IOException;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;


@Tag(name = "管理后台 - 生物分类信息")
@RestController
@RequestMapping("/bio/classification") // 使用模块前缀路径，与前端API调用一致
@Validated
@Slf4j
public class BioClassificationController {

    public BioClassificationController() {
        log.info("BioClassificationController 已初始化，路径映射: /bio/classification - 使用模块前缀路径");
    }

    @Resource
    private BioClassificationService classificationService;
    
    @Resource
    private BioClassificationImportService classificationImportService;

    @PostMapping("/create")
    @Operation(summary = "创建生物分类信息")
    @PreAuthorize("@ss.hasPermission('bio:classification:create')")
    public CommonResult<Long> createClassification(@Valid @RequestBody BioClassificationCreateReqVO createReqVO) {
        return success(classificationService.createClassification(createReqVO));
    }

    @PutMapping("/update")
    @Operation(summary = "更新生物分类信息")
    @PreAuthorize("@ss.hasPermission('bio:classification:update')")
    public CommonResult<Boolean> updateClassification(@Valid @RequestBody BioClassificationUpdateReqVO updateReqVO) {
        classificationService.updateClassification(updateReqVO);
        return success(true);
    }

    @DeleteMapping("/delete")
    @Operation(summary = "删除生物分类信息")
    @Parameter(name = "id", description = "编号", required = true)
    @PreAuthorize("@ss.hasPermission('bio:classification:delete')")
    public CommonResult<Boolean> deleteClassification(@RequestParam("id") Long id) {
        classificationService.deleteClassification(id);
        return success(true);
    }

    @GetMapping("/get")
    @Operation(summary = "获得生物分类信息")
    @Parameter(name = "id", description = "编号", required = true, example = "1024")
    @PreAuthorize("@ss.hasPermission('bio:classification:query')")
    public CommonResult<BioClassificationRespVO> getClassification(@RequestParam("id") Long id) {
        BioClassificationDO classification = classificationService.getClassification(id);
        return success(BioClassificationConvert.INSTANCE.convert(classification));
    }

    @GetMapping("/list")
    @Operation(summary = "获得生物分类信息列表")
    @Parameter(name = "ids", description = "编号列表", required = true, example = "1024,2048")
    @PreAuthorize("@ss.hasPermission('bio:classification:query')")
    public CommonResult<List<BioClassificationRespVO>> getClassificationList(@RequestParam("ids") List<Long> ids) {
        List<BioClassificationDO> list = classificationService.getClassificationList(ids);
        return success(BioClassificationConvert.INSTANCE.convertList(list));
    }

    @GetMapping("/page")
    @Operation(summary = "获得生物分类信息分页")
    @PreAuthorize("@ss.hasPermission('bio:classification:query')")
    public CommonResult<PageResult<BioClassificationRespVO>> getClassificationPage(@Valid BioClassificationPageReqVO pageVO) {
        PageResult<BioClassificationDO> pageResult = classificationService.getClassificationPage(pageVO);
        return success(BioClassificationConvert.INSTANCE.convertPage(pageResult));
    }

    @GetMapping("/list-by-parent")
    @Operation(summary = "根据父ID获取子分类列表")
    @Parameter(name = "parentId", description = "父分类ID", required = true, example = "0")
    @PreAuthorize("@ss.hasPermission('bio:classification:query')")
    public CommonResult<List<BioClassificationRespVO>> getChildClassifications(@RequestParam(value = "parentId", defaultValue = "0") Long parentId) {
        List<BioClassificationDO> list = classificationService.getChildClassifications(parentId);
        return success(BioClassificationConvert.INSTANCE.convertList(list));
    }
    
    @GetMapping("/list-all-by-type")
    @Operation(summary = "获取指定类型的所有分类")
    @Parameter(name = "type", description = "分类类型", example = "植物")
    @PreAuthorize("@ss.hasPermission('bio:classification:query')")
    public CommonResult<List<BioClassificationRespVO>> getAllClassificationsByType(@RequestParam(value = "type", required = false) String type) {
        List<BioClassificationDO> list = classificationService.getClassificationsByType(type);
        return success(BioClassificationConvert.INSTANCE.convertList(list));
    }

    @GetMapping("/export-excel")
    @Operation(summary = "导出生物分类信息 Excel")
    @PreAuthorize("@ss.hasPermission('bio:classification:export')")
    public void exportClassificationExcel(@Valid BioClassificationPageReqVO exportReqVO,
                                        HttpServletResponse response) throws IOException {
        // 使用专用的导出方法获取分类数据
        List<BioClassificationDO> list = classificationService.getClassificationListForExport(exportReqVO);
        
        // 导出 Excel
        List<BioClassificationRespVO> datas = BioClassificationConvert.INSTANCE.convertList(list);
        ExcelUtils.write(response, "生物分类信息.xlsx", "数据", BioClassificationRespVO.class, datas);
    }

    @GetMapping("/get-import-template")
    @Operation(summary = "获得导入生物分类信息模板")
    @PreAuthorize("@ss.hasPermission('bio:classification:import')")
    public void getImportTemplate(HttpServletResponse response) throws IOException {
        // 手动创建导出 demo
        List<BioClassificationRespVO> list = Collections.singletonList(
                new BioClassificationRespVO().setId(1L).setName("示例分类")
                        .setParentId(0L).setType("植物").setSort(0).setStatus(0)
                        .setPhylum("被子植物门").setClazz("单子叶植物纲").setOrderName("兰目")
                        .setFamily("兰科").setGenus("石斛属").setLatin("Dendrobium"));
        // 导出模板
        ExcelUtils.write(response, "生物分类信息导入模板.xlsx", "数据", BioClassificationRespVO.class, list);
    }
    
    @GetMapping("/tree")
    @Operation(summary = "获取生物分类树结构")
    @Parameter(name = "type", description = "分类类型，可为空", example = "植物")
    @PreAuthorize("@ss.hasPermission('bio:classification:query')")
    public CommonResult<List<BioClassificationTreeVO>> getClassificationTree(
            @RequestParam(value = "type", required = false) String type) {
        log.info("=== getClassificationTree API called with type: {} ===", type);
        try {
            List<BioClassificationTreeVO> tree = classificationService.getClassificationTree(type);
            log.info("=== getClassificationTree API success, returning {} nodes ===", tree != null ? tree.size() : 0);
            return success(tree);
        } catch (Exception e) {
            log.error("=== getClassificationTree API failed ===", e);
            throw e;
        }
    }
    
    @PostMapping("/import")
    @Operation(summary = "导入生物分类")
    @PreAuthorize("@ss.hasPermission('bio:classification:import')")
    public CommonResult<Boolean> importClassification(@RequestParam("file") MultipartFile file) throws IOException {
        log.info("开始导入生物分类数据，文件名: {}", file.getOriginalFilename());
        try {
            // 调用服务层处理导入，实现合并逻辑
            classificationImportService.importClassificationData(file);
            log.info("生物分类数据导入成功");
            return success(true);
        } catch (Exception e) {
            log.error("生物分类数据导入失败", e);
            throw new RuntimeException("导入失败: " + e.getMessage(), e);
        }
    }
    
    @PostMapping("/import-catalog")
    @Operation(summary = "批量导入名录Excel文件")
    @PreAuthorize("@ss.hasPermission('bio:classification:import')")
    public CommonResult<Boolean> importCatalogData(@RequestParam("file") MultipartFile file) throws IOException {
        classificationImportService.importClassificationData(file);
        return success(true);
    }
    
    @PostMapping("/clear-data")
    @Operation(summary = "清空分类信息数据")
    @PreAuthorize("@ss.hasPermission('bio:classification:delete')")
    public CommonResult<Boolean> clearClassificationData() {
        classificationImportService.clearClassificationData();
        return success(true);
    }

    @GetMapping("/list-by-level")
    @Operation(summary = "获取指定级别的分类列表（用于筛选）")
    @Parameter(name = "level", description = "分类级别（phylum/class/order/family/genus）", required = true)
    @Parameter(name = "type", description = "分类类型（植物/动物/真菌）", required = false)
    public CommonResult<List<BioClassificationRespVO>> getClassificationsByLevel(
            @RequestParam("level") String level,
            @RequestParam(value = "type", required = false) String type) {
        List<BioClassificationDO> list = classificationService.getClassificationsByLevel(level, type);
        return success(BioClassificationConvert.INSTANCE.convertList(list));
    }

    @GetMapping("/list-by-parent-name")
    @Operation(summary = "根据父级名称获取子级分类列表（用于级联筛选）")
    @Parameter(name = "parentLevel", description = "父级级别（phylum/class/family）", required = true)
    @Parameter(name = "parentName", description = "父级名称", required = true)
    @Parameter(name = "type", description = "分类类型", required = false)
    public CommonResult<List<BioClassificationRespVO>> getChildClassificationsByParentName(
            @RequestParam("parentLevel") String parentLevel,
            @RequestParam("parentName") String parentName,
            @RequestParam(value = "type", required = false) String type) {
        List<BioClassificationDO> list = classificationService.getChildClassificationsByParentName(parentLevel, parentName, type);
        return success(BioClassificationConvert.INSTANCE.convertList(list));
    }
}
