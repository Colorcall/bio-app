package cn.iocoder.yudao.module.plant.service.site;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.util.*;
import javax.annotation.Resource;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import cn.iocoder.yudao.module.plant.controller.admin.site.vo.*;
import cn.iocoder.yudao.module.plant.convert.site.PlantMonitorSiteConvert;
import cn.iocoder.yudao.module.plant.dal.dataobject.site.PlantMonitorSiteDO;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.plant.dal.mysql.site.PlantMonitorSiteMapper;
import cn.iocoder.yudao.module.plant.dal.mysql.monitor.PlantMonitorRecordMapper;
import cn.iocoder.yudao.module.plant.dal.dataobject.monitor.PlantMonitorRecordDO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.plant.enums.ErrorCodeConstants.*;

/**
 * 监测点位 Service 实现类
 */
@Slf4j
@Service
@Validated
public class PlantMonitorSiteServiceImpl implements PlantMonitorSiteService {

    private static final Pattern SITE_CODE_PREFIX_PATTERN = Pattern.compile("^[A-Za-z0-9]{1,8}$");

    @Resource
    private PlantMonitorSiteMapper siteMapper;

    @Resource
    private PlantMonitorRecordMapper monitorRecordMapper;

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    @Override
    public Long createSite(PlantMonitorSiteCreateReqVO createReqVO) {
        // 校验编码的唯一性
        validateSiteCodeUnique(createReqVO.getCode(), createReqVO.getType(), null);

        // 插入
        PlantMonitorSiteDO site = new PlantMonitorSiteDO();
        site.setName(createReqVO.getName());
        site.setCode(createReqVO.getCode());
        site.setType(createReqVO.getType());
        site.setPlaceName(createReqVO.getPlaceName());
        site.setPlaceCode(createReqVO.getPlaceCode());
        site.setPlotArea(createReqVO.getPlotArea());
        site.setLongitude(createReqVO.getLongitude());
        site.setLatitude(createReqVO.getLatitude());
        site.setAltitude(createReqVO.getAltitude());
        site.setDescription(createReqVO.getDescription());
        siteMapper.insert(site);
        return site.getId();
    }

    @Override
    public void updateSite(PlantMonitorSiteUpdateReqVO updateReqVO) {
        // 校验存在
        validateSiteExists(updateReqVO.getId());
        // 校验编码的唯一性
        validateSiteCodeUnique(updateReqVO.getCode(), updateReqVO.getType(), updateReqVO.getId());

        PlantMonitorSiteDO existing = siteMapper.selectById(updateReqVO.getId());

        // type 修改校验：已有 type 且该样地存在监测记录时，禁止修改 type（防串层）
        if (existing != null && existing.getType() != null && updateReqVO.getType() != null
                && !existing.getType().equals(updateReqVO.getType())) {
            // 检查是否有关联的监测记录
            Long recordCount = monitorRecordMapper.selectCount(
                    new LambdaQueryWrapper<PlantMonitorRecordDO>()
                            .eq(PlantMonitorRecordDO::getSiteId, updateReqVO.getId()));
            if (recordCount != null && recordCount > 0) {
                throw exception(PLANT_MONITOR_SITE_TYPE_CHANGE_FORBIDDEN);
            }
        }

        // 更新
        PlantMonitorSiteDO updateObj = new PlantMonitorSiteDO();
        updateObj.setId(updateReqVO.getId());
        updateObj.setName(updateReqVO.getName());
        updateObj.setCode(updateReqVO.getCode());
        updateObj.setType(updateReqVO.getType());
        updateObj.setPlaceName(updateReqVO.getPlaceName() != null ? updateReqVO.getPlaceName()
                : (existing != null ? existing.getPlaceName() : null));
        updateObj.setPlaceCode(updateReqVO.getPlaceCode() != null ? updateReqVO.getPlaceCode()
                : (existing != null ? existing.getPlaceCode() : null));
        updateObj.setPlotArea(updateReqVO.getPlotArea() != null ? updateReqVO.getPlotArea()
                : (existing != null ? existing.getPlotArea() : null));
        updateObj.setLongitude(updateReqVO.getLongitude() != null ? updateReqVO.getLongitude()
                : (existing != null ? existing.getLongitude() : null));
        updateObj.setLatitude(updateReqVO.getLatitude() != null ? updateReqVO.getLatitude()
                : (existing != null ? existing.getLatitude() : null));
        updateObj.setAltitude(updateReqVO.getAltitude() != null ? updateReqVO.getAltitude()
                : (existing != null ? existing.getAltitude() : null));
        updateObj.setDescription(updateReqVO.getDescription());
        siteMapper.updateById(updateObj);
    }

    @Override
    public void deleteSite(Long id) {
        // 校验存在
        validateSiteExists(id);
        // TODO: 可以添加校验，例如是否被其他数据引用
        
        // 删除
        siteMapper.deleteById(id);
    }

    private void validateSiteExists(Long id) {
        if (siteMapper.selectById(id) == null) {
            throw exception(PLANT_MONITOR_SITE_NOT_EXISTS);
        }
    }

    @Override
    public PlantMonitorSiteDO getSite(Long id) {
        return siteMapper.selectById(id);
    }

    @Override
    public List<PlantMonitorSiteDO> getSiteList(Collection<Long> ids) {
        return siteMapper.selectBatchIds(ids);
    }

    @Override
    public PageResult<PlantMonitorSiteRespVO> getSitePage(PlantMonitorSitePageReqVO pageReqVO) {
        syncSitesFromRecords(pageReqVO != null ? pageReqVO.getType() : null);
        PageResult<PlantMonitorSiteDO> pageResult = siteMapper.selectPage(pageReqVO);
        PageResult<PlantMonitorSiteRespVO> respPage = PlantMonitorSiteConvert.INSTANCE.convertPage(pageResult);
        if (respPage == null || respPage.getList() == null || respPage.getList().isEmpty()) {
            return respPage;
        }

        List<Long> siteIds = new ArrayList<>();
        for (PlantMonitorSiteRespVO site : respPage.getList()) {
            if (site != null && site.getId() != null) {
                siteIds.add(site.getId());
            }
        }
        if (siteIds.isEmpty()) {
            return respPage;
        }

        Map<Long, Integer> quadratCountMap = new HashMap<>();
        Map<Long, Set<String>> involvedQuadratMap = new HashMap<>();
        Map<Long, PlantMonitorRecordDO> latestRecordMap = new HashMap<>();
        Map<Long, LocalDateTime> latestRecordTimeMap = new HashMap<>();
        List<PlantMonitorRecordDO> records = monitorRecordMapper.selectList(new LambdaQueryWrapper<PlantMonitorRecordDO>()
                .in(PlantMonitorRecordDO::getSiteId, siteIds)
                .select(PlantMonitorRecordDO::getSiteId, PlantMonitorRecordDO::getType, PlantMonitorRecordDO::getQuadratId,
                        PlantMonitorRecordDO::getQuadratCode, PlantMonitorRecordDO::getPlotArea,
                        PlantMonitorRecordDO::getQuadratSize, PlantMonitorRecordDO::getLongitude,
                        PlantMonitorRecordDO::getLatitude, PlantMonitorRecordDO::getAltitude,
                        PlantMonitorRecordDO::getMonitorTime, PlantMonitorRecordDO::getMonitorUser,
                        PlantMonitorRecordDO::getWeather, PlantMonitorRecordDO::getRemark, PlantMonitorRecordDO::getMonitorData,
                        PlantMonitorRecordDO::getSamplePhoto, PlantMonitorRecordDO::getId));
        for (PlantMonitorRecordDO record : records) {
            if (record == null || record.getSiteId() == null || !siteIds.contains(record.getSiteId())) {
                continue;
            }
            LocalDateTime candidateTime = resolveEffectiveMonitorTime(record);
            PlantMonitorRecordDO currentLatest = latestRecordMap.get(record.getSiteId());
            LocalDateTime currentLatestTime = currentLatest == null ? null : latestRecordTimeMap.get(currentLatest.getId());
            if (shouldReplaceLatestRecord(currentLatest, currentLatestTime, record, candidateTime)) {
                latestRecordMap.put(record.getSiteId(), record);
                if (record.getId() != null) {
                    latestRecordTimeMap.put(record.getId(), candidateTime);
                }
            }
            String key = null;
            if (record.getQuadratId() != null) {
                key = "id:" + record.getQuadratId();
            } else if (record.getQuadratCode() != null && !record.getQuadratCode().trim().isEmpty()) {
                key = "code:" + record.getQuadratCode().trim();
            }
            if (key == null) {
                continue;
            }
            involvedQuadratMap.computeIfAbsent(record.getSiteId(), k -> new HashSet<>()).add(key);
        }

        for (Map.Entry<Long, Set<String>> entry : involvedQuadratMap.entrySet()) {
            quadratCountMap.put(entry.getKey(), entry.getValue().size());
        }

        for (PlantMonitorSiteRespVO site : respPage.getList()) {
            if (site == null) {
                continue;
            }
            site.setQuadratCount(quadratCountMap.getOrDefault(site.getId(), 0));
            PlantMonitorRecordDO latestRecord = latestRecordMap.get(site.getId());
            if (latestRecord != null) {
                if (latestRecord.getType() != null) {
                    site.setType(latestRecord.getType());
                }
                site.setPlotArea(latestRecord.getPlotArea());
                site.setQuadratCode(latestRecord.getQuadratCode());
                site.setQuadratSize(latestRecord.getQuadratSize());
                site.setLongitudeText(latestRecord.getLongitude());
                site.setLatitudeText(latestRecord.getLatitude());
                site.setAltitudeText(latestRecord.getAltitude());
                site.setMonitorTime(latestRecordTimeMap.get(latestRecord.getId()));
                site.setMonitorUser(latestRecord.getMonitorUser());
                site.setWeather(latestRecord.getWeather());
                site.setRemark(latestRecord.getRemark());
                site.setSamplePhoto(latestRecord.getSamplePhoto());
            }
        }

        return respPage;
    }

    private boolean shouldReplaceLatestRecord(PlantMonitorRecordDO currentRecord, LocalDateTime currentTime,
            PlantMonitorRecordDO candidateRecord, LocalDateTime candidateTime) {
        if (candidateRecord == null) {
            return false;
        }
        if (currentRecord == null) {
            return true;
        }
        if (currentTime == null) {
            return true;
        }
        if (candidateTime == null) {
            return false;
        }
        int compareResult = candidateTime.compareTo(currentTime);
        if (compareResult != 0) {
            return compareResult > 0;
        }
        Long currentId = currentRecord.getId();
        Long candidateId = candidateRecord.getId();
        if (currentId == null) {
            return true;
        }
        if (candidateId == null) {
            return false;
        }
        return candidateId > currentId;
    }

    private LocalDateTime resolveEffectiveMonitorTime(PlantMonitorRecordDO record) {
        if (record == null) {
            return null;
        }
        if (record.getMonitorTime() != null) {
            return record.getMonitorTime();
        }
        String monitorData = StrUtil.trimToNull(record.getMonitorData());
        if (monitorData == null) {
            return null;
        }
        try {
            JsonNode root = OBJECT_MAPPER.readTree(monitorData);
            LocalDateTime surveyDate = parseTimeNode(root.get("surveyDate"));
            if (surveyDate != null) {
                return surveyDate;
            }
            return parseTimeNode(root.get("monitorTime"));
        } catch (Exception ex) {
            log.debug("[site-page] parse monitorData monitorTime failed, recordId={}", record.getId(), ex);
            return null;
        }
    }

    private LocalDateTime parseTimeNode(JsonNode node) {
        if (node == null || node.isNull()) {
            return null;
        }
        if (node.isTextual()) {
            String text = StrUtil.trimToNull(node.asText());
            if (text == null) {
                return null;
            }
            try {
                return LocalDateTime.parse(text, DATE_TIME_FORMATTER);
            } catch (Exception ignored) {
            }
            try {
                return LocalDateTime.parse(text);
            } catch (Exception ignored) {
            }
            try {
                return LocalDate.parse(text, DATE_FORMATTER).atStartOfDay();
            } catch (Exception ignored) {
            }
            if (StrUtil.isNumeric(text)) {
                try {
                    long epoch = Long.parseLong(text);
                    if (text.length() == 10) {
                        epoch = epoch * 1000;
                    }
                    return LocalDateTime.ofInstant(Instant.ofEpochMilli(epoch), ZoneId.systemDefault());
                } catch (Exception ignored) {
                }
            }
            return null;
        }
        if (node.isArray() && node.size() >= 3) {
            int year = node.get(0).asInt();
            int month = node.get(1).asInt();
            int day = node.get(2).asInt();
            int hour = node.size() > 3 ? node.get(3).asInt() : 0;
            int minute = node.size() > 4 ? node.get(4).asInt() : 0;
            int second = node.size() > 5 ? node.get(5).asInt() : 0;
            return LocalDateTime.of(year, month, day, hour, minute, second);
        }
        if (node.isObject()) {
            JsonNode yearNode = node.get("year");
            JsonNode monthNode = node.has("monthValue") ? node.get("monthValue") : node.get("month");
            JsonNode dayNode = node.has("dayOfMonth") ? node.get("dayOfMonth") : node.get("day");
            if (yearNode != null && monthNode != null && dayNode != null) {
                int hour = node.has("hour") ? node.get("hour").asInt() : 0;
                int minute = node.has("minute") ? node.get("minute").asInt() : 0;
                int second = node.has("second") ? node.get("second").asInt() : 0;
                return LocalDateTime.of(yearNode.asInt(), monthNode.asInt(), dayNode.asInt(), hour, minute, second);
            }
        }
        if (node.isNumber()) {
            long epoch = node.asLong();
            if (String.valueOf(epoch).length() == 10) {
                epoch = epoch * 1000;
            }
            return LocalDateTime.ofInstant(Instant.ofEpochMilli(epoch), ZoneId.systemDefault());
        }
        return null;
    }

    @Override
    public List<PlantMonitorSiteDO> getSiteList(PlantMonitorSiteExportReqVO exportReqVO) {
        syncSitesFromRecords(exportReqVO != null ? exportReqVO.getType() : null);
        return siteMapper.selectList(exportReqVO);
    }
    
    @Override
    public PlantMonitorSiteDO getSiteByCode(String code) {
        return siteMapper.selectByCode(code);
    }

    @Override
    public PlantMonitorSiteDO getSiteByCodeAndType(String code, Integer type) {
        return siteMapper.selectByCodeAndType(code, type);
    }

    @Override
    public Map<String, String> getNextSiteCode(String prefix, Integer type, String placeName) {
        if (StrUtil.isBlank(prefix)) {
            throw ServiceExceptionUtil.invalidParamException("样地编号前缀不能为空");
        }
        if (type == null) {
            throw ServiceExceptionUtil.invalidParamException("监测类型不能为空");
        }
        if (StrUtil.isBlank(placeName)) {
            throw ServiceExceptionUtil.invalidParamException("地点名称不能为空");
        }
        String normalizedPrefix = prefix.trim();
        String normalizedPlaceName = placeName.trim();
        if (!SITE_CODE_PREFIX_PATTERN.matcher(normalizedPrefix).matches()) {
            throw ServiceExceptionUtil.invalidParamException("样地编号前缀仅支持 1~8 位字母或数字");
        }

        List<PlantMonitorRecordDO> records = monitorRecordMapper.selectListByPlaceCodePrefixAndType(normalizedPrefix, type,
                normalizedPlaceName);
        Pattern exactPattern = Pattern.compile("^" + Pattern.quote(normalizedPrefix) + "-(\\d{1,10})$");
        long maxSerial = 0L;
        int serialWidth = 3;
        for (PlantMonitorRecordDO record : records) {
            if (record == null || StrUtil.isBlank(record.getPlaceCode())) {
                continue;
            }
            Matcher matcher = exactPattern.matcher(record.getPlaceCode().trim());
            if (!matcher.matches()) {
                continue;
            }
            String serialText = matcher.group(1);
            try {
                long serialValue = Long.parseLong(serialText);
                if (serialValue > maxSerial) {
                    maxSerial = serialValue;
                    serialWidth = Math.max(3, serialText.length());
                }
            } catch (NumberFormatException ignored) {
            }
        }

        long nextSerial = maxSerial + 1;
        if (String.valueOf(nextSerial).length() > 10) {
            throw ServiceExceptionUtil.invalidParamException("样地编号序列号长度不能超过 10 位");
        }

        String serial = String.format("%0" + serialWidth + "d", nextSerial);
        String fullCode = normalizedPrefix + "-" + serial;
        Map<String, String> result = new HashMap<>();
        result.put("prefix", normalizedPrefix);
        result.put("serial", serial);
        result.put("fullCode", fullCode);
        return result;
    }
    
    @Override
    public void validateSiteCodeUnique(String code, Long id) {
        validateSiteCodeUnique(code, null, id);
    }

    /**
     * 校验监测点位编码唯一性：允许同一 code 在不同 type 下存在，但同一 type 内不允许重复。
     */
    private void validateSiteCodeUnique(String code, Integer type, Long id) {
        PlantMonitorSiteDO site;
        if (type == null) {
            site = siteMapper.selectByCodeAndTypeIsNull(code);
        } else {
            site = siteMapper.selectByCodeAndType(code, type);
        }
        if (site == null) {
            return;
        }
        if (id == null) {
            throw exception(PLANT_MONITOR_SITE_CODE_DUPLICATE);
        }
        if (!site.getId().equals(id)) {
            throw exception(PLANT_MONITOR_SITE_CODE_DUPLICATE);
        }
    }
    
    @Override
    public List<PlantMonitorSiteDO> getSimpleSiteList() {
        try {
            log.info("[getSimpleSiteList][开始获取监测点位简化列表]");
            syncSitesFromRecords(null);
            // 返回所有启用的监测点位列表，用于下拉选择
            List<PlantMonitorSiteDO> result = siteMapper.selectList();
            log.info("[getSimpleSiteList][获取到 {} 个监测点位]", result != null ? result.size() : 0);
            return result;
        } catch (Exception e) {
            log.error("[getSimpleSiteList][获取监测点位简化列表异常]", e);
            throw e;
        }
    }

    private void syncSitesFromRecords(Integer type) {
        List<PlantMonitorRecordDO> unsyncedRecords = monitorRecordMapper.selectList(new LambdaQueryWrapper<PlantMonitorRecordDO>()
                .eq(type != null, PlantMonitorRecordDO::getType, type)
                .apply("(site_id IS NULL OR NOT EXISTS (SELECT 1 FROM plant_monitor_site s " +
                        "WHERE s.id = plant_monitor_record.site_id AND s.deleted = 0))")
                .select(PlantMonitorRecordDO::getId, PlantMonitorRecordDO::getSiteId, PlantMonitorRecordDO::getType,
                        PlantMonitorRecordDO::getPlaceName, PlantMonitorRecordDO::getPlaceCode,
                        PlantMonitorRecordDO::getLongitude, PlantMonitorRecordDO::getLatitude,
                        PlantMonitorRecordDO::getAltitude)
                .orderByAsc(PlantMonitorRecordDO::getId));
        if (unsyncedRecords == null || unsyncedRecords.isEmpty()) {
            return;
        }

        Map<String, Long> ensuredSiteIdCache = new HashMap<>();
        for (PlantMonitorRecordDO record : unsyncedRecords) {
            Long ensuredSiteId = ensureSiteExistsFromRecord(record, ensuredSiteIdCache);
            if (ensuredSiteId == null) {
                continue;
            }
            if (Objects.equals(record.getSiteId(), ensuredSiteId)) {
                continue;
            }
            monitorRecordMapper.update(null, new LambdaUpdateWrapper<PlantMonitorRecordDO>()
                    .set(PlantMonitorRecordDO::getSiteId, ensuredSiteId)
                    .eq(PlantMonitorRecordDO::getId, record.getId()));
        }
    }

    private Long ensureSiteExistsFromRecord(PlantMonitorRecordDO record, Map<String, Long> ensuredSiteIdCache) {
        if (record == null || record.getType() == null) {
            return null;
        }
        String placeCode = StrUtil.trimToNull(record.getPlaceCode());
        if (placeCode == null) {
            return null;
        }
        String cacheKey = record.getType() + "::" + placeCode;
        if (ensuredSiteIdCache.containsKey(cacheKey)) {
            return ensuredSiteIdCache.get(cacheKey);
        }

        PlantMonitorSiteDO existingSite = getSiteByCodeAndType(placeCode, record.getType());
        if (existingSite == null) {
            existingSite = getSiteByCode(placeCode);
        }
        if (existingSite != null) {
            ensuredSiteIdCache.put(cacheKey, existingSite.getId());
            return existingSite.getId();
        }

        PlantMonitorSiteCreateReqVO createReqVO = new PlantMonitorSiteCreateReqVO();
        createReqVO.setCode(placeCode);
        createReqVO.setName(StrUtil.isBlank(record.getPlaceName()) ? placeCode : record.getPlaceName().trim());
        createReqVO.setType(record.getType());
        createReqVO.setPlaceName(StrUtil.trimToNull(record.getPlaceName()));
        createReqVO.setPlaceCode(placeCode);
        createReqVO.setLongitude(parseDoubleOrDefault(record.getLongitude(), 0D));
        createReqVO.setLatitude(parseDoubleOrDefault(record.getLatitude(), 0D));
        createReqVO.setAltitude(parseDoubleOrNull(record.getAltitude()));
        createReqVO.setDescription(null);
        Long siteId = createSite(createReqVO);
        ensuredSiteIdCache.put(cacheKey, siteId);
        return siteId;
    }

    private Double parseDoubleOrDefault(String value, Double defaultValue) {
        Double parsed = parseDoubleOrNull(value);
        return parsed != null ? parsed : defaultValue;
    }

    private Double parseDoubleOrNull(String value) {
        if (StrUtil.isBlank(value)) {
            return null;
        }
        try {
            return Double.parseDouble(value.trim());
        } catch (Exception ex) {
            return null;
        }
    }
}
