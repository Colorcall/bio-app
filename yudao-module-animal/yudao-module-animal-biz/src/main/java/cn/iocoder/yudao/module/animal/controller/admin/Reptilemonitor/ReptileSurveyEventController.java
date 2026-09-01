package cn.iocoder.yudao.module.animal.controller.admin.Reptilemonitor;

import org.springframework.web.bind.annotation.*;
import javax.annotation.Resource;
import org.springframework.validation.annotation.Validated;
import org.springframework.security.access.prepost.PreAuthorize;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.*;
import io.swagger.v3.oas.annotations.Operation;


import javax.validation.*;
import javax.servlet.http.*;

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

 import cn.iocoder.yudao.framework.apilog.core.annotation.ApiAccessLog;
 import static cn.iocoder.yudao.framework.apilog.core.enums.OperateTypeEnum.*;

  import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
  import static cn.iocoder.yudao.module.enums.ErrorCodeConstants_reptile.*;

 import cn.iocoder.yudao.framework.common.exception.ServiceException;

 import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.annotation.ExcelProperty;

 import com.alibaba.excel.context.AnalysisContext;
 import com.alibaba.excel.event.AnalysisEventListener;
import lombok.NoArgsConstructor;
import lombok.Data;
import lombok.AllArgsConstructor;

import cn.iocoder.yudao.module.animal.controller.admin.Reptilemonitor.vo.*;
import cn.iocoder.yudao.module.animal.dal.dataobject.Reptilemonitor.ReptileSurveyEventDO;
import cn.iocoder.yudao.module.animal.dal.dataobject.Reptilemonitor.CameraTrapCDO;
import cn.iocoder.yudao.module.animal.dal.dataobject.Reptilemonitor.ObsGeneralADO;
import cn.iocoder.yudao.module.animal.dal.dataobject.Reptilemonitor.ObsRecaptureBDO;
import cn.iocoder.yudao.module.animal.service.Reptilemonitor.ReptileSurveyEventService;

@Tag(name = "管理后台 - 爬行动物监测-调查活动主表（A/B/C公共信息）")
@RestController
@RequestMapping("/reptile/survey-event")
@Validated
public class ReptileSurveyEventController {

    @Resource
    private ReptileSurveyEventService surveyEventService;

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    private static class ImportTemplateGuideRow {
        @ExcelProperty("说明项")
        private String item;

        @ExcelProperty("说明内容")
        private String content;
    }

    private List<ImportTemplateGuideRow> buildReptileTemplateGuideRows(String templateType, String childRule) {
        List<ImportTemplateGuideRow> rows = new ArrayList<>();
        rows.add(new ImportTemplateGuideRow("模板类型", "爬行动物监测导入模板-" + templateType));
        rows.add(new ImportTemplateGuideRow("主表归并规则", "调查活动编号、调查类型、观测样地名称、样线/样方/陷阱编号、日期、开始时间、结束时间、观测人员、记录人员同时一致时，归并为同一条主记录"));
        rows.add(new ImportTemplateGuideRow("一行数据含义", "每行代表 1 条子表明细；主表字段相同的多行会挂到同一条调查活动主记录下"));
        rows.add(new ImportTemplateGuideRow("表头要求", "请勿修改第 1 行表头名称、顺序和含义；系统按模板表头识别字段"));
        rows.add(new ImportTemplateGuideRow("日期格式", "日期请填写 yyyy-MM-dd；系统兼容 yyyy/M/d"));
        rows.add(new ImportTemplateGuideRow("时间格式", "开始时间、结束时间请填写 HH:mm 或 HH:mm:ss"));
        rows.add(new ImportTemplateGuideRow("观测报告ID命名建议", "本模板中的观测报告ID（主记录编号，如 surveyCode）建议统一采用“REP-模板类型代码-YYYYMMDD-6位流水号”格式，例如 REP-A-20260316-000001；同一主记录多行保持一致，不同主记录不得重复。"));
        rows.add(new ImportTemplateGuideRow("下拉选项填写规则", "调查类型、性别、生境类型、行为类型、isRecapture 对应枚举值等字段，必须与系统“新增”页面中的可选项或约定值完全一致，不要自定义简写、别名或同义写法。"));
        rows.add(new ImportTemplateGuideRow("animal_id 填写规则", "animal_id 可留空；如填写，必须是基础物种表中已存在的 animal_id"));
        rows.add(new ImportTemplateGuideRow("关键字段建议", "参与主表归并的 9 个字段建议每行都填写完整，避免因空值导致拆分为不同主记录"));
        rows.add(new ImportTemplateGuideRow("更新导入规则", "勾选更新导入时，匹配到已有主记录会更新主表公共字段，并新增当前行子表明细"));
        rows.add(new ImportTemplateGuideRow("子表填写规则", childRule));
        rows.add(new ImportTemplateGuideRow("失败处理", "日期时间格式错误、animal_id 无效或关键字段缺失时，该行会导入失败"));
        return rows;
    }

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
             // 核心必填字段判定
             if (normalized.contains("日期")) {
                 hit += 2;
                 continue;
             }
             if (normalized.equals("调查类型") || normalized.contains("类型")
                     || normalized.contains("地点") || normalized.contains("样地")
                     || normalized.contains("样线") || normalized.contains("样方") || normalized.contains("陷阱")
                     || normalized.contains("时间")
                     || normalized.contains("观测者") || normalized.contains("记录人")) {
                 hit++;
             }
         }
         return hit >= 2;
     }

     private RawExcelReadResult readRawExcel(MultipartFile file) throws IOException {
         RawExcelReadResult result = new RawExcelReadResult();
         EasyExcel.read(file.getInputStream())
                 .autoCloseStream(false)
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
                 .sheet().doRead();
         return result;
     }

     private <T> List<T> readExcelByHeadRow(MultipartFile file, Class<T> head, int headRowNum) throws IOException {
         return EasyExcel.read(file.getInputStream(), head, null)
                 .autoCloseStream(false)
                 .headRowNumber(headRowNum)
                 .sheet(0).doReadSync();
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
                 || "windLevel".equals(fieldName) || "disturbance".equals(fieldName)
                 || "waterTempC".equals(fieldName) || "waterPh".equals(fieldName)
                 || "waterDepthM".equals(fieldName) || "shoreVeg".equals(fieldName);
     }

    @PostMapping("/import")
    @Operation(summary = "导入爬行动物监测")
    @PreAuthorize("@ss.hasPermission('reptile:survey-event:import')")
    public CommonResult<ReptileSurveyEventImportRespVO> importExcel(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "templateType", required = false, defaultValue = "A") String templateType,
            @RequestParam(value = "updateSupport", required = false, defaultValue = "false") Boolean updateSupport)
            throws Exception {
        try {
            String type = templateType == null ? "A" : templateType.trim().toUpperCase();
            boolean update = Boolean.TRUE.equals(updateSupport);
            ReptileSurveyEventImportRespVO respVO;
            RawExcelReadResult raw = readRawExcel(file);
            int headRowNum = (raw != null && raw.headerRowIndex != null && raw.headerRowIndex >= 0)
                    ? raw.headerRowIndex + 1 : 1;
            if ("B".equals(type)) {
                List<ReptileObsRecaptureBImportExcelVO> list = readExcelByHeadRow(file, ReptileObsRecaptureBImportExcelVO.class, headRowNum);
                fillFieldsIfBlank(list, raw);
                respVO = surveyEventService.importObsRecaptureBList(list, update);
            } else if ("C".equals(type)) {
                List<ReptileCameraTrapCImportExcelVO> list = readExcelByHeadRow(file, ReptileCameraTrapCImportExcelVO.class, headRowNum);
                fillFieldsIfBlank(list, raw);
                respVO = surveyEventService.importCameraTrapCList(list, update);
            } else {
                List<ReptileObsGeneralAImportExcelVO> list = readExcelByHeadRow(file, ReptileObsGeneralAImportExcelVO.class, headRowNum);
                fillFieldsIfBlank(list, raw);
                respVO = surveyEventService.importObsGeneralAList(list, update);
            }
            return success(respVO);
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            e.printStackTrace();
            throw exception(REPTILE_SURVEY_EVENT_IMPORT_EXCEL_ERROR);
        }
    }

    @PostMapping("/create")
    @Operation(summary = "创建爬行动物监测-调查活动主表（A/B/C公共信息）")
    @PreAuthorize("@ss.hasPermission('reptile:survey-event:create')")
    public CommonResult<Long> createSurveyEvent(@Valid @RequestBody ReptileSurveyEventSaveReqVO createReqVO) {
        return success(surveyEventService.createSurveyEvent(createReqVO));
    }

    @PutMapping("/update")
    @Operation(summary = "更新爬行动物监测-调查活动主表（A/B/C公共信息）")
    @PreAuthorize("@ss.hasPermission('reptile:survey-event:update')")
    public CommonResult<Boolean> updateSurveyEvent(@Valid @RequestBody ReptileSurveyEventSaveReqVO updateReqVO) {
        surveyEventService.updateSurveyEvent(updateReqVO);
        return success(true);
    }

    @DeleteMapping("/delete")
    @Operation(summary = "删除爬行动物监测-调查活动主表（A/B/C公共信息）")
    @Parameter(name = "id", description = "编号", required = true)
    @PreAuthorize("@ss.hasPermission('reptile:survey-event:delete')")
    public CommonResult<Boolean> deleteSurveyEvent(@RequestParam("id") Long id) {
        surveyEventService.deleteSurveyEvent(id);
        return success(true);
    }

    @GetMapping("/get")
    @Operation(summary = "获得爬行动物监测-调查活动主表（A/B/C公共信息）")
    @Parameter(name = "id", description = "编号", required = true, example = "1024")
    @PreAuthorize("@ss.hasPermission('reptile:survey-event:query')")
    public CommonResult<ReptileSurveyEventRespVO> getSurveyEvent(@RequestParam("id") Long id) {
        ReptileSurveyEventDO surveyEvent = surveyEventService.getSurveyEvent(id);
        return success(BeanUtils.toBean(surveyEvent, ReptileSurveyEventRespVO.class));
    }

    @GetMapping("/page")
    @Operation(summary = "获得爬行动物监测-调查活动主表（A/B/C公共信息）分页")
    @PreAuthorize("@ss.hasPermission('reptile:survey-event:query')")
    public CommonResult<PageResult<ReptileSurveyEventRespVO>> getSurveyEventPage(@Valid ReptileSurveyEventPageReqVO pageReqVO) {
        PageResult<ReptileSurveyEventDO> pageResult = surveyEventService.getSurveyEventPage(pageReqVO);
        return success(BeanUtils.toBean(pageResult, ReptileSurveyEventRespVO.class));
    }

    @GetMapping("/export-excel")
    @Operation(summary = "导出爬行动物监测-调查活动主表（A/B/C公共信息） Excel")
    @PreAuthorize("@ss.hasPermission('reptile:survey-event:export')")
    @ApiAccessLog(operateType = EXPORT)
    public void exportSurveyEventExcel(@Valid ReptileSurveyEventPageReqVO pageReqVO,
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

        List<ReptileSurveyEventDO> list;
        if (CollUtil.isNotEmpty(idList)) {
            list = surveyEventService.getSurveyEventListByIds(idList);
        } else {
            pageReqVO.setPageSize(PageParam.PAGE_SIZE_NONE);
            list = surveyEventService.getSurveyEventPage(pageReqVO).getList();
        }
        // 导出 Excel
        ExcelUtils.write(response, "爬行动物监测-调查活动主表（A/B/C公共信息）.xls", "数据", ReptileSurveyEventRespVO.class,
                        BeanUtils.toBean(list, ReptileSurveyEventRespVO.class));
    }

    @GetMapping("/export-detail-excel")
    @Operation(summary = "导出爬行动物监测（主表及子表多 Sheet）Excel")
    @PreAuthorize("@ss.hasPermission('reptile:survey-event:export')")
    @ApiAccessLog(operateType = EXPORT)
    public void exportDetailExcel(@Valid ReptileSurveyEventPageReqVO pageReqVO,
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

        List<ReptileSurveyEventDO> list;
        if (CollUtil.isNotEmpty(idList)) {
            list = surveyEventService.getSurveyEventListByIds(idList);
        } else {
            pageReqVO.setPageSize(PageParam.PAGE_SIZE_NONE);
            list = surveyEventService.getSurveyEventPage(pageReqVO).getList();
        }

        Map<Long, ReptileSurveyEventDO> eventMap = new HashMap<>();
        List<Long> eventIds = new ArrayList<>();
        for (ReptileSurveyEventDO event : list) {
            if (event == null || event.getId() == null) {
                continue;
            }
            eventIds.add(event.getId());
            eventMap.put(event.getId(), event);
        }

        List<ReptileObsGeneralAImportExcelVO> sheetA = new ArrayList<>();
        if (CollUtil.isNotEmpty(eventIds)) {
        for (ObsGeneralADO child : surveyEventService.getObsGeneralAListByEventIds(eventIds)) {
            ReptileSurveyEventDO event = eventMap.get(child.getEventId());
            sheetA.add(ReptileObsGeneralAImportExcelVO.builder()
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
                    .windLevel(event == null ? null : event.getWindLevel())
                    .disturbance(event == null ? null : event.getDisturbance())
                    .waterTempC(event == null || event.getWaterTempC() == null ? null : event.getWaterTempC().toString())
                    .waterPh(event == null || event.getWaterPh() == null ? null : event.getWaterPh().toString())
                    .waterDepthM(event == null || event.getWaterDepthM() == null ? null : event.getWaterDepthM().toString())
                    .shoreVeg(event == null ? null : event.getShoreVeg())
                    .animalId(child.getAnimalId() == null ? null : child.getAnimalId().toString())
                    .speciesCn(child.getSpeciesCn())
                    .speciesSci(child.getSpeciesSci())
                    .countFemale(child.getCountFemale() == null ? null : child.getCountFemale().toString())
                    .countMale(child.getCountMale() == null ? null : child.getCountMale().toString())
                    .countJuv(child.getCountJuv() == null ? null : child.getCountJuv().toString())
                    .habitatType(child.getHabitatType())
                    .behaviorType(child.getBehaviorType())
                    .notes(child.getNotes())
                    .build());
        }
        }

        List<ReptileObsRecaptureBImportExcelVO> sheetB = new ArrayList<>();
        if (CollUtil.isNotEmpty(eventIds)) {
        for (ObsRecaptureBDO child : surveyEventService.getObsRecaptureBListByEventIds(eventIds)) {
            ReptileSurveyEventDO event = eventMap.get(child.getEventId());
            sheetB.add(ReptileObsRecaptureBImportExcelVO.builder()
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
                    .windLevel(event == null ? null : event.getWindLevel())
                    .disturbance(event == null ? null : event.getDisturbance())
                    .waterTempC(event == null || event.getWaterTempC() == null ? null : event.getWaterTempC().toString())
                    .waterPh(event == null || event.getWaterPh() == null ? null : event.getWaterPh().toString())
                    .waterDepthM(event == null || event.getWaterDepthM() == null ? null : event.getWaterDepthM().toString())
                    .shoreVeg(event == null ? null : event.getShoreVeg())
                    .animalId(child.getAnimalId() == null ? null : child.getAnimalId().toString())
                    .speciesCn(child.getSpeciesCn())
                    .speciesSci(child.getSpeciesSci())
                    .sex(child.getSex())
                    .markId(child.getMarkId())
                    .habitatType(child.getHabitatType())
                    .isRecapture(child.getIsRecapture() == null ? null : (child.getIsRecapture() ? "1" : "0"))
                    .recapTime(child.getRecapTime() == null ? null : child.getRecapTime().toString())
                    .recapMarkId(child.getRecapMarkId())
                    .recapHabitat(child.getRecapHabitat())
                    .notes(child.getNotes())
                    .build());
        }
        }

        List<ReptileCameraTrapCImportExcelVO> sheetC = new ArrayList<>();
        if (CollUtil.isNotEmpty(eventIds)) {
        for (CameraTrapCDO child : surveyEventService.getCameraTrapCListByEventIds(eventIds)) {
            ReptileSurveyEventDO event = eventMap.get(child.getEventId());
            sheetC.add(ReptileCameraTrapCImportExcelVO.builder()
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
                    .windLevel(event == null ? null : event.getWindLevel())
                    .disturbance(event == null ? null : event.getDisturbance())
                    .waterTempC(event == null || event.getWaterTempC() == null ? null : event.getWaterTempC().toString())
                    .waterPh(event == null || event.getWaterPh() == null ? null : event.getWaterPh().toString())
                    .waterDepthM(event == null || event.getWaterDepthM() == null ? null : event.getWaterDepthM().toString())
                    .shoreVeg(event == null ? null : event.getShoreVeg())
                    .cameraCode(child.getCameraCode())
                    .fileName(child.getFileName())
                    .fileType(child.getFileType())
                    .shootTime(child.getShootTime() == null ? null : child.getShootTime().toString())
                    .animalId(child.getAnimalId() == null ? null : child.getAnimalId().toString())
                    .chineseName(child.getChineseName())
                    .scientificName(child.getScientificName())
                    .count(child.getCount() == null ? null : child.getCount().toString())
                    .behaviorType(child.getBehaviorType())
                    .isEffective(child.getIsEffective())
                    .notes(child.getNotes())
                    .build());
        }
        }

        List<ExcelUtils.SheetWriteData> sheets = new ArrayList<>();
        sheets.add(new ExcelUtils.SheetWriteData("主表", ReptileSurveyEventRespVO.class,
                BeanUtils.toBean(list, ReptileSurveyEventRespVO.class)));
        sheets.add(new ExcelUtils.SheetWriteData("表A", ReptileObsGeneralAImportExcelVO.class, sheetA));
        sheets.add(new ExcelUtils.SheetWriteData("表B", ReptileObsRecaptureBImportExcelVO.class, sheetB));
        sheets.add(new ExcelUtils.SheetWriteData("表C", ReptileCameraTrapCImportExcelVO.class, sheetC));
        ExcelUtils.writeWithSheets(response, "爬行动物监测-调查活动主表及子表.xls", sheets);
    }
    @GetMapping("/get-import-template")
    @Operation(summary = "获得导入 Excel 模板")
    @PreAuthorize("@ss.hasPermission('reptile:survey-event:import')")
    public void getImportTemplate(@RequestParam(value = "templateType", required = false, defaultValue = "A") String templateType,
                                  HttpServletResponse response) throws IOException {
        String type = templateType == null ? "A" : templateType.trim().toUpperCase();
        if ("B".equals(type)) {
            ReptileObsRecaptureBImportExcelVO demo = ReptileObsRecaptureBImportExcelVO.builder()
                    .surveyType("标记重捕")
                    .siteName("示例样地")
                    .sampleCode("T001")
                    .surveyDate(java.time.LocalDate.now().toString())
                    .startTime("08:00")
                    .endTime("10:00")
                    .observers("张三")
                    .markId("M-001")
                    .isRecapture("0")
                    .notes("示例记录")
                    .build();
            ExcelUtils.writeWithSheets(response, "爬行动物监测导入模板-表B-标记重捕.xls", Arrays.asList(
                    new ExcelUtils.SheetWriteData("表B", ReptileObsRecaptureBImportExcelVO.class, Arrays.asList(demo)),
                    new ExcelUtils.SheetWriteData("填写说明", ImportTemplateGuideRow.class,
                            buildReptileTemplateGuideRows("表B-标记重捕", "表B 每行填写 1 条标记重捕明细；markId 建议唯一，isRecapture 请填写 0 或 1"))
            ));
            return;
        }
        if ("C".equals(type)) {
            ReptileCameraTrapCImportExcelVO demo = ReptileCameraTrapCImportExcelVO.builder()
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
            ExcelUtils.writeWithSheets(response, "爬行动物监测导入模板-表C-红外相机记录.xls", Arrays.asList(
                    new ExcelUtils.SheetWriteData("表C", ReptileCameraTrapCImportExcelVO.class, Arrays.asList(demo)),
                    new ExcelUtils.SheetWriteData("填写说明", ImportTemplateGuideRow.class,
                            buildReptileTemplateGuideRows("表C-红外相机记录", "表C 每行填写 1 条红外相机明细；shootTime 建议填写 yyyy-MM-dd HH:mm:ss"))
            ));
            return;
        }

        ReptileObsGeneralAImportExcelVO demo = ReptileObsGeneralAImportExcelVO.builder()
                .surveyType("样线法")
                .siteName("示例样地")
                .sampleCode("L001")
                .surveyDate(java.time.LocalDate.now().toString())
                .startTime("08:00")
                .endTime("10:00")
                .observers("张三")
                .speciesCn("示例物种")
                .countFemale("1")
                .notes("示例记录")
                .build();
        ExcelUtils.writeWithSheets(response, "爬行动物监测导入模板-表A-常规观测记录.xls", Arrays.asList(
                new ExcelUtils.SheetWriteData("表A", ReptileObsGeneralAImportExcelVO.class, Arrays.asList(demo)),
                new ExcelUtils.SheetWriteData("填写说明", ImportTemplateGuideRow.class,
                        buildReptileTemplateGuideRows("表A-常规观测记录", "表A 每行填写 1 条常规观测明细；可不填 animal_id，但中文名、学名、数量等子表字段建议至少填写一部分"))
        ));
    }

    // ==================== ?????????-????????C?? ====================

    @GetMapping("/camera-trap-c/list-by-event-id")
    @Operation(summary = "获得爬行动物监测-红外相机记录（表C）列表")
    @Parameter(name = "eventId", description = "关联主表ID(reptile_survey_event.id)")
    @PreAuthorize("@ss.hasPermission('reptile:survey-event:query')")
    public CommonResult<List<CameraTrapCDO>> getCameraTrapCListByEventId(@RequestParam("eventId") Long eventId) {
        return success(surveyEventService.getCameraTrapCListByEventId(eventId));
    }

    // ==================== 子表（爬行动物监测-常规观测记录（表A）） ====================

    @GetMapping("/obs-general-a/list-by-event-id")
    @Operation(summary = "获得爬行动物监测-常规观测记录（表A）列表")
    @Parameter(name = "eventId", description = "关联主表ID(reptile_survey_event.id)")
    @PreAuthorize("@ss.hasPermission('reptile:survey-event:query')")
    public CommonResult<List<ObsGeneralADO>> getObsGeneralAListByEventId(@RequestParam("eventId") Long eventId) {
        return success(surveyEventService.getObsGeneralAListByEventId(eventId));
    }

    // ==================== 子表（爬行动物监测-标记重捕记录（表B）） ====================

    @GetMapping("/obs-recapture-b/list-by-event-id")
    @Operation(summary = "获得爬行动物监测-标记重捕记录（表B）列表")
    @Parameter(name = "eventId", description = "关联主表ID(reptile_survey_event.id)")
    @PreAuthorize("@ss.hasPermission('reptile:survey-event:query')")
    public CommonResult<List<ObsRecaptureBDO>> getObsRecaptureBListByEventId(@RequestParam("eventId") Long eventId) {
        return success(surveyEventService.getObsRecaptureBListByEventId(eventId));
    }

}