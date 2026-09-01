package cn.iocoder.yudao.module.animal.service.birdmonitor;

import org.springframework.stereotype.Service;
import javax.annotation.Resource;
import org.springframework.validation.annotation.Validated;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import cn.iocoder.yudao.module.animal.controller.admin.birdmonitor.vo.*;
import cn.iocoder.yudao.module.animal.dal.dataobject.birdmonitor.monitorDO;
import cn.iocoder.yudao.module.animal.dal.dataobject.birdmonitor.MeasurementDO;
import cn.iocoder.yudao.module.animal.dal.dataobject.birdmonitor.SurveyDetailDO;
import cn.iocoder.yudao.module.animal.dal.dataobject.birdmonitor.CameraTrapRecordDO;
import cn.iocoder.yudao.module.animal.dal.dataobject.birdmonitor.VoiceprintRecordDO;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.pojo.PageParam;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;

import cn.iocoder.yudao.module.animal.dal.mysql.birdmonitor.monitorMapper;
import cn.iocoder.yudao.module.animal.dal.mysql.birdmonitor.MeasurementMapper;
import cn.iocoder.yudao.module.animal.dal.mysql.birdmonitor.SurveyDetailMapper;
import cn.iocoder.yudao.module.animal.dal.mysql.birdmonitor.CameraTrapRecordMapper;
import cn.iocoder.yudao.module.animal.dal.mysql.birdmonitor.VoiceprintRecordMapper;

import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.hutool.core.util.StrUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.function.Consumer;

import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.enums.ErrorCodeConstants_bird.*;

/**
 * 鸟类监测 Service 实现类
 *
 * @author 芋道源码
 */
@Service
@Validated
public class monitorServiceImpl implements monitorService {

    @Resource
    private monitorMapper monitorMapper;
    @Resource
    private MeasurementMapper measurementMapper;
    @Resource
    private SurveyDetailMapper surveyDetailMapper;
    @Resource
    private CameraTrapRecordMapper cameraTrapRecordMapper;
    @Resource
    private VoiceprintRecordMapper voiceprintRecordMapper;

    // ==================== 导入相关 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BirdMonitorImportRespVO importBirdMonitorList(List<BirdMonitorImportExcelVO> importList,
                                                         boolean isUpdateSupport) {
        if (CollUtil.isEmpty(importList)) {
            throw exception(BIRD_MONITOR_IMPORT_EXCEL_EMPTY);
        }

        List<String> createEventKeys = new ArrayList<>();
        List<String> updateEventKeys = new ArrayList<>();
        Map<String, String> failureEventKeys = new HashMap<>();
        Map<String, Long> eventIdMap = new HashMap<>();

        int rowIndex = 0;
        for (BirdMonitorImportExcelVO vo : importList) {
            rowIndex++;
            if (vo == null) {
                failureEventKeys.put("row-" + rowIndex, "????????????");
                continue;
            }

            LocalDate eventDate = parseEventDate(vo.getEventDate());
            if (eventDate == null) {
                String rawDate = vo.getEventDate();
                String msg = StrUtil.format(
                        "??????????=[{}]????????????? yyyy-MM-dd ???????",
                        rawDate);
                failureEventKeys.put("row-" + rowIndex, msg);
                continue;
            }

            String locationName = vo.getLocationName();
            String observer = vo.getObserver();
            String reportId = StrUtil.trim(vo.getReportId());
            if (StrUtil.isBlank(reportId)) {
                failureEventKeys.put("row-" + rowIndex, "???????????????");
                continue;
            }
            String observationMethod = StrUtil.trim(vo.getObservationMethod());

            try {
                String eventKey = buildEventKey(reportId, eventDate, observer, observationMethod, locationName);
                Long eventId = getOrCreateEventId(eventKey, eventIdMap, isUpdateSupport,
                        reportId, eventDate, observer, observationMethod, locationName,
                        vo.getLongitude(), vo.getLatitude(), vo.getAltitude(),
                        vo.getWeather(), vo.getTemperature(), vo.getObservationGoal(), vo.getNotes(),
                        createEventKeys, updateEventKeys, surveyDetailMapper::deleteByEventId);

                if (StrUtil.isNotBlank(vo.getScientificName()) || StrUtil.isNotBlank(vo.getSampleCode())) {
                    SurveyDetailDO detail = new SurveyDetailDO();
                    detail.setEventId(eventId);
                    detail.setSampleCode(vo.getSampleCode());
                    detail.setHabitatType(vo.getHabitatType());
                    detail.setDisturbanceType(vo.getDisturbanceType());
                    detail.setScientificName(vo.getScientificName());
                    detail.setLatinName(vo.getLatinName());
                    detail.setOrderName(vo.getOrderName());
                    detail.setFamilyName(vo.getFamilyName());
                    detail.setCountAdult(vo.getCountAdult());
                    detail.setCountJuvenile(vo.getCountJuvenile());
                    detail.setDistanceMeasure(vo.getDistanceMeasure());
                    detail.setBehaviorType(vo.getBehaviorType());

                    LocalTime startTime = parseTime(vo.getStartTime());
                    if (startTime != null) {
                        detail.setStartTime(startTime);
                    }
                    LocalTime endTime = parseTime(vo.getEndTime());
                    if (endTime != null) {
                        detail.setEndTime(endTime);
                    }

                    surveyDetailMapper.insert(detail);
                }
            } catch (Exception e) {
                String failureKey = StrUtil.isNotBlank(reportId) ? reportId : "row-" + rowIndex;
                failureEventKeys.put(failureKey, e.getMessage());
            }
        }

        BirdMonitorImportRespVO respVO = new BirdMonitorImportRespVO();
        respVO.setCreateEventKeys(createEventKeys);
        respVO.setUpdateEventKeys(updateEventKeys);
        respVO.setFailureEventKeys(failureEventKeys);
        return respVO;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BirdMonitorImportRespVO importMeasurementTemplate(List<Map<String, String>> dataList,
                                                             boolean isUpdateSupport) {
        if (CollUtil.isEmpty(dataList)) {
            throw exception(BIRD_MONITOR_IMPORT_EXCEL_EMPTY);
        }

        List<String> createEventKeys = new ArrayList<>();
        List<String> updateEventKeys = new ArrayList<>();
        Map<String, String> failureEventKeys = new HashMap<>();
        Map<String, Long> eventIdMap = new HashMap<>();

        int rowIndex = 0;
        for (Map<String, String> row : dataList) {
            rowIndex++;
            if (row == null || row.isEmpty()) {
                failureEventKeys.put("row-" + rowIndex, "当前行数据为空");
                continue;
            }

            String rawDate = getCell(row, "日期", "观测日期", "调查日期");
            LocalDate eventDate = parseEventDate(rawDate);
            if (eventDate == null) {
                String msg = StrUtil.format(
                        "日期=[{}] 无法解析，请按 yyyy-MM-dd 或 yyyy-MM-dd HH:mm:ss 格式填写",
                        rawDate);
                failureEventKeys.put("row-" + rowIndex, msg);
                continue;
            }

            String locationName = getCell(row, "地点名称", "观测样地名称", "地点");
            String observer = getCell(row, "观测/记录者", "观测者", "观察员", "记录者");
            String reportId = StrUtil.trim(getCell(row, "观测报告ID", "调查活动编号", "报告ID", "reportId"));
            if (StrUtil.isBlank(reportId)) {
                failureEventKeys.put("row-" + rowIndex, "观测报告ID 不能为空");
                continue;
            }
            String observationMethod = StrUtil.trim(getCell(row, "观测方法", "调查类型", "调查方法"));
            if (StrUtil.isBlank(observationMethod)) {
                observationMethod = "鸟体测量";
            }

            try {
                Double lng = parseDouble(getCell(row, "经度", "经度(°)"));
                Double lat = parseDouble(getCell(row, "纬度", "纬度(°)"));
                Double alt = parseDouble(getCell(row, "海拔", "海拔(m)"));
                Double temp = parseDouble(getCell(row, "温度", "气温", "气温(℃)", "温度(℃)"));
                String eventKey = buildEventKey(reportId, eventDate, observer, observationMethod, locationName);
                Long eventId = getOrCreateEventId(eventKey, eventIdMap, isUpdateSupport,
                        reportId, eventDate, observer, observationMethod, locationName,
                        lng, lat, alt,
                        getCell(row, "天气", "天气状况"), temp,
                        getCell(row, "观测目标", "调查目标"),
                        getCell(row, "备注", "主表备注"),
                        createEventKeys, updateEventKeys, measurementMapper::deleteByEventId);

                MeasurementDO m = new MeasurementDO();
                m.setEventId(eventId);
                m.setCollectionCode(getCell(row, "采集编号", "样本编号", "标本编号"));
                m.setCollectionMethod(getCell(row, "采集方式", "采集方法"));
                m.setLatinName(getCell(row, "拉丁名", "学名"));
                m.setScientificName(getCell(row, "种名", "中文名", "种名(中文)"));
                m.setAnimalId(parseInteger(getCell(row, "animal_id", "animalId")));
                m.setFamilyName(getCell(row, "科"));
                m.setOrderName(getCell(row, "目"));
                m.setSex(getCell(row, "性别"));
                m.setAgeClass(getCell(row, "成幼", "年龄", "年龄段"));
                m.setWeightG(parseDouble(getCell(row, "体重(g)", "体重")));
                m.setTotalLengthCm(parseDouble(getCell(row, "全长(cm)", "体长(cm)", "全长")));
                m.setTailLengthCm(parseDouble(getCell(row, "尾长(cm)", "尾长")));
                m.setWingLengthCm(parseDouble(getCell(row, "翅长(cm)", "翅长")));
                m.setTarsusLengthCm(parseDouble(getCell(row, "跗跖长(cm)", "跗蹠长(cm)", "跗跖长")));
                m.setBillLengthCm(parseDouble(getCell(row, "喙长(cm)", "嘴峰长(cm)", "喙长")));
                m.setIrisColor(getCell(row, "虹膜颜色", "虹膜色"));
                measurementMapper.insert(m);
            } catch (Exception e) {
                String failureKey = StrUtil.isNotBlank(reportId) ? reportId : "row-" + rowIndex;
                failureEventKeys.put(failureKey, e.getMessage());
            }
        }

        BirdMonitorImportRespVO respVO = new BirdMonitorImportRespVO();
        respVO.setCreateEventKeys(createEventKeys);
        respVO.setUpdateEventKeys(updateEventKeys);
        respVO.setFailureEventKeys(failureEventKeys);
        return respVO;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BirdMonitorImportRespVO importCameraTrapTemplate(List<Map<String, String>> dataList,
                                                            boolean isUpdateSupport) {
        if (CollUtil.isEmpty(dataList)) {
            throw exception(BIRD_MONITOR_IMPORT_EXCEL_EMPTY);
        }

        List<String> createEventKeys = new ArrayList<>();
        List<String> updateEventKeys = new ArrayList<>();
        Map<String, String> failureEventKeys = new HashMap<>();
        Map<String, Long> eventIdMap = new HashMap<>();

        int rowIndex = 0;
        for (Map<String, String> row : dataList) {
            rowIndex++;
            if (row == null || row.isEmpty()) {
                failureEventKeys.put("row-" + rowIndex, "当前行数据为空");
                continue;
            }

            String rawDate = getCell(row, "日期", "观测日期", "调查日期");
            LocalDate eventDate = parseEventDate(rawDate);
            if (eventDate == null) {
                String msg = StrUtil.format(
                        "日期=[{}] 无法解析，请按 yyyy-MM-dd 或 yyyy-MM-dd HH:mm:ss 格式填写",
                        rawDate);
                failureEventKeys.put("row-" + rowIndex, msg);
                continue;
            }

            String locationName = getCell(row, "地点名称", "观测样地名称", "地点");
            String observer = getCell(row, "观测/记录者", "观测者", "观察员", "记录者");
            String reportId = StrUtil.trim(getCell(row, "观测报告ID", "调查活动编号", "报告ID", "reportId"));
            if (StrUtil.isBlank(reportId)) {
                failureEventKeys.put("row-" + rowIndex, "观测报告ID 不能为空");
                continue;
            }
            String observationMethod = StrUtil.trim(getCell(row, "观测方法", "调查类型", "调查方法"));
            if (StrUtil.isBlank(observationMethod)) {
                observationMethod = "红外相机记录";
            }

            try {
                Double lng = parseDouble(getCell(row, "经度", "经度(°)"));
                Double lat = parseDouble(getCell(row, "纬度", "纬度(°)"));
                Double alt = parseDouble(getCell(row, "海拔", "海拔(m)"));
                Double temp = parseDouble(getCell(row, "温度", "气温", "气温(℃)", "温度(℃)"));
                String eventKey = buildEventKey(reportId, eventDate, observer, observationMethod, locationName);
                Long eventId = getOrCreateEventId(eventKey, eventIdMap, isUpdateSupport,
                        reportId, eventDate, observer, observationMethod, locationName,
                        lng, lat, alt,
                        getCell(row, "天气", "天气状况"), temp,
                        getCell(row, "观测目标", "调查目标"),
                        getCell(row, "备注", "主表备注"),
                        createEventKeys, updateEventKeys, cameraTrapRecordMapper::deleteByEventId);

                CameraTrapRecordDO r = new CameraTrapRecordDO();
                r.setEventId(eventId);
                r.setSamplePointCode(getCell(row, "样点编号", "样点/样线编号", "样线/样方/陷阱编号"));
                r.setCameraCode(getCell(row, "相机编号", "相机号", "设备编号"));

                String setupDateStr = getCell(row, "安放日期", "布设日期");
                if (StrUtil.isNotBlank(setupDateStr)) {
                    LocalDate d = parseEventDate(setupDateStr);
                    if (d != null) {
                        r.setSetupDate(d);
                    }
                }
                String retrievalDateStr = getCell(row, "回收日期", "撤收日期");
                if (StrUtil.isNotBlank(retrievalDateStr)) {
                    LocalDate d = parseEventDate(retrievalDateStr);
                    if (d != null) {
                        r.setRetrievalDate(d);
                    }
                }

                r.setCameraStatus(getCell(row, "相机工作状态", "相机状态"));
                r.setMediaSequence(getCell(row, "照片/视频序号", "照片/视频", "文件名", "图片", "图片/视频"));

                String captureDateStr = getCell(row, "拍摄日期", "创建日期");
                if (StrUtil.isNotBlank(captureDateStr)) {
                    LocalDate d = parseEventDate(captureDateStr);
                    if (d != null) {
                        r.setCaptureDate(d);
                    }
                }
                String captureTimeStr = getCell(row, "拍摄时间", "创建时间/拍摄时间", "创建时间");
                if (StrUtil.isNotBlank(captureTimeStr)) {
                    LocalTime t = parseTime(captureTimeStr);
                    if (t != null) {
                        r.setCaptureTime(t);
                    }
                }

                r.setLatinName(getCell(row, "拉丁名", "学名"));
                r.setScientificName(getCell(row, "种名", "中文名", "种名(中文)"));
                r.setAnimalId(parseInteger(getCell(row, "animal_id", "animalId")));
                r.setFamilyName(getCell(row, "科"));
                r.setOrderName(getCell(row, "目"));
                r.setCount(parseInteger(getCell(row, "数量")));
                r.setBehaviorType(getCell(row, "行为类型", "行为"));
                cameraTrapRecordMapper.insert(r);
            } catch (Exception e) {
                String failureKey = StrUtil.isNotBlank(reportId) ? reportId : "row-" + rowIndex;
                failureEventKeys.put(failureKey, e.getMessage());
            }
        }

        BirdMonitorImportRespVO respVO = new BirdMonitorImportRespVO();
        respVO.setCreateEventKeys(createEventKeys);
        respVO.setUpdateEventKeys(updateEventKeys);
        respVO.setFailureEventKeys(failureEventKeys);
        return respVO;
    }

    private String buildEventKey(String reportId, LocalDate eventDate, String observer,
                                 String observationMethod, String locationName) {
        return StrUtil.format("{}_{}_{}_{}_{}",
                normalizeImportCode(reportId),
                eventDate,
                normalizeImportText(observer),
                normalizeImportText(observationMethod),
                normalizeImportText(locationName));
    }

    private Long getOrCreateEventId(String eventKey,
                                    Map<String, Long> eventIdMap,
                                    boolean isUpdateSupport,
                                    String reportId,
                                    LocalDate eventDate,
                                    String observer,
                                    String observationMethod,
                                    String locationName,
                                    Double longitude,
                                    Double latitude,
                                    Double altitude,
                                    String weather,
                                    Double temperature,
                                    String observationGoal,
                                    String notes,
                                    List<String> createEventKeys,
                                    List<String> updateEventKeys,
                                    Consumer<Long> updateChildCleaner) {
        String codeKey = normalizeImportCode(reportId);
        String observerKey = normalizeImportText(observer);
        String observationMethodKey = normalizeImportText(observationMethod);
        String locationNameKey = normalizeImportText(locationName);
        if (StrUtil.isBlank(codeKey)) {
            throw new IllegalArgumentException("导入失败：调查活动编号不能为空");
        }
        Long cachedId = eventIdMap.get(eventKey);
        if (cachedId != null) {
            return cachedId;
        }

        monitorDO existEvent = findExistingEvent(codeKey, eventDate, observerKey, observationMethodKey, locationNameKey);

        Long eventId;
        if (existEvent != null) {
            if (!isUpdateSupport) {
                throw new IllegalArgumentException(buildDuplicateImportMessage(codeKey, eventDate, observerKey,
                        observationMethodKey, locationNameKey));
            }
            eventId = existEvent.getId();
            monitorDO updateEvent = new monitorDO();
            updateEvent.setId(existEvent.getId());
            updateEvent.setEventDate(eventDate);
            updateEvent.setObserver(StrUtil.emptyToDefault(observerKey, existEvent.getObserver()));
            updateEvent.setLocationName(StrUtil.emptyToDefault(locationNameKey, existEvent.getLocationName()));
            updateEvent.setLongitude(longitude != null ? longitude : existEvent.getLongitude());
            updateEvent.setLatitude(latitude != null ? latitude : existEvent.getLatitude());
            updateEvent.setAltitude(altitude != null ? altitude : existEvent.getAltitude());
            updateEvent.setWeather(StrUtil.emptyToDefault(weather, existEvent.getWeather()));
            updateEvent.setTemperature(temperature != null ? temperature : existEvent.getTemperature());
            updateEvent.setObservationGoal(StrUtil.emptyToDefault(observationGoal, existEvent.getObservationGoal()));
            updateEvent.setObservationMethod(StrUtil.emptyToDefault(observationMethodKey, existEvent.getObservationMethod()));
            updateEvent.setReportId(codeKey);
            updateEvent.setNotes(StrUtil.emptyToDefault(notes, existEvent.getNotes()));
            updateEvent.setTenantId(existEvent.getTenantId());
            monitorMapper.updateById(updateEvent);
            updateEventKeys.add(eventKey);
        } else {
            if (isUpdateSupport) {
                throw new IllegalArgumentException(buildMissingImportMessage(codeKey, eventDate, observerKey,
                        observationMethodKey, locationNameKey));
            }
            monitorDO newEvent = new monitorDO();
            newEvent.setEventDate(eventDate);
            newEvent.setObserver(observerKey);
            newEvent.setLocationName(locationNameKey);
            newEvent.setLongitude(longitude);
            newEvent.setLatitude(latitude);
            newEvent.setAltitude(altitude);
            newEvent.setWeather(weather);
            newEvent.setTemperature(temperature);
            newEvent.setObservationGoal(observationGoal);
            newEvent.setObservationMethod(observationMethodKey);
            newEvent.setReportId(codeKey);
            newEvent.setNotes(notes);
            newEvent.setTenantId(TenantContextHolder.getTenantId());
            monitorMapper.insert(newEvent);
            eventId = newEvent.getId();
            createEventKeys.add(eventKey);
        }

        eventIdMap.put(eventKey, eventId);
        return eventId;
    }

    private monitorDO findExistingEvent(String reportId, LocalDate eventDate, String observer,
                                        String observationMethod, String locationName) {
        List<monitorDO> existEvents = monitorMapper.selectList(new LambdaQueryWrapperX<monitorDO>()
                .eq(monitorDO::getReportId, reportId)
                .eq(monitorDO::getEventDate, eventDate)
                .eq(monitorDO::getObserver, observer)
                .eq(monitorDO::getObservationMethod, observationMethod)
                .eq(monitorDO::getLocationName, locationName)
                .orderByDesc(monitorDO::getId));
        return CollUtil.isNotEmpty(existEvents) ? existEvents.get(0) : null;
    }

    private String normalizeImportCode(String reportId) {
        return StrUtil.trimToEmpty(reportId);
    }

    private String normalizeImportText(String value) {
        return StrUtil.trimToEmpty(value);
    }

    private String getCell(Map<String, String> row, String... keys) {
        if (row == null || keys == null) {
            return null;
        }
        for (String key : keys) {
            String value = row.get(key);
            if (StrUtil.isNotBlank(value)) {
                return StrUtil.trim(value);
            }
        }
        for (Map.Entry<String, String> entry : row.entrySet()) {
            String normalizedKey = normalizeHeader(entry.getKey());
            for (String key : keys) {
                if (normalizedKey.equals(normalizeHeader(key)) && StrUtil.isNotBlank(entry.getValue())) {
                    return StrUtil.trim(entry.getValue());
                }
            }
        }
        return null;
    }

    private String normalizeHeader(String header) {
        return StrUtil.trimToEmpty(header)
                .replace("（", "(")
                .replace("）", ")")
                .replace(" ", "")
                .replace("　", "");
    }

    private String buildDuplicateImportMessage(String reportId, LocalDate eventDate, String observer,
                                               String observationMethod, String locationName) {
        return StrUtil.format("导入失败：主表记录 [reportId={}, eventDate={}, observer={}, observationMethod={}, locationName={}] 已存在；如需修改请勾选更新导入",
                reportId, eventDate, observer, observationMethod, locationName);
    }

    private String buildMissingImportMessage(String reportId, LocalDate eventDate, String observer,
                                             String observationMethod, String locationName) {
        return StrUtil.format("导入失败：主表记录 [reportId={}, eventDate={}, observer={}, observationMethod={}, locationName={}] 不存在，无法更新",
                reportId, eventDate, observer, observationMethod, locationName);
    }

    private LocalDate parseEventDate(String dateStr) {

        if (StrUtil.isBlank(dateStr)) {
            return null;
        }
        String normalized = StrUtil.trim(dateStr).replace('/', '-');
        if (normalized.matches("\\d+(\\.\\d+)?")) {
            try {
                long days = (long) Math.floor(Double.parseDouble(normalized));
                return LocalDate.of(1899, 12, 30).plusDays(days);
            } catch (Exception ignore) {
            }
        }
        int dateTimeSeparator = normalized.indexOf(' ');
        if (dateTimeSeparator < 0) {
            dateTimeSeparator = normalized.indexOf('T');
        }
        if (dateTimeSeparator > 0) {
            normalized = normalized.substring(0, dateTimeSeparator);
        }
        List<DateTimeFormatter> formatters = Arrays.asList(
                DateTimeFormatter.ofPattern("yyyy-M-d"),
                DateTimeFormatter.ofPattern("yyyy-MM-dd"),
                DateTimeFormatter.ofPattern("yyyy.M.d"),
                DateTimeFormatter.ofPattern("yyyy.MM.dd"));
        for (DateTimeFormatter formatter : formatters) {
            try {
                return LocalDate.parse(normalized, formatter);
            } catch (Exception ignore) {
            }
        }
        return null;
    }

    private LocalTime parseTime(String timeStr) {
        if (StrUtil.isBlank(timeStr)) {
            return null;
        }
        String normalized = StrUtil.trim(timeStr);
        if (normalized.matches("\\d+(\\.\\d+)?")) {
            try {
                double serial = Double.parseDouble(normalized);
                double fraction = serial - Math.floor(serial);
                if (fraction == 0 && serial > 0 && serial < 1) {
                    fraction = serial;
                }
                if (fraction > 0) {
                    int secondsOfDay = (int) Math.round(fraction * 24 * 60 * 60);
                    secondsOfDay = secondsOfDay % (24 * 60 * 60);
                    return LocalTime.ofSecondOfDay(secondsOfDay);
                }
            } catch (Exception ignore) {
            }
        }
        int dateTimeSeparator = normalized.indexOf(' ');
        if (dateTimeSeparator < 0) {
            dateTimeSeparator = normalized.indexOf('T');
        }
        if (dateTimeSeparator >= 0 && dateTimeSeparator + 1 < normalized.length()) {
            normalized = normalized.substring(dateTimeSeparator + 1);
        }
        List<DateTimeFormatter> formatters = Arrays.asList(
                DateTimeFormatter.ofPattern("H:mm"),
                DateTimeFormatter.ofPattern("HH:mm"),
                DateTimeFormatter.ofPattern("H:mm:ss"),
                DateTimeFormatter.ofPattern("HH:mm:ss"));
        for (DateTimeFormatter formatter : formatters) {
            try {
                return LocalTime.parse(normalized, formatter);
            } catch (Exception ignore) {
            }
        }
        return null;
    }

    private Double parseDouble(String value) {
        if (StrUtil.isBlank(value)) {
            return null;
        }
        try {
            return Double.parseDouble(StrUtil.trim(value).replace(",", ""));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private Long parseLong(String value) {
        if (StrUtil.isBlank(value)) {
            return null;
        }
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private Integer parseInteger(String value) {
        if (StrUtil.isBlank(value)) {
            return null;
        }
        try {
            return (int) Math.round(Double.parseDouble(StrUtil.trim(value).replace(",", "")));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    // ==================== 主表 CRUD ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createmonitor(monitorSaveReqVO createReqVO) {
        // 插入
        monitorDO monitor = BeanUtils.toBean(createReqVO, monitorDO.class);
        monitorMapper.insert(monitor);

        // 插入子表
        createMeasurementList(monitor.getId(), createReqVO.getMeasurements());
        createSurveyDetailList(monitor.getId(), createReqVO.getSurveyDetails());
        createCameraTrapRecordList(monitor.getId(), createReqVO.getCameraTrapRecords());
        createVoiceprintRecordList(monitor.getId(), createReqVO.getVoiceprintRecords());
        // 返回
        return monitor.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updatemonitor(monitorSaveReqVO updateReqVO) {
        // 校验存在
        validatemonitorExists(updateReqVO.getId());
        // 更新
        monitorDO updateObj = BeanUtils.toBean(updateReqVO, monitorDO.class);
        monitorMapper.updateById(updateObj);

        // 更新子表
        updateMeasurementList(updateReqVO.getId(), updateReqVO.getMeasurements());
        updateSurveyDetailList(updateReqVO.getId(), updateReqVO.getSurveyDetails());
        updateCameraTrapRecordList(updateReqVO.getId(), updateReqVO.getCameraTrapRecords());
        updateVoiceprintRecordList(updateReqVO.getId(), updateReqVO.getVoiceprintRecords());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deletemonitor(Long id) {
        // 校验存在
        validatemonitorExists(id);
        // 删除
        monitorMapper.deleteById(id);

        // 删除子表
        deleteMeasurementByEventId(id);
        deleteSurveyDetailByEventId(id);
        deleteCameraTrapRecordByEventId(id);
        deleteVoiceprintRecordByEventId(id);
    }

    private void validatemonitorExists(Long id) {
        if (monitorMapper.selectById(id) == null) {
            throw exception(MONITOR_NOT_EXISTS);
        }
    }

    @Override
    public monitorDO getmonitor(Long id) {
        return monitorMapper.selectById(id);
    }

    @Override
    public PageResult<monitorDO> getmonitorPage(monitorPageReqVO pageReqVO) {
        return monitorMapper.selectPage(pageReqVO);
    }

    // ==================== 导出相关 ====================

    @Override
    public List<BirdMeasurementExportExcelVO> getMeasurementExportList(monitorPageReqVO pageReqVO) {
        // 不分页，导出全部符合条件的数据
        pageReqVO.setPageSize(PageParam.PAGE_SIZE_NONE);
        PageResult<monitorDO> pageResult = monitorMapper.selectPage(pageReqVO);
        List<monitorDO> events = pageResult.getList();
        if (CollUtil.isEmpty(events)) {
            return Collections.emptyList();
        }

        List<Long> eventIds = events.stream().map(monitorDO::getId).collect(Collectors.toList());
        List<MeasurementDO> measurements = measurementMapper.selectListByEventIds(eventIds);
        if (CollUtil.isEmpty(measurements)) {
            return Collections.emptyList();
        }

        Map<Long, monitorDO> eventMap = events.stream()
                .collect(Collectors.toMap(monitorDO::getId, e -> e));

        List<BirdMeasurementExportExcelVO> result = new ArrayList<>(measurements.size());
        for (MeasurementDO m : measurements) {
            monitorDO e = eventMap.get(m.getEventId());
            if (e == null) {
                continue;
            }
            BirdMeasurementExportExcelVO vo = new BirdMeasurementExportExcelVO();
            // 主表字段
            vo.setEventId(e.getId());
            vo.setEventDate(e.getEventDate());
            vo.setObserver(e.getObserver());
            vo.setLocationName(e.getLocationName());
            vo.setLongitude(e.getLongitude());
            vo.setLatitude(e.getLatitude());
            vo.setAltitude(e.getAltitude());
            vo.setWeather(e.getWeather());
            vo.setTemperature(e.getTemperature());
            vo.setObservationGoal(e.getObservationGoal());
            vo.setObservationMethod(e.getObservationMethod());
            vo.setReportId(e.getReportId());
            vo.setNotes(e.getNotes());
            vo.setCreateTime(e.getCreateTime());

            // 鸟体测量字段
            vo.setCollectionCode(m.getCollectionCode());
            vo.setCollectionMethod(m.getCollectionMethod());
            vo.setLatinName(m.getLatinName());
            vo.setScientificName(m.getScientificName());
            vo.setAnimalId(m.getAnimalId());
            vo.setFamilyName(m.getFamilyName());
            vo.setOrderName(m.getOrderName());
            vo.setSex(m.getSex());
            vo.setAgeClass(m.getAgeClass());
            vo.setWeightG(m.getWeightG());
            vo.setTotalLengthCm(m.getTotalLengthCm());
            vo.setTailLengthCm(m.getTailLengthCm());
            vo.setWingLengthCm(m.getWingLengthCm());
            vo.setTarsusLengthCm(m.getTarsusLengthCm());
            vo.setBillLengthCm(m.getBillLengthCm());
            vo.setIrisColor(m.getIrisColor());
            result.add(vo);
        }
        return result;
    }

    @Override
    public List<BirdSurveyDetailExportExcelVO> getSurveyDetailExportList(monitorPageReqVO pageReqVO) {
        pageReqVO.setPageSize(PageParam.PAGE_SIZE_NONE);
        PageResult<monitorDO> pageResult = monitorMapper.selectPage(pageReqVO);
        List<monitorDO> events = pageResult.getList();
        if (CollUtil.isEmpty(events)) {
            return Collections.emptyList();
        }

        List<Long> eventIds = events.stream().map(monitorDO::getId).collect(Collectors.toList());
        List<SurveyDetailDO> details = surveyDetailMapper.selectListByEventIds(eventIds);
        if (CollUtil.isEmpty(details)) {
            return Collections.emptyList();
        }

        Map<Long, monitorDO> eventMap = events.stream()
                .collect(Collectors.toMap(monitorDO::getId, e -> e));

        List<BirdSurveyDetailExportExcelVO> result = new ArrayList<>(details.size());
        for (SurveyDetailDO d : details) {
            monitorDO e = eventMap.get(d.getEventId());
            if (e == null) {
                continue;
            }
            BirdSurveyDetailExportExcelVO vo = new BirdSurveyDetailExportExcelVO();
            // 主表字段
            vo.setEventId(e.getId());
            vo.setEventDate(e.getEventDate());
            vo.setObserver(e.getObserver());
            vo.setLocationName(e.getLocationName());
            vo.setLongitude(e.getLongitude());
            vo.setLatitude(e.getLatitude());
            vo.setAltitude(e.getAltitude());
            vo.setWeather(e.getWeather());
            vo.setTemperature(e.getTemperature());
            vo.setObservationGoal(e.getObservationGoal());
            vo.setObservationMethod(e.getObservationMethod());
            vo.setReportId(e.getReportId());
            vo.setNotes(e.getNotes());
            vo.setCreateTime(e.getCreateTime());

            // 样点/样线/分区观测细节字段
            vo.setSampleCode(d.getSampleCode());
            vo.setHabitatType(d.getHabitatType());
            vo.setDisturbanceType(d.getDisturbanceType());
            vo.setDisturbanceIntensity(d.getDisturbanceIntensity());
            vo.setStartTime(d.getStartTime() != null ? d.getStartTime().toString() : null);
            vo.setEndTime(d.getEndTime() != null ? d.getEndTime().toString() : null);
            vo.setLatinName(d.getLatinName());
            vo.setScientificName(d.getScientificName());
            vo.setAnimalId(d.getAnimalId());
            vo.setFamilyName(d.getFamilyName());
            vo.setOrderName(d.getOrderName());
            vo.setProtectionLevel(d.getProtectionLevel());
            vo.setCountAdult(d.getCountAdult());
            vo.setCountJuvenile(d.getCountJuvenile());
            vo.setDistanceMeasure(d.getDistanceMeasure());
            vo.setBehaviorType(d.getBehaviorType());
            vo.setWindDirection(d.getWindDirection());
            vo.setWindSpeed(d.getWindSpeed());
            vo.setGroupCode(d.getGroupCode());
            result.add(vo);
        }
        return result;
    }

    @Override
    public List<BirdCameraTrapRecordExportExcelVO> getCameraTrapRecordExportList(monitorPageReqVO pageReqVO) {
        pageReqVO.setPageSize(PageParam.PAGE_SIZE_NONE);
        PageResult<monitorDO> pageResult = monitorMapper.selectPage(pageReqVO);
        List<monitorDO> events = pageResult.getList();
        if (CollUtil.isEmpty(events)) {
            return Collections.emptyList();
        }

        List<Long> eventIds = events.stream().map(monitorDO::getId).collect(Collectors.toList());
        List<CameraTrapRecordDO> records = cameraTrapRecordMapper.selectListByEventIds(eventIds);
        if (CollUtil.isEmpty(records)) {
            return Collections.emptyList();
        }

        Map<Long, monitorDO> eventMap = events.stream()
                .collect(Collectors.toMap(monitorDO::getId, e -> e));

        List<BirdCameraTrapRecordExportExcelVO> result = new ArrayList<>(records.size());
        for (CameraTrapRecordDO r : records) {
            monitorDO e = eventMap.get(r.getEventId());
            if (e == null) {
                continue;
            }
            BirdCameraTrapRecordExportExcelVO vo = new BirdCameraTrapRecordExportExcelVO();
            // 主表字段
            vo.setEventId(e.getId());
            vo.setEventDate(e.getEventDate());
            vo.setObserver(e.getObserver());
            vo.setLocationName(e.getLocationName());
            vo.setLongitude(e.getLongitude());
            vo.setLatitude(e.getLatitude());
            vo.setAltitude(e.getAltitude());
            vo.setWeather(e.getWeather());
            vo.setTemperature(e.getTemperature());
            vo.setObservationGoal(e.getObservationGoal());
            vo.setObservationMethod(e.getObservationMethod());
            vo.setReportId(e.getReportId());
            vo.setNotes(e.getNotes());
            vo.setCreateTime(e.getCreateTime());

            // 红外相机记录字段
            vo.setSamplePointCode(r.getSamplePointCode());
            vo.setCameraCode(r.getCameraCode());
            vo.setSetupDate(r.getSetupDate());
            vo.setRetrievalDate(r.getRetrievalDate());
            vo.setCameraStatus(r.getCameraStatus());
            vo.setMediaSequence(r.getMediaSequence());
            vo.setCaptureDate(r.getCaptureDate());
            vo.setCaptureTime(r.getCaptureTime() != null ? r.getCaptureTime().toString() : null);
            vo.setLatinName(r.getLatinName());
            vo.setScientificName(r.getScientificName());
            vo.setAnimalId(r.getAnimalId());
            vo.setFamilyName(r.getFamilyName());
            vo.setOrderName(r.getOrderName());
            vo.setCount(r.getCount());
            vo.setBehaviorType(r.getBehaviorType());

            result.add(vo);
        }
        return result;
    }

    @Override
    public List<MeasurementDO> getMeasurementListByEventId(Long eventId) {
        return measurementMapper.selectListByEventId(eventId);
    }

    private void createMeasurementList(Long eventId, List<MeasurementDO> list) {
        if (CollUtil.isEmpty(list)) {
            return;
        }
        list.forEach(o -> o.setEventId(eventId));
        measurementMapper.insertBatch(list);
    }

    private void updateMeasurementList(Long eventId, List<MeasurementDO> list) {
        deleteMeasurementByEventId(eventId);
        if (CollUtil.isEmpty(list)) {
            return;
        }
        list.forEach(o -> {
            o.setId(null);
            o.setUpdater(null);
            o.setUpdateTime(null);
        }); // 解决更新情况下：1）id 冲突；2）updateTime 不更新
        createMeasurementList(eventId, list);
    }

    private void deleteMeasurementByEventId(Long eventId) {
        measurementMapper.deleteByEventId(eventId);
    }

    // ==================== 子表（鸟类多样性观测-样点/样线/分区观测细节） ====================

    @Override
    public List<SurveyDetailDO> getSurveyDetailListByEventId(Long eventId) {
        return surveyDetailMapper.selectListByEventId(eventId);
    }

    private void createSurveyDetailList(Long eventId, List<SurveyDetailDO> list) {
        if (CollUtil.isEmpty(list)) {
            return;
        }
        list.forEach(o -> o.setEventId(eventId));
        surveyDetailMapper.insertBatch(list);
    }

    private void updateSurveyDetailList(Long eventId, List<SurveyDetailDO> list) {
        deleteSurveyDetailByEventId(eventId);
        if (CollUtil.isEmpty(list)) {
            return;
        }
        list.forEach(o -> {
            o.setId(null);
            o.setUpdater(null);
            o.setUpdateTime(null);
        }); // 解决更新情况下：1）id 冲突；2）updateTime 不更新
        createSurveyDetailList(eventId, list);
    }

    private void deleteSurveyDetailByEventId(Long eventId) {
        surveyDetailMapper.deleteByEventId(eventId);
    }

    // ==================== 子表（鸟类多样性观测-红外相机记录） ====================

    @Override
    public List<CameraTrapRecordDO> getCameraTrapRecordListByEventId(Long eventId) {
        return cameraTrapRecordMapper.selectListByEventId(eventId);
    }

    private void createCameraTrapRecordList(Long eventId, List<CameraTrapRecordDO> list) {
        if (CollUtil.isEmpty(list)) {
            return;
        }
        list.forEach(o -> o.setEventId(eventId));
        cameraTrapRecordMapper.insertBatch(list);
    }

    private void updateCameraTrapRecordList(Long eventId, List<CameraTrapRecordDO> list) {
        deleteCameraTrapRecordByEventId(eventId);
        if (CollUtil.isEmpty(list)) {
            return;
        }
        list.forEach(o -> {
            o.setId(null);
            o.setUpdater(null);
            o.setUpdateTime(null);
        }); // 解决更新情况下：1）id 冲突；2）updateTime 不更新
        createCameraTrapRecordList(eventId, list);
    }

    private void deleteCameraTrapRecordByEventId(Long eventId) {
        cameraTrapRecordMapper.deleteByEventId(eventId);
    }

    // ==================== 子表（鸟类多样性观测-声纹记录） ====================

    @Override
    public List<VoiceprintRecordDO> getVoiceprintRecordListByEventId(Long eventId) {
        return voiceprintRecordMapper.selectListByEventId(eventId);
    }

    private void createVoiceprintRecordList(Long eventId, List<VoiceprintRecordDO> list) {
        if (CollUtil.isEmpty(list)) {
            return;
        }
        list.forEach(o -> o.setEventId(eventId));
        voiceprintRecordMapper.insertBatch(list);
    }

    private void updateVoiceprintRecordList(Long eventId, List<VoiceprintRecordDO> list) {
        deleteVoiceprintRecordByEventId(eventId);
        if (CollUtil.isEmpty(list)) {
            return;
        }
        list.forEach(o -> {
            o.setId(null);
            o.setUpdater(null);
            o.setUpdateTime(null);
        }); // 解决更新情况下：1）id 冲突；2）updateTime 不更新
        createVoiceprintRecordList(eventId, list);
    }

    private void deleteVoiceprintRecordByEventId(Long eventId) {
        voiceprintRecordMapper.deleteByEventId(eventId);
    }

    @Override
    public List<BirdVoiceprintRecordExportExcelVO> getVoiceprintRecordExportList(monitorPageReqVO pageReqVO) {
        pageReqVO.setPageSize(PageParam.PAGE_SIZE_NONE);
        PageResult<monitorDO> pageResult = monitorMapper.selectPage(pageReqVO);
        List<monitorDO> events = pageResult.getList();
        if (CollUtil.isEmpty(events)) {
            return Collections.emptyList();
        }

        List<Long> eventIds = events.stream().map(monitorDO::getId).collect(Collectors.toList());
        List<VoiceprintRecordDO> records = voiceprintRecordMapper.selectListByEventIds(eventIds);
        if (CollUtil.isEmpty(records)) {
            return Collections.emptyList();
        }

        Map<Long, monitorDO> eventMap = events.stream()
                .collect(Collectors.toMap(monitorDO::getId, e -> e));

        List<BirdVoiceprintRecordExportExcelVO> result = new ArrayList<>(records.size());
        for (VoiceprintRecordDO r : records) {
            monitorDO e = eventMap.get(r.getEventId());
            if (e == null) {
                continue;
            }
            BirdVoiceprintRecordExportExcelVO vo = new BirdVoiceprintRecordExportExcelVO();
            // 主表字段
            vo.setEventId(e.getId());
            vo.setEventDate(e.getEventDate());
            vo.setObserver(e.getObserver());
            vo.setLocationName(e.getLocationName());
            vo.setLongitude(e.getLongitude());
            vo.setLatitude(e.getLatitude());
            vo.setAltitude(e.getAltitude());
            vo.setWeather(e.getWeather());
            vo.setTemperature(e.getTemperature());
            vo.setObservationGoal(e.getObservationGoal());
            vo.setObservationMethod(e.getObservationMethod());
            vo.setReportId(e.getReportId());
            vo.setNotes(e.getNotes());
            vo.setCreateTime(e.getCreateTime());

            // 声纹记录字段
            vo.setRecordingCode(r.getRecordingCode());
            vo.setRecordingUrl(r.getRecordingUrl());
            vo.setRecordingDurationSec(r.getRecordingDurationSec());
            vo.setRecordDate(r.getRecordDate());
            vo.setRecordTime(r.getRecordTime() != null ? r.getRecordTime().toString() : null);
            vo.setLatinName(r.getLatinName());
            vo.setScientificName(r.getScientificName());
            vo.setAnimalId(r.getAnimalId());
            vo.setFamilyName(r.getFamilyName());
            vo.setOrderName(r.getOrderName());
            vo.setBehaviorType(r.getBehaviorType());
            vo.setCount(r.getCount());
            vo.setDeviceModel(r.getDeviceModel());
            vo.setSubNotes(r.getNotes());

            result.add(vo);
        }
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BirdMonitorImportRespVO importVoiceprintTemplate(List<Map<String, String>> dataList,
                                                            boolean isUpdateSupport) {
        if (CollUtil.isEmpty(dataList)) {
            throw exception(BIRD_MONITOR_IMPORT_EXCEL_EMPTY);
        }

        List<String> createEventKeys = new ArrayList<>();
        List<String> updateEventKeys = new ArrayList<>();
        Map<String, String> failureEventKeys = new HashMap<>();
        Map<String, Long> eventIdMap = new HashMap<>();

        int rowIndex = 0;
        for (Map<String, String> row : dataList) {
            rowIndex++;
            if (row == null || row.isEmpty()) {
                failureEventKeys.put("row-" + rowIndex, "当前行数据为空");
                continue;
            }

            String rawDate = row.get("日期");
            LocalDate eventDate = parseEventDate(rawDate);
            if (eventDate == null) {
                String msg = StrUtil.format(
                        "日期=[{}] 无法解析，请按 yyyy-MM-dd 格式填写",
                        rawDate);
                failureEventKeys.put("row-" + rowIndex, msg);
                continue;
            }

            String locationName = row.get("地点名称");
            String observer = row.get("观测/记录者");
            String reportId = StrUtil.trim(row.get("观测报告ID"));
            if (StrUtil.isBlank(reportId)) {
                failureEventKeys.put("row-" + rowIndex, "观测报告ID 不能为空");
                continue;
            }
            String observationMethod = StrUtil.trim(row.get("观测方法"));

            try {
                Double lng = parseDouble(row.get("经度"));
                Double lat = parseDouble(row.get("纬度"));
                Double alt = parseDouble(row.get("海拔"));
                Double temp = parseDouble(row.get("温度"));
                String eventKey = buildEventKey(reportId, eventDate, observer, observationMethod, locationName);
                Long eventId = getOrCreateEventId(eventKey, eventIdMap, isUpdateSupport,
                        reportId, eventDate, observer, observationMethod, locationName,
                        lng, lat, alt,
                        row.get("天气"), temp, row.get("观测目标"), row.get("备注"),
                        createEventKeys, updateEventKeys, voiceprintRecordMapper::deleteByEventId);

                VoiceprintRecordDO r = new VoiceprintRecordDO();
                r.setEventId(eventId);
                r.setRecordingCode(row.get("录音编号"));
                r.setRecordingUrl(row.get("录音文件URL"));
                r.setRecordingDurationSec(parseDouble(row.get("录音时长(秒)")));

                String recordDateStr = row.get("录音日期");
                if (StrUtil.isNotBlank(recordDateStr)) {
                    LocalDate d = parseEventDate(recordDateStr);
                    if (d != null) {
                        r.setRecordDate(d);
                    }
                }
                String recordTimeStr = row.get("录音时间");
                if (StrUtil.isNotBlank(recordTimeStr)) {
                    LocalTime t = parseTime(recordTimeStr);
                    if (t != null) {
                        r.setRecordTime(t);
                    }
                }

                r.setLatinName(row.get("拉丁名"));
                r.setScientificName(row.get("种名"));
                r.setAnimalId(parseInteger(row.get("animal_id")));
                r.setFamilyName(row.get("科"));
                r.setOrderName(row.get("目"));
                r.setBehaviorType(row.get("行为类型"));
                r.setCount(parseInteger(row.get("数量")));
                r.setDeviceModel(row.get("录音设备型号"));
                r.setNotes(row.get("子表备注"));

                voiceprintRecordMapper.insert(r);
            } catch (Exception e) {
                String failureKey = StrUtil.isNotBlank(reportId) ? reportId : "row-" + rowIndex;
                failureEventKeys.put(failureKey, e.getMessage());
            }
        }

        BirdMonitorImportRespVO respVO = new BirdMonitorImportRespVO();
        respVO.setCreateEventKeys(createEventKeys);
        respVO.setUpdateEventKeys(updateEventKeys);
        respVO.setFailureEventKeys(failureEventKeys);
        return respVO;
    }

}
