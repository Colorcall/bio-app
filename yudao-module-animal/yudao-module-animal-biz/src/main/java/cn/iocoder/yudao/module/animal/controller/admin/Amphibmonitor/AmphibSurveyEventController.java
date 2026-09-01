package cn.iocoder.yudao.module.animal.controller.admin.Amphibmonitor;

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
import java.io.ByteArrayInputStream;

import org.springframework.web.multipart.MultipartFile;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

import cn.iocoder.yudao.framework.excel.core.util.ExcelUtils;

import cn.iocoder.yudao.framework.apilog.core.annotation.ApiAccessLog;
import static cn.iocoder.yudao.framework.apilog.core.enums.OperateTypeEnum.*;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.enums.ErrorCodeConstants_amphib.*;

import cn.iocoder.yudao.framework.common.exception.ServiceException;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.context.AnalysisContext;
import com.alibaba.excel.event.AnalysisEventListener;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import cn.iocoder.yudao.module.animal.controller.admin.Amphibmonitor.vo.*;
import cn.iocoder.yudao.module.animal.dal.dataobject.Amphibmonitor.AmphibSurveyEventDO;
import cn.iocoder.yudao.module.animal.dal.dataobject.Amphibmonitor.CameraTrapCDO;
import cn.iocoder.yudao.module.animal.dal.dataobject.Amphibmonitor.ObsGeneralADO;
import cn.iocoder.yudao.module.animal.dal.dataobject.Amphibmonitor.ObsMarkRecapBDO;
import cn.iocoder.yudao.module.animal.service.Amphibmonitor.AmphibSurveyEventService;

@Tag(name = "管理后台 - 两栖动物监测-调查活动主表（A/B/C公共信息）")
@RestController
@RequestMapping("/amphib/survey-event")
@Validated
@Slf4j
public class AmphibSurveyEventController {

    @Resource
    private AmphibSurveyEventService surveyEventService;

    private static class RawExcelReadResult {
        private Integer headerRowIndex;
        private Integer surveyDateIndex;
        private final Map<String, Integer> headerIndexMap = new HashMap<>();
        private final List<Map<Integer, String>> rows = new ArrayList<>();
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

    private boolean isHeaderRow(Map<Integer, String> rowData) {
        if (rowData == null || rowData.isEmpty()) {
            return false;
        }
        int hit = 0;
        for (String cell : rowData.values()) {
            String normalized = normalizeHeader(cell);
            if (StrUtil.isBlank(normalized)) {
                continue;
            }
            if (normalized.contains("日期")) {
                hit += 2;
                continue;
            }
            if (normalized.contains("调查类型")
                    || normalized.contains("观测样地名称")
                    || normalized.contains("样线/")
                    || normalized.contains("开始时间")
                    || normalized.contains("结束时间")
                    || normalized.contains("观测人员")) {
                hit++;
            }
        }
        return hit >= 2;
    }

    private RawExcelReadResult readRawExcel(byte[] fileBytes) throws IOException {
        RawExcelReadResult result = new RawExcelReadResult();
        EasyExcel.read(new ByteArrayInputStream(fileBytes))
                .autoCloseStream(true)
                .headRowNumber(0)
                .registerReadListener(new AnalysisEventListener<Map<Integer, String>>() {
                    @Override
                    public void invoke(Map<Integer, String> rowData, AnalysisContext context) {
                        if (result.headerRowIndex == null) {
                            if (!isHeaderRow(rowData)) {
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
                            if (result.surveyDateIndex == null) {
                                result.surveyDateIndex = 3;
                            }
                            return;
                        }
                        if (context.readRowHolder().getRowIndex() > result.headerRowIndex) {
                            result.rows.add(rowData);
                        }
                    }

                    @Override
                    public void doAfterAllAnalysed(AnalysisContext context) {
                    }
                })
                .sheet(0).doRead();
        return result;
    }

    private <T> List<T> readExcelByHeadRow(byte[] fileBytes, Class<T> head, int headRowNum) throws IOException {
        return EasyExcel.read(new ByteArrayInputStream(fileBytes), head, null)
                .autoCloseStream(true)
                .headRowNumber(headRowNum)
                .sheet(0)
                .doReadSync();
    }

    private <T> void fillFieldsIfBlank(List<T> list, RawExcelReadResult raw) {
        if (CollUtil.isEmpty(list) || raw == null || CollUtil.isEmpty(raw.rows)) {
            return;
        }
        for (int i = 0; i < list.size() && i < raw.rows.size(); i++) {
            T obj = list.get(i);
            T prevObj = i > 0 ? list.get(i - 1) : null;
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
                        if (!isCarryForwardField(fieldName) || prevObj == null) {
                            continue;
                        }
                        try {
                            String prevGetterName = "get" + Character.toUpperCase(fieldName.charAt(0)) + fieldName.substring(1);
                            Object prev = prevObj.getClass().getMethod(prevGetterName).invoke(prevObj);
                            if (prev == null || StrUtil.isBlank(String.valueOf(prev))) {
                                continue;
                            }
                            cellValue = String.valueOf(prev);
                        } catch (Exception ignored) {
                            continue;
                        }
                    }
                    String setterName = "set" + Character.toUpperCase(fieldName.charAt(0)) + fieldName.substring(1);
                    try {
                        obj.getClass().getMethod(setterName, String.class).invoke(obj, cellValue);
                    } catch (NoSuchMethodException ignored) {
                    }
                } catch (Exception ignore) {
                }
            }
        }
    }

    private boolean isCarryForwardField(String fieldName) {
        return "surveyCode".equals(fieldName) || "surveyDate".equals(fieldName)
                || "surveyType".equals(fieldName) || "siteName".equals(fieldName)
                || "sampleCode".equals(fieldName) || "startTime".equals(fieldName)
                || "endTime".equals(fieldName) || "observers".equals(fieldName)
                || "recorder".equals(fieldName) || "gpsStartLat".equals(fieldName)
                || "gpsStartLon".equals(fieldName) || "gpsEndLat".equals(fieldName)
                || "gpsEndLon".equals(fieldName) || "altitudeM".equals(fieldName)
                || "weather".equals(fieldName) || "airTempC".equals(fieldName)
                || "humidityPercent".equals(fieldName) || "waterTempC".equals(fieldName)
                || "waterPh".equals(fieldName) || "waterDepthCm".equals(fieldName)
                || "habitatType".equals(fieldName) || "shoreVegType".equals(fieldName)
                || "disturbance".equals(fieldName);
    }

    @PostMapping("/create")
    @Operation(summary = "创建两栖动物监测-调查活动主表（A/B/C公共信息）")
    @PreAuthorize("@ss.hasPermission('amphib:survey-event:create')")
    public CommonResult<Long> createSurveyEvent(@Valid @RequestBody AmphibSurveyEventSaveReqVO createReqVO) {
        return success(surveyEventService.createSurveyEvent(createReqVO));
    }

    @PutMapping("/update")
    @Operation(summary = "更新两栖动物监测-调查活动主表（A/B/C公共信息）")
    @PreAuthorize("@ss.hasPermission('amphib:survey-event:update')")
    public CommonResult<Boolean> updateSurveyEvent(@Valid @RequestBody AmphibSurveyEventSaveReqVO updateReqVO) {
        surveyEventService.updateSurveyEvent(updateReqVO);
        return success(true);
    }

    @DeleteMapping("/delete")
    @Operation(summary = "删除两栖动物监测-调查活动主表（A/B/C公共信息）")
    @Parameter(name = "id", description = "编号", required = true)
    @PreAuthorize("@ss.hasPermission('amphib:survey-event:delete')")
    public CommonResult<Boolean> deleteSurveyEvent(@RequestParam("id") Long id) {
        surveyEventService.deleteSurveyEvent(id);
        return success(true);
    }

    @GetMapping("/get")
    @Operation(summary = "获得两栖动物监测-调查活动主表（A/B/C公共信息）")
    @Parameter(name = "id", description = "编号", required = true, example = "1024")
    @PreAuthorize("@ss.hasPermission('amphib:survey-event:query')")
    public CommonResult<AmphibSurveyEventRespVO> getSurveyEvent(@RequestParam("id") Long id) {
        AmphibSurveyEventDO surveyEvent = surveyEventService.getSurveyEvent(id);
        return success(BeanUtils.toBean(surveyEvent, AmphibSurveyEventRespVO.class));
    }

    @GetMapping("/page")
    @Operation(summary = "获得两栖动物监测-调查活动主表（A/B/C公共信息）分页")
    @PreAuthorize("@ss.hasPermission('amphib:survey-event:query')")
    public CommonResult<PageResult<AmphibSurveyEventRespVO>> getSurveyEventPage(@Valid AmphibSurveyEventPageReqVO pageReqVO) {
        PageResult<AmphibSurveyEventDO> pageResult = surveyEventService.getSurveyEventPage(pageReqVO);
        return success(BeanUtils.toBean(pageResult, AmphibSurveyEventRespVO.class));
    }

    @GetMapping("/export-excel")
    @Operation(summary = "导出两栖动物监测-调查活动主表（A/B/C公共信息） Excel")
    @PreAuthorize("@ss.hasPermission('amphib:survey-event:export')")
    @ApiAccessLog(operateType = EXPORT)
    public void exportSurveyEventExcel(@Valid AmphibSurveyEventPageReqVO pageReqVO,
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

        List<AmphibSurveyEventDO> list;
        if (CollUtil.isNotEmpty(idList)) {
            list = surveyEventService.getSurveyEventListByIds(idList);
        } else {
            pageReqVO.setPageSize(PageParam.PAGE_SIZE_NONE);
            list = surveyEventService.getSurveyEventPage(pageReqVO).getList();
        }
        // 导出 Excel
        ExcelUtils.write(response, "两栖动物监测-调查活动主表（A/B/C公共信息）.xls", "数据", AmphibSurveyEventRespVO.class,
                BeanUtils.toBean(list, AmphibSurveyEventRespVO.class));
    }

    @GetMapping("/export-detail-excel")
    @Operation(summary = "导出两栖动物监测（主表及子表多 Sheet）Excel")
    @PreAuthorize("@ss.hasPermission('amphib:survey-event:export')")
    @ApiAccessLog(operateType = EXPORT)
    public void exportDetailExcel(@Valid AmphibSurveyEventPageReqVO pageReqVO,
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

        List<AmphibSurveyEventDO> list;
        if (CollUtil.isNotEmpty(idList)) {
            list = surveyEventService.getSurveyEventListByIds(idList);
        } else {
            pageReqVO.setPageSize(PageParam.PAGE_SIZE_NONE);
            list = surveyEventService.getSurveyEventPage(pageReqVO).getList();
        }

        Map<Long, AmphibSurveyEventDO> eventMap = new HashMap<>();
        List<Long> eventIds = new ArrayList<>();
        for (AmphibSurveyEventDO event : list) {
            if (event == null || event.getId() == null) {
                continue;
            }
            eventIds.add(event.getId());
            eventMap.put(event.getId(), event);
        }

        List<AmphibObsGeneralAImportExcelVO> sheetA = new ArrayList<>();
        if (CollUtil.isNotEmpty(eventIds)) {
            for (ObsGeneralADO child : surveyEventService.getObsGeneralAListByEventIds(eventIds)) {
                AmphibSurveyEventDO event = eventMap.get(child.getEventId());
                sheetA.add(AmphibObsGeneralAImportExcelVO.builder()
                        .surveyType(event == null ? null : event.getSurveyType())
                        .surveyCode(event == null ? null : event.getSurveyCode())
                        .siteName(event == null ? null : event.getSiteName())
                        .sampleCode(event == null ? null : event.getSampleCode())
                        .surveyDate(event == null || event.getSurveyDate() == null ? null : event.getSurveyDate().toString())
                        .startTime(event == null || event.getStartTime() == null ? null : event.getStartTime().toString())
                        .endTime(event == null || event.getEndTime() == null ? null : event.getEndTime().toString())
                        .observers(event == null ? null : event.getObservers())
                        .recorder(event == null ? null : event.getRecorder())
                        .gpsStartLat(event == null || event.getGpsStartLat() == null ? null : event.getGpsStartLat().toString())
                        .gpsStartLon(event == null || event.getGpsStartLon() == null ? null : event.getGpsStartLon().toString())
                        .gpsEndLat(event == null || event.getGpsEndLat() == null ? null : event.getGpsEndLat().toString())
                        .gpsEndLon(event == null || event.getGpsEndLon() == null ? null : event.getGpsEndLon().toString())
                        .altitudeM(event == null || event.getAltitudeM() == null ? null : event.getAltitudeM().toString())
                        .weather(event == null ? null : event.getWeather())
                        .airTempC(event == null || event.getAirTempC() == null ? null : event.getAirTempC().toString())
                        .humidityPercent(event == null || event.getHumidityPercent() == null ? null : event.getHumidityPercent().toString())
                        .waterTempC(event == null || event.getWaterTempC() == null ? null : event.getWaterTempC().toString())
                        .waterPh(event == null || event.getWaterPh() == null ? null : event.getWaterPh().toString())
                        .waterDepthCm(event == null || event.getWaterDepthCm() == null ? null : event.getWaterDepthCm().toString())
                        .habitatType(event == null ? null : event.getHabitatType())
                        .shoreVegType(event == null ? null : event.getShoreVegType())
                        .disturbance(event == null ? null : event.getDisturbance())
                        .animalId(child.getAnimalId() == null ? null : child.getAnimalId().toString())
                        .speciesCn(child.getSpeciesCn())
                        .speciesSci(child.getSpeciesSci())
                        .countAdult(child.getCountAdult() == null ? null : child.getCountAdult().toString())
                        .countSubadult(child.getCountSubadult() == null ? null : child.getCountSubadult().toString())
                        .countLarva(child.getCountLarva() == null ? null : child.getCountLarva().toString())
                        .countTadpole(child.getCountTadpole() == null ? null : child.getCountTadpole().toString())
                        .countEgg(child.getCountEgg() == null ? null : child.getCountEgg().toString())
                        .sex(child.getSex())
                        .bodyLengthCm(child.getBodyLengthCm() == null ? null : child.getBodyLengthCm().toString())
                        .bodyWeightG(child.getBodyWeightG() == null ? null : child.getBodyWeightG().toString())
                        .microHabitat(child.getMicroHabitat())
                        .behaviorType(child.getBehaviorType())
                        .notes(child.getNotes())
                        .build());
            }
        }

        List<AmphibObsMarkRecapBImportExcelVO> sheetB = new ArrayList<>();
        if (CollUtil.isNotEmpty(eventIds)) {
            for (ObsMarkRecapBDO child : surveyEventService.getObsMarkRecapBListByEventIds(eventIds)) {
                AmphibSurveyEventDO event = eventMap.get(child.getEventId());
                sheetB.add(AmphibObsMarkRecapBImportExcelVO.builder()
                        .surveyType(event == null ? null : event.getSurveyType())
                        .surveyCode(event == null ? null : event.getSurveyCode())
                        .siteName(event == null ? null : event.getSiteName())
                        .sampleCode(event == null ? null : event.getSampleCode())
                        .surveyDate(event == null || event.getSurveyDate() == null ? null : event.getSurveyDate().toString())
                        .startTime(event == null || event.getStartTime() == null ? null : event.getStartTime().toString())
                        .endTime(event == null || event.getEndTime() == null ? null : event.getEndTime().toString())
                        .observers(event == null ? null : event.getObservers())
                        .recorder(event == null ? null : event.getRecorder())
                        .gpsStartLat(event == null || event.getGpsStartLat() == null ? null : event.getGpsStartLat().toString())
                        .gpsStartLon(event == null || event.getGpsStartLon() == null ? null : event.getGpsStartLon().toString())
                        .gpsEndLat(event == null || event.getGpsEndLat() == null ? null : event.getGpsEndLat().toString())
                        .gpsEndLon(event == null || event.getGpsEndLon() == null ? null : event.getGpsEndLon().toString())
                        .altitudeM(event == null || event.getAltitudeM() == null ? null : event.getAltitudeM().toString())
                        .weather(event == null ? null : event.getWeather())
                        .airTempC(event == null || event.getAirTempC() == null ? null : event.getAirTempC().toString())
                        .humidityPercent(event == null || event.getHumidityPercent() == null ? null : event.getHumidityPercent().toString())
                        .waterTempC(event == null || event.getWaterTempC() == null ? null : event.getWaterTempC().toString())
                        .waterPh(event == null || event.getWaterPh() == null ? null : event.getWaterPh().toString())
                        .waterDepthCm(event == null || event.getWaterDepthCm() == null ? null : event.getWaterDepthCm().toString())
                        .habitatType(event == null ? null : event.getHabitatType())
                        .shoreVegType(event == null ? null : event.getShoreVegType())
                        .disturbance(event == null ? null : event.getDisturbance())
                        .animalId(child.getAnimalId() == null ? null : child.getAnimalId().toString())
                        .speciesCn(child.getSpeciesCn())
                        .speciesSci(child.getSpeciesSci())
                        .sex(child.getSex())
                        .markId(child.getMarkId())
                        .captureType(child.getCaptureType())
                        .recaptureTime(child.getRecaptureTime() == null ? null : child.getRecaptureTime().toString())
                        .recapMarkId(child.getRecapMarkId())
                        .habitatDetail(child.getHabitatDetail())
                        .notes(child.getNotes())
                        .build());
            }
        }

        List<AmphibCameraTrapCImportExcelVO> sheetC = new ArrayList<>();
        if (CollUtil.isNotEmpty(eventIds)) {
            for (CameraTrapCDO child : surveyEventService.getCameraTrapCListByEventIds(eventIds)) {
                AmphibSurveyEventDO event = eventMap.get(child.getEventId());
                sheetC.add(AmphibCameraTrapCImportExcelVO.builder()
                        .surveyType(event == null ? null : event.getSurveyType())
                        .surveyCode(event == null ? null : event.getSurveyCode())
                        .siteName(event == null ? null : event.getSiteName())
                        .sampleCode(event == null ? null : event.getSampleCode())
                        .surveyDate(event == null || event.getSurveyDate() == null ? null : event.getSurveyDate().toString())
                        .startTime(event == null || event.getStartTime() == null ? null : event.getStartTime().toString())
                        .endTime(event == null || event.getEndTime() == null ? null : event.getEndTime().toString())
                        .observers(event == null ? null : event.getObservers())
                        .recorder(event == null ? null : event.getRecorder())
                        .gpsStartLat(event == null || event.getGpsStartLat() == null ? null : event.getGpsStartLat().toString())
                        .gpsStartLon(event == null || event.getGpsStartLon() == null ? null : event.getGpsStartLon().toString())
                        .gpsEndLat(event == null || event.getGpsEndLat() == null ? null : event.getGpsEndLat().toString())
                        .gpsEndLon(event == null || event.getGpsEndLon() == null ? null : event.getGpsEndLon().toString())
                        .altitudeM(event == null || event.getAltitudeM() == null ? null : event.getAltitudeM().toString())
                        .weather(event == null ? null : event.getWeather())
                        .airTempC(event == null || event.getAirTempC() == null ? null : event.getAirTempC().toString())
                        .humidityPercent(event == null || event.getHumidityPercent() == null ? null : event.getHumidityPercent().toString())
                        .waterTempC(event == null || event.getWaterTempC() == null ? null : event.getWaterTempC().toString())
                        .waterPh(event == null || event.getWaterPh() == null ? null : event.getWaterPh().toString())
                        .waterDepthCm(event == null || event.getWaterDepthCm() == null ? null : event.getWaterDepthCm().toString())
                        .habitatType(event == null ? null : event.getHabitatType())
                        .shoreVegType(event == null ? null : event.getShoreVegType())
                        .disturbance(event == null ? null : event.getDisturbance())
                        .cameraCode(child.getCameraCode())
                        .fileName(child.getFileName())
                        .fileType(child.getFileType())
                        .shootTime(child.getShootTime() == null ? null : child.getShootTime().toString())
                        .animalId(child.getAnimalId() == null ? null : child.getAnimalId().toString())
                        .chineseName(child.getChineseName())
                        .scientificName(child.getScientificName())
                        .count(child.getCount() == null ? null : child.getCount().toString())
                        .isEffective(child.getIsEffective())
                        .notes(child.getNotes())
                        .build());
            }
        }

        List<ExcelUtils.SheetWriteData> sheets = new ArrayList<>();
        sheets.add(new ExcelUtils.SheetWriteData("主表", AmphibSurveyEventRespVO.class,
                BeanUtils.toBean(list, AmphibSurveyEventRespVO.class)));
        sheets.add(new ExcelUtils.SheetWriteData("表A", AmphibObsGeneralAImportExcelVO.class, sheetA));
        sheets.add(new ExcelUtils.SheetWriteData("表B", AmphibObsMarkRecapBImportExcelVO.class, sheetB));
        sheets.add(new ExcelUtils.SheetWriteData("表C", AmphibCameraTrapCImportExcelVO.class, sheetC));
        ExcelUtils.writeWithSheets(response, "两栖动物监测-调查活动主表及子表.xls", sheets);
    }

    @GetMapping("/get-import-template")
    @Operation(summary = "获得导入 Excel 模板")
    @PreAuthorize("@ss.hasPermission('amphib:survey-event:import')")
    public void getImportTemplate(@RequestParam(value = "templateType", required = false, defaultValue = "A") String templateType,
                                  HttpServletResponse response) throws IOException {
        String type = templateType == null ? "A" : templateType.trim().toUpperCase();
        if ("B".equals(type)) {

            AmphibObsMarkRecapBImportExcelVO demo = AmphibObsMarkRecapBImportExcelVO.builder()
                    .surveyType("标记重捕")
                    .siteName("示例样地")
                    .sampleCode("T001")
                    .surveyDate(java.time.LocalDate.now().toString())
                    .startTime("08:00")
                    .endTime("10:00")
                    .observers("张三")
                    .markId("M-001")
                    .captureType("初捕")
                    .notes("示例记录")
                    .build();
            ExcelUtils.writeWithSheets(response, "两栖动物监测导入模板-表B-标记重捕.xls", Arrays.asList(
                    new ExcelUtils.SheetWriteData("表B", AmphibObsMarkRecapBImportExcelVO.class, Arrays.asList(demo)),
                    new ExcelUtils.SheetWriteData("填写说明", ImportTemplateGuideRow.class,
                            buildAmphibTemplateGuideRows("表B-标记重捕", "表B 每行填写 1 条标记重捕明细；markId 建议唯一，captureType 请填写初捕/重捕等明确类型"))
            ));
            return;
        }
        if ("C".equals(type)) {

            AmphibCameraTrapCImportExcelVO demo = AmphibCameraTrapCImportExcelVO.builder()
                    .surveyType("红外相机")
                    .siteName("示例样地")
                    .sampleCode("C001")
                    .surveyDate(java.time.LocalDate.now().toString())
                    .startTime("08:00")
                    .endTime("10:00")
                    .observers("张三")
                    .cameraCode("CAM-01")
                    .fileName("IMG_0001")
                    .fileType("jpg")
                    .shootTime(java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")))
                    .chineseName("示例物种")
                    .count("1")
                    .notes("示例记录")
                    .build();
            ExcelUtils.writeWithSheets(response, "两栖动物监测导入模板-表C-红外相机记录.xls", Arrays.asList(
                    new ExcelUtils.SheetWriteData("表C", AmphibCameraTrapCImportExcelVO.class, Arrays.asList(demo)),
                    new ExcelUtils.SheetWriteData("填写说明", ImportTemplateGuideRow.class,
                            buildAmphibTemplateGuideRows("表C-红外相机记录", "表C 每行填写 1 条红外相机明细；shootTime 建议填写 yyyy-MM-dd HH:mm:ss"))
            ));
            return;
        }

        AmphibObsGeneralAImportExcelVO demo = AmphibObsGeneralAImportExcelVO.builder()
                .surveyType("样线法")
                .siteName("示例样地")
                .sampleCode("L001")
                .surveyDate(java.time.LocalDate.now().toString())
                .startTime("08:00")
                .endTime("10:00")
                .observers("张三")
                .speciesCn("示例物种")
                .countAdult("1")
                .notes("示例记录")
                .build();
        ExcelUtils.writeWithSheets(response, "两栖动物监测导入模板-表A-常规观测记录.xls", Arrays.asList(
                new ExcelUtils.SheetWriteData("表A", AmphibObsGeneralAImportExcelVO.class, Arrays.asList(demo)),
                new ExcelUtils.SheetWriteData("填写说明", ImportTemplateGuideRow.class,
                        buildAmphibTemplateGuideRows("表A-常规观测记录", "表A 每行填写 1 条常规观测明细；可不填 animal_id，但中文名、学名、数量等子表字段建议至少填写一部分"))
        ));
    }

    @PostMapping("/import")
    @Operation(summary = "导入两栖动物监测")
    @PreAuthorize("@ss.hasPermission('amphib:survey-event:import')")
    public CommonResult<AmphibSurveyEventImportRespVO> importExcel(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "templateType", required = false, defaultValue = "A") String templateType,
            @RequestParam(value = "updateSupport", required = false, defaultValue = "false") Boolean updateSupport)
            throws Exception {
        try {
            String type = templateType == null ? "A" : templateType.trim().toUpperCase();
            boolean update = Boolean.TRUE.equals(updateSupport);
            AmphibSurveyEventImportRespVO respVO;
            byte[] fileBytes = file.getBytes();
            RawExcelReadResult raw = readRawExcel(fileBytes);
            int headRowNum = (raw != null && raw.headerRowIndex != null && raw.headerRowIndex >= 0)
                    ? raw.headerRowIndex + 1 : 1;
            if ("B".equals(type)) {
                List<AmphibObsMarkRecapBImportExcelVO> list = readExcelByHeadRow(fileBytes, AmphibObsMarkRecapBImportExcelVO.class, headRowNum);
                fillFieldsIfBlank(list, raw);
                respVO = surveyEventService.importObsMarkRecapBList(list, update);
            } else if ("C".equals(type)) {
                List<AmphibCameraTrapCImportExcelVO> list = readExcelByHeadRow(fileBytes, AmphibCameraTrapCImportExcelVO.class, headRowNum);
                fillFieldsIfBlank(list, raw);
                respVO = surveyEventService.importCameraTrapCList(list, update);
            } else {
                List<AmphibObsGeneralAImportExcelVO> list = readExcelByHeadRow(fileBytes, AmphibObsGeneralAImportExcelVO.class, headRowNum);
                fillFieldsIfBlank(list, raw);
                respVO = surveyEventService.importObsGeneralAList(list, update);
            }
            return success(respVO);
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            log.error("[importExcel][两栖导入失败 templateType({}) updateSupport({})]", templateType, updateSupport, e);
            throw exception(AMPHIB_SURVEY_EVENT_IMPORT_EXCEL_ERROR);
        }
    }

    // ==================== 子表（两栖动物监测-红外相机记录（表C）） ====================

    @GetMapping("/camera-trap-c/list-by-event-id")
    @Operation(summary = "获得两栖动物监测-红外相机记录（表C）列表")
    @Parameter(name = "eventId", description = "关联主表ID(amphib_survey_event.id)")
    @PreAuthorize("@ss.hasPermission('amphib:survey-event:query')")
    public CommonResult<List<CameraTrapCDO>> getCameraTrapCListByEventId(@RequestParam("eventId") Long eventId) {
        return success(surveyEventService.getCameraTrapCListByEventId(eventId));
    }

    // ==================== 子表（两栖动物监测-常规观测记录（表A）） ====================

    @GetMapping("/obs-general-a/list-by-event-id")
    @Operation(summary = "获得两栖动物监测-常规观测记录（表A）列表")
    @Parameter(name = "eventId", description = "关联主表ID(amphib_survey_event.id)")
    @PreAuthorize("@ss.hasPermission('amphib:survey-event:query')")
    public CommonResult<List<ObsGeneralADO>> getObsGeneralAListByEventId(@RequestParam("eventId") Long eventId) {
        return success(surveyEventService.getObsGeneralAListByEventId(eventId));
    }

    // ==================== 子表（两栖动物监测-标记重捕记录（表B）） ====================

    @GetMapping("/obs-mark-recap-b/list-by-event-id")
    @Operation(summary = "获得两栖动物监测-标记重捕记录（表B）列表")
    @Parameter(name = "eventId", description = "关联主表ID(amphib_survey_event.id)")
    @PreAuthorize("@ss.hasPermission('amphib:survey-event:query')")
    public CommonResult<List<ObsMarkRecapBDO>> getObsMarkRecapBListByEventId(@RequestParam("eventId") Long eventId) {
        return success(surveyEventService.getObsMarkRecapBListByEventId(eventId));
    }

    private List<ImportTemplateGuideRow> buildAmphibTemplateGuideRows(String sheetName, String hint) {
        List<ImportTemplateGuideRow> rows = new ArrayList<>();
        rows.add(new ImportTemplateGuideRow("模板名称", sheetName));
        rows.add(new ImportTemplateGuideRow("填写说明", hint));
        rows.add(new ImportTemplateGuideRow("主表归并规则", "调查活动编号、调查类型、观测样地名称、样线/样方/陷阱编号、日期、开始时间、结束时间、观测人员、记录人员同时一致时，归并为同一条主记录"));
        rows.add(new ImportTemplateGuideRow("注意事项1", "请勿修改表头（第一行），否则将导致导入失败"));
        rows.add(new ImportTemplateGuideRow("注意事项2", "日期格式：yyyy-MM-dd（兼容 yyyy/M/d），时间格式：HH:mm:ss 或 HH:mm"));
        rows.add(new ImportTemplateGuideRow("注意事项3", "调查类型(surveyType)请填写：A(常规观测)/B(标记重捕)/C(红外相机)"));
        return rows;
    }

}