package cn.iocoder.yudao.module.animal.service.Amphibmonitor;

import org.springframework.stereotype.Service;
import javax.annotation.Resource;
import org.springframework.validation.annotation.Validated;
import org.springframework.transaction.annotation.Transactional;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Collection;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import cn.iocoder.yudao.module.animal.controller.admin.Amphibmonitor.vo.*;
import cn.iocoder.yudao.module.animal.dal.dataobject.Amphibmonitor.AmphibSurveyEventDO;
import cn.iocoder.yudao.module.animal.dal.dataobject.Amphibmonitor.CameraTrapCDO;
import cn.iocoder.yudao.module.animal.dal.dataobject.Amphibmonitor.ObsGeneralADO;
import cn.iocoder.yudao.module.animal.dal.dataobject.Amphibmonitor.ObsMarkRecapBDO;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import lombok.extern.slf4j.Slf4j;

import cn.iocoder.yudao.module.animal.dal.mysql.Amphibmonitor.AmphibSurveyEventMapper;
import cn.iocoder.yudao.module.animal.dal.mysql.Amphibmonitor.CameraTrapCMapper;
import cn.iocoder.yudao.module.animal.dal.mysql.Amphibmonitor.ObsGeneralAMapper;
import cn.iocoder.yudao.module.animal.dal.mysql.Amphibmonitor.ObsMarkRecapBMapper;

import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.enums.ErrorCodeConstants_amphib.*;

/**
 * 两栖动物监测-调查活动主表（A/B/C公共信息） Service 实现类
 *
 * @author 芋道源码
 */
@Service
@Validated
@Slf4j
public class AmphibSurveyEventServiceImpl implements AmphibSurveyEventService {

    @Resource
    private AmphibSurveyEventMapper surveyEventMapper;
    @Resource
    private CameraTrapCMapper cameraTrapCMapper;
    @Resource
    private ObsGeneralAMapper obsGeneralAMapper;
    @Resource
    private ObsMarkRecapBMapper obsMarkRecapBMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createSurveyEvent(AmphibSurveyEventSaveReqVO createReqVO) {
        // 插入
        AmphibSurveyEventDO surveyEvent = BeanUtils.toBean(createReqVO, AmphibSurveyEventDO.class);
        surveyEvent.setId(null);
        surveyEventMapper.insert(surveyEvent);

        // 插入子表
        createCameraTrapCList(surveyEvent.getId(), createReqVO.getCameraTrapCs());
        createObsGeneralAList(surveyEvent.getId(), createReqVO.getObsGeneralAs());
        createObsMarkRecapBList(surveyEvent.getId(), createReqVO.getObsMarkRecapBs());
        // 返回
        return surveyEvent.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateSurveyEvent(AmphibSurveyEventSaveReqVO updateReqVO) {
        // 校验存在
        validateSurveyEventExists(updateReqVO.getId());
        // 更新
        AmphibSurveyEventDO updateObj = BeanUtils.toBean(updateReqVO, AmphibSurveyEventDO.class);
        surveyEventMapper.updateById(updateObj);

        // 更新子表
        updateCameraTrapCList(updateReqVO.getId(), updateReqVO.getCameraTrapCs());
        updateObsGeneralAList(updateReqVO.getId(), updateReqVO.getObsGeneralAs());
        updateObsMarkRecapBList(updateReqVO.getId(), updateReqVO.getObsMarkRecapBs());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteSurveyEvent(Long id) {
        // 校验存在
        validateSurveyEventExists(id);
        // 删除
        surveyEventMapper.deleteById(id);

        // 删除子表
        deleteCameraTrapCByEventId(id);
        deleteObsGeneralAByEventId(id);
        deleteObsMarkRecapBByEventId(id);
    }

    private void validateSurveyEventExists(Long id) {
        if (surveyEventMapper.selectById(id) == null) {
            throw exception(SURVEY_EVENT_NOT_EXISTS);
        }
    }

    @Override
    public AmphibSurveyEventDO getSurveyEvent(Long id) {
        return surveyEventMapper.selectById(id);
    }

    @Override
    public PageResult<AmphibSurveyEventDO> getSurveyEventPage(AmphibSurveyEventPageReqVO pageReqVO) {
        return surveyEventMapper.selectPage(pageReqVO);
    }

    @Override
    public List<AmphibSurveyEventDO> getSurveyEventListByIds(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return new ArrayList<>();
        }
        return surveyEventMapper.selectBatchIds(ids);
    }

    // ==================== 子表（两栖动物监测-红外相机记录（表C）） ====================

    @Override
    public List<CameraTrapCDO> getCameraTrapCListByEventId(Long eventId) {
        return cameraTrapCMapper.selectListByEventId(eventId);
    }

    @Override
    public List<CameraTrapCDO> getCameraTrapCListByEventIds(Collection<Long> eventIds) {
        if (CollUtil.isEmpty(eventIds)) {
            return new ArrayList<>();
        }
        return cameraTrapCMapper.selectListByEventIds(eventIds);
    }

    private void createCameraTrapCList(Long eventId, List<CameraTrapCDO> list) {
        if (list == null || list.isEmpty()) {
            return;
        }
        list.forEach(o -> o.setId(null).setEventId(eventId));
        cameraTrapCMapper.insertBatch(list);
    }

    private void updateCameraTrapCList(Long eventId, List<CameraTrapCDO> list) {
        deleteCameraTrapCByEventId(eventId);
        if (CollUtil.isEmpty(list)) {
            return;
        }
        list.forEach(o -> o.setId(null).setUpdater(null).setUpdateTime(null)); // 解决更新情况下：1）id 冲突；2）updateTime 不更新
        createCameraTrapCList(eventId, list);
    }

    private void deleteCameraTrapCByEventId(Long eventId) {
        cameraTrapCMapper.deleteByEventId(eventId);
    }

    // ==================== 子表（两栖动物监测-常规观测记录（表A）） ====================

    @Override
    public List<ObsGeneralADO> getObsGeneralAListByEventId(Long eventId) {
        return obsGeneralAMapper.selectListByEventId(eventId);
    }

    @Override
    public List<ObsGeneralADO> getObsGeneralAListByEventIds(Collection<Long> eventIds) {
        if (CollUtil.isEmpty(eventIds)) {
            return new ArrayList<>();
        }
        return obsGeneralAMapper.selectListByEventIds(eventIds);
    }

    private void createObsGeneralAList(Long eventId, List<ObsGeneralADO> list) {
        if (list == null || list.isEmpty()) {
            return;
        }
        list.forEach(o -> o.setId(null).setEventId(eventId));
        obsGeneralAMapper.insertBatch(list);
    }

    private void updateObsGeneralAList(Long eventId, List<ObsGeneralADO> list) {
        deleteObsGeneralAByEventId(eventId);
        if (CollUtil.isEmpty(list)) {
            return;
        }
        list.forEach(o -> o.setId(null).setUpdater(null).setUpdateTime(null)); // 解决更新情况下：1）id 冲突；2）updateTime 不更新
        createObsGeneralAList(eventId, list);
    }

    private void deleteObsGeneralAByEventId(Long eventId) {
        obsGeneralAMapper.deleteByEventId(eventId);
    }

    // ==================== 子表（两栖动物监测-标记重捕记录（表B）） ====================

    @Override
    public List<ObsMarkRecapBDO> getObsMarkRecapBListByEventId(Long eventId) {
        return obsMarkRecapBMapper.selectListByEventId(eventId);
    }

    @Override
    public List<ObsMarkRecapBDO> getObsMarkRecapBListByEventIds(Collection<Long> eventIds) {
        if (CollUtil.isEmpty(eventIds)) {
            return new ArrayList<>();
        }
        return obsMarkRecapBMapper.selectListByEventIds(eventIds);
    }

    private void createObsMarkRecapBList(Long eventId, List<ObsMarkRecapBDO> list) {
        if (list == null || list.isEmpty()) {
            return;
        }
        list.forEach(o -> o.setId(null).setEventId(eventId));
        obsMarkRecapBMapper.insertBatch(list);
    }

    private void updateObsMarkRecapBList(Long eventId, List<ObsMarkRecapBDO> list) {
        deleteObsMarkRecapBByEventId(eventId);
        if (CollUtil.isEmpty(list)) {
            return;
        }
        list.forEach(o -> o.setId(null).setUpdater(null).setUpdateTime(null)); // 解决更新情况下：1）id 冲突；2）updateTime 不更新
        createObsMarkRecapBList(eventId, list);
    }

    private void deleteObsMarkRecapBByEventId(Long eventId) {
        obsMarkRecapBMapper.deleteByEventId(eventId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AmphibSurveyEventImportRespVO importObsGeneralAList(List<AmphibObsGeneralAImportExcelVO> importList,
                                                              boolean isUpdateSupport) {
        if (CollUtil.isEmpty(importList)) {
            throw exception(AMPHIB_SURVEY_EVENT_IMPORT_EXCEL_EMPTY);
        }

        List<String> createEventKeys = new ArrayList<>();
        List<String> updateEventKeys = new ArrayList<>();
        Map<String, String> failureEventKeys = new HashMap<>();
        Map<String, Long> eventIdMap = new HashMap<>();

        int rowIndex = 0;
        for (AmphibObsGeneralAImportExcelVO vo : importList) {
            rowIndex++;
            if (vo == null) {
                failureEventKeys.put("row-" + rowIndex, "导入失败：当前行数据为空");
                continue;
            }

            LocalDate surveyDate = parseLocalDate(vo.getSurveyDate());
            if (surveyDate == null) {
                failureEventKeys.put("row-" + rowIndex,
                        StrUtil.format("导入失败：原始日期值=[{}]，不能为空或格式错误，请按 yyyy-MM-dd 填写“日期”列", vo.getSurveyDate()));
                continue;
            }

            String surveyType = mapAmphibSurveyType(vo.getSurveyType());
            LocalTime startTime = parseLocalTime(vo.getStartTime());
            LocalTime endTime = parseLocalTime(vo.getEndTime());
            String key = buildEventKey(vo.getSurveyCode(), surveyType, vo.getSiteName(), vo.getSampleCode(), surveyDate, startTime, endTime, vo.getObservers(), vo.getRecorder());
            try {
                Long eventId = getOrCreateEventId(key, eventIdMap, isUpdateSupport,
                        vo.getSurveyCode(), surveyType, vo.getSiteName(), vo.getSampleCode(), surveyDate,
                        startTime, endTime,
                        vo.getObservers(), vo.getRecorder(),
                        parseBigDecimal(vo.getGpsStartLat()), parseBigDecimal(vo.getGpsStartLon()),
                        parseBigDecimal(vo.getGpsEndLat()), parseBigDecimal(vo.getGpsEndLon()),
                        parseBigDecimal(vo.getAltitudeM()), vo.getWeather(),
                        parseBigDecimal(vo.getAirTempC()), parseBigDecimal(vo.getHumidityPercent()),
                        parseBigDecimal(vo.getWaterTempC()), parseBigDecimal(vo.getWaterPh()), parseBigDecimal(vo.getWaterDepthCm()),
                        vo.getHabitatType(), vo.getShoreVegType(), vo.getDisturbance(),
                        createEventKeys, updateEventKeys, this::deleteObsGeneralAByEventId);

                boolean hasChildInfo =
                        StrUtil.isNotBlank(vo.getAnimalId()) ||
                        StrUtil.isNotBlank(vo.getSpeciesCn()) ||
                        StrUtil.isNotBlank(vo.getSpeciesSci()) ||
                        StrUtil.isNotBlank(vo.getCountAdult()) ||
                        StrUtil.isNotBlank(vo.getCountSubadult()) ||
                        StrUtil.isNotBlank(vo.getCountLarva()) ||
                        StrUtil.isNotBlank(vo.getCountTadpole()) ||
                        StrUtil.isNotBlank(vo.getCountEgg()) ||
                        StrUtil.isNotBlank(vo.getSex()) ||
                        StrUtil.isNotBlank(vo.getBodyLengthCm()) ||
                        StrUtil.isNotBlank(vo.getBodyWeightG()) ||
                        StrUtil.isNotBlank(vo.getMicroHabitat()) ||
                        StrUtil.isNotBlank(vo.getBehaviorType()) ||
                        StrUtil.isNotBlank(vo.getNotes());
                if (hasChildInfo) {
                    ObsGeneralADO child = ObsGeneralADO.builder()
                            .eventId(eventId)
                            .animalId(parseInteger(vo.getAnimalId()))
                            .speciesCn(vo.getSpeciesCn())
                            .speciesSci(vo.getSpeciesSci())
                            .countAdult(parseInteger(vo.getCountAdult()))
                            .countSubadult(parseInteger(vo.getCountSubadult()))
                            .countLarva(parseInteger(vo.getCountLarva()))
                            .countTadpole(parseInteger(vo.getCountTadpole()))
                            .countEgg(parseInteger(vo.getCountEgg()))
                            .sex(vo.getSex())
                            .bodyLengthCm(parseBigDecimal(vo.getBodyLengthCm()))
                            .bodyWeightG(parseBigDecimal(vo.getBodyWeightG()))
                            .microHabitat(vo.getMicroHabitat())
                            .behaviorType(vo.getBehaviorType())
                            .notes(vo.getNotes())
                            .build();
                    child.setId(null);
                    obsGeneralAMapper.insert(child);
                }
            } catch (Exception e) {
                String failureKey = StrUtil.isNotBlank(vo.getSurveyCode()) ? vo.getSurveyCode() : "row-" + rowIndex;
                failureEventKeys.put(failureKey, e.getMessage());
            }
        }

        return AmphibSurveyEventImportRespVO.builder()
                .createEventKeys(createEventKeys)
                .updateEventKeys(updateEventKeys)
                .failureEventKeys(failureEventKeys)
                .build();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AmphibSurveyEventImportRespVO importObsMarkRecapBList(List<AmphibObsMarkRecapBImportExcelVO> importList,
                                                                 boolean isUpdateSupport) {
        if (CollUtil.isEmpty(importList)) {
            throw exception(AMPHIB_SURVEY_EVENT_IMPORT_EXCEL_EMPTY);
        }

        List<String> createEventKeys = new ArrayList<>();
        List<String> updateEventKeys = new ArrayList<>();
        Map<String, String> failureEventKeys = new HashMap<>();
        Map<String, Long> eventIdMap = new HashMap<>();

        int rowIndex = 0;
        for (AmphibObsMarkRecapBImportExcelVO vo : importList) {
            rowIndex++;
            if (vo == null) {
                failureEventKeys.put("row-" + rowIndex, "导入失败：当前行数据为空");
                continue;
            }

            LocalDate surveyDate = parseLocalDate(vo.getSurveyDate());
            if (surveyDate == null) {
                failureEventKeys.put("row-" + rowIndex,
                        StrUtil.format("导入失败：原始日期值=[{}]，不能为空或格式错误，请按 yyyy-MM-dd 填写“日期”列", vo.getSurveyDate()));
                continue;
            }

            String surveyType = mapAmphibSurveyType(vo.getSurveyType());
            LocalTime startTime = parseLocalTime(vo.getStartTime());
            LocalTime endTime = parseLocalTime(vo.getEndTime());
            String key = buildEventKey(vo.getSurveyCode(), surveyType, vo.getSiteName(), vo.getSampleCode(), surveyDate, startTime, endTime, vo.getObservers(), vo.getRecorder());
            try {
                Long eventId = getOrCreateEventId(key, eventIdMap, isUpdateSupport,
                        vo.getSurveyCode(), surveyType, vo.getSiteName(), vo.getSampleCode(), surveyDate,
                        startTime, endTime,
                        vo.getObservers(), vo.getRecorder(),
                        parseBigDecimal(vo.getGpsStartLat()), parseBigDecimal(vo.getGpsStartLon()),
                        parseBigDecimal(vo.getGpsEndLat()), parseBigDecimal(vo.getGpsEndLon()),
                        parseBigDecimal(vo.getAltitudeM()), vo.getWeather(),
                        parseBigDecimal(vo.getAirTempC()), parseBigDecimal(vo.getHumidityPercent()),
                        parseBigDecimal(vo.getWaterTempC()), parseBigDecimal(vo.getWaterPh()), parseBigDecimal(vo.getWaterDepthCm()),
                        vo.getHabitatType(), vo.getShoreVegType(), vo.getDisturbance(),
                        createEventKeys, updateEventKeys, this::deleteObsMarkRecapBByEventId);

                boolean hasChildInfo =
                        StrUtil.isNotBlank(vo.getMarkId()) ||
                        StrUtil.isNotBlank(vo.getAnimalId()) ||
                        StrUtil.isNotBlank(vo.getSpeciesCn()) ||
                        StrUtil.isNotBlank(vo.getSpeciesSci());
                if (hasChildInfo) {
                    log.info("[importMarkRecapB][row={} captureType='{}' recaptureTimeRaw='{}' parsed={}]",
                            rowIndex, vo.getCaptureType(), vo.getRecaptureTime(),
                            parseLocalTime(vo.getRecaptureTime()));
                    ObsMarkRecapBDO child = ObsMarkRecapBDO.builder()
                            .eventId(eventId)
                            .animalId(parseInteger(vo.getAnimalId()))
                            .speciesCn(vo.getSpeciesCn())
                            .speciesSci(vo.getSpeciesSci())
                            .sex(vo.getSex())
                            .markId(vo.getMarkId())
                            .captureType(vo.getCaptureType())
                            .recaptureTime(parseLocalTime(vo.getRecaptureTime()))
                            .recapMarkId(vo.getRecapMarkId())
                            .habitatDetail(vo.getHabitatDetail())
                            .notes(vo.getNotes())
                            .build();
                    child.setId(null);
                    obsMarkRecapBMapper.insert(child);
                }
            } catch (Exception e) {
                String failureKey = StrUtil.isNotBlank(vo.getSurveyCode()) ? vo.getSurveyCode() : "row-" + rowIndex;
                failureEventKeys.put(failureKey, e.getMessage());
            }
        }

        return AmphibSurveyEventImportRespVO.builder()
                .createEventKeys(createEventKeys)
                .updateEventKeys(updateEventKeys)
                .failureEventKeys(failureEventKeys)
                .build();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AmphibSurveyEventImportRespVO importCameraTrapCList(List<AmphibCameraTrapCImportExcelVO> importList,
                                                               boolean isUpdateSupport) {
        if (CollUtil.isEmpty(importList)) {
            throw exception(AMPHIB_SURVEY_EVENT_IMPORT_EXCEL_EMPTY);
        }

        List<String> createEventKeys = new ArrayList<>();
        List<String> updateEventKeys = new ArrayList<>();
        Map<String, String> failureEventKeys = new HashMap<>();
        Map<String, Long> eventIdMap = new HashMap<>();

        int rowIndex = 0;
        for (AmphibCameraTrapCImportExcelVO vo : importList) {
            rowIndex++;
            if (vo == null) {
                failureEventKeys.put("row-" + rowIndex, "导入失败：当前行数据为空");
                continue;
            }

            LocalDate surveyDate = parseLocalDate(vo.getSurveyDate());
            if (surveyDate == null) {
                failureEventKeys.put("row-" + rowIndex,
                        StrUtil.format("导入失败：原始日期值=[{}]，不能为空或格式错误，请按 yyyy-MM-dd 填写“日期”列", vo.getSurveyDate()));
                continue;
            }

            String surveyType = mapAmphibSurveyType(vo.getSurveyType());
            LocalTime startTime = parseLocalTime(vo.getStartTime());
            LocalTime endTime = parseLocalTime(vo.getEndTime());
            String key = buildEventKey(vo.getSurveyCode(), surveyType, vo.getSiteName(), vo.getSampleCode(), surveyDate, startTime, endTime, vo.getObservers(), vo.getRecorder());
            try {
                Long eventId = getOrCreateEventId(key, eventIdMap, isUpdateSupport,
                        vo.getSurveyCode(), surveyType, vo.getSiteName(), vo.getSampleCode(), surveyDate,
                        startTime, endTime,
                        vo.getObservers(), vo.getRecorder(),
                        parseBigDecimal(vo.getGpsStartLat()), parseBigDecimal(vo.getGpsStartLon()),
                        parseBigDecimal(vo.getGpsEndLat()), parseBigDecimal(vo.getGpsEndLon()),
                        parseBigDecimal(vo.getAltitudeM()), vo.getWeather(),
                        parseBigDecimal(vo.getAirTempC()), parseBigDecimal(vo.getHumidityPercent()),
                        parseBigDecimal(vo.getWaterTempC()), parseBigDecimal(vo.getWaterPh()), parseBigDecimal(vo.getWaterDepthCm()),
                        vo.getHabitatType(), vo.getShoreVegType(), vo.getDisturbance(),
                        createEventKeys, updateEventKeys, this::deleteCameraTrapCByEventId);

                boolean hasChildInfo =
                        StrUtil.isNotBlank(vo.getCameraCode()) ||
                        StrUtil.isNotBlank(vo.getFileName()) ||
                        StrUtil.isNotBlank(vo.getAnimalId()) ||
                        StrUtil.isNotBlank(vo.getChineseName()) ||
                        StrUtil.isNotBlank(vo.getScientificName());
                if (hasChildInfo) {
                    CameraTrapCDO child = CameraTrapCDO.builder()
                            .eventId(eventId)
                            .cameraCode(vo.getCameraCode())
                            .fileName(vo.getFileName())
                            .fileType(vo.getFileType())
                            .shootTime(parseLocalDateTime(vo.getShootTime()))
                            .animalId(parseInteger(vo.getAnimalId()))
                            .chineseName(vo.getChineseName())
                            .scientificName(vo.getScientificName())
                            .count(parseInteger(vo.getCount()))
                            .isEffective(vo.getIsEffective())
                            .notes(vo.getNotes())
                            .build();
                    child.setId(null);
                    cameraTrapCMapper.insert(child);
                }
            } catch (Exception e) {
                String failureKey = StrUtil.isNotBlank(vo.getSurveyCode()) ? vo.getSurveyCode() : "row-" + rowIndex;
                failureEventKeys.put(failureKey, e.getMessage());
            }
        }

        return AmphibSurveyEventImportRespVO.builder()
                .createEventKeys(createEventKeys)
                .updateEventKeys(updateEventKeys)
                .failureEventKeys(failureEventKeys)
                .build();
    }

    private String buildEventKey(String surveyCode, String surveyType, String siteName, String sampleCode,
                                 LocalDate surveyDate, LocalTime startTime, LocalTime endTime, String observers, String recorder) {
        return StrUtil.format("{}_{}_{}_{}_{}_{}_{}_{}_{}",
                StrUtil.nullToEmpty(StrUtil.trim(surveyCode)),
                StrUtil.nullToEmpty(StrUtil.trim(surveyType)),
                StrUtil.nullToEmpty(StrUtil.trim(siteName)),
                StrUtil.nullToEmpty(StrUtil.trim(sampleCode)),
                surveyDate,
                startTime,
                endTime,
                StrUtil.nullToEmpty(StrUtil.trim(observers)),
                StrUtil.nullToEmpty(StrUtil.trim(recorder)));
    }

    private Long getOrCreateEventId(String key,
                                   Map<String, Long> eventIdMap,
                                   boolean isUpdateSupport,
                                   String surveyCode,
                                   String surveyType,
                                   String siteName,
                                   String sampleCode,
                                   LocalDate surveyDate,
                                   LocalTime startTime,
                                   LocalTime endTime,
                                   String observers,
                                   String recorder,
                                   BigDecimal gpsStartLat,
                                   BigDecimal gpsStartLon,
                                   BigDecimal gpsEndLat,
                                   BigDecimal gpsEndLon,
                                   BigDecimal altitudeM,
                                   String weather,
                                   BigDecimal airTempC,
                                   BigDecimal humidityPercent,
                                   BigDecimal waterTempC,
                                   BigDecimal waterPh,
                                   BigDecimal waterDepthCm,
                                   String habitatType,
                                   String shoreVegType,
                                   String disturbance,
                                   List<String> createEventKeys,
                                   List<String> updateEventKeys,
                                   Consumer<Long> updateChildCleaner) {
        String codeKey = normalizeImportCode(surveyCode);
        String importKey = StrUtil.format("{}_{}_{}_{}_{}_{}_{}_{}_{}_{}_{}_{}_{}_{}_{}_{}_{}_{}_{}_{}_{}_{}_{}_{}",
                codeKey,
                normalizeImportText(surveyType),
                normalizeImportText(siteName),
                normalizeImportText(sampleCode),
                surveyDate,
                startTime,
                endTime,
                normalizeImportText(observers),
                normalizeImportText(recorder),
                gpsStartLat, gpsStartLon, gpsEndLat, gpsEndLon,
                altitudeM, normalizeImportText(weather), airTempC, humidityPercent,
                waterTempC, waterPh, waterDepthCm,
                normalizeImportText(habitatType), normalizeImportText(shoreVegType), normalizeImportText(disturbance));
        
        if (StrUtil.isBlank(codeKey)) {
            throw new IllegalArgumentException("导入失败：调查活动编号不能为空");
        }
        Long cachedId = eventIdMap.get(importKey);
        if (cachedId != null) {
            return cachedId;
        }

        AmphibSurveyEventDO existEvent = findExistingEventByImportKey(codeKey, surveyType, siteName, sampleCode,
                surveyDate, startTime, endTime, observers, recorder,
                gpsStartLat, gpsStartLon, gpsEndLat, gpsEndLon,
                altitudeM, weather, airTempC, humidityPercent,
                waterTempC, waterPh, waterDepthCm,
                habitatType, shoreVegType, disturbance);

        Long eventId;
        if (existEvent != null) {
            if (!isUpdateSupport) {
                throw new IllegalArgumentException(buildDuplicateImportMessage(codeKey));
            }
            eventId = existEvent.getId();
            AmphibSurveyEventDO updateEvent = AmphibSurveyEventDO.builder()
                    .id(existEvent.getId())
                    .surveyCode(codeKey)
                    .surveyType(StrUtil.emptyToDefault(surveyType, existEvent.getSurveyType()))
                    .siteName(StrUtil.emptyToDefault(siteName, existEvent.getSiteName()))
                    .sampleCode(StrUtil.emptyToDefault(sampleCode, existEvent.getSampleCode()))
                    .surveyDate(surveyDate)
                    .startTime(startTime != null ? startTime : existEvent.getStartTime())
                    .endTime(endTime != null ? endTime : existEvent.getEndTime())
                    .observers(StrUtil.emptyToDefault(observers, existEvent.getObservers()))
                    .recorder(StrUtil.emptyToDefault(recorder, existEvent.getRecorder()))
                    .gpsStartLat(gpsStartLat != null ? gpsStartLat : existEvent.getGpsStartLat())
                    .gpsStartLon(gpsStartLon != null ? gpsStartLon : existEvent.getGpsStartLon())
                    .gpsEndLat(gpsEndLat != null ? gpsEndLat : existEvent.getGpsEndLat())
                    .gpsEndLon(gpsEndLon != null ? gpsEndLon : existEvent.getGpsEndLon())
                    .altitudeM(altitudeM != null ? altitudeM : existEvent.getAltitudeM())
                    .weather(StrUtil.emptyToDefault(weather, existEvent.getWeather()))
                    .airTempC(airTempC != null ? airTempC : existEvent.getAirTempC())
                    .humidityPercent(humidityPercent != null ? humidityPercent : existEvent.getHumidityPercent())
                    .waterTempC(waterTempC != null ? waterTempC : existEvent.getWaterTempC())
                    .waterPh(waterPh != null ? waterPh : existEvent.getWaterPh())
                    .waterDepthCm(waterDepthCm != null ? waterDepthCm : existEvent.getWaterDepthCm())
                    .habitatType(StrUtil.emptyToDefault(habitatType, existEvent.getHabitatType()))
                    .shoreVegType(StrUtil.emptyToDefault(shoreVegType, existEvent.getShoreVegType()))
                    .disturbance(StrUtil.emptyToDefault(disturbance, existEvent.getDisturbance()))
                    .build();
            surveyEventMapper.updateById(updateEvent);
            updateEventKeys.add(codeKey);

        } else {
            if (isUpdateSupport) {
                throw new IllegalArgumentException(buildMissingImportMessage(codeKey));
            }
            AmphibSurveyEventDO newEvent = AmphibSurveyEventDO.builder()
                    .surveyCode(codeKey)
                    .surveyType(surveyType)
                    .siteName(siteName)
                    .sampleCode(sampleCode)
                    .surveyDate(surveyDate)
                    .startTime(startTime)
                    .endTime(endTime)
                    .observers(observers)
                    .recorder(recorder)
                    .gpsStartLat(gpsStartLat)
                    .gpsStartLon(gpsStartLon)
                    .gpsEndLat(gpsEndLat)
                    .gpsEndLon(gpsEndLon)
                    .altitudeM(altitudeM)
                    .weather(weather)
                    .airTempC(airTempC)
                    .humidityPercent(humidityPercent)
                    .waterTempC(waterTempC)
                    .waterPh(waterPh)
                    .waterDepthCm(waterDepthCm)
                    .habitatType(habitatType)
                    .shoreVegType(shoreVegType)
                    .disturbance(disturbance)
                    .build();
            surveyEventMapper.insert(newEvent);
            eventId = newEvent.getId();
            createEventKeys.add(codeKey);
        }

        eventIdMap.put(importKey, eventId);
        return eventId;
    }

    private AmphibSurveyEventDO findExistingEventByImportKey(String surveyCode, String surveyType, String siteName,
                                                              String sampleCode, LocalDate surveyDate,
                                                              LocalTime startTime, LocalTime endTime,
                                                              String observers, String recorder,
                                                              BigDecimal gpsStartLat, BigDecimal gpsStartLon,
                                                              BigDecimal gpsEndLat, BigDecimal gpsEndLon,
                                                              BigDecimal altitudeM, String weather,
                                                              BigDecimal airTempC, BigDecimal humidityPercent,
                                                              BigDecimal waterTempC, BigDecimal waterPh,
                                                              BigDecimal waterDepthCm, String habitatType,
                                                              String shoreVegType, String disturbance) {
        List<AmphibSurveyEventDO> candidates = surveyEventMapper.selectList(new LambdaQueryWrapperX<AmphibSurveyEventDO>()
                .eq(AmphibSurveyEventDO::getSurveyCode, surveyCode)
                .orderByDesc(AmphibSurveyEventDO::getId));
        for (AmphibSurveyEventDO candidate : candidates) {
            if (Objects.equals(candidate.getSurveyDate(), surveyDate)
                    && Objects.equals(candidate.getStartTime(), startTime)
                    && Objects.equals(candidate.getEndTime(), endTime)
                    && StrUtil.equals(StrUtil.trimToEmpty(candidate.getSurveyCode()), StrUtil.trimToEmpty(surveyCode))
                    && StrUtil.equals(StrUtil.trimToEmpty(candidate.getSurveyType()), StrUtil.trimToEmpty(surveyType))
                    && StrUtil.equals(StrUtil.trimToEmpty(candidate.getSiteName()), StrUtil.trimToEmpty(siteName))
                    && StrUtil.equals(StrUtil.trimToEmpty(candidate.getSampleCode()), StrUtil.trimToEmpty(sampleCode))
                    && StrUtil.equals(StrUtil.trimToEmpty(candidate.getObservers()), StrUtil.trimToEmpty(observers))
                    && StrUtil.equals(StrUtil.trimToEmpty(candidate.getRecorder()), StrUtil.trimToEmpty(recorder))
                    && bigDecimalEquals(candidate.getGpsStartLat(), gpsStartLat)
                    && bigDecimalEquals(candidate.getGpsStartLon(), gpsStartLon)
                    && bigDecimalEquals(candidate.getGpsEndLat(), gpsEndLat)
                    && bigDecimalEquals(candidate.getGpsEndLon(), gpsEndLon)
                    && bigDecimalEquals(candidate.getAltitudeM(), altitudeM)
                    && StrUtil.equals(StrUtil.trimToEmpty(candidate.getWeather()), StrUtil.trimToEmpty(weather))
                    && bigDecimalEquals(candidate.getAirTempC(), airTempC)
                    && bigDecimalEquals(candidate.getHumidityPercent(), humidityPercent)
                    && bigDecimalEquals(candidate.getWaterTempC(), waterTempC)
                    && bigDecimalEquals(candidate.getWaterPh(), waterPh)
                    && bigDecimalEquals(candidate.getWaterDepthCm(), waterDepthCm)
                    && StrUtil.equals(StrUtil.trimToEmpty(candidate.getHabitatType()), StrUtil.trimToEmpty(habitatType))
                    && StrUtil.equals(StrUtil.trimToEmpty(candidate.getShoreVegType()), StrUtil.trimToEmpty(shoreVegType))
                    && StrUtil.equals(StrUtil.trimToEmpty(candidate.getDisturbance()), StrUtil.trimToEmpty(disturbance))) {
                return candidate;
            }
        }
        return null;
    }

    private boolean bigDecimalEquals(BigDecimal b1, BigDecimal b2) {
        if (b1 == null && b2 == null) return true;
        if (b1 == null || b2 == null) return false;
        return b1.compareTo(b2) == 0;
    }

    private String normalizeImportText(String value) {
        return StrUtil.trimToEmpty(value);
    }

    private String normalizeImportCode(String surveyCode) {
        return StrUtil.trimToEmpty(surveyCode);
    }

    private String buildDuplicateImportMessage(String surveyCode) {
        return StrUtil.format("导入失败：调查活动编号 [{}] 对应的主表归并字段组合已存在；如需修改请勾选更新导入", surveyCode);
    }

    private String buildMissingImportMessage(String surveyCode) {
        return StrUtil.format("导入失败：调查活动编号 [{}] 对应的主表归并字段组合不存在，无法更新", surveyCode);
    }

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter DATE_FORMATTER_LENIENT = DateTimeFormatter.ofPattern("yyyy-M-d");
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final DateTimeFormatter TIME_FORMATTER_HM = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter DATE_TIME_FORMATTER_HM = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private LocalDate parseLocalDate(String raw) {
        if (StrUtil.isBlank(raw)) {
            return null;
        }
        String value = raw.trim();
        if (value.contains("T")) {
            value = value.replace('T', ' ');
        }
        if (value.contains(" ")) {
            value = value.substring(0, value.indexOf(' '));
        }
        value = value.replace('/', '-');

        try {
            return LocalDate.parse(value, DATE_FORMATTER);
        } catch (Exception ignored) {
            try {
                return LocalDate.parse(value, DATE_FORMATTER_LENIENT);
            } catch (Exception ignored2) {
                try {
                    return LocalDateTime.parse(raw.trim(), DATE_TIME_FORMATTER).toLocalDate();
                } catch (Exception ignored3) {
                    try {
                        return LocalDateTime.parse(raw.trim(), DATE_TIME_FORMATTER_HM).toLocalDate();
                    } catch (Exception ignored4) {
                        return null;
                    }
                }
            }
        }
    }

    private LocalTime parseLocalTime(String raw) {
        if (StrUtil.isBlank(raw)) {
            return null;
        }
        String value = raw.trim();
        try {
            return LocalTime.parse(value, TIME_FORMATTER);
        } catch (Exception ignored) {
            try {
                return LocalTime.parse(value, TIME_FORMATTER_HM);
            } catch (Exception ignored2) {
                return null;
            }
        }
    }

    private LocalDateTime parseLocalDateTime(String raw) {
        if (StrUtil.isBlank(raw)) {
            return null;
        }
        String value = raw.trim();
        try {
            return LocalDateTime.parse(value, DATE_TIME_FORMATTER);
        } catch (Exception ignored) {
            try {
                return LocalDateTime.parse(value, DATE_TIME_FORMATTER_HM);
            } catch (Exception ignored2) {
                return null;
            }
        }
    }

    private Integer parseInteger(String raw) {
        if (StrUtil.isBlank(raw)) {
            return null;
        }
        try {
            return Integer.valueOf(raw.trim());
        } catch (Exception ignored) {
            return null;
        }
    }

    private BigDecimal parseBigDecimal(String raw) {
        if (StrUtil.isBlank(raw)) {
            return null;
        }
        try {
            return new BigDecimal(raw.trim());
        } catch (Exception ignored) {
            return null;
        }
    }

    private String mapAmphibSurveyType(String raw) {
        if (StrUtil.isBlank(raw)) {
            return null;
        }
        String v = raw.trim();
        if (v.length() == 1 && "ABC".contains(v.toUpperCase())) {
            return v.toUpperCase();
        }
        if (v.contains("样线")) return "A";
        if (v.contains("样方")) return "A";
        if (v.contains("栅栏") || v.contains("陷阱")) return "A";
        if (v.contains("标记") || v.contains("重捕")) return "B";
        if (v.contains("红外") || v.contains("相机")) return "C";
        return v;
    }

}