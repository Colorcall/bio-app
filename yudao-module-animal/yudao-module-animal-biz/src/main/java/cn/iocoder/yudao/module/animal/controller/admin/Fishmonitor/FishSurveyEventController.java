package cn.iocoder.yudao.module.animal.controller.admin.Fishmonitor;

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

import org.springframework.web.multipart.MultipartFile;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

import cn.iocoder.yudao.framework.excel.core.util.ExcelUtils;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.context.AnalysisContext;
import com.alibaba.excel.event.AnalysisEventListener;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import cn.iocoder.yudao.framework.apilog.core.annotation.ApiAccessLog;
import static cn.iocoder.yudao.framework.apilog.core.enums.OperateTypeEnum.*;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.enums.ErrorCodeConstants_fish.*;

import cn.iocoder.yudao.module.animal.controller.admin.Fishmonitor.vo.*;
import cn.iocoder.yudao.module.animal.dal.dataobject.Fishmonitor.FishSurveyEventDO;
import cn.iocoder.yudao.module.animal.dal.dataobject.Fishmonitor.ObsEarlyResourceBDO;
import cn.iocoder.yudao.module.animal.dal.dataobject.Fishmonitor.ObsMarkRecapDDO;
import cn.iocoder.yudao.module.animal.dal.dataobject.Fishmonitor.ObsSonarCDO;
import cn.iocoder.yudao.module.animal.dal.dataobject.Fishmonitor.ObsAdultCatchADO;
import cn.iocoder.yudao.module.animal.service.Fishmonitor.FishSurveyEventService;

@Tag(name = "管理后台 - 鱼类监测-调查活动主表（A/B/C/D公共表头与环境参数）")
@RestController
@RequestMapping("/fish/survey-event")
@Validated
public class FishSurveyEventController {

    @Resource
    private FishSurveyEventService surveyEventService;

    private static class RawExcelReadResult {
        private Integer headerRowIndex;
        private Integer surveyDateIndex;
        private final Map<String, Integer> headerIndexMap = new HashMap<>();
        private final List<Map<Integer, String>> rows = new ArrayList<>();
    }

    private String normalizeHeader(String raw) {
        if (raw == null) {
            return null;
        }
        String v = raw;
        v = v.replaceAll("\\s+", "").trim();
        v = v.replace('（', '(').replace('）', ')');
        v = v.replace('：', ':');
        return v;
    }

    private RawExcelReadResult readRawExcel(MultipartFile file) throws IOException {
        RawExcelReadResult result = new RawExcelReadResult();
        EasyExcel.read(file.getInputStream())
                .autoCloseStream(false)
                .headRowNumber(0)
                .registerReadListener(new AnalysisEventListener<Map<Integer, String>>() {
                    @Override
                    public void invoke(Map<Integer, String> rowData, AnalysisContext context) {
                        // 先自动定位表头行：找到含“日期”的那一行
                        if (result.headerRowIndex == null) {
                            boolean isHeaderRow = false;
                            for (Map.Entry<Integer, String> entry : rowData.entrySet()) {
                                String normalized = normalizeHeader(entry.getValue());
                                if (StrUtil.isBlank(normalized)) {
                                    continue;
                                }
                                if ("日期".equals(normalized)) {
                                    isHeaderRow = true;
                                    break;
                                }
                            }
                            if (!isHeaderRow) {
                                return;
                            }
                            result.headerRowIndex = context.readRowHolder().getRowIndex();
                            for (Map.Entry<Integer, String> entry : rowData.entrySet()) {
                                String normalized = normalizeHeader(entry.getValue());
                                if (StrUtil.isBlank(normalized)) {
                                    continue;
                                }
                                result.headerIndexMap.putIfAbsent(normalized, entry.getKey());
                            }
                            result.surveyDateIndex = result.headerIndexMap.get("日期");
                            return;
                        }
                        // 表头行之后才认为是数据行
                        if (context.readRowHolder().getRowIndex() > result.headerRowIndex) {
                            result.rows.add(rowData);
                        }
                    }

                    @Override
                    public void doAfterAllAnalysed(AnalysisContext context) {
                    }
                })
                .sheet().doRead();
        return result;
    }

    private <T> List<T> readExcelByHeadRow(MultipartFile file, Class<T> head, int headRowNum) throws IOException {
        return EasyExcel.read(file.getInputStream(), head, null)
                .autoCloseStream(false)
                .headRowNumber(headRowNum)
                .sheet(0).doReadSync();
    }

    private <T> void fillSurveyDateIfBlank(List<T> list, RawExcelReadResult raw) {
        if (CollUtil.isEmpty(list) || raw == null || CollUtil.isEmpty(raw.rows)) {
            return;
        }
        for (int i = 0; i < list.size() && i < raw.rows.size(); i++) {
            T obj = list.get(i);
            if (obj == null) {
                continue;
            }
            Map<Integer, String> row = raw.rows.get(i);
            if (row == null) {
                continue;
            }
            for (java.lang.reflect.Field field : obj.getClass().getDeclaredFields()) {
                try {
                    com.alibaba.excel.annotation.ExcelProperty prop = field.getAnnotation(com.alibaba.excel.annotation.ExcelProperty.class);
                    if (prop == null) {
                        continue;
                    }
                    if (!String.class.equals(field.getType())) {
                        continue;
                    }
                    String fieldName = field.getName();
                    String getterName = "get" + Character.toUpperCase(fieldName.charAt(0)) + fieldName.substring(1);
                    Object current;
                    try {
                        current = obj.getClass().getMethod(getterName).invoke(obj);
                    } catch (NoSuchMethodException e) {
                        continue;
                    }
                    if (current != null && StrUtil.isNotBlank(String.valueOf(current))) {
                        continue;
                    }

                    Integer colIndex = null;
                    // surveyDate 优先使用识别到的“日期”列号（避免 index 与实际列不一致）
                    if ("surveyDate".equals(fieldName) && raw.surveyDateIndex != null && raw.surveyDateIndex >= 0) {
                        colIndex = raw.surveyDateIndex;
                    } else {
                        int idx = prop.index();
                        if (idx >= 0) {
                            colIndex = idx;
                        }
                    }
                    if (colIndex == null) {
                        String[] values = prop.value();
                        if (values != null && values.length > 0) {
                            String headerKey = normalizeHeader(values[0]);
                            if (StrUtil.isNotBlank(headerKey)) {
                                colIndex = raw.headerIndexMap.get(headerKey);
                            }
                        }
                    }
                    if (colIndex == null || colIndex < 0) {
                        continue;
                    }
                    String cellValue = row.get(colIndex);
                    if (StrUtil.isBlank(cellValue)) {
                        continue;
                    }
                    String setterName = "set" + Character.toUpperCase(fieldName.charAt(0)) + fieldName.substring(1);
                    try {
                        obj.getClass().getMethod(setterName, String.class).invoke(obj, cellValue);
                    } catch (NoSuchMethodException ignored) {
                        // ignore
                    }
                } catch (Exception ignore) {
                }
            }
        }
    }

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    private static class ImportTemplateGuideRow {
        @ExcelProperty("说明项")
        private String item;

        @ExcelProperty("说明内容")
        private String content;
    }

    private List<ImportTemplateGuideRow> buildFishTemplateGuideRows(String templateType, String childRule) {
        List<ImportTemplateGuideRow> rows = new ArrayList<>();
        rows.add(new ImportTemplateGuideRow("模板类型", "鱼类监测导入模板-" + templateType));
        rows.add(new ImportTemplateGuideRow("主表归并规则", "调查活动编号、调查类型、水体名称、断面/样点名称、日期、开始时间、观测人员同时一致时，归并为同一条主记录"));
        rows.add(new ImportTemplateGuideRow("一行数据含义", "每行代表 1 条子表明细；主表字段相同的多行会挂到同一条调查活动主记录下"));
        rows.add(new ImportTemplateGuideRow("表头要求", "请勿修改第 1 行表头名称、顺序和含义；系统按模板表头识别字段"));
        rows.add(new ImportTemplateGuideRow("日期格式", "日期请填写 yyyy-MM-dd；系统兼容 yyyy/M/d"));
        rows.add(new ImportTemplateGuideRow("时间格式", "开始时间请填写 HH:mm 或 HH:mm:ss"));
        rows.add(new ImportTemplateGuideRow("观测报告ID命名建议", "本模板中的观测报告ID（主记录编号，如 surveyCode）建议统一采用“FSH-模板类型代码-YYYYMMDD-6位流水号”格式，例如 FSH-A-20260316-000001；同一主记录多行保持一致，不同主记录不得重复。"));
        rows.add(new ImportTemplateGuideRow("下拉选项填写规则", "调查类型、发育阶段、取样方式、生境类型、行为类型等下拉选项字段，必须与系统“新增”页面中的可选项完全一致，不要自定义简写、别名或同义写法。"));
        rows.add(new ImportTemplateGuideRow("animal_id 填写规则", "animal_id 可留空；如填写，必须是基础物种表中已存在的 animal_id"));
        rows.add(new ImportTemplateGuideRow("关键字段建议", "参与主表归并的关键字段建议每行都填写完整，避免因空值导致拆分为不同主记录"));
        rows.add(new ImportTemplateGuideRow("更新导入规则", "勾选更新导入时，匹配到已有主记录会更新主表公共字段，并新增当前行子表明细"));
        rows.add(new ImportTemplateGuideRow("子表填写规则", childRule));
        rows.add(new ImportTemplateGuideRow("失败处理", "日期时间格式错误、animal_id 无效或关键字段缺失时，该行会导入失败"));
        return rows;
    }

    @PostMapping("/create")
    @Operation(summary = "创建鱼类监测-调查活动主表（A/B/C/D公共表头与环境参数）")
    @PreAuthorize("@ss.hasPermission('fish:survey-event:create')")
    public CommonResult<Long> createSurveyEvent(@Valid @RequestBody FishSurveyEventSaveReqVO createReqVO) {
        return success(surveyEventService.createSurveyEvent(createReqVO));
    }

    @PutMapping("/update")
    @Operation(summary = "更新鱼类监测-调查活动主表（A/B/C/D公共表头与环境参数）")
    @PreAuthorize("@ss.hasPermission('fish:survey-event:update')")
    public CommonResult<Boolean> updateSurveyEvent(@Valid @RequestBody FishSurveyEventSaveReqVO updateReqVO) {
        surveyEventService.updateSurveyEvent(updateReqVO);
        return success(true);
    }

    @DeleteMapping("/delete")
    @Operation(summary = "删除鱼类监测-调查活动主表（A/B/C/D公共表头与环境参数）")
    @Parameter(name = "id", description = "编号", required = true)
    @PreAuthorize("@ss.hasPermission('fish:survey-event:delete')")
    public CommonResult<Boolean> deleteSurveyEvent(@RequestParam("id") Long id) {
        surveyEventService.deleteSurveyEvent(id);
        return success(true);
    }

    @GetMapping("/get")
    @Operation(summary = "获得鱼类监测-调查活动主表（A/B/C/D公共表头与环境参数）")
    @Parameter(name = "id", description = "编号", required = true, example = "1024")
    @PreAuthorize("@ss.hasPermission('fish:survey-event:query')")
    public CommonResult<FishSurveyEventRespVO> getSurveyEvent(@RequestParam("id") Long id) {
        FishSurveyEventDO surveyEvent = surveyEventService.getSurveyEvent(id);
        return success(BeanUtils.toBean(surveyEvent, FishSurveyEventRespVO.class));
    }

    @GetMapping("/page")
    @Operation(summary = "获得鱼类监测-调查活动主表（A/B/C/D公共表头与环境参数）分页")
    @PreAuthorize("@ss.hasPermission('fish:survey-event:query')")
    public CommonResult<PageResult<FishSurveyEventRespVO>> getSurveyEventPage(@Valid FishSurveyEventPageReqVO pageReqVO) {
        PageResult<FishSurveyEventDO> pageResult = surveyEventService.getSurveyEventPage(pageReqVO);
        return success(BeanUtils.toBean(pageResult, FishSurveyEventRespVO.class));
    }

    @GetMapping("/export-excel")
    @Operation(summary = "导出鱼类监测-调查活动主表（A/B/C/D公共表头与环境参数） Excel")
    @PreAuthorize("@ss.hasPermission('fish:survey-event:export')")
    @ApiAccessLog(operateType = EXPORT)
    public void exportSurveyEventExcel(@Valid FishSurveyEventPageReqVO pageReqVO,
              @RequestParam(value = "ids", required = false) String ids,
              HttpServletResponse response) throws IOException {
        List<Long> idList = new ArrayList<>();
        if (StrUtil.isNotBlank(ids)) {
            String[] parts = ids.split(",");
            for (String part : parts) {
                if (StrUtil.isBlank(part)) {
                    continue;
                }
                try {
                    idList.add(Long.valueOf(part.trim()));
                } catch (NumberFormatException ignore) {
                }
            }
        }

        List<FishSurveyEventDO> list;
        if (CollUtil.isNotEmpty(idList)) {
            list = surveyEventService.getSurveyEventListByIds(idList);
        } else {
            pageReqVO.setPageSize(PageParam.PAGE_SIZE_NONE);
            list = surveyEventService.getSurveyEventPage(pageReqVO).getList();
        }
        // 导出 Excel
        ExcelUtils.write(response, "鱼类监测-调查活动主表（A/B/C/D公共表头与环境参数）.xls", "数据", FishSurveyEventRespVO.class,
                        BeanUtils.toBean(list, FishSurveyEventRespVO.class));
    }

    @GetMapping("/export-detail-excel")
    @Operation(summary = "导出鱼类监测（主表及子表多 Sheet）Excel")
    @PreAuthorize("@ss.hasPermission('fish:survey-event:export')")
    @ApiAccessLog(operateType = EXPORT)
    public void exportDetailExcel(@Valid FishSurveyEventPageReqVO pageReqVO,
                                  @RequestParam(value = "ids", required = false) String ids,
                                  HttpServletResponse response) throws IOException {
        List<Long> idList = new ArrayList<>();
        if (StrUtil.isNotBlank(ids)) {
            String[] parts = ids.split(",");
            for (String part : parts) {
                if (StrUtil.isBlank(part)) {
                    continue;
                }
                try {
                    idList.add(Long.valueOf(part.trim()));
                } catch (NumberFormatException ignore) {
                }
            }
        }

        List<FishSurveyEventDO> list;
        if (CollUtil.isNotEmpty(idList)) {
            list = surveyEventService.getSurveyEventListByIds(idList);
        } else {
            pageReqVO.setPageSize(PageParam.PAGE_SIZE_NONE);
            list = surveyEventService.getSurveyEventPage(pageReqVO).getList();
        }

        Map<Long, FishSurveyEventDO> eventMap = new HashMap<>();
        List<Long> eventIds = new ArrayList<>();
        for (FishSurveyEventDO event : list) {
            if (event == null || event.getId() == null) {
                continue;
            }
            eventIds.add(event.getId());
            eventMap.put(event.getId(), event);
        }

        List<FishAdultCatchAImportExcelVO> sheetA = new ArrayList<>();
        List<FishEarlyResourceBImportExcelVO> sheetB = new ArrayList<>();
        List<FishSonarCImportExcelVO> sheetC = new ArrayList<>();
        List<FishMarkRecapDImportExcelVO> sheetD = new ArrayList<>();
        if (CollUtil.isNotEmpty(eventIds)) {
            for (ObsAdultCatchADO child : surveyEventService.getObsAdultCatchAListByEventIds(eventIds)) {
                FishSurveyEventDO event = eventMap.get(child.getEventId());
                sheetA.add(FishAdultCatchAImportExcelVO.builder()
                        .surveyType(event == null ? null : event.getSurveyType())
                        .surveyCode(event == null ? null : event.getSurveyCode())
                        .waterBody(event == null ? null : event.getWaterBody())
                        .sectionName(event == null ? null : event.getSectionName())
                        .surveyDate(event == null || event.getSurveyDate() == null ? null : event.getSurveyDate().toString())
                        .timeStart(event == null || event.getTimeStart() == null ? null : event.getTimeStart().toString())
                        .observers(event == null ? null : event.getObservers())
                        .gpsLat(event == null || event.getGpsLat() == null ? null : event.getGpsLat().toString())
                        .gpsLon(event == null || event.getGpsLon() == null ? null : event.getGpsLon().toString())
                        .altitudeM(event == null || event.getAltitudeM() == null ? null : event.getAltitudeM().toString())
                        .weather(event == null ? null : event.getWeather())
                        .waterTempC(event == null || event.getWaterTempC() == null ? null : event.getWaterTempC().toString())
                        .phValue(event == null || event.getPhValue() == null ? null : event.getPhValue().toString())
                        .doValue(event == null || event.getDoValue() == null ? null : event.getDoValue().toString())
                        .transparencyCm(event == null || event.getTransparencyCm() == null ? null : event.getTransparencyCm().toString())
                        .conductivityUsCm(event == null || event.getConductivityUsCm() == null ? null : event.getConductivityUsCm().toString())
                        .substrateType(event == null ? null : event.getSubstrateType())
                        .habitatDesc(event == null ? null : event.getHabitatDesc())
                        .animalId(child.getAnimalId() == null ? null : child.getAnimalId().toString())
                        .chineseName(child.getChineseName())
                        .scientificName(child.getScientificName())
                        .gearMethod(child.getGearMethod())
                        .count(child.getCount() == null ? null : child.getCount().toString())
                        .weightTotalG(child.getWeightTotalG() == null ? null : child.getWeightTotalG().toString())
                        .specimenNo(child.getSpecimenNo())
                        .lengthTotalMm(child.getLengthTotalMm() == null ? null : child.getLengthTotalMm().toString())
                        .lengthBodyMm(child.getLengthBodyMm() == null ? null : child.getLengthBodyMm().toString())
                        .weightBodyG(child.getWeightBodyG() == null ? null : child.getWeightBodyG().toString())
                        .sex(child.getSex())
                        .maturityStage(child.getMaturityStage())
                        .intestineFullness(child.getIntestineFullness() == null ? null : child.getIntestineFullness().toString())
                        .photoFile(child.getPhotoFile())
                        .dnaSampleCode(child.getDnaSampleCode())
                        .remark(child.getRemark())
                        .build());
            }

            for (ObsEarlyResourceBDO child : surveyEventService.getObsEarlyResourceBListByEventIds(eventIds)) {
                FishSurveyEventDO event = eventMap.get(child.getEventId());
                sheetB.add(FishEarlyResourceBImportExcelVO.builder()
                        .surveyType(event == null ? null : event.getSurveyType())
                        .surveyCode(event == null ? null : event.getSurveyCode())
                        .waterBody(event == null ? null : event.getWaterBody())
                        .sectionName(event == null ? null : event.getSectionName())
                        .surveyDate(event == null || event.getSurveyDate() == null ? null : event.getSurveyDate().toString())
                        .timeStart(event == null || event.getTimeStart() == null ? null : event.getTimeStart().toString())
                        .observers(event == null ? null : event.getObservers())
                        .gpsLat(event == null || event.getGpsLat() == null ? null : event.getGpsLat().toString())
                        .gpsLon(event == null || event.getGpsLon() == null ? null : event.getGpsLon().toString())
                        .altitudeM(event == null || event.getAltitudeM() == null ? null : event.getAltitudeM().toString())
                        .weather(event == null ? null : event.getWeather())
                        .waterTempC(event == null || event.getWaterTempC() == null ? null : event.getWaterTempC().toString())
                        .phValue(event == null || event.getPhValue() == null ? null : event.getPhValue().toString())
                        .doValue(event == null || event.getDoValue() == null ? null : event.getDoValue().toString())
                        .transparencyCm(event == null || event.getTransparencyCm() == null ? null : event.getTransparencyCm().toString())
                        .conductivityUsCm(event == null || event.getConductivityUsCm() == null ? null : event.getConductivityUsCm().toString())
                        .substrateType(event == null ? null : event.getSubstrateType())
                        .habitatDesc(event == null ? null : event.getHabitatDesc())
                        .sectionPosition(child.getSectionPosition())
                        .waterLayer(child.getWaterLayer())
                        .waterDepthM(child.getWaterDepthM() == null ? null : child.getWaterDepthM().toString())
                        .flowVelocityMS(child.getFlowVelocityMS() == null ? null : child.getFlowVelocityMS().toString())
                        .netAngleDeg(child.getNetAngleDeg() == null ? null : child.getNetAngleDeg().toString())
                        .durationMin(child.getDurationMin() == null ? null : child.getDurationMin().toString())
                        .animalId(child.getAnimalId() == null ? null : child.getAnimalId().toString())
                        .chineseName(child.getChineseName())
                        .scientificName(child.getScientificName())
                        .eggCount(child.getEggCount() == null ? null : child.getEggCount().toString())
                        .larvaCount(child.getLarvaCount() == null ? null : child.getLarvaCount().toString())
                        .juvenileCount(child.getJuvenileCount() == null ? null : child.getJuvenileCount().toString())
                        .devStage(child.getDevStage())
                        .remark(child.getRemark())
                        .build());
            }

            for (ObsSonarCDO child : surveyEventService.getObsSonarCListByEventIds(eventIds)) {
                FishSurveyEventDO event = eventMap.get(child.getEventId());
                sheetC.add(FishSonarCImportExcelVO.builder()
                        .surveyType(event == null ? null : event.getSurveyType())
                        .surveyCode(event == null ? null : event.getSurveyCode())
                        .waterBody(event == null ? null : event.getWaterBody())
                        .sectionName(event == null ? null : event.getSectionName())
                        .surveyDate(event == null || event.getSurveyDate() == null ? null : event.getSurveyDate().toString())
                        .timeStart(event == null || event.getTimeStart() == null ? null : event.getTimeStart().toString())
                        .observers(event == null ? null : event.getObservers())
                        .gpsLat(event == null || event.getGpsLat() == null ? null : event.getGpsLat().toString())
                        .gpsLon(event == null || event.getGpsLon() == null ? null : event.getGpsLon().toString())
                        .altitudeM(event == null || event.getAltitudeM() == null ? null : event.getAltitudeM().toString())
                        .weather(event == null ? null : event.getWeather())
                        .waterTempC(event == null || event.getWaterTempC() == null ? null : event.getWaterTempC().toString())
                        .phValue(event == null || event.getPhValue() == null ? null : event.getPhValue().toString())
                        .doValue(event == null || event.getDoValue() == null ? null : event.getDoValue().toString())
                        .transparencyCm(event == null || event.getTransparencyCm() == null ? null : event.getTransparencyCm().toString())
                        .conductivityUsCm(event == null || event.getConductivityUsCm() == null ? null : event.getConductivityUsCm().toString())
                        .substrateType(event == null ? null : event.getSubstrateType())
                        .habitatDesc(event == null ? null : event.getHabitatDesc())
                        .timePoint(child.getTimePoint() == null ? null : child.getTimePoint().toString())
                        .latEnd(child.getLatEnd() == null ? null : child.getLatEnd().toString())
                        .lonEnd(child.getLonEnd() == null ? null : child.getLonEnd().toString())
                        .waterDepthM(child.getWaterDepthM() == null ? null : child.getWaterDepthM().toString())
                        .detectWidthM(child.getDetectWidthM() == null ? null : child.getDetectWidthM().toString())
                        .fishCountEcho(child.getFishCountEcho() == null ? null : child.getFishCountEcho().toString())
                        .remark(child.getRemark())
                        .build());
            }

            for (ObsMarkRecapDDO child : surveyEventService.getObsMarkRecapDListByEventIds(eventIds)) {
                FishSurveyEventDO event = eventMap.get(child.getEventId());
                sheetD.add(FishMarkRecapDImportExcelVO.builder()
                        .surveyType(event == null ? null : event.getSurveyType())
                        .surveyCode(event == null ? null : event.getSurveyCode())
                        .waterBody(event == null ? null : event.getWaterBody())
                        .sectionName(event == null ? null : event.getSectionName())
                        .surveyDate(event == null || event.getSurveyDate() == null ? null : event.getSurveyDate().toString())
                        .timeStart(event == null || event.getTimeStart() == null ? null : event.getTimeStart().toString())
                        .observers(event == null ? null : event.getObservers())
                        .gpsLat(event == null || event.getGpsLat() == null ? null : event.getGpsLat().toString())
                        .gpsLon(event == null || event.getGpsLon() == null ? null : event.getGpsLon().toString())
                        .altitudeM(event == null || event.getAltitudeM() == null ? null : event.getAltitudeM().toString())
                        .weather(event == null ? null : event.getWeather())
                        .waterTempC(event == null || event.getWaterTempC() == null ? null : event.getWaterTempC().toString())
                        .phValue(event == null || event.getPhValue() == null ? null : event.getPhValue().toString())
                        .doValue(event == null || event.getDoValue() == null ? null : event.getDoValue().toString())
                        .transparencyCm(event == null || event.getTransparencyCm() == null ? null : event.getTransparencyCm().toString())
                        .conductivityUsCm(event == null || event.getConductivityUsCm() == null ? null : event.getConductivityUsCm().toString())
                        .substrateType(event == null ? null : event.getSubstrateType())
                        .habitatDesc(event == null ? null : event.getHabitatDesc())
                        .tagCode(child.getTagCode())
                        .actionType(child.getActionType())
                        .animalId(child.getAnimalId() == null ? null : child.getAnimalId().toString())
                        .chineseName(child.getChineseName())
                        .scientificName(child.getScientificName())
                        .releaseCount(child.getReleaseCount() == null ? null : child.getReleaseCount().toString())
                        .releaseTime(child.getReleaseTime() == null ? null : child.getReleaseTime().toString())
                        .captureTotalCount(child.getCaptureTotalCount() == null ? null : child.getCaptureTotalCount().toString())
                        .captureTime(child.getCaptureTime() == null ? null : child.getCaptureTime().toString())
                        .recaptureMarkedCount(child.getRecaptureMarkedCount() == null ? null : child.getRecaptureMarkedCount().toString())
                        .notes(child.getNotes())
                        .build());
            }
        }

        List<ExcelUtils.SheetWriteData> sheets = new ArrayList<>();
        sheets.add(new ExcelUtils.SheetWriteData("主表", FishSurveyEventRespVO.class,
                BeanUtils.toBean(list, FishSurveyEventRespVO.class)));
        sheets.add(new ExcelUtils.SheetWriteData("表A", FishAdultCatchAImportExcelVO.class, sheetA));
        sheets.add(new ExcelUtils.SheetWriteData("表B", FishEarlyResourceBImportExcelVO.class, sheetB));
        sheets.add(new ExcelUtils.SheetWriteData("表C", FishSonarCImportExcelVO.class, sheetC));
        sheets.add(new ExcelUtils.SheetWriteData("表D", FishMarkRecapDImportExcelVO.class, sheetD));
        ExcelUtils.writeWithSheets(response, "鱼类监测-调查活动主表及子表.xls", sheets);
    }

     @GetMapping("/get-import-template")
     @Operation(summary = "获得导入 Excel 模板")
     @PreAuthorize("@ss.hasPermission('fish:survey-event:import')")
     public void getImportTemplate(@RequestParam(value = "templateType", required = false, defaultValue = "A") String templateType,
                                   HttpServletResponse response) throws IOException {
         String type = templateType == null ? "A" : templateType.trim().toUpperCase();
         if ("B".equals(type)) {
             FishEarlyResourceBImportExcelVO demo = FishEarlyResourceBImportExcelVO.builder()
                     .surveyType("早期资源")
                     .waterBody("示例水体")
                     .sectionName("断面1")
                     .surveyDate(java.time.LocalDate.now().toString())
                     .timeStart("08:00")
                     .observers("张三")
                     .sectionPosition("左岸")
                     .waterLayer("表层")
                     .eggCount("10")
                     .remark("示例记录")
                     .build();
             ExcelUtils.writeWithSheets(response, "鱼类监测导入模板-表B-早期资源.xls", Arrays.asList(
                     new ExcelUtils.SheetWriteData("表B", FishEarlyResourceBImportExcelVO.class, Arrays.asList(demo)),
                     new ExcelUtils.SheetWriteData("填写说明", ImportTemplateGuideRow.class,
                             buildFishTemplateGuideRows("表B-早期资源", "表B 每行填写 1 条鱼卵/仔鱼/幼鱼明细；同一主记录可填写多行不同采样位点或不同物种记录"))
             ));
             return;
         }
         if ("C".equals(type)) {
             FishSonarCImportExcelVO demo = FishSonarCImportExcelVO.builder()
                     .surveyType("声呐")
                     .waterBody("示例水体")
                     .sectionName("断面1")
                     .surveyDate(java.time.LocalDate.now().toString())
                     .timeStart("08:00")
                     .observers("张三")
                     .timePoint("08:30")
                     .fishCountEcho("5")
                     .remark("示例记录")
                     .build();
             ExcelUtils.writeWithSheets(response, "鱼类监测导入模板-表C-声呐探测.xls", Arrays.asList(
                     new ExcelUtils.SheetWriteData("表C", FishSonarCImportExcelVO.class, Arrays.asList(demo)),
                     new ExcelUtils.SheetWriteData("填写说明", ImportTemplateGuideRow.class,
                             buildFishTemplateGuideRows("表C-声呐探测", "表C 每行填写 1 条声呐探测明细；timePoint 为探测时点，建议填写 HH:mm 或 HH:mm:ss"))
             ));
             return;
         }
         if ("D".equals(type)) {
             FishMarkRecapDImportExcelVO demo = FishMarkRecapDImportExcelVO.builder()
                     .surveyType("标记重捕")
                     .waterBody("示例水体")
                     .sectionName("断面1")
                     .surveyDate(java.time.LocalDate.now().toString())
                     .timeStart("08:00")
                     .observers("张三")
                     .tagCode("TAG-001")
                     .actionType("放流")
                     .chineseName("示例鱼")
                     .releaseCount("100")
                     .releaseTime(java.time.LocalDate.now().toString() + " 08:30:00")
                     .captureTotalCount("50")
                     .captureTime(java.time.LocalDate.now().plusDays(30).toString() + " 09:00:00")
                     .recaptureMarkedCount("5")
                     .build();
             ExcelUtils.writeWithSheets(response, "鱼类监测导入模板-表D-标记重捕.xls", Arrays.asList(
                     new ExcelUtils.SheetWriteData("表D", FishMarkRecapDImportExcelVO.class, Arrays.asList(demo)),
                     new ExcelUtils.SheetWriteData("填写说明", ImportTemplateGuideRow.class,
                             buildFishTemplateGuideRows("表D-标记重捕", "表D 每行填写 1 条标记或重捕明细；tagCode 建议唯一，actionType 请填写放流/重捕等明确动作"))
             ));
             return;
         }
 
         FishAdultCatchAImportExcelVO demo = FishAdultCatchAImportExcelVO.builder()
                 .surveyType("渔获物")
                 .waterBody("示例水体")
                 .sectionName("断面1")
                 .surveyDate(java.time.LocalDate.now().toString())
                 .timeStart("08:00")
                 .observers("张三")
                 .chineseName("示例鱼")
                 .count("3")
                 .remark("示例记录")
                 .build();
         ExcelUtils.writeWithSheets(response, "鱼类监测导入模板-表A-渔获物与生物学测量.xls", Arrays.asList(
                 new ExcelUtils.SheetWriteData("表A", FishAdultCatchAImportExcelVO.class, Arrays.asList(demo)),
                 new ExcelUtils.SheetWriteData("填写说明", ImportTemplateGuideRow.class,
                         buildFishTemplateGuideRows("表A-渔获物与生物学测量", "表A 每行填写 1 条物种明细；可不填 animal_id，但中文名、学名、数量、渔具渔法等子表字段建议至少填写一部分"))
         ));
     }

     @PostMapping("/import")
     @Operation(summary = "导入鱼类监测")
     @PreAuthorize("@ss.hasPermission('fish:survey-event:import')")
     public CommonResult<FishSurveyEventImportRespVO> importExcel(
             @RequestParam("file") MultipartFile file,
             @RequestParam(value = "templateType", required = false, defaultValue = "A") String templateType,
             @RequestParam(value = "updateSupport", required = false, defaultValue = "false") Boolean updateSupport)
             throws Exception {
         try {
             String type = templateType == null ? "A" : templateType.trim().toUpperCase();
             boolean update = Boolean.TRUE.equals(updateSupport);
             FishSurveyEventImportRespVO respVO;
             RawExcelReadResult raw = readRawExcel(file);
             int headRowNum = (raw != null && raw.headerRowIndex != null && raw.headerRowIndex >= 0)
                     ? raw.headerRowIndex + 1 : 1;
             if ("B".equals(type)) {
                 List<FishEarlyResourceBImportExcelVO> list = readExcelByHeadRow(file, FishEarlyResourceBImportExcelVO.class, headRowNum);
                 fillSurveyDateIfBlank(list, raw);
                 respVO = surveyEventService.importEarlyResourceBList(list, update);
             } else if ("C".equals(type)) {
                 List<FishSonarCImportExcelVO> list = readExcelByHeadRow(file, FishSonarCImportExcelVO.class, headRowNum);
                 fillSurveyDateIfBlank(list, raw);
                 respVO = surveyEventService.importSonarCList(list, update);
             } else if ("D".equals(type)) {
                 List<FishMarkRecapDImportExcelVO> list = readExcelByHeadRow(file, FishMarkRecapDImportExcelVO.class, headRowNum);
                 fillSurveyDateIfBlank(list, raw);
                 respVO = surveyEventService.importMarkRecapDList(list, update);
             } else {
                 List<FishAdultCatchAImportExcelVO> list = readExcelByHeadRow(file, FishAdultCatchAImportExcelVO.class, headRowNum);
                 fillSurveyDateIfBlank(list, raw);
                 respVO = surveyEventService.importAdultCatchAList(list, update);
             }
             return success(respVO);
         } catch (Exception e) {
             throw exception(FISH_SURVEY_EVENT_IMPORT_EXCEL_ERROR);
         }
     }

    // ==================== 子表（鱼类监测-早期资源（鱼卵仔鱼，表B）） ====================

    @GetMapping("/obs-early-resource-b/list-by-event-id")
    @Operation(summary = "获得鱼类监测-早期资源（鱼卵仔鱼，表B）列表")
    @Parameter(name = "eventId", description = "关联主表ID(fish_survey_event.id)")
    @PreAuthorize("@ss.hasPermission('fish:survey-event:query')")
    public CommonResult<List<ObsEarlyResourceBDO>> getObsEarlyResourceBListByEventId(@RequestParam("eventId") Long eventId) {
        return success(surveyEventService.getObsEarlyResourceBListByEventId(eventId));
    }

    // ==================== 子表（鱼类监测-标记重捕（表D）） ====================

    @GetMapping("/obs-mark-recap-d/list-by-event-id")
    @Operation(summary = "获得鱼类监测-标记重捕（表D）列表")
    @Parameter(name = "eventId", description = "关联主表ID(fish_survey_event.id)")
    @PreAuthorize("@ss.hasPermission('fish:survey-event:query')")
    public CommonResult<List<ObsMarkRecapDDO>> getObsMarkRecapDListByEventId(@RequestParam("eventId") Long eventId) {
        return success(surveyEventService.getObsMarkRecapDListByEventId(eventId));
    }

    // ==================== 子表（鱼类监测-声呐探测（表C）） ====================

    @GetMapping("/obs-sonar-c/list-by-event-id")
    @Operation(summary = "获得鱼类监测-声呐探测（表C）列表")
    @Parameter(name = "eventId", description = "关联主表ID(fish_survey_event.id)")
    @PreAuthorize("@ss.hasPermission('fish:survey-event:query')")
    public CommonResult<List<ObsSonarCDO>> getObsSonarCListByEventId(@RequestParam("eventId") Long eventId) {
        return success(surveyEventService.getObsSonarCListByEventId(eventId));
    }

    // ==================== 子表（鱼类监测-渔获物与生物学测量（表A）） ====================

    @GetMapping("/obs-adult-catch-a/list-by-event-id")
    @Operation(summary = "获得鱼类监测-渔获物与生物学测量（表A）列表")
    @Parameter(name = "eventId", description = "关联主表ID(fish_survey_event.id)")
    @PreAuthorize("@ss.hasPermission('fish:survey-event:query')")
    public CommonResult<List<ObsAdultCatchADO>> getObsAdultCatchAListByEventId(@RequestParam("eventId") Long eventId) {
        return success(surveyEventService.getObsAdultCatchAListByEventId(eventId));
    }

}