package cn.iocoder.yudao.module.animal.controller.admin.birdmonitor;

import org.springframework.web.bind.annotation.*;
import javax.annotation.Resource;
import org.springframework.validation.annotation.Validated;
import org.springframework.security.access.prepost.PreAuthorize;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Operation;

import javax.validation.*;
import javax.servlet.http.*;
import java.util.*;
import java.io.IOException;

import com.alibaba.excel.EasyExcel;
import lombok.NoArgsConstructor;
import lombok.Data;
import lombok.AllArgsConstructor;
import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.ExcelWriter;
import com.alibaba.excel.context.AnalysisContext;
import com.alibaba.excel.event.AnalysisEventListener;
import com.alibaba.excel.write.metadata.WriteSheet;
import com.alibaba.excel.write.style.column.LongestMatchColumnWidthStyleStrategy;
import com.alibaba.excel.converters.longconverter.LongStringConverter;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

import cn.iocoder.yudao.framework.excel.core.util.ExcelUtils;
import cn.iocoder.yudao.framework.common.util.http.HttpUtils;

import cn.iocoder.yudao.framework.apilog.core.annotation.ApiAccessLog;
import static cn.iocoder.yudao.framework.apilog.core.enums.OperateTypeEnum.*;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.enums.ErrorCodeConstants_bird.*;
import cn.iocoder.yudao.module.animal.controller.admin.birdmonitor.vo.*;
import cn.iocoder.yudao.module.animal.dal.dataobject.birdmonitor.monitorDO;
import cn.iocoder.yudao.module.animal.dal.dataobject.birdmonitor.MeasurementDO;
import cn.iocoder.yudao.module.animal.dal.dataobject.birdmonitor.SurveyDetailDO;
import cn.iocoder.yudao.module.animal.dal.dataobject.birdmonitor.CameraTrapRecordDO;
import cn.iocoder.yudao.module.animal.dal.dataobject.birdmonitor.VoiceprintRecordDO;
import cn.iocoder.yudao.module.animal.service.birdmonitor.monitorService;
import cn.iocoder.yudao.module.animal.dal.mysql.birdmonitor.monitorMapper;
import cn.hutool.core.util.StrUtil;
import cn.hutool.core.collection.CollUtil;
import org.springframework.web.multipart.MultipartFile;
import java.time.LocalDate;

@Tag(name = "管理后台 - 鸟类监测")
@RestController
@RequestMapping("/animal/bird-monitor")
@Validated
public class monitorController {

    @Resource
    private monitorService monitorService;

    @Resource
    private monitorMapper monitorMapper;

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    private static class ImportTemplateGuideRow {
        @ExcelProperty("说明项")
        private String item;

        @ExcelProperty("说明内容")
        private String content;
    }

    private List<ImportTemplateGuideRow> buildBirdTemplateGuideRows(String templateType, String childRule) {
        List<ImportTemplateGuideRow> rows = new ArrayList<>();
        rows.add(new ImportTemplateGuideRow("模板类型", "鸟类监测导入模板-" + templateType));
        rows.add(new ImportTemplateGuideRow("主表归并规则", "调查报告编号(reportId)、日期(eventDate)、观察员(observer)、观测方法(observationMethod)、地点名称(locationName)同时一致时，归并为同一条主记录"));
        rows.add(new ImportTemplateGuideRow("一行数据含义", "每行代表 1 条子表明细；主表字段相同的多行会挂到同一条观测事件下"));
        rows.add(new ImportTemplateGuideRow("表头要求", "请勿修改第 1 行表头名称、顺序和含义；系统按模板表头识别字段"));
        rows.add(new ImportTemplateGuideRow("日期时间格式", "日期请填写 yyyy-MM-dd；时间请填写 HH:mm 或 HH:mm:ss；如模板含日期时间字段，建议填写 yyyy-MM-dd HH:mm:ss"));
        rows.add(new ImportTemplateGuideRow("观测报告ID命名建议", "本模板中的观测报告ID（主记录编号，如 reportId）建议统一采用“BRD-模板类型代码-YYYYMMDD-6位流水号”格式，例如 BRD-SD-20260316-000001；同一主记录多行保持一致，不同主记录不得重复。"));
        rows.add(new ImportTemplateGuideRow("下拉选项填写规则", "观测方法、行为类型、相机状态等下拉选项字段，必须与系统“新增”页面中的可选项完全一致，不要自定义简写、别名或同义写法。"));
        rows.add(new ImportTemplateGuideRow("animal_id 填写规则", "animal_id 可留空；如填写，必须是基础物种表中已存在的 animal_id"));
        rows.add(new ImportTemplateGuideRow("关键字段要求", "reportId、日期、观察员、观测方法、地点名称建议填写完整"));
        rows.add(new ImportTemplateGuideRow("更新导入规则", "勾选更新导入时，匹配到已有主记录会更新主表公共字段，并新增当前行子表明细"));
        rows.add(new ImportTemplateGuideRow("子表填写规则", childRule));
        rows.add(new ImportTemplateGuideRow("失败处理", "日期时间格式错误、animal_id 无效或关键字段缺失时，该行会导入失败"));
        return rows;
    }

    @PostMapping("/create")
    @Operation(summary = "创建鸟类监测")
    @PreAuthorize("@ss.hasPermission('animal:bird-monitor:create')")
    public CommonResult<Long> createmonitor(@Valid @RequestBody monitorSaveReqVO createReqVO) {
        return success(monitorService.createmonitor(createReqVO));
    }

    @PutMapping("/update")
    @Operation(summary = "更新鸟类监测")
    @PreAuthorize("@ss.hasPermission('animal:bird-monitor:update')")
    public CommonResult<Boolean> updatemonitor(@Valid @RequestBody monitorSaveReqVO updateReqVO) {
        monitorService.updatemonitor(updateReqVO);
        return success(true);
    }

    @DeleteMapping("/delete")
    @Operation(summary = "删除鸟类监测")
    @Parameter(name = "id", description = "编号", required = true)
    @PreAuthorize("@ss.hasPermission('animal:bird-monitor:delete')")
    public CommonResult<Boolean> deletemonitor(@RequestParam("id") Long id) {
        monitorService.deletemonitor(id);
        return success(true);
    }

    @GetMapping("/get")
    @Operation(summary = "获得鸟类监测")
    @Parameter(name = "id", description = "编号", required = true, example = "1024")
    @PreAuthorize("@ss.hasPermission('animal:bird-monitor:query')")
    public CommonResult<monitorRespVO> getmonitor(@RequestParam("id") Long id) {
        monitorDO monitor = monitorService.getmonitor(id);
        return success(BeanUtils.toBean(monitor, monitorRespVO.class));
    }

    @GetMapping("/page")
    @Operation(summary = "获得鸟类监测分页")
    @PreAuthorize("@ss.hasPermission('animal:bird-monitor:query')")
    public CommonResult<PageResult<monitorRespVO>> getmonitorPage(@Valid monitorPageReqVO pageReqVO) {
        PageResult<monitorDO> pageResult = monitorService.getmonitorPage(pageReqVO);
        return success(BeanUtils.toBean(pageResult, monitorRespVO.class));
    }

    @GetMapping("/export-excel")
    @Operation(summary = "导出鸟类监测 Excel（主表）")
    @PreAuthorize("@ss.hasPermission('animal:bird-monitor:export')")
    @ApiAccessLog(operateType = EXPORT)
    public void exportmonitorExcel(@Valid monitorPageReqVO pageReqVO,
              @RequestParam(value = "ids", required = false) String ids,
              HttpServletResponse response) throws IOException {
        List<monitorDO> list = getBirdMonitorListForExport(pageReqVO, ids);
        ExcelUtils.write(response, "鸟类监测.xls", "数据", monitorRespVO.class,
                        BeanUtils.toBean(list, monitorRespVO.class));
    }

    @GetMapping("/export-detail-excel")
    @Operation(summary = "导出鸟类监测（主表及子表多 Sheet）Excel")
    @PreAuthorize("@ss.hasPermission('animal:bird-monitor:export')")
    @ApiAccessLog(operateType = EXPORT)
    public void exportDetailExcel(@Valid monitorPageReqVO pageReqVO,
                                  @RequestParam(value = "ids", required = false) String ids,
                                  HttpServletResponse response) throws IOException {
        List<Long> idList = parseIds(ids);
        if (CollUtil.isNotEmpty(idList)) {
        }
        List<BirdMeasurementExportExcelVO> measurementList =
                monitorService.getMeasurementExportList(pageReqVO);
        List<BirdSurveyDetailExportExcelVO> surveyDetailList =
                monitorService.getSurveyDetailExportList(pageReqVO);
        List<BirdCameraTrapRecordExportExcelVO> cameraTrapList =
                monitorService.getCameraTrapRecordExportList(pageReqVO);
        List<BirdVoiceprintRecordExportExcelVO> voiceprintList =
                monitorService.getVoiceprintRecordExportList(pageReqVO);
        if (CollUtil.isNotEmpty(idList)) {
            Set<Long> idSet = new HashSet<>(idList);
            measurementList = measurementList.stream()
                    .filter(v -> v.getEventId() != null && idSet.contains(v.getEventId()))
                    .collect(java.util.stream.Collectors.toList());
            surveyDetailList = surveyDetailList.stream()
                    .filter(v -> v.getEventId() != null && idSet.contains(v.getEventId()))
                    .collect(java.util.stream.Collectors.toList());
            cameraTrapList = cameraTrapList.stream()
                    .filter(v -> v.getEventId() != null && idSet.contains(v.getEventId()))
                    .collect(java.util.stream.Collectors.toList());
            voiceprintList = voiceprintList.stream()
                    .filter(v -> v.getEventId() != null && idSet.contains(v.getEventId()))
                    .collect(java.util.stream.Collectors.toList());
        }

        String filename = "鸟类监测-主表及子表.xls";

        ExcelWriter writer = EasyExcel.write(response.getOutputStream())
                .autoCloseStream(false)
                .inMemory(true)
                .registerWriteHandler(new LongestMatchColumnWidthStyleStrategy())
                .registerConverter(new LongStringConverter())
                .build();
        try {
            WriteSheet measurementSheet = EasyExcel.writerSheet(0, "主表+鸟体测量")
                    .head(BirdMeasurementExportExcelVO.class)
                    .build();
            writer.write(measurementList, measurementSheet);

            WriteSheet surveyDetailSheet = EasyExcel.writerSheet(1, "主表+样点-样线-分区细节")
                    .head(BirdSurveyDetailExportExcelVO.class)
                    .build();
            writer.write(surveyDetailList, surveyDetailSheet);

            WriteSheet cameraTrapSheet = EasyExcel.writerSheet(2, "主表+红外相机记录")
                    .head(BirdCameraTrapRecordExportExcelVO.class)
                    .build();
            writer.write(cameraTrapList, cameraTrapSheet);

            WriteSheet voiceprintSheet = EasyExcel.writerSheet(3, "主表+声纹记录")
                    .head(BirdVoiceprintRecordExportExcelVO.class)
                    .build();
            writer.write(voiceprintList, voiceprintSheet);
        } finally {
            writer.finish();
        }

        response.addHeader("Content-Disposition",
                "attachment;filename=" + HttpUtils.encodeUtf8(filename));
        response.setContentType("application/vnd.ms-excel;charset=UTF-8");
    }

    @GetMapping("/export-media")
    @Operation(summary = "批量导出附件图片 (按地点分组 ZIP)")
    @PreAuthorize("@ss.hasPermission('animal:bird-monitor:export')")
    @ApiAccessLog(operateType = EXPORT)
    public void exportMedia(@Valid monitorPageReqVO pageReqVO,
                            @RequestParam(value = "ids", required = false) String ids,
                            HttpServletResponse response) throws IOException {
        List<monitorDO> list = getBirdMonitorListForExport(pageReqVO, ids);
        
        // 1. 过滤出有图片的记录
        List<monitorDO> mediaList = new ArrayList<>();
        for (monitorDO item : list) {
            if (StrUtil.isNotBlank(item.getAttachmentUrls())) {
                mediaList.add(item);
            }
        }
        
        if (CollUtil.isEmpty(mediaList)) {
            throw exception(BIRD_MONITOR_MEDIA_EXPORT_EMPTY);
        }

        // 2. 准备 ZIP 下载
        String filename = "鸟类监测图片_" + java.time.format.DateTimeFormatter.ofPattern("yyyyMMddHHmmss").format(java.time.LocalDateTime.now()) + ".zip";
        response.addHeader("Content-Disposition", "attachment;filename=" + HttpUtils.encodeUtf8(filename));
        response.setContentType("application/zip");

        try (java.util.zip.ZipOutputStream zos = new java.util.zip.ZipOutputStream(response.getOutputStream())) {
            for (monitorDO item : mediaList) {
                String location = StrUtil.blankToDefault(item.getLocationName(), "未知地点").replaceAll("[\\\\/:*?\"<>|]", "_");
                String dateStr = item.getEventDate() != null ? item.getEventDate().toString() : "未知日期";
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
                        // 单张图片下载失败，记录日志并继续
                        System.err.println("图片下载失败: " + url + ", 错误: " + e.getMessage());
                    }
                }
            }
            zos.finish();
        }
    }

    // ==================== 子表（鸟类多样性观测-鸟体测量数据） ====================

    @GetMapping("/measurement/list-by-event-id")
    @Operation(summary = "获得鸟类多样性观测-鸟体测量数据列表")
    @Parameter(name = "eventId", description = "关联主表ID(bird_observation_event.id)")
    @PreAuthorize("@ss.hasPermission('animal:bird-monitor:query')")
    public CommonResult<List<MeasurementDO>> getMeasurementListByEventId(@RequestParam("eventId") Long eventId) {
        return success(monitorService.getMeasurementListByEventId(eventId));
    }

    // ==================== 子表（鸟类多样性观测-样点/样线/分区观测细节） ====================

    @GetMapping("/survey-detail/list-by-event-id")
    @Operation(summary = "获得鸟类多样性观测-样点/样线/分区观测细节列表")
    @Parameter(name = "eventId", description = "关联主表ID(bird_observation_event.id)")
    @PreAuthorize("@ss.hasPermission('animal:bird-monitor:query')")
    public CommonResult<List<SurveyDetailDO>> getSurveyDetailListByEventId(@RequestParam("eventId") Long eventId) {
        return success(monitorService.getSurveyDetailListByEventId(eventId));
    }

    // ==================== 子表（鸟类多样性观测-红外相机记录） ====================

    @GetMapping("/camera-trap-record/list-by-event-id")
    @Operation(summary = "获得鸟类多样性观测-红外相机记录列表")
    @Parameter(name = "eventId", description = "关联主表ID(bird_observation_event.id)")
    @PreAuthorize("@ss.hasPermission('animal:bird-monitor:query')")
    public CommonResult<List<CameraTrapRecordDO>> getCameraTrapRecordListByEventId(@RequestParam("eventId") Long eventId) {
        return success(monitorService.getCameraTrapRecordListByEventId(eventId));
    }

    // ==================== 子表（鸟类多样性观测-声纹记录） ====================

    @GetMapping("/voiceprint-record/list-by-event-id")
    @Operation(summary = "获得鸟类多样性观测-声纹记录列表")
    @Parameter(name = "eventId", description = "关联主表ID(bird_observation_event.id)")
    @PreAuthorize("@ss.hasPermission('animal:bird-monitor:query')")
    public CommonResult<List<VoiceprintRecordDO>> getVoiceprintRecordListByEventId(@RequestParam("eventId") Long eventId) {
        return success(monitorService.getVoiceprintRecordListByEventId(eventId));
    }

    @GetMapping("/get-import-template")
    @Operation(summary = "获得导入 Excel 模板")
    @PreAuthorize("@ss.hasPermission('animal:bird-monitor:import')")
    public void getImportTemplate(@RequestParam(value = "templateType", required = false, defaultValue = "surveyDetail") String templateType,
                                  HttpServletResponse response) throws IOException {
        if ("measurement".equalsIgnoreCase(templateType)) {
            BirdMeasurementExportExcelVO demo = new BirdMeasurementExportExcelVO();
            demo.setEventId(1L);
            demo.setEventDate(LocalDate.now());
            demo.setObserver("张三");
            demo.setLocationName("示例地点A");
            demo.setLongitude(120.1234);
            demo.setLatitude(30.1234);
            demo.setAltitude(150.0);
            demo.setWeather("晴");
            demo.setTemperature(18.5);
            demo.setObservationGoal("冬季鸟类多样性调查");
            demo.setObservationMethod("鸟体测量");

            demo.setReportId("RPT-MEAS-001");
            demo.setNotes("示例观测事件，仅用于模板演示");
            demo.setCollectionCode("M001");
            demo.setCollectionMethod("雾网");

            demo.setLatinName("Passer montanus");
            demo.setScientificName("麻雀");
            demo.setAnimalId(null);
            demo.setFamilyName("雀科");
            demo.setOrderName("雀形目");
            demo.setSex("雄");
            demo.setAgeClass("成体");

            demo.setWeightG(25.0);
            demo.setTotalLengthCm(15.0);
            demo.setTailLengthCm(6.0);
            demo.setWingLengthCm(8.0);
            demo.setTarsusLengthCm(2.5);
            demo.setBillLengthCm(1.2);
            demo.setIrisColor("棕色");
            List<BirdMeasurementExportExcelVO> list = Arrays.asList(demo);
            ExcelUtils.writeWithSheets(response, "鸟类监测导入模板-主表+鸟体测量.xls", Arrays.asList(
                    new ExcelUtils.SheetWriteData("主表+鸟体测量", BirdMeasurementExportExcelVO.class, list),
                    new ExcelUtils.SheetWriteData("填写说明", ImportTemplateGuideRow.class,
                            buildBirdTemplateGuideRows("主表+鸟体测量", "每行填写 1 条鸟体测量明细；collectionCode 建议唯一，测量值按实际单位填写"))
            ));
            return;
        }

        if ("voiceprint".equalsIgnoreCase(templateType)) {
            BirdVoiceprintRecordExportExcelVO demo = new BirdVoiceprintRecordExportExcelVO();
            demo.setEventId(1L);
            demo.setEventDate(LocalDate.now());
            demo.setObserver("张三");
            demo.setLocationName("示例地点A");
            demo.setLongitude(120.1234);
            demo.setLatitude(30.1234);
            demo.setAltitude(150.0);
            demo.setWeather("晴");
            demo.setTemperature(18.5);
            demo.setObservationGoal("声纹监测");
            demo.setObservationMethod("声纹记录");

            demo.setReportId("RPT-VP-001");
            demo.setNotes("示例观测事件，仅用于模板演示");
            demo.setRecordingCode("VP-001");
            demo.setRecordingUrl("https://example.com/audio/vp001.mp3");
            demo.setRecordingDurationSec(30.5);
            demo.setRecordDate(LocalDate.now());
            demo.setRecordTime("06:30");

            demo.setLatinName("Passer montanus");
            demo.setScientificName("麻雀");
            demo.setAnimalId(null);
            demo.setFamilyName("雀科");
            demo.setOrderName("雀形目");
            demo.setBehaviorType("鸣叫");
            demo.setCount(1);
            demo.setDeviceModel("AudioMoth 1.2.0");
            demo.setSubNotes("声纹明晰，无背景噪音");
            List<BirdVoiceprintRecordExportExcelVO> list = Arrays.asList(demo);
            ExcelUtils.writeWithSheets(response, "鸟类监测导入模板-主表+声纹记录.xls", Arrays.asList(
                    new ExcelUtils.SheetWriteData("主表+声纹记录", BirdVoiceprintRecordExportExcelVO.class, list),
                    new ExcelUtils.SheetWriteData("填写说明", ImportTemplateGuideRow.class,
                            buildBirdTemplateGuideRows("主表+声纹记录", "每行填写 1 条声纹记录；录音编号建议唯一；录音日期/时间请按模板格式填写"))
            ));
            return;
        }

        if ("cameraTrap".equalsIgnoreCase(templateType)) {
            BirdCameraTrapRecordExportExcelVO demo = new BirdCameraTrapRecordExportExcelVO();
            demo.setEventId(1L);
            demo.setEventDate(LocalDate.now());
            demo.setObserver("张三");
            demo.setLocationName("示例地点A");
            demo.setLongitude(120.1234);
            demo.setLatitude(30.1234);
            demo.setAltitude(150.0);
            demo.setWeather("晴");
            demo.setTemperature(18.5);
            demo.setObservationGoal("红外相机监测");
            demo.setObservationMethod("红外相机记录");

            demo.setReportId("RPT-CAM-001");
            demo.setNotes("示例观测事件，仅用于模板演示");
            demo.setSamplePointCode("C001");
            demo.setCameraCode("CAM-01");
            demo.setSetupDate(LocalDate.now().minusDays(7));
            demo.setRetrievalDate(LocalDate.now());
            demo.setCameraStatus("正常");

            demo.setMediaSequence("IMG_0001");
            demo.setCaptureDate(LocalDate.now());
            demo.setCaptureTime("06:30");
            demo.setLatinName("Passer montanus");
            demo.setScientificName("麻雀");
            demo.setAnimalId(null);
            demo.setFamilyName("雀科");
            demo.setOrderName("雀形目");
            demo.setCount(3);
            demo.setBehaviorType("觅食");
            List<BirdCameraTrapRecordExportExcelVO> list = Arrays.asList(demo);
            ExcelUtils.writeWithSheets(response, "鸟类监测导入模板-主表+红外相机记录.xls", Arrays.asList(
                    new ExcelUtils.SheetWriteData("主表+红外相机记录", BirdCameraTrapRecordExportExcelVO.class, list),
                    new ExcelUtils.SheetWriteData("填写说明", ImportTemplateGuideRow.class,
                            buildBirdTemplateGuideRows("主表+红外相机记录", "每行填写 1 条红外相机明细；拍摄日期与拍摄时间建议按模板格式填写"))
            ));
            return;
        }

        BirdSurveyDetailExportExcelVO demo = new BirdSurveyDetailExportExcelVO();
        demo.setEventId(1L);
        demo.setEventDate(LocalDate.now());
        demo.setObserver("张三");
        demo.setLocationName("示例地点A");

        demo.setLongitude(120.1234);
        demo.setLatitude(30.1234);
        demo.setAltitude(150.0);
        demo.setWeather("晴");
        demo.setTemperature(18.5);
        demo.setObservationGoal("冬季鸟类多样性调查");
        demo.setObservationMethod("样点法");

        demo.setReportId("RPT-OBS-001");
        demo.setNotes("示例观测事件，仅用于模板演示");
        demo.setSampleCode("P001");
        demo.setHabitatType("林地");
        demo.setDisturbanceType("无明显干扰");
        demo.setDisturbanceIntensity("轻微");

        demo.setStartTime("08:00");
        demo.setEndTime("09:00");
        demo.setScientificName("麻雀");
        demo.setLatinName("Passer montanus");
        demo.setOrderName("雀形目");
        demo.setFamilyName("雀科");

        demo.setCountAdult(5);
        demo.setCountJuvenile(0);
        demo.setDistanceMeasure(30.5);
        demo.setBehaviorType("觅食");
        List<BirdSurveyDetailExportExcelVO> list = Arrays.asList(demo);
        ExcelUtils.writeWithSheets(response, "鸟类监测导入模板-主表+样点-样线-分区细节.xls", Arrays.asList(
                new ExcelUtils.SheetWriteData("主表+样点-样线-分区细节", BirdSurveyDetailExportExcelVO.class, list),
                new ExcelUtils.SheetWriteData("填写说明", ImportTemplateGuideRow.class,
                        buildBirdTemplateGuideRows("主表+样点-样线-分区细节", "每行填写 1 条样点/样线观测明细；startTime、endTime 请按 HH:mm 或 HH:mm:ss 填写"))
        ));
    }

    @PostMapping("/import")
    @Operation(summary = "导入鸟类监测")
    @PreAuthorize("@ss.hasPermission('animal:bird-monitor:import')")
    public CommonResult<BirdMonitorImportRespVO> importExcel(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "templateType", required = false, defaultValue = "surveyDetail") String templateType,
            @RequestParam(value = "updateSupport", required = false, defaultValue = "false") Boolean updateSupport)
            throws Exception {
        try {
            List<Map<String, String>> dataList = parseBirdImportExcel(file, 0, 1);
            String detectedType = detectTemplateType(dataList);
            if (detectedType != null) {
                templateType = detectedType;
            }
            BirdMonitorImportRespVO respVO;
            if ("measurement".equalsIgnoreCase(templateType)) {
                respVO = monitorService.importMeasurementTemplate(dataList,
                        Boolean.TRUE.equals(updateSupport));
            } else if ("cameraTrap".equalsIgnoreCase(templateType)) {
                respVO = monitorService.importCameraTrapTemplate(dataList,
                        Boolean.TRUE.equals(updateSupport));
            } else if ("voiceprint".equalsIgnoreCase(templateType)) {
                respVO = monitorService.importVoiceprintTemplate(dataList,
                        Boolean.TRUE.equals(updateSupport));
            } else {
                List<BirdMonitorImportExcelVO> convertedList = convertBirdImportExcel(dataList);
                respVO = monitorService.importBirdMonitorList(convertedList,
                        Boolean.TRUE.equals(updateSupport));
            }
            return success(respVO);
        } catch (Exception e) {
            throw exception(BIRD_MONITOR_IMPORT_EXCEL_ERROR);
        }
    }

    private String detectTemplateType(List<Map<String, String>> dataList) {
        if (CollUtil.isEmpty(dataList)) {
            return null;
        }
        Set<String> keys = dataList.get(0).keySet();
        if (keys.contains("录音编号") || keys.contains("录音文件URL") || keys.contains("录音时长(秒)") || keys.contains("录音日期") || keys.contains("录音设备型号")) {
            return "voiceprint";
        }
        if (keys.contains("相机编号") || keys.contains("拍摄日期") || keys.contains("拍摄时间")) {
            return "cameraTrap";
        }
        if (keys.contains("体重(g)") || keys.contains("采集编号") || keys.contains("全长(cm)")) {
            return "measurement";
        }
        return null;
    }

    private List<Map<String, String>> parseBirdImportExcel(MultipartFile file, int sheetNo, int headRowNum) throws IOException {
        List<Map<String, String>> dataList = new ArrayList<>();
        List<String> headList = new ArrayList<>();
        EasyExcel.read(file.getInputStream())
                .sheet(sheetNo)
                .headRowNumber(headRowNum)
                .registerReadListener(new AnalysisEventListener<Map<Integer, Object>>() {
                    @Override
                    public void invokeHeadMap(Map<Integer, String> headMap, AnalysisContext context) {
                        headList.clear();
                        int maxIndex = headMap.keySet().stream().max(Integer::compareTo).orElse(-1);
                        for (int i = 0; i <= maxIndex; i++) {
                            headList.add(headMap.get(i));
                        }
                    }
                    @Override
                    public void invoke(Map<Integer, Object> rowData, AnalysisContext context) {
                        Map<String, String> dataMap = new LinkedHashMap<>();
                        rowData.forEach((index, cellValue) -> {
                            if (index < headList.size()) {
                                String head = headList.get(index);
                                if (head != null && !head.isEmpty()) {
                                    dataMap.put(head, stringifyExcelCell(cellValue));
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

    private String stringifyExcelCell(Object cellValue) {
        if (cellValue == null) {
            return null;
        }
        if (cellValue instanceof Date) {
            return ((Date) cellValue).toInstant()
                    .atZone(java.time.ZoneId.systemDefault())
                    .toLocalDateTime()
                    .format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        }
        if (cellValue instanceof java.time.LocalDateTime) {
            return ((java.time.LocalDateTime) cellValue)
                    .format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        }
        if (cellValue instanceof LocalDate) {
            return ((LocalDate) cellValue).format(java.time.format.DateTimeFormatter.ISO_LOCAL_DATE);
        }
        return String.valueOf(cellValue).trim();
    }

    private List<BirdMonitorImportExcelVO> convertBirdImportExcel(List<Map<String, String>> dataList) {
        List<BirdMonitorImportExcelVO> result = new ArrayList<>();
        for (Map<String, String> row : dataList) {
            if (row == null || row.isEmpty()) {
                continue;
            }
            BirdMonitorImportExcelVO vo = new BirdMonitorImportExcelVO();
            vo.setEventDate(row.get("日期"));
            vo.setObserver(row.get("观测/记录者"));
            vo.setLocationName(row.get("地点名称"));
            vo.setLongitude(parseDouble(row.get("经度")));
            vo.setLatitude(parseDouble(row.get("纬度")));
            vo.setAltitude(parseDouble(row.get("海拔")));
            vo.setWeather(row.get("天气"));
            vo.setTemperature(parseDouble(row.get("温度")));
            vo.setObservationGoal(row.get("观测目标"));
            vo.setObservationMethod(row.get("观测方法"));
            vo.setReportId(row.get("观测报告ID"));
            vo.setNotes(row.get("备注"));
            vo.setSampleCode(row.get("样方/线/点编号"));
            vo.setHabitatType(row.get("生境类型"));
            vo.setDisturbanceType(row.get("人为干扰类型"));
            vo.setStartTime(row.get("开始时间"));
            vo.setEndTime(row.get("结束时间"));
            String scientificName = row.get("种名(中文)");
            if (scientificName == null || scientificName.isEmpty()) {
                scientificName = row.get("种名");
            }
            vo.setScientificName(scientificName);
            vo.setLatinName(row.get("拉丁名"));
            vo.setOrderName(row.get("目"));
            vo.setFamilyName(row.get("科"));
            vo.setCountAdult(parseInteger(row.get("数量(成体)")));
            vo.setCountJuvenile(parseInteger(row.get("数量(幼体)")));
            vo.setDistanceMeasure(parseDouble(row.get("距离")));
            vo.setBehaviorType(row.get("行为类型"));
            result.add(vo);
        }
        return result;
    }

    private Double parseDouble(String value) {
        if (value == null) {
            return null;
        }
        String s = value.trim();
        if (s.isEmpty()) {
            return null;
        }
        try {
            return Double.valueOf(s);
        } catch (Exception e) {
            return null;
        }
    }

    private Integer parseInteger(String value) {
        if (value == null) {
            return null;
        }
        String s = value.trim();
        if (s.isEmpty()) {
            return null;
        }
        try {
            return Integer.valueOf(s);
        } catch (Exception e) {
            return null;
        }
    }

    private List<Long> parseIds(String ids) {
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
        return idList;
    }

    private List<monitorDO> getBirdMonitorListForExport(monitorPageReqVO pageReqVO, String ids) {
        List<Long> idList = parseIds(ids);
        if (CollUtil.isNotEmpty(idList)) {
            return monitorMapper.selectBatchIds(idList);
        } else {
            pageReqVO.setPageSize(PageParam.PAGE_SIZE_NONE);
            return monitorService.getmonitorPage(pageReqVO).getList();
        }
    }

    private Long parseLong(String value) {
        if (value == null) {
            return null;
        }
        String s = value.trim();
        if (s.isEmpty()) {
            return null;
        }
        try {
            return Long.valueOf(s);
        } catch (Exception e) {
            return null;
        }
    }

}
