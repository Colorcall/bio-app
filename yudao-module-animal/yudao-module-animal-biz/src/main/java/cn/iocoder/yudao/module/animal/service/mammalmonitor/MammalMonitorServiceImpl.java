package cn.iocoder.yudao.module.animal.service.mammalmonitor;

import org.springframework.stereotype.Service;
import javax.annotation.Resource;
import org.springframework.validation.annotation.Validated;
import org.springframework.transaction.annotation.Transactional;

import java.util.stream.Collectors;
import cn.iocoder.yudao.module.animal.controller.admin.mammalmonitor.vo.*;
import cn.iocoder.yudao.module.animal.dal.dataobject.mammalmonitor.MammalMonitorDO;
import cn.iocoder.yudao.module.animal.dal.dataobject.mammalmonitor.MonitorRecordSpeciesDO;
import cn.iocoder.yudao.module.animal.dal.dataobject.mammalmonitor.MammalCameraTrapDO;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.pojo.PageParam;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;

import cn.iocoder.yudao.module.animal.dal.mysql.mammalmonitor.MammalMonitorMapper;
import cn.iocoder.yudao.module.animal.dal.mysql.mammalmonitor.MonitorRecordSpeciesMapper;
import cn.iocoder.yudao.module.animal.dal.mysql.mammalmonitor.MammalCameraTrapMapper;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;

import lombok.extern.slf4j.Slf4j;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.enums.ErrorCodeConstants_mammal.*;

import org.springframework.dao.DuplicateKeyException;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;

import java.util.*;
import java.util.function.Consumer;

/**
 * 兽类监测 Service 实现类
 *
 * @author 芋道源码
 */
@Slf4j
@Service
@Validated
public class MammalMonitorServiceImpl implements MammalMonitorService {

    @Resource
    private MammalMonitorMapper mammalMonitorMapper;
    @Resource
    private MonitorRecordSpeciesMapper monitorRecordSpeciesMapper;
    @Resource
    private MammalCameraTrapMapper mammalCameraTrapMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createMammalMonitor(MammalMonitorSaveReqVO createReqVO) {
        MammalMonitorDO mammalMonitor = BeanUtils.toBean(createReqVO, MammalMonitorDO.class);
        mammalMonitorMapper.insert(mammalMonitor);
        createMonitorRecordSpeciesList(mammalMonitor.getId(), createReqVO.getMonitorRecordSpeciess());
        createMammalCameraTrapList(mammalMonitor.getId(), createReqVO.getMammalCameraTraps());
        return mammalMonitor.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateMammalMonitor(MammalMonitorSaveReqVO updateReqVO) {
        validateMammalMonitorExists(updateReqVO.getId());
        MammalMonitorDO updateObj = BeanUtils.toBean(updateReqVO, MammalMonitorDO.class);
        mammalMonitorMapper.updateById(updateObj);
        updateMonitorRecordSpeciesList(updateReqVO.getId(), updateReqVO.getMonitorRecordSpeciess());
        updateMammalCameraTrapList(updateReqVO.getId(), updateReqVO.getMammalCameraTraps());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteMammalMonitor(Long id) {
        validateMammalMonitorExists(id);
        mammalMonitorMapper.deleteById(id);
        deleteMonitorRecordSpeciesByRecordId(id);
        deleteMammalCameraTrapByRecordId(id);
    }

    private void validateMammalMonitorExists(Long id) {
        if (mammalMonitorMapper.selectById(id) == null) {
            throw exception(MAMMAL_MONITOR_NOT_EXISTS);
        }
    }

    @Override
    public MammalMonitorDO getMammalMonitor(Long id) {
        return mammalMonitorMapper.selectById(id);
    }

    @Override
    public PageResult<MammalMonitorDO> getMammalMonitorPage(MammalMonitorPageReqVO pageReqVO) {
        return mammalMonitorMapper.selectPage(pageReqVO);
    }

    @Override
    public List<MammalMonitorExportExcelVO> getMammalMonitorExportList(MammalMonitorPageReqVO pageReqVO) {
        pageReqVO.setPageSize(PageParam.PAGE_SIZE_NONE);
        PageResult<MammalMonitorDO> pageResult = mammalMonitorMapper.selectPage(pageReqVO);
        List<MammalMonitorDO> records = pageResult.getList();
        if (CollUtil.isEmpty(records)) {
            return Collections.emptyList();
        }

        List<Long> recordIds = records.stream().map(MammalMonitorDO::getId).collect(Collectors.toList());
        List<MonitorRecordSpeciesDO> speciesList = monitorRecordSpeciesMapper.selectListByRecordIds(recordIds);
        if (CollUtil.isEmpty(speciesList)) {
            return Collections.emptyList();
        }

        Map<Long, MammalMonitorDO> recordMap = records.stream()
                .collect(Collectors.toMap(MammalMonitorDO::getId, e -> e));

        List<MammalMonitorExportExcelVO> result = new ArrayList<>(speciesList.size());
        for (MonitorRecordSpeciesDO s : speciesList) {
            MammalMonitorDO r = recordMap.get(s.getRecordId());
            if (r == null) {
                continue;
            }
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
            result.add(vo);
        }
        return result;
    }

    @Override
    public List<MonitorRecordSpeciesDO> getMonitorRecordSpeciesListByRecordId(Long recordId) {
        if (recordId == null) {
            return Collections.emptyList();
        }
        return monitorRecordSpeciesMapper.selectListByRecordIds(Collections.singletonList(recordId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MammalMonitorImportRespVO importMammalMonitorList(List<MammalMonitorImportExcelVO> importList,
                                                             boolean isUpdateSupport) {
        if (CollUtil.isEmpty(importList)) {
            throw exception(MAMMAL_MONITOR_IMPORT_EXCEL_EMPTY);
        }

        List<String> createRecordCodes = new ArrayList<>();
        List<String> updateRecordCodes = new ArrayList<>();
        Map<String, String> failureRecordCodes = new HashMap<>();
        Map<String, Long> recordIdMap = new HashMap<>();

        int rowIndex = 0;
        for (MammalMonitorImportExcelVO vo : importList) {
            rowIndex++;
            String recordCode = StrUtil.trim(vo.getRecordCode());
            if (StrUtil.isBlank(recordCode)) {
                failureRecordCodes.put("row-" + rowIndex, "???????????????");
                continue;
            }

            String surveyDateText = StrUtil.trim(vo.getSurveyDate());
            if (StrUtil.isBlank(surveyDateText)) {
                failureRecordCodes.put(recordCode, "????????");
                continue;
            }
            String surveyType = StrUtil.blankToDefault(StrUtil.trim(vo.getSurveyType()), "样线调查");
            java.time.LocalDateTime surveyDate = parseSurveyDate(surveyDateText);
            if (surveyDate == null) {
                failureRecordCodes.put(recordCode, "?????????");
                continue;
            }
            String noteTaker = StrUtil.trim(vo.getNoteTaker());
            String surveyLocation = StrUtil.trim(vo.getSurveyLocation());
            String sampleLinenumber = StrUtil.trim(vo.getSampleLinenumber());

            try {
                Long recordId = getOrCreateRecordId(recordIdMap, isUpdateSupport,
                        recordCode, surveyType, surveyDate, noteTaker, surveyLocation, sampleLinenumber,
                        vo.getLongitudeLatitudeStartingPointSpline(), vo.getLongitudeLatitudeSampleLineStop(),
                        vo.getMonitoringArea(), vo.getHabitat(), vo.getWeather(), vo.getNotes(),
                        createRecordCodes, updateRecordCodes, this::deleteMonitorRecordSpeciesByRecordId);

                boolean hasSpeciesInfo =
                        StrUtil.isNotBlank(vo.getSpeciesName()) ||
                        StrUtil.isNotBlank(vo.getCoordinateElevationStartPointSpline()) ||
                        StrUtil.isNotBlank(vo.getCoordinateElevationEndPointSpline()) ||
                        StrUtil.isNotBlank(vo.getLengthAlongSample()) ||
                        vo.getIndividualCount() != null ||
                        vo.getTraceCount() != null ||
                        StrUtil.isNotBlank(vo.getTraceType());
                if (hasSpeciesInfo) {
                    MonitorRecordSpeciesDO species = MonitorRecordSpeciesDO.builder()
                            .recordId(recordId)
                            .speciesName(vo.getSpeciesName())
                            .individualCount(vo.getIndividualCount())
                            .traceCount(vo.getTraceCount())
                            .coordinateElevationStartPointSpline(vo.getCoordinateElevationStartPointSpline())
                            .coordinateElevationEndPointSpline(vo.getCoordinateElevationEndPointSpline())
                            .lengthAlongSample(vo.getLengthAlongSample())
                            .traceType(vo.getTraceType())
                            .slope(vo.getSlope())
                            .slopeOrientation(vo.getSlopeOrientation())
                            .slopePosition(vo.getSlopePosition())
                            .dominantTreeSpecies(vo.getDominantTreeSpecies())
                            .forestAge(vo.getForestAge())
                            .perspective(vo.getPerspective())
                            .remarks(vo.getRemarks())
                            .build();
                    monitorRecordSpeciesMapper.insert(species);
                }
            } catch (Exception e) {
                log.error("[importMammalMonitorList][rowIndex({}) ????]", rowIndex, e);
                String failureKey = StrUtil.isNotBlank(recordCode) ? recordCode : "row-" + rowIndex;
                failureRecordCodes.put(failureKey, e.getMessage());
            }
        }

        return MammalMonitorImportRespVO.builder()
                .createRecordCodes(createRecordCodes)
                .updateRecordCodes(updateRecordCodes)
                .failureRecordCodes(failureRecordCodes)
                .build();
    }

    private void createMonitorRecordSpeciesList(Long recordId, List<MonitorRecordSpeciesDO> list) {
        if (CollUtil.isEmpty(list)) {
            return;
        }
        list.forEach(o -> o.setRecordId(recordId));
        monitorRecordSpeciesMapper.insertBatch(list);
    }

    private void updateMonitorRecordSpeciesList(Long recordId, List<MonitorRecordSpeciesDO> list) {
        deleteMonitorRecordSpeciesByRecordId(recordId);
        if (CollUtil.isEmpty(list)) {
            return;
        }
        list.forEach(o -> o.setId(null).setUpdater(null).setUpdateTime(null));
        createMonitorRecordSpeciesList(recordId, list);
    }

    private void deleteMonitorRecordSpeciesByRecordId(Long recordId) {
        monitorRecordSpeciesMapper.deleteByRecordId(recordId);
    }

    @Override
    public List<MammalCameraTrapDO> getMammalCameraTrapListByRecordId(Long recordId) {
        if (recordId == null) {
            return Collections.emptyList();
        }
        return mammalCameraTrapMapper.selectListByRecordId(recordId);
    }

    private void createMammalCameraTrapList(Long recordId, List<MammalCameraTrapDO> list) {
        if (CollUtil.isEmpty(list)) {
            return;
        }
        list.forEach(o -> o.setRecordId(recordId));
        mammalCameraTrapMapper.insertBatch(list);
    }

    private void updateMammalCameraTrapList(Long recordId, List<MammalCameraTrapDO> list) {
        deleteMammalCameraTrapByRecordId(recordId);
        if (CollUtil.isEmpty(list)) {
            return;
        }
        list.forEach(o -> o.setId(null).setUpdater(null).setUpdateTime(null));
        createMammalCameraTrapList(recordId, list);
    }

    private void deleteMammalCameraTrapByRecordId(Long recordId) {
        mammalCameraTrapMapper.deleteByRecordId(recordId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MammalMonitorImportRespVO importCameraTrapTemplate(List<Map<String, String>> dataList,
                                                              boolean isUpdateSupport) {
        if (CollUtil.isEmpty(dataList)) {
            throw exception(MAMMAL_MONITOR_IMPORT_EXCEL_EMPTY);
        }

        List<String> createRecordCodes = new ArrayList<>();
        List<String> updateRecordCodes = new ArrayList<>();
        Map<String, String> failureRecordCodes = new HashMap<>();
        Map<String, Long> recordIdMap = new HashMap<>();

        int rowIndex = 0;
        for (Map<String, String> row : dataList) {
            rowIndex++;
            if (row == null || row.isEmpty()) {
                failureRecordCodes.put("row-" + rowIndex, "???????");
                continue;
            }

            String recordCode = StrUtil.trim(getVal(row, "记录编号", "编号", "recordCode", "调查活动编号", "调查编号", "观测报告ID"));
            if (StrUtil.isBlank(recordCode)) {
                failureRecordCodes.put("row-" + rowIndex, "调查活动编号不能为空");
                continue;
            }

            try {
                String surveyDateText = getVal(row, "调查日期", "日期", "调查日期时间", "时间", "调查时间");
                if (StrUtil.isBlank(surveyDateText)) {
                    failureRecordCodes.put(recordCode, "调查日期不能为空");
                    continue;
                }
                String surveyType = StrUtil.blankToDefault(getVal(row, "调查类型", "监测类型"), "红外相机");
                java.time.LocalDateTime surveyDate = parseSurveyDate(surveyDateText);
                if (surveyDate == null) {
                    failureRecordCodes.put(recordCode, "调查日期格式错误");
                    continue;
                }
                String noteTaker = getVal(row, "记录人", "观测人", "调查人");
                String surveyLocation = getVal(row, "调查地点", "地点", "调查地点名称", "地点名称");
                String sampleLinenumber = getVal(row, "样线编号", "样点编号");

                Long recordId = getOrCreateRecordId(recordIdMap, isUpdateSupport,
                        recordCode, surveyType, surveyDate, noteTaker, surveyLocation, sampleLinenumber,
                        null, null,
                        getVal(row, "监测区域/栅格", "监测区域"), getVal(row, "栖息生境", "生境"), getVal(row, "天气"), getVal(row, "备注"),
                        createRecordCodes, updateRecordCodes, this::deleteMammalCameraTrapByRecordId);

                MammalCameraTrapDO trap = MammalCameraTrapDO.builder()
                        .recordId(recordId)
                        .cameraCode(getVal(row, "相机号", "相机编号", "摄像号"))
                        .fileName(getVal(row, "文件名", "文件名称", "照片文件名", "视频文件名"))
                        .fileType(getVal(row, "文件类型", "图片/视频类型"))
                        .shootTime(parseSurveyDate(getVal(row, "拍摄时间", "触发时间", "时间", "拍摄日期时间")))
                        .chineseName(getVal(row, "中文名", "物种", "物种名", "物种名称"))
                        .scientificName(getVal(row, "学名", "拉丁名"))
                        .count(parseIntegerVal(getVal(row, "数量", "个体数", "只数")))
                        .behaviorType(getVal(row, "行为类型", "行为"))
                        .isEffective(getVal(row, "是否有效"))
                        .notes(getVal(row, "备注（相机记录）", "备注（子表）", "备注"))
                        .build();
                mammalCameraTrapMapper.insert(trap);
            } catch (Exception e) {
                String failureKey = StrUtil.isNotBlank(recordCode) ? recordCode : "row-" + rowIndex;
                failureRecordCodes.put(failureKey, e.getMessage());
            }
        }

        return MammalMonitorImportRespVO.builder()
                .createRecordCodes(createRecordCodes)
                .updateRecordCodes(updateRecordCodes)
                .failureRecordCodes(failureRecordCodes)
                .build();
    }

    private Long getOrCreateRecordId(Map<String, Long> recordIdMap,
                                     boolean isUpdateSupport,
                                     String recordCode,
                                     String surveyType,
                                     java.time.LocalDateTime surveyDate,
                                     String noteTaker,
                                     String surveyLocation,
                                     String sampleLinenumber,
                                     String longitudeLatitudeStartingPointSpline,
                                     String longitudeLatitudeSampleLineStop,
                                     String monitoringArea,
                                     String habitat,
                                     String weather,
                                     String notes,
                                     List<String> createRecordCodes,
                                     List<String> updateRecordCodes,
                                     Consumer<Long> updateChildCleaner) {
        String codeKey = normalizeImportCode(recordCode);
        String surveyTypeKey = normalizeImportText(surveyType);
        String noteTakerKey = normalizeImportText(noteTaker);
        String surveyLocationKey = normalizeImportText(surveyLocation);
        String sampleLinenumberKey = normalizeImportText(sampleLinenumber);
        if (StrUtil.isBlank(codeKey)) {
            throw new IllegalArgumentException("导入失败：调查活动编号不能为空");
        }
        String recordKey = buildRecordKey(codeKey, surveyDate, noteTakerKey, surveyLocationKey, sampleLinenumberKey);
        Long cachedId = recordIdMap.get(recordKey);
        if (cachedId != null) {
            return cachedId;
        }

        MammalMonitorDO existRecord = findExistingRecord(codeKey, surveyTypeKey, surveyDate, noteTakerKey,
                surveyLocationKey, sampleLinenumberKey);
        boolean deletedMatched = existRecord != null && Boolean.TRUE.equals(existRecord.getDeleted());

        Long recordId;
        if (existRecord != null) {
            if (!isUpdateSupport && !deletedMatched) {
                throw new IllegalArgumentException(buildDuplicateImportMessage(codeKey, surveyDate, noteTakerKey,
                        surveyLocationKey, sampleLinenumberKey));
            }
            recordId = existRecord.getId();
            if (deletedMatched) {
                mammalMonitorMapper.restoreDeletedById(existRecord.getId());
            }
            MammalMonitorDO updateRecord = MammalMonitorDO.builder()
                    .id(existRecord.getId())
                    .recordCode(codeKey)
                    .surveyDate(surveyDate != null ? surveyDate : existRecord.getSurveyDate())
                    .noteTaker(StrUtil.emptyToDefault(noteTakerKey, existRecord.getNoteTaker()))
                    .surveyLocation(StrUtil.emptyToDefault(surveyLocationKey, existRecord.getSurveyLocation()))
                    .sampleLinenumber(StrUtil.emptyToDefault(sampleLinenumberKey, existRecord.getSampleLinenumber()))
                    .longitudeLatitudeStartingPointSpline(StrUtil.emptyToDefault(longitudeLatitudeStartingPointSpline, existRecord.getLongitudeLatitudeStartingPointSpline()))
                    .longitudeLatitudeSampleLineStop(StrUtil.emptyToDefault(longitudeLatitudeSampleLineStop, existRecord.getLongitudeLatitudeSampleLineStop()))
                    .monitoringArea(StrUtil.emptyToDefault(monitoringArea, existRecord.getMonitoringArea()))
                    .habitat(StrUtil.emptyToDefault(habitat, existRecord.getHabitat()))
                    .weather(StrUtil.emptyToDefault(weather, existRecord.getWeather()))
                    .notes(StrUtil.emptyToDefault(notes, existRecord.getNotes()))
                    .surveyType(StrUtil.emptyToDefault(surveyTypeKey, existRecord.getSurveyType()))
                    .build();
            mammalMonitorMapper.updateById(updateRecord);
            if (deletedMatched) {
                createRecordCodes.add(recordKey);
            } else {
                updateRecordCodes.add(recordKey);
            }
        } else {
            if (isUpdateSupport) {
                throw new IllegalArgumentException(buildMissingImportMessage(codeKey, surveyDate, noteTakerKey,
                        surveyLocationKey, sampleLinenumberKey));
            }
            MammalMonitorDO newRecord = MammalMonitorDO.builder()
                    .recordCode(codeKey)
                    .surveyDate(surveyDate)
                    .noteTaker(noteTakerKey)
                    .surveyLocation(surveyLocationKey)
                    .sampleLinenumber(sampleLinenumberKey)
                    .longitudeLatitudeStartingPointSpline(longitudeLatitudeStartingPointSpline)
                    .longitudeLatitudeSampleLineStop(longitudeLatitudeSampleLineStop)
                    .monitoringArea(monitoringArea)
                    .habitat(habitat)
                    .weather(weather)
                    .notes(notes)
                    .surveyType(surveyTypeKey)
                    .build();
            mammalMonitorMapper.insert(newRecord);
            recordId = newRecord.getId();
            createRecordCodes.add(recordKey);
        }

        recordIdMap.put(recordKey, recordId);
        return recordId;
    }

    private String buildRecordKey(String recordCode,
                                  java.time.LocalDateTime surveyDate,
                                  String noteTaker,
                                  String surveyLocation,
                                  String sampleLinenumber) {
        return StrUtil.format("{}_{}_{}_{}_{}",
                normalizeImportCode(recordCode),
                surveyDate,
                normalizeImportText(noteTaker),
                normalizeImportText(surveyLocation),
                normalizeImportText(sampleLinenumber));
    }

    private MammalMonitorDO findExistingRecord(String recordCode,
                                               String surveyType,
                                               java.time.LocalDateTime surveyDate,
                                               String noteTaker,
                                               String surveyLocation,
                                               String sampleLinenumber) {
        return mammalMonitorMapper.selectByCompositeKeyIncludeDeleted(recordCode, surveyType, surveyDate,
                noteTaker, surveyLocation, sampleLinenumber, TenantContextHolder.getTenantId());
    }

    private String normalizeImportCode(String recordCode) {
        return StrUtil.trimToEmpty(recordCode);
    }

    private String normalizeImportText(String value) {
        return StrUtil.trimToEmpty(value);
    }

    private String buildDuplicateImportMessage(String recordCode,
                                               java.time.LocalDateTime surveyDate,
                                               String noteTaker,
                                               String surveyLocation,
                                               String sampleLinenumber) {
        return StrUtil.format("导入失败：主表记录 [recordCode={}, surveyDate={}, noteTaker={}, surveyLocation={}, sampleLinenumber={}] 已存在；如需修改请勾选更新导入",
                recordCode, surveyDate, noteTaker, surveyLocation, sampleLinenumber);
    }

    private String buildMissingImportMessage(String recordCode,
                                             java.time.LocalDateTime surveyDate,
                                             String noteTaker,
                                             String surveyLocation,
                                             String sampleLinenumber) {
        return StrUtil.format("导入失败：主表记录 [recordCode={}, surveyDate={}, noteTaker={}, surveyLocation={}, sampleLinenumber={}] 不存在，无法更新",
                recordCode, surveyDate, noteTaker, surveyLocation, sampleLinenumber);
    }

    private java.time.LocalDateTime parseSurveyDate(String dateStr) {
        if (StrUtil.isBlank(dateStr)) {
            return null;
        }
        String normalized = dateStr.trim().replace('/', '-');
        List<java.time.format.DateTimeFormatter> dateTimeFormatters = Arrays.asList(
                java.time.format.DateTimeFormatter.ofPattern("yyyy-M-d H:m:s"),
                java.time.format.DateTimeFormatter.ofPattern("yyyy-M-d H:m"),
                java.time.format.DateTimeFormatter.ofPattern("yyyy-M-d HH:mm:ss"),
                java.time.format.DateTimeFormatter.ofPattern("yyyy-M-d HH:mm"));
        for (java.time.format.DateTimeFormatter formatter : dateTimeFormatters) {
            try {
                return java.time.LocalDateTime.parse(normalized, formatter);
            } catch (Exception ignore) {
            }
        }
        List<java.time.format.DateTimeFormatter> dateFormatters = Arrays.asList(
                java.time.format.DateTimeFormatter.ofPattern("yyyy-M-d"),
                java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        for (java.time.format.DateTimeFormatter formatter : dateFormatters) {
            try {
                return java.time.LocalDate.parse(normalized, formatter).atStartOfDay();
            } catch (Exception ignore) {
            }
        }
        return null;
    }

    private Integer parseIntegerVal(String text) {
        if (StrUtil.isBlank(text)) {
            return null;
        }
        try {
            return Integer.valueOf(text.trim());
        } catch (Exception e) {
            try {
                return (int) Double.parseDouble(text.trim());
            } catch (Exception e2) {
                return null;
            }
        }
    }

    private String getVal(Map<String, String> row, String... keys) {
        if (row == null || keys == null) return null;
        for (String key : keys) {
            String val = row.get(key);
            if (StrUtil.isNotBlank(val)) {
                return val.trim();
            }
        }
        return null;
    }
}
