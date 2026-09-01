package cn.iocoder.yudao.module.animal.controller.admin.mammalmonitor;

import org.springframework.web.bind.annotation.*;
import javax.annotation.Resource;
import org.springframework.validation.annotation.Validated;
import org.springframework.security.access.prepost.PreAuthorize;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Operation;
import javax.validation.Valid;
import javax.servlet.http.HttpServletResponse;
import java.util.*;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.ExcelWriter;
import lombok.NoArgsConstructor;
import lombok.Data;
import lombok.AllArgsConstructor;
import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.context.AnalysisContext;
import com.alibaba.excel.event.AnalysisEventListener;
import com.alibaba.excel.write.metadata.WriteSheet;
import com.alibaba.excel.write.style.column.LongestMatchColumnWidthStyleStrategy;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.framework.common.util.http.HttpUtils;
import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

import cn.iocoder.yudao.framework.excel.core.util.ExcelUtils;
import com.alibaba.excel.converters.longconverter.LongStringConverter;
import cn.iocoder.yudao.module.animal.service.mammalmonitor.MammalMonitorService;
import cn.hutool.core.util.StrUtil;
import cn.hutool.core.collection.CollUtil;

import cn.iocoder.yudao.framework.apilog.core.annotation.ApiAccessLog;
import static cn.iocoder.yudao.framework.apilog.core.enums.OperateTypeEnum.*;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.enums.ErrorCodeConstants_mammal.*;

import cn.iocoder.yudao.module.animal.controller.admin.mammalmonitor.vo.*;
import cn.iocoder.yudao.module.animal.dal.dataobject.mammalmonitor.MammalMonitorDO;
import cn.iocoder.yudao.module.animal.dal.dataobject.mammalmonitor.MonitorRecordSpeciesDO;
import cn.iocoder.yudao.module.animal.dal.dataobject.mammalmonitor.MammalCameraTrapDO;
import cn.iocoder.yudao.module.animal.dal.mysql.mammalmonitor.MammalMonitorMapper;
import cn.iocoder.yudao.module.animal.dal.mysql.mammalmonitor.MonitorRecordSpeciesMapper;
import cn.iocoder.yudao.module.animal.dal.mysql.mammalmonitor.MammalCameraTrapMapper;

import org.springframework.web.multipart.MultipartFile;


@Tag(name = "管理后台 - 兽类监测")
@RestController
@RequestMapping("/animal/mammal-monitor")
@Validated
public class MammalMonitorController {

    @Resource
    private MammalMonitorService mammalMonitorService;

    @Resource
    private MammalMonitorMapper mammalMonitorMapper;

    @Resource
    private MonitorRecordSpeciesMapper monitorRecordSpeciesMapper;

    @Resource
    private MammalCameraTrapMapper mammalCameraTrapMapper;

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    private static class ImportTemplateGuideRow {
        @ExcelProperty("说明项")
        private String item;

        @ExcelProperty("说明内容")
        private String content;
    }

    private List<ImportTemplateGuideRow> buildMammalTemplateGuideRows() {
        List<ImportTemplateGuideRow> rows = new ArrayList<>();
        rows.add(new ImportTemplateGuideRow("模板类型", "兽类监测导入模板"));
        rows.add(new ImportTemplateGuideRow("主表归并规则", "记录编号(recordCode)、调查类型、调查日期时间、记录人、调查地点名称、样线编号同时一致时，归并为同一条主记录"));
        rows.add(new ImportTemplateGuideRow("一行数据含义", "每行代表 1 条物种或痕迹明细；主表字段相同的多行会挂到同一条主记录下"));
        rows.add(new ImportTemplateGuideRow("表头要求", "请勿修改第 1 行表头名称、顺序和含义；系统按模板表头识别字段"));
        rows.add(new ImportTemplateGuideRow("日期格式", "调查日期请填写 yyyy-MM-dd、yyyy-MM-dd HH:mm 或 yyyy-MM-dd HH:mm:ss"));
        rows.add(new ImportTemplateGuideRow("观测报告ID命名建议", "本模板中的观测报告ID（主记录编号，如 recordCode）建议统一采用“MAM-模板类型代码-YYYYMMDD-6位流水号”格式，例如 MAM-TR-20260316-000001；同一主记录多行保持一致，不同主记录不得重复。"));
        rows.add(new ImportTemplateGuideRow("下拉选项填写规则", "调查类型、痕迹类型、坡向、坡位、森林年龄等下拉选项字段，必须与系统“新增”页面中的可选项完全一致，不要自定义简写、别名或同义写法。"));
        rows.add(new ImportTemplateGuideRow("关键字段要求", "recordCode 不能为空；调查日期、记录人、调查地点名称、样线编号建议填写完整"));
        rows.add(new ImportTemplateGuideRow("填写建议", "主表公共字段在同组多行中保持一致；不同物种或痕迹明细请分多行填写"));
        rows.add(new ImportTemplateGuideRow("更新导入规则", "勾选更新导入时，匹配到已有主记录会更新主表公共字段，并新增当前行子表明细"));
        rows.add(new ImportTemplateGuideRow("失败处理", "recordCode 为空、日期格式错误或关键字段缺失时，该行会导入失败"));
        return rows;
    }

    @PostMapping("/create")
    @Operation(summary = "创建兽类监测")
    @PreAuthorize("@ss.hasPermission('animal:mammal-monitor:create')")
    public CommonResult<Long> createMammalMonitor(@Valid @RequestBody MammalMonitorSaveReqVO createReqVO) {
        return success(mammalMonitorService.createMammalMonitor(createReqVO));
    }

    @PutMapping("/update")
    @Operation(summary = "更新兽类监测")
    @PreAuthorize("@ss.hasPermission('animal:mammal-monitor:update')")
    public CommonResult<Boolean> updateMammalMonitor(@Valid @RequestBody MammalMonitorSaveReqVO updateReqVO) {
        mammalMonitorService.updateMammalMonitor(updateReqVO);
        return success(true);
    }

    @DeleteMapping("/delete")
    @Operation(summary = "删除兽类监测")
    @Parameter(name = "id", description = "编号", required = true)
    @PreAuthorize("@ss.hasPermission('animal:mammal-monitor:delete')")
    public CommonResult<Boolean> deleteMammalMonitor(@RequestParam("id") Long id) {
        mammalMonitorService.deleteMammalMonitor(id);
        return success(true);
    }

    @GetMapping("/get")
    @Operation(summary = "获得兽类监测")
    @Parameter(name = "id", description = "编号", required = true, example = "1024")
    @PreAuthorize("@ss.hasPermission('animal:mammal-monitor:query')")
    public CommonResult<MammalMonitorRespVO> getMammalMonitor(@RequestParam("id") Long id) {
        MammalMonitorDO mammalMonitor = mammalMonitorService.getMammalMonitor(id);
        return success(BeanUtils.toBean(mammalMonitor, MammalMonitorRespVO.class));
    }

    @GetMapping("/page")
    @Operation(summary = "获得兽类监测分页")
    @PreAuthorize("@ss.hasPermission('animal:mammal-monitor:query')")
    public CommonResult<PageResult<MammalMonitorRespVO>> getMammalMonitorPage(@Valid MammalMonitorPageReqVO pageReqVO) {
        PageResult<MammalMonitorDO> pageResult = mammalMonitorService.getMammalMonitorPage(pageReqVO);
        return success(BeanUtils.toBean(pageResult, MammalMonitorRespVO.class));
    }

    @GetMapping("/export-excel")
    @Operation(summary = "导出兽类监测 Excel（主表）")
    @PreAuthorize("@ss.hasPermission('animal:mammal-monitor:export')")
    @ApiAccessLog(operateType = EXPORT)
    public void exportMammalMonitorExcel(@Valid MammalMonitorPageReqVO pageReqVO,
            @RequestParam(value = "ids", required = false) String ids,
            HttpServletResponse response) throws IOException {
        List<MammalMonitorDO> list = getMammalMonitorListForExport(pageReqVO, ids);
        ExcelUtils.write(response, "兽类监测.xls", "数据", MammalMonitorRespVO.class,
                BeanUtils.toBean(list, MammalMonitorRespVO.class));
    }

    @GetMapping("/export-detail-excel")
    @Operation(summary = "导出兽类监测（主表及子表多 Sheet）Excel")
    @PreAuthorize("@ss.hasPermission('animal:mammal-monitor:export')")
    @ApiAccessLog(operateType = EXPORT)
    public void exportDetailExcel(@Valid MammalMonitorPageReqVO pageReqVO,
            @RequestParam(value = "ids", required = false) String ids,
            HttpServletResponse response) throws IOException {
        List<MammalMonitorDO> list = getMammalMonitorListForExport(pageReqVO, ids);
        if (list.isEmpty()) {
            ExcelUtils.write(response, "兽类监测-主表及子表.xls", "数据", MammalMonitorExportExcelVO.class, Collections.emptyList());
            return;
        }

        List<Long> recordIds = new ArrayList<>();
        Map<Long, MammalMonitorDO> recordMap = new HashMap<>();
        for (MammalMonitorDO r : list) {
            if (r.getId() != null) {
                recordIds.add(r.getId());
                recordMap.put(r.getId(), r);
            }
        }

        // Sheet1: 主表 + 物种明细
        List<MonitorRecordSpeciesDO> speciesList = monitorRecordSpeciesMapper.selectListByRecordIds(recordIds);
        List<MammalMonitorExportExcelVO> sheet1 = new ArrayList<>();
        for (MonitorRecordSpeciesDO s : speciesList) {
            MammalMonitorDO r = recordMap.get(s.getRecordId());
            if (r == null) continue;
            MammalMonitorExportExcelVO vo = new MammalMonitorExportExcelVO();
            vo.setRecordCode(r.getRecordCode());
            vo.setSurveyDate(r.getSurveyDate());
            vo.setNoteTaker(r.getNoteTaker());
            vo.setSurveyLocation(r.getSurveyLocation());
            vo.setSampleLinenumber(r.getSampleLinenumber());
            vo.setLongitudeLatitudeStartingPointSpline(r.getLongitudeLatitudeStartingPointSpline());
            vo.setLongitudeLatitudeSampleLineStop(r.getLongitudeLatitudeSampleLineStop());
            vo.setMonitoringArea(r.getMonitoringArea());
            vo.setHabitat(r.getHabitat());
            vo.setWeather(r.getWeather());
            vo.setNotes(r.getNotes());
            vo.setCreateTime(r.getCreateTime());
            vo.setSpeciesName(s.getSpeciesName());
            vo.setAnimalId(s.getAnimalId());
            vo.setIndividualCount(s.getIndividualCount());
            vo.setTraceCount(s.getTraceCount());
            vo.setCoordinateElevationStartPointSpline(s.getCoordinateElevationStartPointSpline());
            vo.setCoordinateElevationEndPointSpline(s.getCoordinateElevationEndPointSpline());
            vo.setLengthAlongSample(s.getLengthAlongSample());
            vo.setTraceType(s.getTraceType());
            vo.setSlope(s.getSlope());
            vo.setSlopeOrientation(s.getSlopeOrientation());
            vo.setSlopePosition(s.getSlopePosition());
            vo.setDominantTreeSpecies(s.getDominantTreeSpecies());
            vo.setForestAge(s.getForestAge());
            vo.setPerspective(s.getPerspective());
            vo.setRemarks(s.getRemarks());
            sheet1.add(vo);
        }

        // Sheet2: 主表 + 红外相机记录
        // 红外相机记录作为简单数据导出

        String filename = "兽类监测-主表及子表.xls";
        ExcelWriter writer = EasyExcel.write(response.getOutputStream())
                .autoCloseStream(false)
                .inMemory(true)
                .registerWriteHandler(new LongestMatchColumnWidthStyleStrategy())
                .registerConverter(new LongStringConverter())
                .build();
        try {
            WriteSheet speciesSheet = EasyExcel.writerSheet(0, "主表+物种明细")
                    .head(MammalMonitorExportExcelVO.class)
                    .build();
            writer.write(sheet1, speciesSheet);
        } finally {
            writer.finish();
        }
        response.addHeader("Content-Disposition",
                "attachment;filename=" + HttpUtils.encodeUtf8(filename));
        response.setContentType("application/vnd.ms-excel;charset=UTF-8");
    }

    @GetMapping("/export-media")
    @Operation(summary = "批量导出附件图片 (按地点分组 ZIP)")
    @PreAuthorize("@ss.hasPermission('animal:mammal-monitor:export')")
    @ApiAccessLog(operateType = EXPORT)
    public void exportMedia(@Valid MammalMonitorPageReqVO pageReqVO,
                            @RequestParam(value = "ids", required = false) String ids,
                            HttpServletResponse response) throws IOException {
        List<MammalMonitorDO> list = getMammalMonitorListForExport(pageReqVO, ids);
        
        // 1. 过滤出有图片的记录
        List<MammalMonitorDO> mediaList = new ArrayList<>();
        for (MammalMonitorDO item : list) {
            if (StrUtil.isNotBlank(item.getAttachmentUrls())) {
                mediaList.add(item);
            }
        }
        
        if (CollUtil.isEmpty(mediaList)) {
            throw exception(MAMMAL_MONITOR_MEDIA_EXPORT_EMPTY);
        }

        // 2. 准备 ZIP 下载
        String filename = "兽类监测图片_" + java.time.format.DateTimeFormatter.ofPattern("yyyyMMddHHmmss").format(java.time.LocalDateTime.now()) + ".zip";
        response.addHeader("Content-Disposition", "attachment;filename=" + HttpUtils.encodeUtf8(filename));
        response.setContentType("application/zip");

        try (java.util.zip.ZipOutputStream zos = new java.util.zip.ZipOutputStream(response.getOutputStream())) {
            for (MammalMonitorDO item : mediaList) {
                String location = StrUtil.blankToDefault(item.getSurveyLocation(), "未知地点").replaceAll("[\\\\/:*?\"<>|]", "_");
                String dateStr = "未知日期";
                if (item.getSurveyDate() != null) {
                    try {
                        dateStr = item.getSurveyDate().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd"));
                    } catch (Exception e) {
                        dateStr = item.getSurveyDate().toString().substring(0, 10);
                    }
                }
                String[] urls = item.getAttachmentUrls().split(",");
                
                int imgIdx = 1;
                for (String url : urls) {
                    if (StrUtil.isBlank(url)) continue;
                    
                    try {
                        // 构造文件名：地点/地点_日期_ID_序号.扩展名
                        String ext = "jpg"; // 默认扩展名
                        if (url.contains(".")) {
                            ext = url.substring(url.lastIndexOf(".") + 1);
                        }
                        String entryName = location + "/" + location + "_" + dateStr + "_" + item.getId() + "_" + imgIdx + "." + ext;
                        
                        zos.putNextEntry(new java.util.zip.ZipEntry(entryName));
                        
                        // 下载图片并写入 ZIP
                        try (java.io.InputStream is = new java.net.URL(url).openStream()) {
                            byte[] buffer = new byte[4096];
                            int len;
                            while ((len = is.read(buffer)) > 0) {
                                zos.write(buffer, 0, len);
                            }
                        }
                        zos.closeEntry();
                        imgIdx++;
                    } catch (Exception e) {
                        System.err.println("图片下载失败: " + url + ", 错误: " + e.getMessage());
                    }
                }
            }
            zos.finish();
        }
    }


    private List<MammalMonitorDO> getMammalMonitorListForExport(MammalMonitorPageReqVO pageReqVO, String ids) {
        List<Long> idList = new ArrayList<>();
        if (StrUtil.isNotBlank(ids)) {
            String[] parts = ids.split(",");
            for (String part : parts) {
                if (StrUtil.isBlank(part)) continue;
                try {
                    idList.add(Long.parseLong(part.trim()));
                } catch (NumberFormatException ignored) {}
            }
        }
        if (CollUtil.isNotEmpty(idList)) {
            return mammalMonitorMapper.selectBatchIds(idList);
        } else {
            pageReqVO.setPageSize(PageParam.PAGE_SIZE_NONE);
            return mammalMonitorService.getMammalMonitorPage(pageReqVO).getList();
        }
    }

    // ==================== 子表（兽类监测记录-物种明细） ====================

    @GetMapping("/monitor-record-species/list-by-record-id")
    @Operation(summary = "获得兽类监测记录-物种明细列表")
    @Parameter(name = "recordId", description = "关联主表ID(monitor_record_main.id)")
    @PreAuthorize("@ss.hasPermission('animal:mammal-monitor:query')")
    public CommonResult<List<MonitorRecordSpeciesDO>> getMonitorRecordSpeciesListByRecordId(
            @RequestParam("recordId") Long recordId) {
        return success(mammalMonitorService.getMonitorRecordSpeciesListByRecordId(recordId));
    }

    // ==================== 子表（兽类监测-红外相机记录） ====================

    @GetMapping("/mammal-camera-trap/list-by-record-id")
    @Operation(summary = "获得兽类监测-红外相机记录列表")
    @Parameter(name = "recordId", description = "关联主表ID(monitor_record_main.id)")
    @PreAuthorize("@ss.hasPermission('animal:mammal-monitor:query')")
    public CommonResult<List<MammalCameraTrapDO>> getMammalCameraTrapListByRecordId(
            @RequestParam("recordId") Long recordId) {
        return success(mammalMonitorService.getMammalCameraTrapListByRecordId(recordId));
    }

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    private static class CameraTrapTemplateRow {
        @ExcelProperty("记录编号")
        private String recordCode;
        @ExcelProperty("调查日期")
        private String surveyDate;
        @ExcelProperty("记录人")
        private String noteTaker;
        @ExcelProperty("调查地点名称")
        private String surveyLocation;
        @ExcelProperty("样线编号")
        private String sampleLinenumber;
        @ExcelProperty("监测区域/栅格")
        private String monitoringArea;
        @ExcelProperty("栖息生境")
        private String habitat;
        @ExcelProperty("天气")
        private String weather;
        @ExcelProperty("调查类型")
        private String surveyType;
        @ExcelProperty("相机号")
        private String cameraCode;
        @ExcelProperty("文件名")
        private String fileName;
        @ExcelProperty("文件类型")
        private String fileType;
        @ExcelProperty("拍摄时间")
        private String shootTime;
        @ExcelProperty("中文名")
        private String chineseName;
        @ExcelProperty("学名")
        private String scientificName;
        @ExcelProperty("数量")
        private String count;
        @ExcelProperty("行为类型")
        private String behaviorType;
        @ExcelProperty("是否有效")
        private String isEffective;
        @ExcelProperty("备注")
        private String notes;
    }

    @GetMapping("/get-import-template")
    @Operation(summary = "获得导入 Excel 模板")
    @PreAuthorize("@ss.hasPermission('animal:mammal-monitor:import')")
    public void getImportTemplate(@RequestParam(value = "templateType", required = false, defaultValue = "transect") String templateType,
                                  HttpServletResponse response) throws IOException {
        if ("cameraTrap".equalsIgnoreCase(templateType)) {
            List<CameraTrapTemplateRow> list = Arrays.asList(
                    new CameraTrapTemplateRow("MAM-IR-20250001", "2025-01-01", "张三",
                            "示例地点", "L001", "栅格A01", "针阔混交林", "晴", "红外相机",
                            "CAM001", "IMG_0001.jpg", "照片", "2025-01-01 08:30:00",
                            "野猪", "Sus scrofa", "2", "觅食", "有效", "示例红外相机记录"));
            ExcelUtils.writeWithSheets(response, "兽类监测导入模板-红外相机.xls", Arrays.asList(
                    new ExcelUtils.SheetWriteData("红外相机记录", CameraTrapTemplateRow.class, list),
                    new ExcelUtils.SheetWriteData("填写说明", ImportTemplateGuideRow.class, buildMammalTemplateGuideRows())
            ));
        } else {
            List<MammalMonitorImportExcelVO> list = Arrays.asList(
                    MammalMonitorImportExcelVO.builder()
                            .recordCode("M20250001")
                            .surveyDate("2025-01-01")
                            .noteTaker("张三")
                            .surveyLocation("示例样线")
                            .sampleLinenumber("L001")
                            .longitudeLatitudeStartingPointSpline("123.45,45.67")
                            .longitudeLatitudeSampleLineStop("123.55,45.77")
                            .monitoringArea("栅格A01")
                            .habitat("针阔混交林")
                            .weather("晴")
                            .notes("示例记录")
                            .speciesName("野猪")
                            .individualCount(3)
                            .traceCount(2)
                            .coordinateElevationStartPointSpline("1200")
                            .coordinateElevationEndPointSpline("1250")
                            .lengthAlongSample("500")
                            .traceType("粪便")
                            .slope("30")
                            .slopeOrientation("南坡")
                            .slopePosition("中坡")
                            .dominantTreeSpecies("红松")
                            .forestAge("中龄林")
                            .perspective("50%")
                            .remarks("示例物种明细")
                            .build());
            ExcelUtils.writeWithSheets(response, "兽类监测导入模板-样线调查.xls", Arrays.asList(
                    new ExcelUtils.SheetWriteData("兽类监测", MammalMonitorImportExcelVO.class, list),
                    new ExcelUtils.SheetWriteData("填写说明", ImportTemplateGuideRow.class, buildMammalTemplateGuideRows())
            ));
        }
    }

    @PostMapping("/import")
    @Operation(summary = "导入兽类监测")
    @PreAuthorize("@ss.hasPermission('animal:mammal-monitor:import')")
    public CommonResult<MammalMonitorImportRespVO> importExcel(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "templateType", required = false, defaultValue = "transect") String templateType,
            @RequestParam(value = "updateSupport", required = false, defaultValue = "false") Boolean updateSupport)
            throws Exception {
        try {
            List<Map<String, String>> dataList = parseMammalImportExcel(file, 0, 1);
            // 根据Excel列头自动检测模板类型
            String detectedType = detectMammalTemplateType(dataList);
            if (detectedType != null) {
                templateType = detectedType;
            }
            MammalMonitorImportRespVO respVO;
            if ("cameraTrap".equalsIgnoreCase(templateType)) {
                respVO = mammalMonitorService.importCameraTrapTemplate(dataList,
                        Boolean.TRUE.equals(updateSupport));
            } else {
                List<MammalMonitorImportExcelVO> list = convertMammalImportExcel(dataList);
                respVO = mammalMonitorService.importMammalMonitorList(list,
                        Boolean.TRUE.equals(updateSupport));
            }
            return success(respVO);
        } catch (Exception e) {
            e.printStackTrace();
            throw exception(MAMMAL_MONITOR_IMPORT_EXCEL_ERROR);
        }
    }

    private String detectMammalTemplateType(List<Map<String, String>> dataList) {
        if (CollUtil.isEmpty(dataList)) {
            return null;
        }
        Set<String> keys = dataList.get(0).keySet();
        // 尝试通过关键字识别红外相机模板
        for (String key : keys) {
            String normalizedKey = normalizeHeader(key);
            if (normalizedKey.contains("相机号") || normalizedKey.contains("拍摄时间") || 
                normalizedKey.contains("文件名") || normalizedKey.contains("照片") || 
                normalizedKey.contains("视频") || normalizedKey.contains("红外相机")) {
                return "cameraTrap";
            }
        }
        return "transect";
    }

    private List<Map<String, String>> parseMammalImportExcel(MultipartFile file, int sheetNo, int headRowNum)
            throws IOException {
        List<Map<String, String>> dataList = new ArrayList<>();
        List<String> headList = new ArrayList<>();

        EasyExcel.read(file.getInputStream())
                .sheet(sheetNo)
                .headRowNumber(headRowNum)
                .registerReadListener(new AnalysisEventListener<Map<Integer, String>>() {
                    @Override
                    public void invokeHeadMap(Map<Integer, String> headMap, AnalysisContext context) {
                        headList.clear();
                        int maxIndex = headMap.keySet().stream().max(Integer::compareTo).orElse(-1);
                        for (int i = 0; i <= maxIndex; i++) {
                            headList.add(headMap.get(i));
                        }
                    }

                    @Override
                    public void invoke(Map<Integer, String> rowData, AnalysisContext context) {
                        Map<String, String> dataMap = new LinkedHashMap<>();
                        rowData.forEach((index, cellValue) -> {
                            if (index < headList.size()) {
                                String head = headList.get(index);
                                if (head != null && !head.isEmpty()) {
                                    dataMap.put(normalizeHeader(head), cellValue);
                                }
                            }
                        });
                        dataList.add(dataMap);
                    }

                    @Override
                    public void doAfterAllAnalysed(AnalysisContext context) {
                    }
                }).doRead();

        return dataList;
    }

    private List<MammalMonitorImportExcelVO> convertMammalImportExcel(List<Map<String, String>> dataList) {
        List<MammalMonitorImportExcelVO> result = new ArrayList<>();
        if (dataList == null) {
            return result;
        }
        for (Map<String, String> row : dataList) {
            if (row == null || row.isEmpty()) {
                continue;
            }
            MammalMonitorImportExcelVO vo = new MammalMonitorImportExcelVO();
            vo.setRecordCode(getVal(row, "记录编号", "编号", "recordCode", "调查活动编号", "调查编号", "活动编号", "观测报告ID"));
            vo.setSurveyDate(getVal(row, "调查日期", "日期", "日期时间", "调查日期时间", "surveyDate", "时间", "日期/时间", "调查时间"));
            vo.setNoteTaker(getVal(row, "记录人", "观测人", "调查人", "观测/记录者", "观测者", "调查人员", "记录者"));
            vo.setSurveyLocation(getVal(row, "调查地点", "地点", "地点名称", "调查地点名称", "观测样地名称", "样地名称", "surveyLocation", "样地"));
            vo.setSurveyType(getVal(row, "调查类型", "监测方法", "surveyType", "观测方法", "监测类型"));
            vo.setSampleLinenumber(getVal(row, "样线编号", "样点编号", "样线/样方/陷阱编号", "样线(样方)编号", "编号(樣線)", "sampleLinenumber"));
            vo.setLongitudeLatitudeStartingPointSpline(getVal(row, "样线起点经纬度", "起点经纬度", "经纬度", "经度", "经纬度坐标", "longitudeLatitudeStartingPointSpline"));
            vo.setLongitudeLatitudeSampleLineStop(getVal(row, "样线终点经纬度", "终点经纬度", "longitudeLatitudeSampleLineStop"));
            vo.setMonitoringArea(getVal(row, "监测区域/栅格", "监测区域", "栅格", "monitoringArea"));
            vo.setHabitat(getVal(row, "栖息生境", "生境", "生境类型", "植被类型", "habitat"));
            vo.setWeather(getVal(row, "天气", "天气状况", "weather"));
            vo.setNotes(getVal(row, "备注", "说明", "notes"));
            
            // 物种明细字段
            vo.setSpeciesName(getVal(row, "物种名", "中文名", "物种名称", "物种", "speciesName"));
            vo.setCoordinateElevationStartPointSpline(getVal(row, "样线起点海拔", "起点海拔", "海拔", "海拔(m)", "coordinateElevationStartPointSpline"));
            vo.setCoordinateElevationEndPointSpline(getVal(row, "样线终点海拔", "终点海拔", "coordinateElevationEndPointSpline"));
            vo.setLengthAlongSample(getVal(row, "沿样线长度/m", "沿样线长度", "长度", "lengthAlongSample"));
            vo.setIndividualCount(parseInteger(getVal(row, "数量", "个体数", "数量(只)", "individualCount")));
            vo.setTraceCount(parseInteger(getVal(row, "痕迹数量", "痕迹数", "traceCount")));
            vo.setTraceType(getVal(row, "痕迹类型", "体征类型", "traceType"));
            vo.setSlope(getVal(row, "坡度", "slope"));
            vo.setSlopeOrientation(getVal(row, "坡向", "slopeOrientation"));
            vo.setSlopePosition(getVal(row, "坡位", "坡位", "slopePosition"));
            vo.setDominantTreeSpecies(getVal(row, "优势树种", "dominantTreeSpecies"));
            vo.setForestAge(getVal(row, "森林年龄", "林龄", "forestAge"));
            vo.setPerspective(getVal(row, "透视度", "perspective"));
            vo.setRemarks(getVal(row, "备注(物种明细)", "备注(子表)", "remarks", "其他内容"));
            result.add(vo);
        }
        return result;
    }

    private String getVal(Map<String, String> row, String... keys) {
        if (row == null || keys == null) return null;
        for (String key : keys) {
            if (key == null) continue;
            String val = row.get(key);
            if (val == null) {
                String normalizedKey = normalizeHeader(key);
                for (Map.Entry<String, String> entry : row.entrySet()) {
                    if (normalizeHeader(entry.getKey()).equals(normalizedKey)) {
                        val = entry.getValue();
                        break;
                    }
                }
            }
            if (val != null && StrUtil.isNotBlank(val)) {
                return val.trim();
            }
        }
        return null;
    }

    private String normalizeHeader(String raw) {
        if (raw == null) return "";
        return raw.replaceAll("\\s+", "").replace("(", "（").replace(")", "）").replace(":", "：").trim();
    }

    private Integer parseInteger(String text) {
        if (StrUtil.isBlank(text)) {
            return null;
        }
        try {
            return Integer.valueOf(text.trim());
        } catch (Exception e) {
            try {
                // 处理 2.0 这种字符串
                return (int) Double.parseDouble(text.trim());
            } catch (Exception e2) {
                return null;
            }
        }
    }

}