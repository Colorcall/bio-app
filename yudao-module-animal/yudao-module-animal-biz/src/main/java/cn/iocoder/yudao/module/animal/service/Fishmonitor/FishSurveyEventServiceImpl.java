package cn.iocoder.yudao.module.animal.service.Fishmonitor;

import org.springframework.stereotype.Service;
import javax.annotation.Resource;
import org.springframework.validation.annotation.Validated;
import org.springframework.transaction.annotation.Transactional;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;

import com.baomidou.mybatisplus.core.toolkit.support.SFunction;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import cn.iocoder.yudao.module.animal.controller.admin.Fishmonitor.vo.*;
import cn.iocoder.yudao.module.animal.dal.dataobject.Fishmonitor.FishSurveyEventDO;
import cn.iocoder.yudao.module.animal.dal.dataobject.Fishmonitor.ObsEarlyResourceBDO;
import cn.iocoder.yudao.module.animal.dal.dataobject.Fishmonitor.ObsMarkRecapDDO;
import cn.iocoder.yudao.module.animal.dal.dataobject.Fishmonitor.ObsSonarCDO;
import cn.iocoder.yudao.module.animal.dal.dataobject.Fishmonitor.ObsAdultCatchADO;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;

import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;

import cn.iocoder.yudao.module.animal.dal.mysql.Fishmonitor.FishSurveyEventMapper;
import cn.iocoder.yudao.module.animal.dal.mysql.Fishmonitor.ObsEarlyResourceBMapper;
import cn.iocoder.yudao.module.animal.dal.mysql.Fishmonitor.ObsMarkRecapDMapper;
import cn.iocoder.yudao.module.animal.dal.mysql.Fishmonitor.ObsSonarCMapper;
import cn.iocoder.yudao.module.animal.dal.mysql.Fishmonitor.ObsAdultCatchAMapper;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.enums.ErrorCodeConstants_fish.*;

/**
 * 鱼类监测-调查活动主表（A/B/C/D公共表头与环境参数） Service 实现�?
 *
 * @author 芋道源码
 */
@Service
@Validated
public class FishSurveyEventServiceImpl implements FishSurveyEventService {

    @Resource
    private FishSurveyEventMapper surveyEventMapper;
    @Resource
    private ObsEarlyResourceBMapper obsEarlyResourceBMapper;
    @Resource
    private ObsMarkRecapDMapper obsMarkRecapDMapper;
    @Resource
    private ObsSonarCMapper obsSonarCMapper;
    @Resource
    private ObsAdultCatchAMapper obsAdultCatchAMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createSurveyEvent(FishSurveyEventSaveReqVO createReqVO) {
        // 插入
        FishSurveyEventDO surveyEvent = BeanUtils.toBean(createReqVO, FishSurveyEventDO.class);
        surveyEvent.setId(null);
        surveyEventMapper.insert(surveyEvent);

        // 插入子表
        createObsEarlyResourceBList(surveyEvent.getId(), createReqVO.getObsEarlyResourceBs());
        createObsMarkRecapDList(surveyEvent.getId(), createReqVO.getObsMarkRecapDs());
        createObsSonarCList(surveyEvent.getId(), createReqVO.getObsSonarCs());
        createObsAdultCatchAList(surveyEvent.getId(), createReqVO.getObsAdultCatchAs());
        // 返回
        return surveyEvent.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateSurveyEvent(FishSurveyEventSaveReqVO updateReqVO) {
        // 校验存在
        validateSurveyEventExists(updateReqVO.getId());
        // 更新
        FishSurveyEventDO updateObj = BeanUtils.toBean(updateReqVO, FishSurveyEventDO.class);
        surveyEventMapper.updateById(updateObj);

        // 更新子表
        updateObsEarlyResourceBList(updateReqVO.getId(), updateReqVO.getObsEarlyResourceBs());
        updateObsMarkRecapDList(updateReqVO.getId(), updateReqVO.getObsMarkRecapDs());
        updateObsSonarCList(updateReqVO.getId(), updateReqVO.getObsSonarCs());
        updateObsAdultCatchAList(updateReqVO.getId(), updateReqVO.getObsAdultCatchAs());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteSurveyEvent(Long id) {
        // 校验存在
        validateSurveyEventExists(id);
        // 删除
        surveyEventMapper.deleteById(id);

        // 删除子表
        deleteObsEarlyResourceBByEventId(id);
        deleteObsMarkRecapDByEventId(id);
        deleteObsSonarCByEventId(id);
        deleteObsAdultCatchAByEventId(id);
    }

    private void validateSurveyEventExists(Long id) {
        if (surveyEventMapper.selectById(id) == null) {
            throw exception(SURVEY_EVENT_NOT_EXISTS);
        }
    }

    @Override
    public FishSurveyEventDO getSurveyEvent(Long id) {
        return surveyEventMapper.selectById(id);
    }

    @Override
    public PageResult<FishSurveyEventDO> getSurveyEventPage(FishSurveyEventPageReqVO pageReqVO) {
        return surveyEventMapper.selectPage(pageReqVO);
    }

    @Override
    public List<FishSurveyEventDO> getSurveyEventListByIds(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return new ArrayList<>();
        }
        return surveyEventMapper.selectBatchIds(ids);
    }

    @Override
    public List<FishSurveyEventDO> getSurveyEventListForExportByIds(List<Long> ids) {
        return getSurveyEventListByIds(ids);
    }

    // ==================== 子表（鱼类监�?早期资源（鱼卵仔鱼，表B）） ====================

    @Override
    public List<ObsEarlyResourceBDO> getObsEarlyResourceBListByEventId(Long eventId) {
        return obsEarlyResourceBMapper.selectListByEventId(eventId);
    }

    @Override
    public List<ObsEarlyResourceBDO> getObsEarlyResourceBListByEventIds(Collection<Long> eventIds) {
        if (CollUtil.isEmpty(eventIds)) {
            return new ArrayList<>();
        }
        return obsEarlyResourceBMapper.selectListByEventIds(eventIds);
    }

    private void createObsEarlyResourceBList(Long eventId, List<ObsEarlyResourceBDO> list) {
        list.forEach(o -> o.setId(null).setEventId(eventId));
        obsEarlyResourceBMapper.insertBatch(list);
    }

    private void updateObsEarlyResourceBList(Long eventId, List<ObsEarlyResourceBDO> list) {
        deleteObsEarlyResourceBByEventId(eventId);
        if (CollUtil.isEmpty(list)) {
            return;
        }
        list.forEach(o -> o.setId(null).setUpdater(null).setUpdateTime(null)); // 解决更新情况下：1）id 冲突�?）updateTime 不更�?
        createObsEarlyResourceBList(eventId, list);
    }

    private void deleteObsEarlyResourceBByEventId(Long eventId) {
        obsEarlyResourceBMapper.deleteByEventId(eventId);
    }

    // ==================== 子表（鱼类监�?标记重捕（表D）） ====================

    @Override
    public List<ObsMarkRecapDDO> getObsMarkRecapDListByEventId(Long eventId) {
        return obsMarkRecapDMapper.selectListByEventId(eventId);
    }

    @Override
    public List<ObsMarkRecapDDO> getObsMarkRecapDListByEventIds(Collection<Long> eventIds) {
        if (CollUtil.isEmpty(eventIds)) {
            return new ArrayList<>();
        }
        return obsMarkRecapDMapper.selectListByEventIds(eventIds);
    }

    private void createObsMarkRecapDList(Long eventId, List<ObsMarkRecapDDO> list) {
        list.forEach(o -> o.setId(null).setEventId(eventId));
        obsMarkRecapDMapper.insertBatch(list);
    }

    private void updateObsMarkRecapDList(Long eventId, List<ObsMarkRecapDDO> list) {
        deleteObsMarkRecapDByEventId(eventId);
        if (CollUtil.isEmpty(list)) {
            return;
        }
        list.forEach(o -> o.setId(null).setUpdater(null).setUpdateTime(null)); // 解决更新情况下：1）id 冲突�?）updateTime 不更�?
        createObsMarkRecapDList(eventId, list);
    }

    private void deleteObsMarkRecapDByEventId(Long eventId) {
        obsMarkRecapDMapper.deleteByEventId(eventId);
    }

    // ==================== 子表（鱼类监�?声呐探测（表C）） ====================

    @Override
    public List<ObsSonarCDO> getObsSonarCListByEventId(Long eventId) {
        return obsSonarCMapper.selectListByEventId(eventId);
    }

    @Override
    public List<ObsSonarCDO> getObsSonarCListByEventIds(Collection<Long> eventIds) {
        if (CollUtil.isEmpty(eventIds)) {
            return new ArrayList<>();
        }
        return obsSonarCMapper.selectListByEventIds(eventIds);
    }

    private void createObsSonarCList(Long eventId, List<ObsSonarCDO> list) {
        list.forEach(o -> o.setId(null).setEventId(eventId));
        obsSonarCMapper.insertBatch(list);
    }

    private void updateObsSonarCList(Long eventId, List<ObsSonarCDO> list) {
        deleteObsSonarCByEventId(eventId);
        if (CollUtil.isEmpty(list)) {
            return;
        }
        list.forEach(o -> o.setId(null).setUpdater(null).setUpdateTime(null)); // 解决更新情况下：1）id 冲突�?）updateTime 不更�?
        createObsSonarCList(eventId, list);
    }

    private void deleteObsSonarCByEventId(Long eventId) {
        obsSonarCMapper.deleteByEventId(eventId);
    }

    // ==================== 子表（鱼类监�?渔获物与生物学测量（表A）） ====================

    @Override
    public List<ObsAdultCatchADO> getObsAdultCatchAListByEventId(Long eventId) {
        return obsAdultCatchAMapper.selectListByEventId(eventId);
    }

    @Override
    public List<ObsAdultCatchADO> getObsAdultCatchAListByEventIds(Collection<Long> eventIds) {
        if (CollUtil.isEmpty(eventIds)) {
            return new ArrayList<>();
        }
        return obsAdultCatchAMapper.selectListByEventIds(eventIds);
    }

    private void createObsAdultCatchAList(Long eventId, List<ObsAdultCatchADO> list) {
        list.forEach(o -> o.setId(null).setEventId(eventId));
        obsAdultCatchAMapper.insertBatch(list);
    }

    private void updateObsAdultCatchAList(Long eventId, List<ObsAdultCatchADO> list) {
        deleteObsAdultCatchAByEventId(eventId);
        if (CollUtil.isEmpty(list)) {
            return;
        }
        list.forEach(o -> o.setId(null).setUpdater(null).setUpdateTime(null)); // 解决更新情况下：1）id 冲突�?）updateTime 不更�?
        createObsAdultCatchAList(eventId, list);
    }

    private void deleteObsAdultCatchAByEventId(Long eventId) {
        obsAdultCatchAMapper.deleteByEventId(eventId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FishSurveyEventImportRespVO importAdultCatchAList(List<FishAdultCatchAImportExcelVO> importList,
                                                            boolean isUpdateSupport) {
        if (CollUtil.isEmpty(importList)) {
            throw exception(FISH_SURVEY_EVENT_IMPORT_EXCEL_EMPTY);
        }

        List<String> createEventKeys = new ArrayList<>();
        List<String> updateEventKeys = new ArrayList<>();
        Map<String, String> failureEventKeys = new HashMap<>();
        Map<String, Long> eventIdMap = new HashMap<>();
        String lastSurveyCode = null;
        String lastSurveyTypeRaw = null;
        String lastWaterBody = null;
        String lastSectionName = null;
        String lastSurveyDateText = null;
        String lastTimeStartText = null;
        String lastObservers = null;
        String lastGpsLat = null;
        String lastGpsLon = null;
        String lastAltitudeM = null;
        String lastWeather = null;
        String lastWaterTempC = null;
        String lastPhValue = null;
        String lastDoValue = null;
        String lastTransparencyCm = null;
        String lastConductivityUsCm = null;
        String lastSubstrateType = null;
        String lastHabitatDesc = null;

        int rowIndex = 0;
        for (FishAdultCatchAImportExcelVO vo : importList) {
            rowIndex++;
            if (vo == null) {
                failureEventKeys.put("row-" + rowIndex, "导入失败：当前行数据为空");
                continue;
            }

            String surveyCode = StrUtil.isBlank(vo.getSurveyCode()) ? lastSurveyCode : vo.getSurveyCode();
            String surveyTypeRaw = StrUtil.isBlank(vo.getSurveyType()) ? lastSurveyTypeRaw : vo.getSurveyType();
            String waterBody = StrUtil.isBlank(vo.getWaterBody()) ? lastWaterBody : vo.getWaterBody();
            String sectionName = StrUtil.isBlank(vo.getSectionName()) ? lastSectionName : vo.getSectionName();
            String surveyDateText = StrUtil.isBlank(vo.getSurveyDate()) ? lastSurveyDateText : vo.getSurveyDate();
            String timeStartText = StrUtil.isBlank(vo.getTimeStart()) ? lastTimeStartText : vo.getTimeStart();
            String observers = StrUtil.isBlank(vo.getObservers()) ? lastObservers : vo.getObservers();
            String gpsLatText = StrUtil.isBlank(vo.getGpsLat()) ? lastGpsLat : vo.getGpsLat();
            String gpsLonText = StrUtil.isBlank(vo.getGpsLon()) ? lastGpsLon : vo.getGpsLon();
            String altitudeMText = StrUtil.isBlank(vo.getAltitudeM()) ? lastAltitudeM : vo.getAltitudeM();
            String weather = StrUtil.isBlank(vo.getWeather()) ? lastWeather : vo.getWeather();
            String waterTempCText = StrUtil.isBlank(vo.getWaterTempC()) ? lastWaterTempC : vo.getWaterTempC();
            String phValueText = StrUtil.isBlank(vo.getPhValue()) ? lastPhValue : vo.getPhValue();
            String doValueText = StrUtil.isBlank(vo.getDoValue()) ? lastDoValue : vo.getDoValue();
            String transparencyCmText = StrUtil.isBlank(vo.getTransparencyCm()) ? lastTransparencyCm : vo.getTransparencyCm();
            String conductivityUsCmText = StrUtil.isBlank(vo.getConductivityUsCm()) ? lastConductivityUsCm : vo.getConductivityUsCm();
            String substrateType = StrUtil.isBlank(vo.getSubstrateType()) ? lastSubstrateType : vo.getSubstrateType();
            String habitatDesc = StrUtil.isBlank(vo.getHabitatDesc()) ? lastHabitatDesc : vo.getHabitatDesc();

            LocalDate surveyDate = parseLocalDate(surveyDateText);
            if (surveyDate == null) {
                String rawDate = surveyDateText;
                failureEventKeys.put("row-" + rowIndex,
                        StrUtil.format("导入失败：原始日期�?[{}]，不能为空或格式错误，请�?yyyy-MM-dd 填写“日期”列", rawDate));
                continue;
            }

            lastSurveyCode = surveyCode;
            lastSurveyTypeRaw = surveyTypeRaw;
            lastWaterBody = waterBody;
            lastSectionName = sectionName;
            lastSurveyDateText = surveyDateText;
            lastTimeStartText = timeStartText;
            lastObservers = observers;
            lastGpsLat = gpsLatText;
            lastGpsLon = gpsLonText;
            lastAltitudeM = altitudeMText;
            lastWeather = weather;
            lastWaterTempC = waterTempCText;
            lastPhValue = phValueText;
            lastDoValue = doValueText;
            lastTransparencyCm = transparencyCmText;
            lastConductivityUsCm = conductivityUsCmText;
            lastSubstrateType = substrateType;
            lastHabitatDesc = habitatDesc;

            String surveyType = mapFishSurveyType(surveyTypeRaw);
            LocalTime timeStart = parseLocalTime(timeStartText);
            String key = buildEventKey(surveyCode, surveyType, waterBody, sectionName, surveyDate, timeStart, observers);
            try {
                Long eventId = getOrCreateEventId(key, eventIdMap, isUpdateSupport,
                        surveyCode, surveyType, waterBody, sectionName, surveyDate,
                        timeStart, observers,
                        parseBigDecimal(gpsLatText), parseBigDecimal(gpsLonText), parseBigDecimal(altitudeMText),
                        weather, parseBigDecimal(waterTempCText), parseBigDecimal(phValueText),
                        parseBigDecimal(doValueText), parseBigDecimal(transparencyCmText),
                        parseBigDecimal(conductivityUsCmText), substrateType, habitatDesc,
                        createEventKeys, updateEventKeys, this::deleteObsAdultCatchAByEventId);

                boolean hasChildInfo =
                        StrUtil.isNotBlank(vo.getAnimalId()) ||
                        StrUtil.isNotBlank(vo.getChineseName()) ||
                        StrUtil.isNotBlank(vo.getScientificName()) ||
                        StrUtil.isNotBlank(vo.getGearMethod()) ||
                        StrUtil.isNotBlank(vo.getCount()) ||
                        StrUtil.isNotBlank(vo.getSpecimenNo());
                if (hasChildInfo) {
                    ObsAdultCatchADO child = ObsAdultCatchADO.builder()
                            .eventId(eventId)
                            .animalId(parseInteger(vo.getAnimalId()))
                            .chineseName(vo.getChineseName())
                            .scientificName(vo.getScientificName())
                            .gearMethod(vo.getGearMethod())
                            .count(parseInteger(vo.getCount()))
                            .weightTotalG(parseBigDecimal(vo.getWeightTotalG()))
                            .specimenNo(vo.getSpecimenNo())
                            .lengthTotalMm(parseBigDecimal(vo.getLengthTotalMm()))
                            .lengthBodyMm(parseBigDecimal(vo.getLengthBodyMm()))
                            .weightBodyG(parseBigDecimal(vo.getWeightBodyG()))
                            .sex(vo.getSex())
                            .maturityStage(StrUtil.trimToNull(vo.getMaturityStage()))
                            .intestineFullness(parseInteger(vo.getIntestineFullness()))
                            .photoFile(vo.getPhotoFile())
                            .dnaSampleCode(vo.getDnaSampleCode())
                            .remark(vo.getRemark())
                            .build();
                    child.setId(null);
                    obsAdultCatchAMapper.insert(child);
                }
            } catch (Exception e) {
                String failureKey = StrUtil.isNotBlank(key) ? key : "row-" + rowIndex;
                failureEventKeys.put(failureKey, e.getMessage());
            }
        }

        return FishSurveyEventImportRespVO.builder()
                .createEventKeys(createEventKeys)
                .updateEventKeys(updateEventKeys)
                .failureEventKeys(failureEventKeys)
                .build();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FishSurveyEventImportRespVO importEarlyResourceBList(List<FishEarlyResourceBImportExcelVO> importList,
                                                               boolean isUpdateSupport) {
        if (CollUtil.isEmpty(importList)) {
            throw exception(FISH_SURVEY_EVENT_IMPORT_EXCEL_EMPTY);
        }

        List<String> createEventKeys = new ArrayList<>();
        List<String> updateEventKeys = new ArrayList<>();
        Map<String, String> failureEventKeys = new HashMap<>();
        Map<String, Long> eventIdMap = new HashMap<>();

        int rowIndex = 0;
        for (FishEarlyResourceBImportExcelVO vo : importList) {
            rowIndex++;
            if (vo == null) {
                failureEventKeys.put("row-" + rowIndex, "导入失败：当前行数据为空");
                continue;
            }

            LocalDate surveyDate = parseLocalDate(vo.getSurveyDate());
            if (surveyDate == null) {
                String rawDate = vo.getSurveyDate();
                failureEventKeys.put("row-" + rowIndex,
                        StrUtil.format("导入失败：原始日期�?[{}]，不能为空或格式错误，请�?yyyy-MM-dd 填写“日期”列", rawDate));
                continue;
            }

            String surveyType = mapFishSurveyType(vo.getSurveyType());
            LocalTime timeStart = parseLocalTime(vo.getTimeStart());
            String key = buildEventKey(vo.getSurveyCode(), surveyType, vo.getWaterBody(), vo.getSectionName(), surveyDate, timeStart, vo.getObservers());
            try {
                Long eventId = getOrCreateEventId(key, eventIdMap, isUpdateSupport,
                        vo.getSurveyCode(), surveyType, vo.getWaterBody(), vo.getSectionName(), surveyDate,
                        timeStart, vo.getObservers(),
                        parseBigDecimal(vo.getGpsLat()), parseBigDecimal(vo.getGpsLon()), parseBigDecimal(vo.getAltitudeM()),
                        vo.getWeather(), parseBigDecimal(vo.getWaterTempC()), parseBigDecimal(vo.getPhValue()),
                        parseBigDecimal(vo.getDoValue()), parseBigDecimal(vo.getTransparencyCm()),
                        parseBigDecimal(vo.getConductivityUsCm()), vo.getSubstrateType(), vo.getHabitatDesc(),
                        createEventKeys, updateEventKeys, this::deleteObsEarlyResourceBByEventId);

                boolean hasChildInfo =
                        StrUtil.isNotBlank(vo.getSectionPosition()) ||
                        StrUtil.isNotBlank(vo.getWaterLayer()) ||
                        StrUtil.isNotBlank(vo.getAnimalId()) ||
                        StrUtil.isNotBlank(vo.getChineseName()) ||
                        StrUtil.isNotBlank(vo.getScientificName()) ||
                        StrUtil.isNotBlank(vo.getEggCount()) ||
                        StrUtil.isNotBlank(vo.getLarvaCount()) ||
                        StrUtil.isNotBlank(vo.getJuvenileCount());
                if (hasChildInfo) {
                    ObsEarlyResourceBDO child = ObsEarlyResourceBDO.builder()
                            .eventId(eventId)
                            .sectionPosition(vo.getSectionPosition())
                            .waterLayer(vo.getWaterLayer())
                            .waterDepthM(parseBigDecimal(vo.getWaterDepthM()))
                            .flowVelocityMS(parseBigDecimal(vo.getFlowVelocityMS()))
                            .netAngleDeg(parseBigDecimal(vo.getNetAngleDeg()))
                            .durationMin(parseBigDecimal(vo.getDurationMin()))
                            .animalId(parseInteger(vo.getAnimalId()))
                            .chineseName(vo.getChineseName())
                            .scientificName(vo.getScientificName())
                            .eggCount(parseInteger(vo.getEggCount()))
                            .larvaCount(parseInteger(vo.getLarvaCount()))
                            .juvenileCount(parseInteger(vo.getJuvenileCount()))
                            .devStage(vo.getDevStage())
                            .remark(vo.getRemark())
                            .build();
                    child.setId(null);
                    obsEarlyResourceBMapper.insert(child);
                }
            } catch (Exception e) {
                String failureKey = StrUtil.isNotBlank(key) ? key : "row-" + rowIndex;
                failureEventKeys.put(failureKey, e.getMessage());
            }
        }

        return FishSurveyEventImportRespVO.builder()
                .createEventKeys(createEventKeys)
                .updateEventKeys(updateEventKeys)
                .failureEventKeys(failureEventKeys)
                .build();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FishSurveyEventImportRespVO importSonarCList(List<FishSonarCImportExcelVO> importList,
                                                       boolean isUpdateSupport) {
        if (CollUtil.isEmpty(importList)) {
            throw exception(FISH_SURVEY_EVENT_IMPORT_EXCEL_EMPTY);
        }

        List<String> createEventKeys = new ArrayList<>();
        List<String> updateEventKeys = new ArrayList<>();
        Map<String, String> failureEventKeys = new HashMap<>();
        Map<String, Long> eventIdMap = new HashMap<>();

        int rowIndex = 0;
        for (FishSonarCImportExcelVO vo : importList) {
            rowIndex++;
            if (vo == null) {
                failureEventKeys.put("row-" + rowIndex, "导入失败：当前行数据为空");
                continue;
            }

            LocalDate surveyDate = parseLocalDate(vo.getSurveyDate());
            if (surveyDate == null) {
                String rawDate = vo.getSurveyDate();
                failureEventKeys.put("row-" + rowIndex,
                        StrUtil.format("导入失败：原始日期�?[{}]，不能为空或格式错误，请�?yyyy-MM-dd 填写“日期”列", rawDate));
                continue;
            }

            String surveyType = mapFishSurveyType(vo.getSurveyType());
            LocalTime timeStart = parseLocalTime(vo.getTimeStart());
            String key = buildEventKey(vo.getSurveyCode(), surveyType, vo.getWaterBody(), vo.getSectionName(), surveyDate, timeStart, vo.getObservers());
            try {
                Long eventId = getOrCreateEventId(key, eventIdMap, isUpdateSupport,
                        vo.getSurveyCode(), surveyType, vo.getWaterBody(), vo.getSectionName(), surveyDate,
                        timeStart, vo.getObservers(),
                        parseBigDecimal(vo.getGpsLat()), parseBigDecimal(vo.getGpsLon()), parseBigDecimal(vo.getAltitudeM()),
                        vo.getWeather(), parseBigDecimal(vo.getWaterTempC()), parseBigDecimal(vo.getPhValue()),
                        parseBigDecimal(vo.getDoValue()), parseBigDecimal(vo.getTransparencyCm()),
                        parseBigDecimal(vo.getConductivityUsCm()), vo.getSubstrateType(), vo.getHabitatDesc(),
                        createEventKeys, updateEventKeys, this::deleteObsSonarCByEventId);

                boolean hasChildInfo =
                        StrUtil.isNotBlank(vo.getTimePoint()) ||
                        StrUtil.isNotBlank(vo.getLatEnd()) ||
                        StrUtil.isNotBlank(vo.getLonEnd()) ||
                        StrUtil.isNotBlank(vo.getFishCountEcho());
                if (hasChildInfo) {
                    ObsSonarCDO child = ObsSonarCDO.builder()
                            .eventId(eventId)
                            .timePoint(parseLocalTime(vo.getTimePoint()))
                            .latEnd(parseBigDecimal(vo.getLatEnd()))
                            .lonEnd(parseBigDecimal(vo.getLonEnd()))
                            .waterDepthM(parseBigDecimal(vo.getWaterDepthM()))
                            .detectWidthM(parseBigDecimal(vo.getDetectWidthM()))
                            .fishCountEcho(parseInteger(vo.getFishCountEcho()))
                            .remark(vo.getRemark())
                            .build();
                    child.setId(null);
                    obsSonarCMapper.insert(child);
                }
            } catch (Exception e) {
                String failureKey = StrUtil.isNotBlank(key) ? key : "row-" + rowIndex;
                failureEventKeys.put(failureKey, e.getMessage());
            }
        }

        return FishSurveyEventImportRespVO.builder()
                .createEventKeys(createEventKeys)
                .updateEventKeys(updateEventKeys)
                .failureEventKeys(failureEventKeys)
                .build();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FishSurveyEventImportRespVO importMarkRecapDList(List<FishMarkRecapDImportExcelVO> importList,
                                                           boolean isUpdateSupport) {
        if (CollUtil.isEmpty(importList)) {
            throw exception(FISH_SURVEY_EVENT_IMPORT_EXCEL_EMPTY);
        }

        List<String> createEventKeys = new ArrayList<>();
        List<String> updateEventKeys = new ArrayList<>();
        Map<String, String> failureEventKeys = new HashMap<>();
        Map<String, Long> eventIdMap = new HashMap<>();

        int rowIndex = 0;
        for (FishMarkRecapDImportExcelVO vo : importList) {
            rowIndex++;
            if (vo == null) {
                failureEventKeys.put("row-" + rowIndex, "导入失败：当前行数据为空");
                continue;
            }

            LocalDate surveyDate = parseLocalDate(vo.getSurveyDate());
            if (surveyDate == null) {
                String rawDate = vo.getSurveyDate();
                failureEventKeys.put("row-" + rowIndex,
                        StrUtil.format("导入失败：原始日期�?[{}]，不能为空或格式错误，请�?yyyy-MM-dd 填写“日期”列", rawDate));
                continue;
            }

            String surveyType = mapFishSurveyType(vo.getSurveyType());
            LocalTime timeStart = parseLocalTime(vo.getTimeStart());
            String key = buildEventKey(vo.getSurveyCode(), surveyType, vo.getWaterBody(), vo.getSectionName(), surveyDate, timeStart, vo.getObservers());
            try {
                Long eventId = getOrCreateEventId(key, eventIdMap, isUpdateSupport,
                        vo.getSurveyCode(), surveyType, vo.getWaterBody(), vo.getSectionName(), surveyDate,
                        timeStart, vo.getObservers(),
                        parseBigDecimal(vo.getGpsLat()), parseBigDecimal(vo.getGpsLon()), parseBigDecimal(vo.getAltitudeM()),
                        vo.getWeather(), parseBigDecimal(vo.getWaterTempC()), parseBigDecimal(vo.getPhValue()),
                        parseBigDecimal(vo.getDoValue()), parseBigDecimal(vo.getTransparencyCm()),
                        parseBigDecimal(vo.getConductivityUsCm()), vo.getSubstrateType(), vo.getHabitatDesc(),
                        createEventKeys, updateEventKeys, this::deleteObsMarkRecapDByEventId);

                boolean hasChildInfo =
                        StrUtil.isNotBlank(vo.getTagCode()) ||
                        StrUtil.isNotBlank(vo.getActionType()) ||
                        StrUtil.isNotBlank(vo.getAnimalId()) ||
                        StrUtil.isNotBlank(vo.getChineseName()) ||
                        StrUtil.isNotBlank(vo.getScientificName());
                if (hasChildInfo) {
                    ObsMarkRecapDDO child = ObsMarkRecapDDO.builder()
                            .eventId(eventId)
                            .tagCode(vo.getTagCode())
                            .actionType(vo.getActionType())
                            .animalId(parseInteger(vo.getAnimalId()))
                            .chineseName(vo.getChineseName())
                            .scientificName(vo.getScientificName())
                            .releaseCount(parseInteger(vo.getReleaseCount()))
                            .releaseTime(parseLocalDateTime(vo.getReleaseTime()))
                            .captureTotalCount(parseInteger(vo.getCaptureTotalCount()))
                            .captureTime(parseLocalDateTime(vo.getCaptureTime()))
                            .recaptureMarkedCount(parseInteger(vo.getRecaptureMarkedCount()))
                            .notes(vo.getNotes())
                            .build();
                    child.setId(null);
                    obsMarkRecapDMapper.insert(child);
                }
            } catch (Exception e) {
                String failureKey = StrUtil.isNotBlank(key) ? key : "row-" + rowIndex;
                failureEventKeys.put(failureKey, e.getMessage());
            }
        }

        return FishSurveyEventImportRespVO.builder()
                .createEventKeys(createEventKeys)
                .updateEventKeys(updateEventKeys)
                .failureEventKeys(failureEventKeys)
                .build();
    }

    private String buildEventKey(String surveyCode, String surveyType, String waterBody, String sectionName,
                                 LocalDate surveyDate, LocalTime timeStart, String observers) {
        return StrUtil.format("{}_{}_{}_{}_{}_{}_{}",
                StrUtil.nullToEmpty(StrUtil.trim(surveyCode)),
                StrUtil.nullToEmpty(StrUtil.trim(surveyType)),
                StrUtil.nullToEmpty(StrUtil.trim(waterBody)),
                StrUtil.nullToEmpty(StrUtil.trim(sectionName)),
                surveyDate,
                timeStart,
                StrUtil.nullToEmpty(StrUtil.trim(observers)));
    }

    private Long getOrCreateEventId(String key,
                                   Map<String, Long> eventIdMap,
                                   boolean isUpdateSupport,
                                   String surveyCode,
                                   String surveyType,
                                   String waterBody,
                                   String sectionName,
                                   LocalDate surveyDate,
                                   LocalTime timeStart,
                                   String observers,
                                   BigDecimal gpsLat,
                                   BigDecimal gpsLon,
                                   BigDecimal altitudeM,
                                   String weather,
                                   BigDecimal waterTempC,
                                   BigDecimal phValue,
                                   BigDecimal doValue,
                                   BigDecimal transparencyCm,
                                   BigDecimal conductivityUsCm,
                                   String substrateType,
                                   String habitatDesc,
                                   List<String> createEventKeys,
                                   List<String> updateEventKeys,
                                   Consumer<Long> updateChildCleaner) {
        String surveyCodeKey = normalizeImportCode(surveyCode);
        String surveyTypeKey = normalizeImportText(surveyType);
        String waterBodyKey = normalizeImportText(waterBody);
        String sectionNameKey = normalizeImportText(sectionName);
        String observersKey = normalizeImportText(observers);
        if (StrUtil.isBlank(surveyCodeKey)) {
            throw new IllegalArgumentException("导入失败：调查活动编号不能为空");
        }
        Long cachedId = eventIdMap.get(key);
        if (cachedId != null) {
            return cachedId;
        }

        FishSurveyEventDO existEvent = findExistingEvent(surveyCodeKey, surveyTypeKey, waterBodyKey,
                sectionNameKey, surveyDate, timeStart, observersKey);

        Long eventId;
        if (existEvent != null) {
            if (!isUpdateSupport) {
                throw new IllegalArgumentException(buildDuplicateImportMessage(surveyCodeKey));
            }
            eventId = existEvent.getId();
            FishSurveyEventDO updateEvent = FishSurveyEventDO.builder()
                    .id(existEvent.getId())
                    .surveyCode(surveyCodeKey)
                    .surveyType(StrUtil.emptyToDefault(surveyTypeKey, existEvent.getSurveyType()))
                    .waterBody(StrUtil.emptyToDefault(waterBodyKey, existEvent.getWaterBody()))
                    .sectionName(StrUtil.emptyToDefault(sectionNameKey, existEvent.getSectionName()))
                    .surveyDate(surveyDate != null ? surveyDate : existEvent.getSurveyDate())
                    .timeStart(timeStart != null ? timeStart : existEvent.getTimeStart())
                    .observers(StrUtil.emptyToDefault(observersKey, existEvent.getObservers()))
                    .gpsLat(gpsLat != null ? gpsLat : existEvent.getGpsLat())
                    .gpsLon(gpsLon != null ? gpsLon : existEvent.getGpsLon())
                    .altitudeM(altitudeM != null ? altitudeM : existEvent.getAltitudeM())
                    .weather(StrUtil.emptyToDefault(weather, existEvent.getWeather()))
                    .waterTempC(waterTempC != null ? waterTempC : existEvent.getWaterTempC())
                    .phValue(phValue != null ? phValue : existEvent.getPhValue())
                    .doValue(doValue != null ? doValue : existEvent.getDoValue())
                    .transparencyCm(transparencyCm != null ? transparencyCm : existEvent.getTransparencyCm())
                    .conductivityUsCm(conductivityUsCm != null ? conductivityUsCm : existEvent.getConductivityUsCm())
                    .substrateType(StrUtil.emptyToDefault(substrateType, existEvent.getSubstrateType()))
                    .habitatDesc(StrUtil.emptyToDefault(habitatDesc, existEvent.getHabitatDesc()))
                    .build();
            surveyEventMapper.updateById(updateEvent);
            updateEventKeys.add(key);

        } else {
            if (isUpdateSupport) {
                throw new IllegalArgumentException(buildMissingImportMessage(surveyCodeKey));
            }
            FishSurveyEventDO newEvent = FishSurveyEventDO.builder()
                    .surveyCode(surveyCodeKey)
                    .surveyType(surveyTypeKey)
                    .waterBody(waterBodyKey)
                    .sectionName(sectionNameKey)
                    .surveyDate(surveyDate)
                    .timeStart(timeStart)
                    .observers(observersKey)
                    .gpsLat(gpsLat)
                    .gpsLon(gpsLon)
                    .altitudeM(altitudeM)
                    .weather(weather)
                    .waterTempC(waterTempC)
                    .phValue(phValue)
                    .doValue(doValue)
                    .transparencyCm(transparencyCm)
                    .conductivityUsCm(conductivityUsCm)
                    .substrateType(substrateType)
                    .habitatDesc(habitatDesc)
                    .build();
            surveyEventMapper.insert(newEvent);
            eventId = newEvent.getId();
            createEventKeys.add(key);
        }

        eventIdMap.put(key, eventId);
        return eventId;
    }

    private FishSurveyEventDO findExistingEvent(String surveyCode, String surveyType, String waterBody,
                                                String sectionName, LocalDate surveyDate, LocalTime timeStart,
                                                String observers) {
        LambdaQueryWrapperX<FishSurveyEventDO> query = new LambdaQueryWrapperX<FishSurveyEventDO>()
                .eq(FishSurveyEventDO::getSurveyCode, surveyCode);
        appendStringCondition(query, FishSurveyEventDO::getSurveyType, surveyType);
        appendStringCondition(query, FishSurveyEventDO::getWaterBody, waterBody);
        appendStringCondition(query, FishSurveyEventDO::getSectionName, sectionName);
        appendDateCondition(query, FishSurveyEventDO::getSurveyDate, surveyDate);
        appendTimeCondition(query, FishSurveyEventDO::getTimeStart, timeStart);
        appendStringCondition(query, FishSurveyEventDO::getObservers, observers);
        return surveyEventMapper.selectOne(query.orderByDesc(FishSurveyEventDO::getId).last("LIMIT 1"));
    }

    private String normalizeImportText(String value) {
        return StrUtil.trimToEmpty(value);
    }

    private FishSurveyEventDO findExistingEventBySurveyCode(String surveyCode) {
        return surveyEventMapper.selectOne(new LambdaQueryWrapperX<FishSurveyEventDO>()
                .eq(FishSurveyEventDO::getSurveyCode, surveyCode)
                .orderByDesc(FishSurveyEventDO::getId)
                .last("LIMIT 1"));
    }

    private String normalizeImportCode(String surveyCode) {
        return StrUtil.trimToEmpty(surveyCode);
    }

    private String buildDuplicateImportMessage(String surveyCode) {
        return StrUtil.format("导入失败：调查活动编号[{}] 已存在；如需修改请勾选更新导入", surveyCode);
    }

    private String buildMissingImportMessage(String surveyCode) {
        return StrUtil.format("导入失败：调查活动编号[{}] 不存在，无法更新", surveyCode);
    }

    private void appendStringCondition(LambdaQueryWrapperX<FishSurveyEventDO> query,
                                       SFunction<FishSurveyEventDO, String> column,
                                       String value) {
        String normalized = StrUtil.trimToNull(value);
        if (normalized == null) {
            query.isNull(column);
        } else {
            query.eq(column, normalized);
        }
    }

    private void appendDateCondition(LambdaQueryWrapperX<FishSurveyEventDO> query,
                                     SFunction<FishSurveyEventDO, LocalDate> column,
                                     LocalDate value) {
        if (value == null) {
            query.isNull(column);
        } else {
            query.eq(column, value);
        }
    }

    private void appendTimeCondition(LambdaQueryWrapperX<FishSurveyEventDO> query,
                                     SFunction<FishSurveyEventDO, LocalTime> column,
                                     LocalTime value) {
        if (value == null) {
            query.isNull(column);
        } else {
            query.eq(column, value);
        }
    }

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter DATE_FORMATTER_FLEX = DateTimeFormatter.ofPattern("yyyy-M-d");

    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final DateTimeFormatter TIME_FORMATTER_HM = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter DATE_TIME_FORMATTER_HM = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final DateTimeFormatter DATE_TIME_FORMATTER_SLASH = DateTimeFormatter.ofPattern("yyyy/M/d H:m:s");
    private static final DateTimeFormatter DATE_TIME_FORMATTER_SLASH_HM = DateTimeFormatter.ofPattern("yyyy/M/d H:m");
    private static final List<DateTimeFormatter> TIME_FORMATTERS = Arrays.asList(
            DateTimeFormatter.ofPattern("H:mm"),
            DateTimeFormatter.ofPattern("HH:mm"),
            DateTimeFormatter.ofPattern("H:mm:ss"),
            DateTimeFormatter.ofPattern("HH:mm:ss")
    );

    private LocalDate parseLocalDate(String raw) {
        if (StrUtil.isBlank(raw)) {
            return null;
        }

        String value = raw.trim();
        if (value.matches("\\d+(\\.\\d+)?")) {
            try {
                double serial = Double.parseDouble(value);
                long days = (long) Math.floor(serial);
                return LocalDate.of(1899, 12, 30).plusDays(days);
            } catch (Exception ignored) {
            }
        }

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
                return LocalDate.parse(value, DATE_FORMATTER_FLEX);
            } catch (Exception ignoredFlex) {
            try {
                return java.time.LocalDateTime.parse(raw.trim(), DATE_TIME_FORMATTER).toLocalDate();
            } catch (Exception ignored2) {
                try {
                    return java.time.LocalDateTime.parse(raw.trim(), DATE_TIME_FORMATTER_HM).toLocalDate();
                } catch (Exception ignored3) {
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
        value = value.replace('：', ':');
        value = value.replace('，', '.');

        if (value.contains("至")) {
            value = StrUtil.subBefore(value, "至", false);
        }
        if (value.contains("-")) {
            value = StrUtil.subBefore(value, "-", false);
        }
        if (value.contains("~")) {
            value = StrUtil.subBefore(value, "~", false);
        }
        if (value.contains("—")) {
            value = StrUtil.subBefore(value, "—", false);
        }
        value = value.trim();

        if (value.matches("\\d{1,2}\\.\\d{1,2}(:\\d{1,2})?")) {
            value = value.replace('.', ':');
        }

        for (DateTimeFormatter formatter : TIME_FORMATTERS) {
            try {
                return LocalTime.parse(value, formatter);
            } catch (Exception ignore) {
            }
        }
        return null;
    }

    private java.time.LocalDateTime parseLocalDateTime(String raw) {
        if (StrUtil.isBlank(raw)) {
            return null;
        }
        String value = raw.trim().replace('T', ' ');
        
        if (value.matches("\\d+(\\.\\d+)?")) {
            try {
                double serial = Double.parseDouble(value);
                long days = (long) Math.floor(serial);
                long secondsOfDay = (long) Math.round((serial - days) * 86400.0);
                LocalDate d = LocalDate.of(1899, 12, 30).plusDays(days);
                return java.time.LocalDateTime.of(d, LocalTime.ofSecondOfDay(secondsOfDay));
            } catch (Exception ignored) {
            }
        }
        
        List<DateTimeFormatter> formatters = Arrays.asList(
                DATE_TIME_FORMATTER,
                DATE_TIME_FORMATTER_HM,
                DATE_TIME_FORMATTER_SLASH,
                DATE_TIME_FORMATTER_SLASH_HM
        );
        for (DateTimeFormatter formatter : formatters) {
            try {
                return java.time.LocalDateTime.parse(value, formatter);
            } catch (Exception ignore) {
            }
        }
        
        // Custom fallbacks
        try { return java.time.LocalDateTime.parse(value + " 00:00:00", DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")); } catch (Exception ignore) {}
        try { return java.time.LocalDateTime.parse(value + " 00:00:00", DateTimeFormatter.ofPattern("yyyy/M/d HH:mm:ss")); } catch (Exception ignore) {}
        
        LocalDate date = parseLocalDate(value);
        if (date != null) {
            return date.atStartOfDay();
        }
        return null;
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

    private String mapFishSurveyType(String raw) {
        if (StrUtil.isBlank(raw)) {
            return null;
        }
        String v = raw.trim();
        if (v.length() == 1 && "ABCD".contains(v.toUpperCase())) {
            return v.toUpperCase();
        }
        if (v.contains("渔获")) return "A";
        if (v.contains("早期")) return "B";
        if (v.contains("声呐") || v.contains("声纳")) return "C";
        if (v.contains("标记") || v.contains("重捕")) return "D";
        return v;
    }

}
