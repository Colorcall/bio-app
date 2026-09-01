package cn.iocoder.yudao.module.meteorology.service;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.meteorology.controller.admin.vo.MeteorologyRecordPageReqVO;
import cn.iocoder.yudao.module.meteorology.controller.admin.vo.MeteorologyRecordCreateReqVO;
import cn.iocoder.yudao.module.meteorology.controller.admin.vo.MeteorologyRecordUpdateReqVO;
import cn.iocoder.yudao.module.meteorology.controller.admin.vo.MeteorologyRecordImportExcelVO;
import cn.iocoder.yudao.module.meteorology.controller.admin.vo.MeteorologyRecordImportRespVO;
import cn.iocoder.yudao.module.meteorology.convert.MeteorologyRecordConvert;
import cn.iocoder.yudao.module.meteorology.dal.dataobject.MeteorologyRecordDO;
import cn.iocoder.yudao.module.meteorology.dal.mysql.MeteorologyRecordMapper;
import cn.iocoder.yudao.module.meteorology.service.sync.MeteorologyExternalApiSyncService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.validation.annotation.Validated;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.meteorology.enums.ErrorCodeConstants.METEOROLOGY_RECORD_NOT_EXISTS;

@Slf4j
@Service("meteorologyNewRecordService")
@Validated
public class MeteorologyRecordServiceImpl implements MeteorologyRecordService {

    private static final String STATION_TYPE = "气象监测";

    @Resource(name = "meteorologyNewRecordMapper")
    private MeteorologyRecordMapper mapper;

    @Resource
    private JdbcTemplate jdbcTemplate;

    @Resource
    private MeteorologyExternalApiSyncService meteorologyExternalApiSyncService;

    @Override
    public Long create(MeteorologyRecordCreateReqVO createReqVO) {
        MeteorologyRecordDO record = MeteorologyRecordConvert.INSTANCE.convert(createReqVO);
        bindStation(record);
        mapper.insert(record);
        return record.getId();
    }

    @Override
    public void update(MeteorologyRecordUpdateReqVO updateReqVO) {
        validateExists(updateReqVO.getId());
        MeteorologyRecordDO updateObj = MeteorologyRecordConvert.INSTANCE.convert(updateReqVO);
        bindStation(updateObj);
        mapper.updateById(updateObj);
    }

    @Override
    public void delete(Long id) {
        validateExists(id);
        mapper.deleteById(id);
    }

    @Override
    public void deleteBatch(List<Long> ids) {
        if (ids == null || ids.isEmpty()) return;
        mapper.deleteBatchIds(ids);
    }

    private void validateExists(Long id) {
        if (mapper.selectById(id) == null) {
            throw exception(METEOROLOGY_RECORD_NOT_EXISTS);
        }
    }

    @Override
    public MeteorologyRecordDO get(Long id) {
        return mapper.selectById(id);
    }

    @Override
    public PageResult<MeteorologyRecordDO> getPage(MeteorologyRecordPageReqVO pageReqVO) {
        return mapper.selectPage(pageReqVO);
    }

    @Override
    public List<MeteorologyRecordDO> getList(MeteorologyRecordPageReqVO reqVO) {
        return mapper.selectList(reqVO);
    }

    @Override
    public MeteorologyRecordImportRespVO importMeteorologyRecordList(List<MeteorologyRecordImportExcelVO> importList, boolean isUpdateSupport) {
        if (importList == null || importList.isEmpty()) {
            MeteorologyRecordImportRespVO empty = new MeteorologyRecordImportRespVO();
            empty.setCreateCount(0);
            empty.setUpdateCount(0);
            empty.setFailureRows(new HashMap<>());
            empty.setCreateIds(new ArrayList<>());
            empty.setUpdateIds(new ArrayList<>());
            return empty;
        }

        MeteorologyRecordImportRespVO respVO = new MeteorologyRecordImportRespVO();
        respVO.setCreateCount(0);
        respVO.setUpdateCount(0);
        respVO.setFailureRows(new HashMap<>());
        respVO.setCreateIds(new ArrayList<>());
        respVO.setUpdateIds(new ArrayList<>());

        List<String> autoCreatedStations = new ArrayList<>();

        for (int i = 0; i < importList.size(); i++) {
            MeteorologyRecordImportExcelVO importRecord = importList.get(i);
            int rowIndex = i + 2;

            try {
                if (importRecord.getRecordDate() == null) {
                    respVO.getFailureRows().put(rowIndex, "日期不能为空");
                    continue;
                }

                String stationName = normalizeStationName(importRecord.getStationName());
                importRecord.setStationName(stationName);
                ensureStationAndTrack(stationName, autoCreatedStations);

                MeteorologyRecordDO existingRecord = mapper.selectOne(
                        new LambdaQueryWrapper<MeteorologyRecordDO>()
                                .eq(MeteorologyRecordDO::getStationName, stationName)
                                .eq(MeteorologyRecordDO::getRecordDate, importRecord.getRecordDate())
                );

                if (existingRecord == null) {
                    MeteorologyRecordDO newRecord = MeteorologyRecordConvert.INSTANCE.convert(importRecord);
                    bindStation(newRecord);
                    mapper.insert(newRecord);
                    respVO.getCreateIds().add(newRecord.getId());
                    respVO.setCreateCount(respVO.getCreateCount() + 1);
                } else {
                    if (isUpdateSupport) {
                        MeteorologyRecordDO updateRecord = MeteorologyRecordConvert.INSTANCE.convert(importRecord);
                        updateRecord.setId(existingRecord.getId());
                        bindStation(updateRecord);
                        mapper.updateById(updateRecord);
                        respVO.getUpdateIds().add(existingRecord.getId());
                        respVO.setUpdateCount(respVO.getUpdateCount() + 1);
                    } else {
                        respVO.getFailureRows().put(rowIndex, "记录已存在，且不支持更新");
                    }
                }
            } catch (Exception e) {
                respVO.getFailureRows().put(rowIndex, "导入失败：" + e.getMessage());
            }
        }

        respVO.setAutoCreatedStations(autoCreatedStations);
        return respVO;
    }

    private void bindStation(MeteorologyRecordDO record) {
        if (record.getStationPkId() != null) {
            // 情况A：前端传了 stationPkId，校验站点存在并回填名称
            Long tenantId = getTenantId();
            List<Long> ids = jdbcTemplate.queryForList(
                "SELECT id FROM webgis_environmental_monitoring_station WHERE id = ? AND tenant_id = ? AND station_type = ? AND deleted = 0 LIMIT 1",
                Long.class, record.getStationPkId(), tenantId, STATION_TYPE);
            if (ids.isEmpty()) {
                throw new RuntimeException("站点不存在或无权限访问该站点");
            }
            String stationName = jdbcTemplate.queryForObject(
                "SELECT name FROM webgis_environmental_monitoring_station WHERE id = ? AND tenant_id = ? AND station_type = ? AND deleted = 0 LIMIT 1",
                String.class, record.getStationPkId(), tenantId, STATION_TYPE);
            record.setStationName(normalizeStationName(stationName));
        } else if (StringUtils.hasText(record.getStationName())) {
            // 情况B：前端只传了 stationName，通过 resolveStation 查找或创建
            String normalized = normalizeStationName(record.getStationName());
            record.setStationName(normalized);
            Long stationId = resolveStation(normalized, null);
            if (stationId != null) {
                record.setStationPkId(stationId);
            }
        }
    }

    private void ensureStationAndTrack(String stationName, List<String> autoCreatedStations) {
        if (stationName == null || stationName.trim().isEmpty()) return;
        Long stationId = resolveStation(stationName, autoCreatedStations);
        if (stationId == null) {
            log.warn("[ensureStationAndTrack] 无法解析或创建站点: {}", stationName);
        }
    }

    /**
     * 查找或创建站点，并返回其 id。
     * 1. 站点存在且未删除 → 直接返回 id
     * 2. 站点存在但被软删除 → 恢复（deleted=0）后返回 id
     * 3. 站点不存在 → 新建后返回 id
     */
    private Long resolveStation(String stationName, List<String> autoCreatedStations) {
        Long tenantId = getTenantId();
        // 第一步：查找当前租户同类型未删除的站点
        List<Long> activeIds = jdbcTemplate.queryForList(
            "SELECT id FROM webgis_environmental_monitoring_station WHERE name = ? AND tenant_id = ? AND station_type = ? AND deleted = 0 LIMIT 1",
            Long.class, stationName, tenantId, STATION_TYPE);
        if (!activeIds.isEmpty()) {
            return activeIds.get(0);
        }

        // 第二步：查找当前租户同类型已软删除的站点
        List<Long> deletedIds = jdbcTemplate.queryForList(
            "SELECT id FROM webgis_environmental_monitoring_station WHERE name = ? AND tenant_id = ? AND station_type = ? AND deleted != 0 LIMIT 1",
            Long.class, stationName, tenantId, STATION_TYPE);
        if (!deletedIds.isEmpty()) {
            Long id = deletedIds.get(0);
            jdbcTemplate.update(
                "UPDATE webgis_environmental_monitoring_station SET deleted = 0, updater = 'system', update_time = NOW() WHERE id = ?",
                id);
            log.info("[resolveStation] 恢复软删除{}站点: name={}, id={}", STATION_TYPE, stationName, id);
            if (autoCreatedStations != null && !autoCreatedStations.contains(stationName)) {
                autoCreatedStations.add(stationName);
            }
            return id;
        }

        // 第三步：站点不存在，新建
        try {
            jdbcTemplate.update(
                "INSERT INTO webgis_environmental_monitoring_station " +
                "(name, station_type, status, tenant_id, creator, create_time, updater, update_time, deleted) " +
                "VALUES (?, ?, 0, ?, 'system', NOW(), 'system', NOW(), 0)",
                stationName, STATION_TYPE, tenantId);
            List<Long> newIds = jdbcTemplate.queryForList(
                "SELECT id FROM webgis_environmental_monitoring_station WHERE name = ? AND tenant_id = ? AND station_type = ? AND deleted = 0 LIMIT 1",
                Long.class, stationName, tenantId, STATION_TYPE);
            if (!newIds.isEmpty()) {
                Long newId = newIds.get(0);
                log.info("[resolveStation] 自动创建{}站点: name={}, id={}", STATION_TYPE, stationName, newId);
                if (autoCreatedStations != null && !autoCreatedStations.contains(stationName)) {
                    autoCreatedStations.add(stationName);
                }
                return newId;
            }
        } catch (Exception e) {
            log.error("[resolveStation] 创建站点失败: name={}, err={}", stationName, e.getMessage());
        }
        return null;
    }

    private static Long getTenantId() {
        try {
            return cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder.getTenantId();
        } catch (Exception e) {
            return 0L;
        }
    }

    private static String normalizeStationName(String s) {
        if (s == null) return null;
        String v = s.replace('\u00A0', ' ').replace('\u2007', ' ').replace('\u2009', ' ').replace('\u3000', ' ');
        v = v.trim();
        if (v.isEmpty()) return v;
        return v.replace("国家自然保护区", "国家保护区");
    }

    @Override
    public int syncMeteorologyFromExternalApi(LocalDateTime startTime, LocalDateTime endTime) {
        return meteorologyExternalApiSyncService.syncMeteorologyFromExternalApi(startTime, endTime);
    }
}
