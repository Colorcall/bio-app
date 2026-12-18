package cn.iocoder.yudao.module.plant.controller.admin.monitor;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.ArrayList;
import java.util.List;
import java.util.Arrays;
import java.util.Collections;
import cn.iocoder.yudao.module.plant.controller.admin.monitor.vo.*;
import java.time.LocalDateTime;
import java.math.BigDecimal;
import cn.iocoder.yudao.module.plant.convert.monitor.PlantMonitorRecordConvert;
import cn.iocoder.yudao.module.plant.dal.dataobject.monitor.PlantMonitorRecordDO;
import cn.iocoder.yudao.module.plant.service.monitor.PlantMonitorRecordService;
import cn.iocoder.yudao.module.plant.service.site.PlantMonitorSiteService;
import cn.iocoder.yudao.module.plant.service.quadrat.PlantQuadratService;
import cn.iocoder.yudao.module.plant.dal.dataobject.site.PlantMonitorSiteDO;
import cn.iocoder.yudao.module.plant.dal.dataobject.quadrat.PlantQuadratDO;
// 旧的三层物种表Mapper已废弃，数据现存储在monitor_data JSON字段中
// import cn.iocoder.yudao.module.plant.dal.mysql.species.PlantMonitorSpeciesTreeMapper;
// import cn.iocoder.yudao.module.plant.dal.mysql.species.PlantMonitorSpeciesShrubMapper;
// import cn.iocoder.yudao.module.plant.dal.mysql.species.PlantMonitorSpeciesHerbMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import cn.iocoder.yudao.framework.excel.core.util.ExcelUtils;
import com.alibaba.excel.EasyExcel;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import javax.validation.Valid;
import org.springframework.web.bind.annotation.RestController;
import java.io.IOException;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;
import lombok.extern.slf4j.Slf4j;

@Tag(name = "管理后台 - 植物监测记录")
@Slf4j
@RestController
@RequestMapping("/plant/monitor-record")
public class PlantMonitorRecordController {

    @Resource
    private PlantMonitorRecordService monitorRecordService;
    @Resource
    private PlantMonitorSiteService siteService;
    @Resource
    private PlantQuadratService quadratService;
    // @Resource
    // private PlantMonitorSpeciesTreeMapper speciesTreeMapper;
    // @Resource
    // private PlantMonitorSpeciesShrubMapper speciesShrubMapper;
    // @Resource
    // private PlantMonitorSpeciesHerbMapper speciesHerbMapper;

    @PostMapping("/create")
    @Operation(summary = "创建植物监测记录")
    // @OperateLog(type = OperateTypeEnum.CREATE)
    @PreAuthorize("@ss.hasPermission('plant:monitor-record:create')")
    public CommonResult<Long> createMonitorRecord(@Valid @RequestBody PlantMonitorRecordCreateReqVO createReqVO) {
        return success(monitorRecordService.createMonitorRecord(createReqVO));
    }

    @PutMapping("/update")
    @Operation(summary = "更新植物监测记录")
    @PreAuthorize("@ss.hasPermission('plant:monitor-record:update')")
    public CommonResult<Boolean> updateMonitorRecord(@Valid @RequestBody PlantMonitorRecordUpdateReqVO updateReqVO) {
        monitorRecordService.updateMonitorRecord(updateReqVO);
        return success(true);
    }

    @PostMapping("/fix-unbound-sites")
    @Operation(summary = "治理历史数据：修复未绑定样地(siteId为空)的监测记录")
    @PreAuthorize("@ss.hasPermission('plant:monitor-record:update')")
    public CommonResult<PlantMonitorRecordFixUnboundSiteRespVO> fixUnboundSites(
            @Valid @RequestBody PlantMonitorRecordFixUnboundSiteReqVO reqVO) {
        return success(monitorRecordService.fixUnboundRecordSites(reqVO));
    }

    @DeleteMapping("/delete")
    @Operation(summary = "删除植物监测记录")
    @Parameter(name = "id", description = "编号", required = true)
    @PreAuthorize("@ss.hasPermission('plant:monitor-record:delete')")
    public CommonResult<Boolean> deleteMonitorRecord(@RequestParam("id") Long id) {
        monitorRecordService.deleteMonitorRecord(id);
        return success(true);
    }

    @GetMapping("/get")
    @Operation(summary = "获得植物监测记录")
    @Parameter(name = "id", description = "编号", required = true, example = "1024")
    @PreAuthorize("@ss.hasPermission('plant:monitor-record:query')")
    public CommonResult<PlantMonitorRecordRespVO> getMonitorRecord(@RequestParam("id") Long id) {
        PlantMonitorRecordDO monitorRecord = monitorRecordService.getMonitorRecord(id);
        // 解析 monitorData JSON，补齐展示字段
        return success(PlantMonitorRecordConvert.INSTANCE.convertWithMonitorData(monitorRecord, true));
    }

    @GetMapping("/list")
    @Operation(summary = "获得植物监测记录列表")
    @Parameter(name = "ids", description = "编号列表", required = true, example = "1024,2048")
    @PreAuthorize("@ss.hasPermission('plant:monitor-record:query')")
    public CommonResult<List<PlantMonitorRecordRespVO>> getMonitorRecordList(
            @RequestParam("ids") Collection<Long> ids) {
        List<PlantMonitorRecordDO> list = monitorRecordService.getMonitorRecordList(ids);
        return success(PlantMonitorRecordConvert.INSTANCE.convertListWithMonitorData(list, true));
    }

    @GetMapping("/detail")
    @Operation(summary = "获取监测记录详情（含 speciesData）")
    @Parameter(name = "id", description = "编号", required = true, example = "1024")
    @PreAuthorize("@ss.hasPermission('plant:monitor-record:query')")
    public CommonResult<PlantMonitorRecordDetailRespVO> getMonitorRecordDetail(@RequestParam("id") Long id) {
        PlantMonitorRecordDetailRespVO detail = monitorRecordService.getMonitorRecordDetail(id);
        return success(detail);
    }

    // 方案B：任务相关接口已移除

    @GetMapping("/list-by-type")
    @Operation(summary = "获得指定监测类型的监测记录列表")
    @Parameter(name = "type", description = "监测类型", required = true, example = "1")
    @PreAuthorize("@ss.hasPermission('plant:monitor-record:query')")
    public CommonResult<List<PlantMonitorRecordRespVO>> getMonitorRecordListByType(@RequestParam("type") Integer type) {
        List<PlantMonitorRecordDO> list = monitorRecordService.getMonitorRecordListByType(type);
        return success(PlantMonitorRecordConvert.INSTANCE.convertList(list));
    }

    @GetMapping("/page")
    @Operation(summary = "获得植物监测记录分页")
    @PreAuthorize("@ss.hasPermission('plant:monitor-record:query')")
    public CommonResult<PageResult<PlantMonitorRecordRespVO>> getMonitorRecordPage(
            @Valid PlantMonitorRecordPageReqVO pageVO) {
        PageResult<PlantMonitorRecordRespVO> result = monitorRecordService.getMonitorRecordPageWithStats(pageVO);
        return success(result);
    }

    @GetMapping("/export-excel")
    @Operation(summary = "导出植物监测记录 Excel")
    @PreAuthorize("@ss.hasPermission('plant:monitor-record:export')")
    // Operation log annotation removed due to missing dependency
    public void exportMonitorRecordExcel(@Valid PlantMonitorRecordExportReqVO exportReqVO,
            HttpServletResponse response) throws IOException {
        List<PlantMonitorRecordDO> list = monitorRecordService.getMonitorRecordList(exportReqVO);
        // 导出 Excel
        List<PlantMonitorRecordExcelVO> datas = PlantMonitorRecordConvert.INSTANCE.convertList02(list);
        ExcelUtils.write(response, "植物监测记录.xls", "数据", PlantMonitorRecordExcelVO.class, datas);
    }

    @GetMapping("/tree")
    @Operation(summary = "获取植物监测记录树结构")
    @Parameter(name = "type", description = "监测类型", required = true, example = "1")
    @PreAuthorize("@ss.hasPermission('plant:monitor-record:query')")
    public CommonResult<List<PlantMonitorRecordTreeVO>> getMonitorRecordTree(@RequestParam("type") Integer type) {
        List<PlantMonitorRecordTreeVO> tree = monitorRecordService.getMonitorRecordTree(type);
        return success(tree);
    }

    @GetMapping("/download-template")
    @Operation(summary = "下载植物监测记录导入模板")
    @Parameter(name = "type", description = "监测类型：1-乔木层，2-灌木层，3-草本层", required = true, example = "1")
    @Parameter(name = "siteId", description = "样地ID，用于预填充样地信息", example = "1")
    @PreAuthorize("@ss.hasPermission('plant:monitor-record:query')")
    public void downloadTemplate(@RequestParam("type") Integer type,
            @RequestParam(value = "siteId", required = false) Long siteId,
            HttpServletResponse response) throws IOException {
        // 确保返回 Excel 文件的 Content-Type
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        // 使用"导入 VO"生成模板，确保列头与实际导入解析字段完全一致
        // 如果有 siteId，则预填充样地信息
        switch (type) {
            case 1: // 乔木层
                List<PlantMonitorRecordTreeImportVO> treeData = siteId != null
                        ? createTreeTemplateDataWithSite(siteId)
                        : createTreeTemplateData();
                ExcelUtils.write(response, "乔木层_监测记录导入模板.xlsx", "数据",
                        PlantMonitorRecordTreeImportVO.class, treeData);
                break;
            case 2: // 灌木层
                List<PlantMonitorRecordShrubImportVO> shrubData = siteId != null
                        ? createShrubTemplateDataWithSite(siteId)
                        : createShrubTemplateData();
                ExcelUtils.write(response, "灌木层_监测记录导入模板.xlsx", "数据",
                        PlantMonitorRecordShrubImportVO.class, shrubData);
                break;
            case 3: // 草本层
                List<PlantMonitorRecordHerbImportVO> herbData = siteId != null
                        ? createHerbTemplateDataWithSite(siteId)
                        : createHerbTemplateData();
                ExcelUtils.write(response, "草本层_监测记录导入模板.xlsx", "数据",
                        PlantMonitorRecordHerbImportVO.class, herbData);
                break;
            default:
                throw new IllegalArgumentException("不支持的监测类型: " + type);
        }
    }

    // 创建乔木层模板数据
    private List<PlantMonitorRecordTreeImportVO> createTreeTemplateData() {
        PlantMonitorRecordTreeImportVO sample = new PlantMonitorRecordTreeImportVO();
        // 填充通用与乔木层特有示例数据（字段名与类型与 VO 对齐）
        fillSampleData(sample);
        fillTreeSpecificData(sample);
        return Arrays.asList(sample);
    }

    // 创建灌木层模板数据
    private List<PlantMonitorRecordShrubImportVO> createShrubTemplateData() {
        PlantMonitorRecordShrubImportVO sample = new PlantMonitorRecordShrubImportVO();
        // 填充通用与灌木层特有示例数据（字段名与类型与 VO 对齐）
        fillSampleData(sample);
        fillShrubSpecificData(sample);
        return Arrays.asList(sample);
    }

    // 创建草本层模板数据
    private List<PlantMonitorRecordHerbImportVO> createHerbTemplateData() {
        PlantMonitorRecordHerbImportVO sample = new PlantMonitorRecordHerbImportVO();
        // 填充通用与草本层特有示例数据（字段名与类型与 VO 对齐）
        fillSampleData(sample);
        fillHerbSpecificData(sample);
        return Arrays.asList(sample);
    }

    // 为EasyExcel创建表头
    private List<List<String>> createExcelHeaders(List<String> headers) {
        List<List<String>> head = new ArrayList<>();
        for (String header : headers) {
            head.add(Arrays.asList(header));
        }
        return head;
    }

    // 保留旧的模板创建方法以兼容现有功能
    private List<?> createTemplateData(Class<?> templateClass) {
        try {
            System.out.println("=== 调试信息: createTemplateData 开始 ===");
            System.out.println("模板类: " + templateClass.getName());

            // 创建示例数据对象
            Object sampleObj = templateClass.getDeclaredConstructor().newInstance();
            System.out.println("成功创建示例对象: " + sampleObj.getClass().getName());

            // 如果是乔木层，填充示例数据
            if (templateClass == PlantMonitorRecordTreeImportVO.class) {
                System.out.println("处理乔木层模板");
                PlantMonitorRecordTreeImportVO treeVO = (PlantMonitorRecordTreeImportVO) sampleObj;
                fillSampleData(treeVO);
                fillTreeSpecificData(treeVO);
                List<PlantMonitorRecordTreeImportVO> result = Arrays.asList(treeVO);
                System.out.println("乔木层模板数据创建完成，包含 " + result.size() + " 条记录");
                return result;
            }
            // 如果是灌木层，填充示例数据
            else if (templateClass == PlantMonitorRecordShrubImportVO.class) {
                System.out.println("处理灌木层模板");
                PlantMonitorRecordShrubImportVO shrubVO = (PlantMonitorRecordShrubImportVO) sampleObj;
                fillSampleData(shrubVO);
                fillShrubSpecificData(shrubVO);
                List<PlantMonitorRecordShrubImportVO> result = Arrays.asList(shrubVO);
                System.out.println("灌木层模板数据创建完成，包含 " + result.size() + " 条记录");
                return result;
            }
            // 如果是草本层，填充示例数据
            else if (templateClass == PlantMonitorRecordHerbImportVO.class) {
                System.out.println("处理草本层模板");
                PlantMonitorRecordHerbImportVO herbVO = (PlantMonitorRecordHerbImportVO) sampleObj;
                fillSampleData(herbVO);
                fillHerbSpecificData(herbVO);
                List<PlantMonitorRecordHerbImportVO> result = Arrays.asList(herbVO);
                System.out.println("草本层模板数据创建完成，包含 " + result.size() + " 条记录");
                return result;
            }

            System.out.println("使用默认处理");
            return Arrays.asList(sampleObj);
        } catch (Exception e) {
            System.err.println("=== 错误信息: createTemplateData 异常 ===");
            e.printStackTrace();
            return Collections.emptyList();
        }
    }

    private void fillSampleData(PlantMonitorRecordImportVO baseVO) {
        baseVO.setLocation("示例地点");
        baseVO.setSampleCode("YD001");
        baseVO.setQuadratCode("YD001-01");
        baseVO.setQuadratSize("20×20");
        baseVO.setPlotArea("400m²");
        baseVO.setLongitude(new BigDecimal("116.407400"));
        baseVO.setLatitude(new BigDecimal("39.904200"));
        baseVO.setAltitude(new BigDecimal("50.0"));
        baseVO.setSurveyDate(LocalDateTime.now());
        baseVO.setSurveyPerson("示例调查员");
        baseVO.setWeather("晴天");
        baseVO.setRemark("示例备注");
    }

    private void fillTreeSpecificData(PlantMonitorRecordTreeImportVO treeVO) {
        treeVO.setPlantChineseName("榆树");
        treeVO.setPlantLatinName("Ulmus pumila");
        treeVO.setCount(3);
        treeVO.setDbh(new BigDecimal("15.2"));
        treeVO.setHeight(new BigDecimal("8.5"));
        treeVO.setBranchHeight(new BigDecimal("2.1"));
        treeVO.setCrownLength(new BigDecimal("4.2"));
        treeVO.setCrownWidth(new BigDecimal("3.8"));
        treeVO.setPhenology("叶期");
        treeVO.setSpeciesRemark("示例物种备注");
    }

    private void fillShrubSpecificData(PlantMonitorRecordShrubImportVO shrubVO) {
        shrubVO.setPlantChineseName("迎春花");
        shrubVO.setPlantLatinName("Jasminum nudiflorum");
        shrubVO.setClusterCount(10);
        shrubVO.setMaxBaseDiameter(new BigDecimal("8.5"));
        shrubVO.setAvgBaseDiameter(new BigDecimal("6.2"));
        shrubVO.setCoverage(new BigDecimal("25.5"));
        shrubVO.setMaxHeight(new BigDecimal("3.2"));
        shrubVO.setAvgHeight(new BigDecimal("2.8"));
        shrubVO.setPhenology("开花期");
    }

    private void fillHerbSpecificData(PlantMonitorRecordHerbImportVO herbVO) {
        herbVO.setPlantChineseName("狗尾草");
        herbVO.setPlantLatinName("Setaria viridis");
        herbVO.setDensity(120);
        herbVO.setCoverage(new BigDecimal("15.3"));
        herbVO.setAbundance(3);
        herbVO.setMaxHeight(new BigDecimal("25.0"));
        herbVO.setAvgHeight(new BigDecimal("20.0"));
        herbVO.setPhenology("抽穗期");
    }

    // ========== 带样地信息的模板数据创建方法 ==========

    private List<PlantMonitorRecordTreeImportVO> createTreeTemplateDataWithSite(Long siteId) {
        PlantMonitorSiteDO site = siteService.getSite(siteId);
        PlantMonitorRecordTreeImportVO sample = new PlantMonitorRecordTreeImportVO();
        fillSiteDataToTemplate(sample, site);
        fillTreeSpecificData(sample);
        return Arrays.asList(sample);
    }

    private List<PlantMonitorRecordShrubImportVO> createShrubTemplateDataWithSite(Long siteId) {
        PlantMonitorSiteDO site = siteService.getSite(siteId);
        PlantMonitorRecordShrubImportVO sample = new PlantMonitorRecordShrubImportVO();
        fillSiteDataToTemplate(sample, site);
        fillShrubSpecificData(sample);
        return Arrays.asList(sample);
    }

    private List<PlantMonitorRecordHerbImportVO> createHerbTemplateDataWithSite(Long siteId) {
        PlantMonitorSiteDO site = siteService.getSite(siteId);
        PlantMonitorRecordHerbImportVO sample = new PlantMonitorRecordHerbImportVO();
        fillSiteDataToTemplate(sample, site);
        fillHerbSpecificData(sample);
        return Arrays.asList(sample);
    }

    private void fillSiteDataToTemplate(PlantMonitorRecordImportVO baseVO, PlantMonitorSiteDO site) {
        if (site == null) {
            return;
        }
        baseVO.setLocation(site.getPlaceName());
        baseVO.setSampleCode(site.getPlaceCode());
        // 样地面积可以从样方信息推断或留空让用户填写
        baseVO.setPlotArea("");
        // 样方信息留空，让用户在导入时填写
        baseVO.setQuadratCode("");
        baseVO.setQuadratSize("");
        // 地理信息从样地获取
        if (site.getLongitude() != null) {
            baseVO.setLongitude(BigDecimal.valueOf(site.getLongitude()));
        }
        if (site.getLatitude() != null) {
            baseVO.setLatitude(BigDecimal.valueOf(site.getLatitude()));
        }
        if (site.getAltitude() != null) {
            baseVO.setAltitude(BigDecimal.valueOf(site.getAltitude()));
        }
        baseVO.setSurveyDate(LocalDateTime.now());
        baseVO.setSurveyPerson("");
        baseVO.setWeather("");
        baseVO.setRemark("");
    }

    @PostMapping("/batch-import")
    @Operation(summary = "批量导入植物监测记录")
    @PreAuthorize("@ss.hasPermission('plant:monitor-record:import')")
    public CommonResult<Boolean> batchImportMonitorRecord(@RequestBody List<PlantMonitorRecordImportVO> importVOList) {
        monitorRecordService.batchImportMonitorRecords(importVOList);
        return success(true);
    }

    @PostMapping("/import-excel")
    @Operation(summary = "通过Excel导入植物监测记录")
    @Parameter(name = "type", description = "监测类型：1-乔木层，2-灌木层，3-草本层", required = true, example = "3")
    @PreAuthorize("@ss.hasPermission('plant:monitor-record:import')")
    public CommonResult<PlantMonitorRecordImportResultVO> importMonitorRecordExcel(
            @RequestParam("file") MultipartFile file,
            @RequestParam("type") Integer type) throws IOException {
        if (type == null) {
            throw new IllegalArgumentException("导入必须指定监测类型");
        }
        List<PlantMonitorRecordImportVO> baseList = new ArrayList<>();
        String filename = file.getOriginalFilename();
        boolean isCsv = filename != null && filename.toLowerCase().endsWith(".csv");
        if (isCsv) {
            // CSV 解析：三种类型均支持
            switch (type) {
                case 1: {
                    List<PlantMonitorRecordTreeImportVO> list = parseTreeCsv(file);
                    baseList.addAll(list);
                    break;
                }
                case 2: {
                    List<PlantMonitorRecordShrubImportVO> list = parseShrubCsv(file);
                    baseList.addAll(list);
                    break;
                }
                case 3: {
                    List<PlantMonitorRecordHerbImportVO> list = parseHerbCsv(file);
                    baseList.addAll(list);
                    break;
                }
                default:
                    throw new IllegalArgumentException("不支持的监测类型: " + type);
            }
        } else {
            switch (type) {
                case 1: {
                    // Excel 乔木层：使用自定义解析，避免注解映射失败或数值转换异常
                    List<PlantMonitorRecordTreeImportVO> list = parseTreeExcel(file);
                    baseList.addAll(list);
                    break;
                }
                case 2: {
                    // Excel 灌木层：使用自定义解析，避免注解映射失败导致基础字段为 null
                    List<PlantMonitorRecordShrubImportVO> list = parseShrubExcel(file);
                    baseList.addAll(list);
                    break;
                }
                case 3: {
                    // Excel 草本层：使用自定义解析，避免注解映射失败导致所有字段为 null
                    List<PlantMonitorRecordHerbImportVO> list = parseHerbExcel(file);
                    baseList.addAll(list);
                    break;
                }
                default:
                    throw new IllegalArgumentException("不支持的监测类型: " + type);
            }
        }
        // 执行批量导入，获取监测记录与物种维度的统计
        cn.iocoder.yudao.module.plant.controller.admin.monitor.vo.PlantMonitorRecordImportStatsVO serviceStats = monitorRecordService
                .batchImportMonitorRecords(baseList);

        // 统计样地、样方和物种数量（基于原始行）
        PlantMonitorRecordImportStatsVO stats = new PlantMonitorRecordImportStatsVO();
        if (serviceStats != null) {
            stats.setNewRecordCount(serviceStats.getNewRecordCount());
            stats.setReusedRecordCount(serviceStats.getReusedRecordCount());
            stats.setNewSpeciesCount(serviceStats.getNewSpeciesCount());
            stats.setDuplicateSpeciesCount(serviceStats.getDuplicateSpeciesCount());
        }
        if (baseList != null && !baseList.isEmpty()) {
            java.util.Set<String> siteKeys = new java.util.HashSet<>();
            java.util.Set<String> quadratKeys = new java.util.HashSet<>();
            int speciesCount = 0;

            for (PlantMonitorRecordImportVO vo : baseList) {
                if (vo == null) {
                    continue;
                }
                String location = vo.getLocation() == null ? "" : vo.getLocation().trim();
                String sampleCode = vo.getSampleCode() == null ? "" : vo.getSampleCode().trim();
                String quadratCode = vo.getQuadratCode() == null ? "" : vo.getQuadratCode().trim();

                // 样地：按 地点名称 + 样地编号 组合去重
                if (!location.isEmpty() || !sampleCode.isEmpty()) {
                    String siteKey = location + "|" + sampleCode;
                    siteKeys.add(siteKey);
                }

                // 样方：按 地点名称 + 样地编号 + 样方编号 组合去重
                if (!quadratCode.isEmpty()) {
                    String quadratKey = location + "|" + sampleCode + "|" + quadratCode;
                    quadratKeys.add(quadratKey);
                }

                // 每一行代表一个物种记录
                speciesCount++;
            }

            stats.setSiteCount(siteKeys.size());
            stats.setQuadratCount(quadratKeys.size());
            stats.setSpeciesCount(speciesCount);
        } else {
            stats.setSiteCount(0);
            stats.setQuadratCount(0);
            stats.setSpeciesCount(0);
        }

        System.out.println("[import][stats] siteCount=" + stats.getSiteCount()
                + ", quadratCount=" + stats.getQuadratCount()
                + ", speciesCount=" + stats.getSpeciesCount()
                + ", newRecordCount=" + stats.getNewRecordCount()
                + ", reusedRecordCount=" + stats.getReusedRecordCount()
                + ", newSpeciesCount=" + stats.getNewSpeciesCount()
                + ", duplicateSpeciesCount=" + stats.getDuplicateSpeciesCount());

        PlantMonitorRecordImportResultVO result = new PlantMonitorRecordImportResultVO();
        result.setStats(stats);

        int newRecordCount = stats.getNewRecordCount() == null ? 0 : stats.getNewRecordCount();
        int reusedRecordCount = stats.getReusedRecordCount() == null ? 0 : stats.getReusedRecordCount();
        int newSpeciesCount = stats.getNewSpeciesCount() == null ? 0 : stats.getNewSpeciesCount();
        int duplicateSpeciesCount = stats.getDuplicateSpeciesCount() == null ? 0 : stats.getDuplicateSpeciesCount();

        java.util.List<String> warnings = new java.util.ArrayList<>();
        // 1) 数字化总结
        warnings.add(String.format("本次导入：新建监测记录 %d 条，复用已有记录 %d 条；新增物种数据 %d 条，因重复被跳过 %d 条。",
                newRecordCount, reusedRecordCount, newSpeciesCount, duplicateSpeciesCount));
        // 2) 规则说明
        warnings.add("说明：系统会按地点/样地编号/样方编号/调查日期/调查人员/类型自动复用已存在的监测记录；同一条记录下相同物种会自动去重，只追加新的物种条目，不会重复创建数据。");

        result.setWarnings(warnings);
        return success(result);
    }

    /**
     * 解析草本层 CSV 模板为 VO 列表（最终列头）
     * 列头顺序：地点名称,样地编号,样方编号,样方长×宽,经度,纬度,海拔,天气,调查日期,调查人员,记录备注,中文名,拉丁名,密度,盖度,多度,最大高度,平均高度,物候期,物种备注
     */
    private List<PlantMonitorRecordHerbImportVO> parseHerbCsv(MultipartFile file) throws IOException {
        java.util.List<PlantMonitorRecordHerbImportVO> list = new java.util.ArrayList<>();
        try (java.io.BufferedReader br = new java.io.BufferedReader(
                new java.io.InputStreamReader(file.getInputStream(), java.nio.charset.StandardCharsets.UTF_8))) {
            String line;
            boolean headerSkipped = false;
            while ((line = br.readLine()) != null) {
                if (!headerSkipped) {
                    // 去除可能存在的 BOM
                    if (line.length() > 0 && line.charAt(0) == '\uFEFF') {
                        line = line.substring(1);
                    }
                    headerSkipped = true;
                    // 如果首行是表头，则跳过
                    if (line.contains("地点名称") && line.contains("样地编号")) {
                        continue;
                    }
                }
                if (line.trim().isEmpty())
                    continue;
                String[] cols = line.split(",");
                if (cols.length < 21) {
                    // 列数不足，跳过或抛错
                    continue;
                }
                PlantMonitorRecordHerbImportVO vo = new PlantMonitorRecordHerbImportVO();
                vo.setLocation(cols[0].trim());
                vo.setSampleCode(cols[1].trim());
                vo.setPlotArea(emptyToNull(cols[2]));
                vo.setQuadratCode(emptyToNull(cols[3]));
                vo.setQuadratSize(emptyToNull(cols[4]));
                vo.setLongitude(safeBigDecimal(cols[5]));
                vo.setLatitude(safeBigDecimal(cols[6]));
                vo.setAltitude(safeBigDecimal(cols[7]));
                vo.setWeather(emptyToNull(cols[8]));
                vo.setSurveyDate(parseDateTime(cols[9]));
                vo.setSurveyPerson(emptyToNull(cols[10]));
                vo.setRemark(emptyToNull(cols[11])); // 记录备注
                vo.setPlantChineseName(emptyToNull(cols[12]));
                vo.setPlantLatinName(emptyToNull(cols[13]));
                vo.setDensity(safeInteger(cols[14]));
                vo.setCoverage(safeBigDecimal(cols[15]));
                vo.setAbundance(safeInteger(cols[16]));
                vo.setMaxHeight(safeBigDecimal(cols[17]));
                vo.setAvgHeight(safeBigDecimal(cols[18]));
                vo.setPhenology(emptyToNull(cols[19]));
                vo.setSpeciesRemark(emptyToNull(cols[20]));
                list.add(vo);
            }
        }
        return list;
    }

    /**
     * 解析草本层 Excel 模板为 VO 列表（与导出模板列顺序保持一致）
     * 列头顺序：地点名称,样地编号,样方编号,样方长×宽,经度,纬度,海拔,天气,调查日期,调查人员,记录备注,中文名,拉丁名,密度,盖度,多度,最大高度,平均高度,物候期,物种备注
     */
    private List<PlantMonitorRecordHerbImportVO> parseHerbExcel(MultipartFile file) throws IOException {
        java.util.List<PlantMonitorRecordHerbImportVO> list = new java.util.ArrayList<>();
        // 使用 EasyExcel 直接读取原始行数据，不绑定头类，返回每行一个 Map<Integer, Object>
        java.util.List<java.util.Map<Integer, Object>> rows = EasyExcel.read(file.getInputStream())
                .autoCloseStream(false)
                .sheet(0)
                .doReadSync();
        if (rows == null || rows.isEmpty()) {
            return list;
        }
        int startRow = 0;
        java.util.Map<Integer, Object> first = rows.get(0);
        if (first != null && !first.isEmpty()) {
            String c0 = first.get(0) != null ? first.get(0).toString() : "";
            String c1 = first.get(1) != null ? first.get(1).toString() : "";
            // 如果首行是表头，则跳过
            if (c0.contains("地点名称") && c1.contains("样地编号")) {
                startRow = 1;
            }
        }
        for (int i = startRow; i < rows.size(); i++) {
            java.util.Map<Integer, Object> row = rows.get(i);
            if (row == null || row.isEmpty()) {
                continue;
            }
            // 判断整行是否全空
            boolean allBlank = true;
            for (Object cell : row.values()) {
                if (cell != null && cell.toString().trim().length() > 0) {
                    allBlank = false;
                    break;
                }
            }
            if (allBlank) {
                continue;
            }
            // 按列索引 0..20 依次取值（与 VO @ExcelProperty 顺序一致）
            java.util.List<Object> cols = new java.util.ArrayList<>(21);
            for (int colIdx = 0; colIdx <= 20; colIdx++) {
                cols.add(row.get(colIdx));
            }

            PlantMonitorRecordHerbImportVO vo = new PlantMonitorRecordHerbImportVO();
            vo.setLocation(emptyToNull(objToString(cols.get(0))));
            vo.setSampleCode(emptyToNull(objToString(cols.get(1))));
            vo.setPlotArea(emptyToNull(objToString(cols.get(2))));
            vo.setQuadratCode(emptyToNull(objToString(cols.get(3))));
            vo.setQuadratSize(emptyToNull(objToString(cols.get(4))));
            vo.setLongitude(safeBigDecimal(objToString(cols.get(5))));
            vo.setLatitude(safeBigDecimal(objToString(cols.get(6))));
            vo.setAltitude(safeBigDecimal(objToString(cols.get(7))));
            vo.setWeather(emptyToNull(objToString(cols.get(8))));
            // 调查日期：支持字符串、LocalDateTime、LocalDate、java.util.Date 等多种类型
            vo.setSurveyDate(parseDateTime(cols.get(9)));
            vo.setSurveyPerson(emptyToNull(objToString(cols.get(10))));
            vo.setRemark(emptyToNull(objToString(cols.get(11))));

            vo.setPlantChineseName(emptyToNull(objToString(cols.get(12))));
            vo.setPlantLatinName(emptyToNull(objToString(cols.get(13))));
            vo.setDensity(safeInteger(objToString(cols.get(14))));
            vo.setCoverage(safeBigDecimal(objToString(cols.get(15))));
            vo.setAbundance(safeInteger(objToString(cols.get(16))));
            vo.setMaxHeight(safeBigDecimal(objToString(cols.get(17))));
            vo.setAvgHeight(safeBigDecimal(objToString(cols.get(18))));
            vo.setPhenology(emptyToNull(objToString(cols.get(19))));
            vo.setSpeciesRemark(emptyToNull(objToString(cols.get(20))));
            list.add(vo);
        }
        return list;
    }

    /**
     * 解析乔木层 Excel 模板为 VO 列表（与导出模板列顺序保持一致）
     * 列头顺序：地点名称,样地编号,样方编号,样方长×宽,经度,纬度,海拔,天气,调查日期,调查人员,记录备注,中文名,拉丁名,株数,胸径(cm),高度(m),枝下高(m),冠幅长(cm),冠幅宽(cm),物候期,物种备注
     */
    private List<PlantMonitorRecordTreeImportVO> parseTreeExcel(MultipartFile file) throws IOException {
        java.util.List<PlantMonitorRecordTreeImportVO> list = new java.util.ArrayList<>();
        java.util.List<java.util.Map<Integer, Object>> rows = EasyExcel.read(file.getInputStream())
                .autoCloseStream(false)
                .sheet(0)
                .doReadSync();
        if (rows == null || rows.isEmpty()) {
            return list;
        }
        int startRow = 0;
        java.util.Map<Integer, Object> first = rows.get(0);
        if (first != null && !first.isEmpty()) {
            String c0 = first.get(0) != null ? first.get(0).toString() : "";
            String c1 = first.get(1) != null ? first.get(1).toString() : "";
            if (c0.contains("地点名称") && c1.contains("样地编号")) {
                startRow = 1;
            }
        }
        for (int i = startRow; i < rows.size(); i++) {
            java.util.Map<Integer, Object> row = rows.get(i);
            if (row == null || row.isEmpty()) {
                continue;
            }
            boolean allBlank = true;
            for (Object cell : row.values()) {
                if (cell != null && cell.toString().trim().length() > 0) {
                    allBlank = false;
                    break;
                }
            }
            if (allBlank) {
                continue;
            }

            // 按当前模板列顺序 0..21 依次取值（与 VO @ExcelProperty 顺序一致）
            // 0 地点名称
            // 1 样地编号
            // 2 样地面积
            // 3 样方编号
            // 4 样方长×宽
            // 5 经度
            // 6 纬度
            // 7 海拔
            // 8 天气
            // 9 调查日期
            // 10 调查人员
            // 11 记录备注
            // 12 中文名
            // 13 拉丁名
            // 14 株数
            // 15 胸径(cm)
            // 16 高度(m)
            // 17 枝下高(m)
            // 18 冠幅长(cm)
            // 19 冠幅宽(cm)
            // 20 物候期
            // 21 物种备注
            java.util.List<Object> cols = new java.util.ArrayList<>(22);
            for (int colIdx = 0; colIdx <= 21; colIdx++) {
                cols.add(row.get(colIdx));
            }

            PlantMonitorRecordTreeImportVO vo = new PlantMonitorRecordTreeImportVO();
            vo.setLocation(emptyToNull(objToString(cols.get(0))));
            vo.setSampleCode(emptyToNull(objToString(cols.get(1))));
            vo.setPlotArea(emptyToNull(objToString(cols.get(2))));
            vo.setQuadratCode(emptyToNull(objToString(cols.get(3))));
            vo.setQuadratSize(emptyToNull(objToString(cols.get(4))));
            vo.setLongitude(safeBigDecimal(objToString(cols.get(5))));
            vo.setLatitude(safeBigDecimal(objToString(cols.get(6))));
            vo.setAltitude(safeBigDecimal(objToString(cols.get(7))));
            vo.setWeather(emptyToNull(objToString(cols.get(8))));
            // 调查日期：直接传入原始单元格对象，由 parseDateTime 统一兼容多种类型
            vo.setSurveyDate(parseDateTime(cols.get(9)));
            vo.setSurveyPerson(emptyToNull(objToString(cols.get(10))));
            vo.setRemark(emptyToNull(objToString(cols.get(11))));

            vo.setPlantChineseName(emptyToNull(objToString(cols.get(12))));
            vo.setPlantLatinName(emptyToNull(objToString(cols.get(13))));
            vo.setCount(safeInteger(objToString(cols.get(14))));
            vo.setDbh(safeBigDecimal(objToString(cols.get(15))));
            vo.setHeight(safeBigDecimal(objToString(cols.get(16))));
            vo.setBranchHeight(safeBigDecimal(objToString(cols.get(17))));
            vo.setCrownLength(safeBigDecimal(objToString(cols.get(18))));
            vo.setCrownWidth(safeBigDecimal(objToString(cols.get(19))));
            vo.setPhenology(emptyToNull(objToString(cols.get(20))));
            vo.setSpeciesRemark(emptyToNull(objToString(cols.get(21))));

            list.add(vo);
        }
        return list;
    }

    /**
     * 解析灌木层 Excel 模板为 VO 列表（与导出模板列顺序保持一致）
     * 列头顺序：地点名称,样地编号,样方编号,样方长×宽,经度,纬度,海拔,天气,调查日期,调查人员,记录备注,中文名,拉丁名,株丛数,最大基径,平均基径,盖度,最大高度,平均高度,物候期,物种备注
     */
    private List<PlantMonitorRecordShrubImportVO> parseShrubExcel(MultipartFile file) throws IOException {
        java.util.List<PlantMonitorRecordShrubImportVO> list = new java.util.ArrayList<>();
        java.util.List<java.util.Map<Integer, Object>> rows = EasyExcel.read(file.getInputStream())
                .autoCloseStream(false)
                .sheet(0)
                .doReadSync();
        if (rows == null || rows.isEmpty()) {
            return list;
        }
        int startRow = 0;
        java.util.Map<Integer, Object> first = rows.get(0);
        if (first != null && !first.isEmpty()) {
            String c0 = first.get(0) != null ? first.get(0).toString() : "";
            String c1 = first.get(1) != null ? first.get(1).toString() : "";
            if (c0.contains("地点名称") && c1.contains("样地编号")) {
                startRow = 1;
            }
        }
        for (int i = startRow; i < rows.size(); i++) {
            java.util.Map<Integer, Object> row = rows.get(i);
            if (row == null || row.isEmpty()) {
                continue;
            }
            boolean allBlank = true;
            for (Object cell : row.values()) {
                if (cell != null && cell.toString().trim().length() > 0) {
                    allBlank = false;
                    break;
                }
            }
            if (allBlank) {
                continue;
            }

            // 按列索引 0..21 依次取值（与 VO @ExcelProperty 顺序一致）
            java.util.List<Object> cols = new java.util.ArrayList<>(22);
            for (int colIdx = 0; colIdx <= 21; colIdx++) {
                cols.add(row.get(colIdx));
            }

            PlantMonitorRecordShrubImportVO vo = new PlantMonitorRecordShrubImportVO();
            vo.setLocation(emptyToNull(objToString(cols.get(0))));
            vo.setSampleCode(emptyToNull(objToString(cols.get(1))));
            vo.setPlotArea(emptyToNull(objToString(cols.get(2))));
            vo.setQuadratCode(emptyToNull(objToString(cols.get(3))));
            vo.setQuadratSize(emptyToNull(objToString(cols.get(4))));
            vo.setLongitude(safeBigDecimal(objToString(cols.get(5))));
            vo.setLatitude(safeBigDecimal(objToString(cols.get(6))));
            vo.setAltitude(safeBigDecimal(objToString(cols.get(7))));
            vo.setWeather(emptyToNull(objToString(cols.get(8))));
            // 调查日期：直接传入原始单元格对象，由 parseDateTime 统一兼容多种类型
            vo.setSurveyDate(parseDateTime(cols.get(9)));
            vo.setSurveyPerson(emptyToNull(objToString(cols.get(10))));
            vo.setRemark(emptyToNull(objToString(cols.get(11))));

            vo.setPlantChineseName(emptyToNull(objToString(cols.get(12))));
            vo.setPlantLatinName(emptyToNull(objToString(cols.get(13))));
            vo.setClusterCount(safeInteger(objToString(cols.get(14))));
            vo.setMaxBaseDiameter(safeBigDecimal(objToString(cols.get(15))));
            vo.setAvgBaseDiameter(safeBigDecimal(objToString(cols.get(16))));
            vo.setCoverage(safeBigDecimal(objToString(cols.get(17))));
            vo.setMaxHeight(safeBigDecimal(objToString(cols.get(18))));
            vo.setAvgHeight(safeBigDecimal(objToString(cols.get(19))));
            vo.setPhenology(emptyToNull(objToString(cols.get(20))));
            vo.setSpeciesRemark(emptyToNull(objToString(cols.get(21))));

            list.add(vo);
        }
        return list;
    }

    /**
     * 解析乔木层 CSV 模板为 VO 列表（最终列头）
     * 列头顺序：地点名称,样地编号,样方编号,样方长×宽,经度,纬度,海拔,天气,调查日期,调查人员,记录备注,中文名,拉丁名,株数,胸径(cm),高度(m),枝下高(m),冠幅长(cm),冠幅宽(cm),物候期,物种备注
     */
    private List<PlantMonitorRecordTreeImportVO> parseTreeCsv(MultipartFile file) throws IOException {
        java.util.List<PlantMonitorRecordTreeImportVO> list = new java.util.ArrayList<>();
        try (java.io.BufferedReader br = new java.io.BufferedReader(
                new java.io.InputStreamReader(file.getInputStream(), java.nio.charset.StandardCharsets.UTF_8))) {
            String line;
            boolean headerSkipped = false;
            while ((line = br.readLine()) != null) {
                if (!headerSkipped) {
                    if (line.length() > 0 && line.charAt(0) == '\uFEFF') {
                        line = line.substring(1);
                    }
                    headerSkipped = true;
                    if (line.contains("地点名称") && line.contains("样地编号")) {
                        continue;
                    }
                }
                if (line.trim().isEmpty())
                    continue;
                String[] cols = line.split(",");
                if (cols.length < 22) { // 0..21 共22列
                    continue;
                }
                PlantMonitorRecordTreeImportVO vo = new PlantMonitorRecordTreeImportVO();
                vo.setLocation(cols[0].trim());
                vo.setSampleCode(cols[1].trim());
                vo.setPlotArea(emptyToNull(cols[2]));
                vo.setQuadratCode(emptyToNull(cols[3]));
                vo.setQuadratSize(emptyToNull(cols[4]));
                vo.setLongitude(safeBigDecimal(cols[5]));
                vo.setLatitude(safeBigDecimal(cols[6]));
                vo.setAltitude(safeBigDecimal(cols[7]));
                vo.setWeather(emptyToNull(cols[8]));
                vo.setSurveyDate(parseDateTime(cols[9]));
                vo.setSurveyPerson(emptyToNull(cols[10]));
                vo.setRemark(emptyToNull(cols[11])); // 记录备注
                vo.setPlantChineseName(emptyToNull(cols[12]));
                vo.setPlantLatinName(emptyToNull(cols[13]));
                vo.setCount(safeInteger(cols[14]));
                vo.setDbh(safeBigDecimal(cols[15]));
                vo.setHeight(safeBigDecimal(cols[16]));
                vo.setBranchHeight(safeBigDecimal(cols[17]));
                vo.setCrownLength(safeBigDecimal(cols[18]));
                vo.setCrownWidth(safeBigDecimal(cols[19]));
                vo.setPhenology(emptyToNull(cols[20]));
                vo.setSpeciesRemark(emptyToNull(cols[21]));
                list.add(vo);
            }
        }
        return list;
    }

    /**
     * 解析灌木层 CSV 模板为 VO 列表（最终列头）
     * 列头顺序：地点名称,样地编号,样方编号,样方长×宽,经度,纬度,海拔,天气,调查日期,调查人员,记录备注,中文名,拉丁名,株丛数,最大基径,平均基径,盖度,最大高度,平均高度,物候期,物种备注
     */
    private List<PlantMonitorRecordShrubImportVO> parseShrubCsv(MultipartFile file) throws IOException {
        java.util.List<PlantMonitorRecordShrubImportVO> list = new java.util.ArrayList<>();
        try (java.io.BufferedReader br = new java.io.BufferedReader(
                new java.io.InputStreamReader(file.getInputStream(), java.nio.charset.StandardCharsets.UTF_8))) {
            String line;
            boolean headerSkipped = false;
            while ((line = br.readLine()) != null) {
                if (!headerSkipped) {
                    if (line.length() > 0 && line.charAt(0) == '\uFEFF') {
                        line = line.substring(1);
                    }
                    headerSkipped = true;
                    if (line.contains("地点名称") && line.contains("样地编号")) {
                        continue;
                    }
                }
                if (line.trim().isEmpty())
                    continue;
                String[] cols = line.split(",");
                if (cols.length < 22) {
                    continue;
                }
                PlantMonitorRecordShrubImportVO vo = new PlantMonitorRecordShrubImportVO();
                vo.setLocation(cols[0].trim());
                vo.setSampleCode(cols[1].trim());
                vo.setPlotArea(emptyToNull(cols[2]));
                vo.setQuadratCode(emptyToNull(cols[3]));
                vo.setQuadratSize(emptyToNull(cols[4]));
                vo.setLongitude(safeBigDecimal(cols[5]));
                vo.setLatitude(safeBigDecimal(cols[6]));
                vo.setAltitude(safeBigDecimal(cols[7]));
                vo.setWeather(emptyToNull(cols[8]));
                vo.setSurveyDate(parseDateTime(cols[9]));
                vo.setSurveyPerson(emptyToNull(cols[10]));
                vo.setRemark(emptyToNull(cols[11])); // 记录备注
                vo.setPlantChineseName(emptyToNull(cols[12]));
                vo.setPlantLatinName(emptyToNull(cols[13]));
                vo.setClusterCount(safeInteger(cols[14]));
                vo.setMaxBaseDiameter(safeBigDecimal(cols[15]));
                vo.setAvgBaseDiameter(safeBigDecimal(cols[16]));
                vo.setCoverage(safeBigDecimal(cols[17]));
                vo.setMaxHeight(safeBigDecimal(cols[18]));
                vo.setAvgHeight(safeBigDecimal(cols[19]));
                vo.setPhenology(emptyToNull(cols[20]));
                vo.setSpeciesRemark(emptyToNull(cols[21]));
                list.add(vo);
            }
        }
        return list;
    }

    private java.math.BigDecimal safeBigDecimal(String s) {
        if (s == null)
            return null;
        String t = s.trim();
        if (t.isEmpty())
            return null;
        try {
            return new java.math.BigDecimal(t);
        } catch (Exception ignore) {
            return null;
        }
    }

    private Integer safeInteger(String s) {
        if (s == null)
            return null;
        String t = s.trim();
        if (t.isEmpty())
            return null;
        try {
            return Integer.valueOf(t);
        } catch (Exception ignore) {
            return null;
        }
    }

    private String emptyToNull(String s) {
        if (s == null)
            return null;
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }

    /** 将单元格对象安全转换为字符串 */
    private String objToString(Object obj) {
        if (obj == null) {
            return null;
        }
        return obj.toString();
    }

    /**
     * 解析 Excel 中的日期单元格，兼容多种类型与字符串格式
     */
    private java.time.LocalDateTime parseDateTime(Object cell) {
        if (cell == null) {
            return null;
        }

        // 1) 直接处理常见日期类型
        if (cell instanceof java.time.LocalDateTime) {
            return (java.time.LocalDateTime) cell;
        }
        if (cell instanceof java.time.LocalDate) {
            return ((java.time.LocalDate) cell).atStartOfDay();
        }
        if (cell instanceof java.util.Date) {
            java.util.Date d = (java.util.Date) cell;
            return java.time.LocalDateTime.ofInstant(d.toInstant(), java.time.ZoneId.systemDefault());
        }

        // 2) 其余情况按字符串解析
        String s = cell.toString();
        if (s == null) {
            return null;
        }
        String t = s.trim();
        if (t.isEmpty()) {
            return null;
        }

        // 标准化常见分隔符，兼容 "2025/12/30"、"2025-12-30 0:00" 等
        t = t.replace('年', '-').replace("月", "-").replace("日", "");
        t = t.replace('/', '-');

        // 2.1 依次尝试常见格式
        String[] patterns = new String[] {
                "yyyy-MM-dd HH:mm:ss",
                "yyyy-MM-dd HH:mm",
                "yyyy-MM-dd"
        };
        for (String pattern : patterns) {
            try {
                java.time.format.DateTimeFormatter fmt = java.time.format.DateTimeFormatter.ofPattern(pattern);
                if ("yyyy-MM-dd".equals(pattern)) {
                    java.time.LocalDate d = java.time.LocalDate.parse(t, fmt);
                    return d.atStartOfDay();
                } else {
                    return java.time.LocalDateTime.parse(t, fmt);
                }
            } catch (Exception ignore) {
                // try next pattern
            }
        }

        // 2.2 尝试 ISO-8601 格式，如 2025-11-26T10:00:00
        try {
            return java.time.LocalDateTime.parse(t);
        } catch (Exception ignore3) {
            return null;
        }
    }

    @GetMapping("/export-by-type")
    @Operation(summary = "按类型导出植物监测记录")
    @Parameter(name = "type", description = "监测类型", required = true, example = "1")
    @PreAuthorize("@ss.hasPermission('plant:monitor-record:export')")
    public void exportMonitorRecordByType(@RequestParam("type") Integer type,
            @Valid PlantMonitorRecordExportReqVO exportReqVO,
            HttpServletResponse response) throws IOException {
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        exportReqVO.setType(type);
        List<PlantMonitorRecordDO> list = monitorRecordService.getMonitorRecordList(exportReqVO);

        String fileName;
        switch (type) {
            case 1:
                fileName = "乔木层_监测记录导出.xlsx";
                break;
            case 2:
                fileName = "灌木层_监测记录导出.xlsx";
                break;
            case 3:
                fileName = "草本层_监测记录导出.xlsx";
                break;
            default:
                fileName = "植物监测记录导出.xlsx";
        }

        log.info("[export-by-type] type={}, ids={}, count={}, selectedFields={}, monitorUser={}, monitorTime={}",
                type, exportReqVO.getIds(), list.size(), exportReqVO.getSelectedFields(), exportReqVO.getMonitorUser(), exportReqVO.getMonitorTime());
        List<List<String>> head = monitorRecordService.buildDynamicExportHead(type, exportReqVO.getSelectedFields());
        List<List<Object>> rows = monitorRecordService.buildDynamicExportRows(list, type, exportReqVO.getSelectedFields());
        log.info("[export-by-type] head={}, rowCount={}", head, rows == null ? 0 : rows.size());

        EasyExcel.write(response.getOutputStream())
                .autoCloseStream(false)
                .head(head)
                .sheet("数据")
                .doWrite(rows);
    }

    @GetMapping("/export-by-sites")
    @Operation(summary = "按样地批量导出植物监测记录")
    @PreAuthorize("@ss.hasPermission('plant:monitor-record:export')")
    public void exportMonitorRecordBySites(@Valid PlantMonitorRecordExportReqVO exportReqVO,
            HttpServletResponse response) throws IOException {
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        Map<Integer, List<PlantMonitorRecordDO>> grouped = new LinkedHashMap<>(monitorRecordService.groupMonitorRecordsForExport(exportReqVO));

        if (grouped.isEmpty()) {
            EasyExcel.write(response.getOutputStream())
                    .autoCloseStream(false)
                    .head(Collections.singletonList(Collections.singletonList("提示")))
                    .sheet("导出说明")
                    .doWrite(Collections.singletonList(Collections.singletonList("当前条件下暂无可导出的监测记录")));
            return;
        }

        com.alibaba.excel.ExcelWriter excelWriter = EasyExcel.write(response.getOutputStream())
                .autoCloseStream(false)
                .build();
        try {
            int sheetNo = 0;
            for (Map.Entry<Integer, List<PlantMonitorRecordDO>> entry : grouped.entrySet()) {
                Integer type = entry.getKey();
                List<PlantMonitorRecordDO> records = entry.getValue();
                if (type == null || records == null || records.isEmpty()) {
                    continue;
                }
                List<List<String>> head = monitorRecordService.buildDynamicExportHead(type, exportReqVO.getSelectedFields());
                List<List<Object>> rows = monitorRecordService.buildDynamicExportRows(records, type, exportReqVO.getSelectedFields());
                String sheetName;
                switch (type) {
                    case 1:
                        sheetName = "乔木层记录";
                        break;
                    case 2:
                        sheetName = "灌木层记录";
                        break;
                    case 3:
                        sheetName = "草本层记录";
                        break;
                    default:
                        sheetName = "监测记录" + type;
                        break;
                }
                com.alibaba.excel.write.metadata.WriteSheet writeSheet = EasyExcel.writerSheet(sheetNo++, sheetName)
                        .head(head)
                        .build();
                excelWriter.write(rows, writeSheet);
            }
        } finally {
            excelWriter.finish();
        }
    }

}
