package cn.iocoder.yudao.module.plant.service.monitor;

import cn.hutool.core.util.StrUtil;
import cn.hutool.core.collection.CollUtil;
import lombok.extern.slf4j.Slf4j;
import javax.validation.Valid;
import cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.plant.controller.admin.monitor.vo.*;
import cn.iocoder.yudao.module.plant.convert.monitor.PlantMonitorRecordConvert;
import org.springframework.stereotype.Service;
import cn.iocoder.yudao.module.plant.dal.mysql.monitor.PlantMonitorRecordMapper;
import cn.iocoder.yudao.module.plant.dal.mysql.site.PlantMonitorSiteMapper;
import cn.iocoder.yudao.module.plant.dal.mysql.quadrat.PlantQuadratMapper;
import cn.iocoder.yudao.module.plant.dal.mysql.species.PlantMonitorSpeciesTreeMapper;
import cn.iocoder.yudao.module.plant.dal.mysql.species.PlantMonitorSpeciesShrubMapper;
import cn.iocoder.yudao.module.plant.dal.mysql.species.PlantMonitorSpeciesHerbMapper;
import cn.iocoder.yudao.module.plant.service.site.PlantMonitorSiteService;
import cn.iocoder.yudao.module.plant.service.quadrat.PlantQuadratService;
// import cn.iocoder.yudao.module.plant.service.monitor.task.PlantMonitorTaskRecordService;
import cn.iocoder.yudao.module.plant.service.species.PlantSpeciesService;
import cn.iocoder.yudao.module.system.api.user.AdminUserApi;
import cn.iocoder.yudao.module.plant.dal.dataobject.monitor.PlantMonitorRecordDO;
import cn.iocoder.yudao.module.plant.dal.dataobject.species.PlantMonitorSpeciesTreeDO;
import cn.iocoder.yudao.module.plant.dal.dataobject.species.PlantMonitorSpeciesShrubDO;
import cn.iocoder.yudao.module.plant.dal.dataobject.species.PlantMonitorSpeciesHerbDO;
import cn.iocoder.yudao.module.plant.dal.dataobject.site.PlantMonitorSiteDO;
import cn.iocoder.yudao.module.plant.dal.dataobject.quadrat.PlantQuadratDO;
import org.springframework.transaction.annotation.Transactional;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;

import javax.annotation.Resource;
import cn.iocoder.yudao.module.plant.controller.admin.site.vo.PlantMonitorSiteCreateReqVO;
import cn.iocoder.yudao.module.plant.controller.admin.quadrat.vo.PlantQuadratCreateReqVO;
import java.math.BigDecimal;
import java.util.HashSet;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.BAD_REQUEST;
import static cn.iocoder.yudao.module.plant.enums.ErrorCodeConstants.*;

/**
 * 植物监测记录 Service 实现类
 */
@Service
@Slf4j
public class PlantMonitorRecordServiceImpl implements PlantMonitorRecordService {

    @Resource
    private PlantMonitorRecordMapper monitorRecordMapper;
    @Resource
    private PlantMonitorSiteMapper siteMapper;
    @Resource
    private PlantQuadratMapper quadratMapper;
    @Resource
    private PlantMonitorSpeciesTreeMapper speciesTreeMapper;
    @Resource
    private PlantMonitorSpeciesShrubMapper speciesShrubMapper;
    @Resource
    private PlantMonitorSpeciesHerbMapper speciesHerbMapper;

    @Resource
    private PlantMonitorSiteService siteService;

    @Resource
    private PlantQuadratService quadratService;

    // @Resource
    // private PlantMonitorTaskRecordService taskRecordService;

    @Resource
    private PlantSpeciesService plantSpeciesService;

    @Resource
    private AdminUserApi adminUserApi;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createMonitorRecord(PlantMonitorRecordCreateReqVO createReqVO) {
        // 方案B：仅主表字段创建
        // 禁用自动创建样地/样方的逻辑，避免在未显式指定 siteId/quadratId 时触发样方创建校验
        log.info("[createMonitorRecord] MAIN-ONLY flow: siteId={}, quadratId={}, hasMonitorDataObj={}",
                createReqVO.getSiteId(), createReqVO.getQuadratId(),
                createReqVO.getMonitorDataObj() != null);

        // DEBUG: 打印租户信息和物种数据
        if (log.isDebugEnabled()) {
            log.debug("[createMonitorRecord] START - type={}, tenantId={}", createReqVO.getType(),
                    TenantContextHolder.getTenantId());
            log.debug("[createMonitorRecord] speciesData size={}",
                    createReqVO.getSpeciesData() == null ? 0 : createReqVO.getSpeciesData().size());
            if (createReqVO.getMonitorDataObj() != null && createReqVO.getMonitorDataObj().getSpeciesData() != null) {
                log.debug("[createMonitorRecord] monitorDataObj.speciesData size={}",
                        createReqVO.getMonitorDataObj().getSpeciesData().size());
            }
        }

        if (createReqVO.getSiteId() == null) {
            PlantMonitorRecordMonitorDataVO md = new PlantMonitorRecordMonitorDataVO();
            md.setPlaceCode(createReqVO.getPlaceCode());
            md.setPlaceName(createReqVO.getPlaceName());
            md.setLongitude(createReqVO.getLongitude());
            md.setLatitude(createReqVO.getLatitude());
            md.setAltitude(createReqVO.getAltitude());
            Long siteId = ensureSiteExists(md, createReqVO.getType());
            createReqVO.setSiteId(siteId);
        }

        if (createReqVO.getSiteId() != null) {
            PlantMonitorSiteDO site = siteMapper.selectById(createReqVO.getSiteId());
            if (site == null) {
                throw exception(PLANT_MONITOR_SITE_NOT_EXISTS);
            }
        }

        if (createReqVO.getQuadratId() == null && StrUtil.isNotBlank(createReqVO.getQuadratCode())
                && createReqVO.getSiteId() != null) {
            PlantMonitorRecordMonitorDataVO md = new PlantMonitorRecordMonitorDataVO();
            md.setQuadratCode(createReqVO.getQuadratCode());
            md.setQuadratSize(createReqVO.getQuadratSize());
            Long quadratId = ensureQuadratExists(md, createReqVO.getSiteId(), createReqVO.getType());
            createReqVO.setQuadratId(quadratId);
        }

        createReqVO.setType(resolveMonitoringType(createReqVO.getType(), createReqVO.getSiteId(),
                createReqVO.getQuadratId()));

        // 任务管理功能已停用，强制设置任务ID为null
        // if (createReqVO.getTaskId() != null) {
        // taskService.validateTaskExists(createReqVO.getTaskId());
        // }

        // 插入主表记录（关系型设计）
        PlantMonitorRecordDO record = new PlantMonitorRecordDO();
        record.setSiteId(createReqVO.getSiteId());
        record.setQuadratId(createReqVO.getQuadratId());
        record.setType(createReqVO.getType());
        record.setMonitorTime(createReqVO.getMonitorTime());
        record.setWeather(createReqVO.getWeather());
        record.setMonitorUser(createReqVO.getMonitorUser());
        record.setRemark(createReqVO.getRemark());

        // 直接从主表字段获取基础信息
        record.setPlaceName(createReqVO.getPlaceName());
        record.setPlaceCode(createReqVO.getPlaceCode());
        record.setQuadratCode(createReqVO.getQuadratCode());
        record.setQuadratSize(createReqVO.getQuadratSize());
        record.setPlotArea(createReqVO.getPlotArea());
        record.setLongitude(createReqVO.getLongitude());
        record.setLatitude(createReqVO.getLatitude());
        record.setAltitude(createReqVO.getAltitude());
        record.setSamplePhoto(createReqVO.getSamplePhoto());

        // 将 monitorData 作为 JSON 存储（仅包含物种数据等扩展信息）
        if (createReqVO.getMonitorDataObj() != null) {
            try {
                com.fasterxml.jackson.databind.ObjectMapper om = new com.fasterxml.jackson.databind.ObjectMapper();
                String mdJson = om.writeValueAsString(createReqVO.getMonitorDataObj());
                record.setMonitorData(mdJson);
            } catch (Exception e) {
                log.error("Failed to serialize monitorDataObj to JSON", e);
                record.setMonitorData("{}");
            }
        }

        monitorRecordMapper.insert(record);

        // 写入从表物种数据：优先使用顶层 speciesData；兼容 monitorDataObj.speciesData
        List<PlantMonitorSpeciesItemVO> speciesItems = null;

        if (createReqVO.getSpeciesData() != null && !createReqVO.getSpeciesData().isEmpty()) {
            speciesItems = createReqVO.getSpeciesData();
            log.info("[createMonitorRecord] using top-level speciesData, size={} ", speciesItems.size());
        } else if (createReqVO.getMonitorDataObj() != null &&
                createReqVO.getMonitorDataObj().getSpeciesData() != null &&
                !createReqVO.getMonitorDataObj().getSpeciesData().isEmpty()) {
            speciesItems = createReqVO.getMonitorDataObj().getSpeciesData();
            log.info("[createMonitorRecord] using monitorData.speciesData (compat), size={}", speciesItems.size());
        } else {
            log.info("[createMonitorRecord] no speciesData provided");
        }

        if (speciesItems != null && !speciesItems.isEmpty()) {
            if (log.isDebugEnabled()) {
                log.debug("[create] will insert species items, size={}, type={}, recordId={}, tenantId={}",
                        speciesItems.size(), createReqVO.getType(), record.getId(), TenantContextHolder.getTenantId());
            }
            processAndInsertSpecies(record.getId(), createReqVO.getType(), speciesItems);
        }

        return record.getId();
    }

    // 同一样地可包含乔木、灌木和草本层，记录类型以所选样方为准，不能被样地默认类型覆盖。
    Integer resolveMonitoringType(Integer requestedType, Long siteId, Long quadratId) {
        Integer type = requestedType;
        if (quadratId != null) {
            PlantQuadratDO quadrat = quadratMapper.selectById(quadratId);
            if (quadrat == null) {
                throw exception(PLANT_QUADRAT_NOT_EXISTS);
            }
            if (siteId != null && !siteId.equals(quadrat.getSiteId())) {
                throw exception(PLANT_MONITOR_RECORD_SITE_QUADRAT_MISMATCH);
            }
            if (quadrat.getType() != null) {
                if (type != null && !type.equals(quadrat.getType())) {
                    throw ServiceExceptionUtil.invalidParamException("监测类型与所选样方层级不一致，请重新选择样方");
                }
                type = quadrat.getType();
            }
        }
        if (type == null && siteId != null) {
            PlantMonitorSiteDO site = siteMapper.selectById(siteId);
            if (site != null) {
                type = site.getType();
            }
        }
        if (type == null || type < 1 || type > 3) {
            throw ServiceExceptionUtil.invalidParamException("监测类型必须为乔木、灌木或草本");
        }
        return type;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateMonitorRecord(@Valid PlantMonitorRecordUpdateReqVO updateReqVO) {
        // 校验存在
        validateMonitorRecordExists(updateReqVO.getId());

        PlantMonitorRecordDO existedRecord = monitorRecordMapper.selectById(updateReqVO.getId());

        if (updateReqVO.getSiteId() == null) {
            if (StrUtil.isNotBlank(updateReqVO.getPlaceCode()) && updateReqVO.getType() != null) {
                PlantMonitorRecordMonitorDataVO md = new PlantMonitorRecordMonitorDataVO();
                md.setPlaceCode(updateReqVO.getPlaceCode());
                md.setPlaceName(updateReqVO.getPlaceName());
                md.setLongitude(updateReqVO.getLongitude());
                md.setLatitude(updateReqVO.getLatitude());
                md.setAltitude(updateReqVO.getAltitude());
                Long siteId = ensureSiteExists(md, updateReqVO.getType());
                updateReqVO.setSiteId(siteId);
            } else if (existedRecord != null && existedRecord.getSiteId() != null) {
                updateReqVO.setSiteId(existedRecord.getSiteId());
            }
        }

        if (updateReqVO.getSiteId() == null) {
            throw ServiceExceptionUtil.invalidParamException(
                    "监测点位(siteId)不能为空；请提供 siteId，或至少提供监测类型(type)+样地编号(placeCode)以自动绑定");
        }

        // TODO: 校验监测点位存在 (待siteService实现后恢复)
        // siteService.getSite(updateReqVO.getSiteId());

        // TODO: 校验样方存在 (待quadratService实现后恢复)
        // PlantQuadratDO quadrat =
        // quadratService.getQuadrat(updateReqVO.getQuadratId());
        // if (quadrat == null) {
        // throw exception(PLANT_QUADRAT_NOT_EXISTS);
        // }
        //
        // // 校验样方与监测点位的关联
        // if (!quadrat.getSiteId().equals(updateReqVO.getSiteId())) {
        // throw exception(PLANT_MONITOR_RECORD_SITE_QUADRAT_MISMATCH);
        // }
        if (updateReqVO.getSiteId() != null) {
            PlantMonitorSiteDO site = siteMapper.selectById(updateReqVO.getSiteId());
            if (site == null) {
                throw exception(PLANT_MONITOR_SITE_NOT_EXISTS);
            }
        }

        Long quadratId = updateReqVO.getQuadratId() != null ? updateReqVO.getQuadratId()
                : (existedRecord != null ? existedRecord.getQuadratId() : null);
        updateReqVO.setType(resolveMonitoringType(updateReqVO.getType(), updateReqVO.getSiteId(), quadratId));

        // 记录关键入参，便于定位 monitorTime 未落库问题
        log.info("[update] START id={}, type={}, monitorTime(raw)={}", updateReqVO.getId(), updateReqVO.getType(),
                updateReqVO.getMonitorTime());

        // 任务管理功能已停用，强制设置任务ID为null
        // if (updateReqVO.getTaskId() != null) {
        // taskService.validateTaskExists(updateReqVO.getTaskId());
        // }

        // 更新主表记录（关系型设计）
        PlantMonitorRecordDO updateObj = new PlantMonitorRecordDO();
        updateObj.setId(updateReqVO.getId());
        updateObj.setSiteId(updateReqVO.getSiteId());
        updateObj.setQuadratId(updateReqVO.getQuadratId() != null ? updateReqVO.getQuadratId()
                : (existedRecord != null ? existedRecord.getQuadratId() : null));
        updateObj.setType(updateReqVO.getType());
        // 同步更新主表基础信息
        updateObj.setPlaceName(updateReqVO.getPlaceName());
        updateObj.setPlaceCode(updateReqVO.getPlaceCode());
        updateObj.setQuadratCode(updateReqVO.getQuadratCode());
        updateObj.setQuadratSize(updateReqVO.getQuadratSize());
        updateObj.setPlotArea(updateReqVO.getPlotArea());
        updateObj.setLongitude(updateReqVO.getLongitude());
        updateObj.setLatitude(updateReqVO.getLatitude());
        updateObj.setAltitude(updateReqVO.getAltitude());
        // 直接使用前端传入的监测时间；前端已保证格式为 yyyy-MM-dd HH:mm:ss
        updateObj.setMonitorTime(updateReqVO.getMonitorTime());
        updateObj.setWeather(updateReqVO.getWeather());
        updateObj.setMonitorUser(updateReqVO.getMonitorUser());
        updateObj.setSamplePhoto(updateReqVO.getSamplePhoto());
        updateObj.setRemark(updateReqVO.getRemark());
        // 支持更新 monitorData（字符串形式），表单编辑场景写回
        if (updateReqVO.getMonitorData() != null) {
            updateObj.setMonitorData(updateReqVO.getMonitorData());
        }
        int rows = monitorRecordMapper.updateById(updateObj);
        log.info("[update] updateById rows={}, id={}", rows, updateReqVO.getId());
        try {
            PlantMonitorRecordDO after = monitorRecordMapper.selectById(updateReqVO.getId());
            log.info("[update] AFTER select id={}, monitorTime(db)={}", updateReqVO.getId(),
                    after == null ? null : after.getMonitorTime());
        } catch (Exception ex) {
            log.warn("[update] AFTER select failed for id={}", updateReqVO.getId(), ex);
        }

        // ========== 差异更新从表（按行增删改）===========
        if (updateReqVO.getSpeciesData() != null) {
            Long recordId = updateReqVO.getId();
            Integer type = updateReqVO.getType();
            if (type != null) {
                // 1) 读取数据库现有行，构建现有ID集合
                java.util.Set<Long> existingIds = new java.util.HashSet<>();
                switch (type) {
                    case 1: {
                        java.util.List<PlantMonitorSpeciesTreeDO> list = speciesTreeMapper
                                .selectListByRecordId(recordId);
                        for (PlantMonitorSpeciesTreeDO d : list)
                            existingIds.add(d.getId());
                        break;
                    }
                    case 2: {
                        java.util.List<PlantMonitorSpeciesShrubDO> list = speciesShrubMapper
                                .selectListByRecordId(recordId);
                        for (PlantMonitorSpeciesShrubDO d : list)
                            existingIds.add(d.getId());
                        break;
                    }
                    case 3: {
                        java.util.List<PlantMonitorSpeciesHerbDO> list = speciesHerbMapper
                                .selectListByRecordId(recordId);
                        for (PlantMonitorSpeciesHerbDO d : list)
                            existingIds.add(d.getId());
                        break;
                    }
                    default:
                        throw new IllegalArgumentException("不支持的监测类型: " + type);
                }

                // 2) 遍历请求 speciesData，区分更新/新增，并记录保留的ID
                java.util.Set<Long> keepIds = new java.util.HashSet<>();
                java.util.List<PlantMonitorSpeciesItemVO> toInsert = new java.util.ArrayList<>();

                for (PlantMonitorSpeciesItemVO it : updateReqVO.getSpeciesData()) {
                    Long rowId = it.getId();
                    if (rowId != null && existingIds.contains(rowId)) {
                        // UPDATE
                        keepIds.add(rowId);
                        if (type == 1) {
                            PlantMonitorSpeciesTreeDO d = new PlantMonitorSpeciesTreeDO();
                            d.setId(rowId);
                            // 允许更新 plantId 与名称
                            d.setPlantId(it.getPlantId());
                            d.setPlantNameCn(it.getPlantNameCn());
                            d.setPlantNameLat(it.getPlantNameLat());
                            d.setCount(it.getCount() == null ? 0 : it.getCount());
                            d.setDbh(it.getDbh());
                            d.setHeight(it.getHeight());
                            d.setBranchHeight(it.getBranchHeight());
                            d.setCrownLength(it.getCrownLength());
                            d.setCrownWidth(it.getCrownWidth());
                            d.setPhenology(it.getPhenology());
                            d.setPhotoName(null); // 物种不再传照片
                            d.setRemark(it.getRemark());
                            speciesTreeMapper.updateById(d);
                        } else if (type == 2) {
                            PlantMonitorSpeciesShrubDO d = new PlantMonitorSpeciesShrubDO();
                            d.setId(rowId);
                            d.setPlantId(it.getPlantId());
                            d.setPlantNameCn(it.getPlantNameCn());
                            d.setPlantNameLat(it.getPlantNameLat());
                            d.setClusterCount(it.getClusterCount());
                            d.setMaxBaseDiameter(it.getMaxBaseDiameter());
                            d.setAvgBaseDiameter(it.getAvgBaseDiameter());
                            d.setCoverage(it.getCoverage());
                            d.setMaxHeight(it.getMaxHeight());
                            d.setAvgHeight(it.getAvgHeight());
                            d.setPhenology(it.getPhenology());
                            d.setPhotoName(null);
                            d.setRemark(it.getRemark());
                            speciesShrubMapper.updateById(d);
                        } else if (type == 3) {
                            PlantMonitorSpeciesHerbDO d = new PlantMonitorSpeciesHerbDO();
                            d.setId(rowId);
                            d.setPlantId(it.getPlantId());
                            d.setPlantNameCn(it.getPlantNameCn());
                            d.setPlantNameLat(it.getPlantNameLat());
                            d.setDensity(it.getDensity());
                            d.setCoverage(it.getCoverage());
                            d.setAbundance(it.getAbundance());
                            d.setMaxHeight(it.getMaxHeight());
                            d.setAvgHeight(it.getAvgHeight());
                            d.setPhenology(it.getPhenology());
                            d.setPhotoName(null);
                            d.setRemark(it.getRemark());
                            speciesHerbMapper.updateById(d);
                        }
                    } else {
                        // INSERT（无id 或 id不在数据库）
                        toInsert.add(it);
                    }
                }

                // 3) 删除集合 = existingIds - keepIds（请求未带的旧数据）
                existingIds.removeAll(keepIds);
                if (!existingIds.isEmpty()) {
                    for (Long delId : existingIds) {
                        if (type == 1) {
                            speciesTreeMapper.deleteById(delId);
                        } else if (type == 2) {
                            speciesShrubMapper.deleteById(delId);
                        } else if (type == 3) {
                            speciesHerbMapper.deleteById(delId);
                        }
                    }
                }

                // 4) 新增集合：可复用创建逻辑（含 plantId 解析）
                if (!toInsert.isEmpty()) {
                    processAndInsertSpecies(recordId, type, toInsert);
                }

                // 5) 重建 monitorData 快照（已移至 if 外部统一执行，这里删除重复逻辑）
            }
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteMonitorRecord(Long id) {
        // 校验存在
        validateMonitorRecordExists(id);

        // 任务管理功能已停用，不再校验任务关联

        // 同步删除从表物种数据
        speciesTreeMapper.deleteByRecordId(id);
        speciesShrubMapper.deleteByRecordId(id);
        speciesHerbMapper.deleteByRecordId(id);

        // 删除主表记录
        monitorRecordMapper.deleteById(id);

        // 方案B：物种数据存储在从表，已删除
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PlantMonitorRecordFixUnboundSiteRespVO fixUnboundRecordSites(@Valid PlantMonitorRecordFixUnboundSiteReqVO reqVO) {
        int limit = reqVO != null && reqVO.getLimit() != null ? reqVO.getLimit() : 500;
        if (limit <= 0) {
            limit = 0;
        }
        if (limit > 5000) {
            limit = 5000;
        }
        boolean dryRun = reqVO != null && Boolean.TRUE.equals(reqVO.getDryRun());

        LambdaQueryWrapperX<PlantMonitorRecordDO> qw = new LambdaQueryWrapperX<>();
        qw.isNull(PlantMonitorRecordDO::getSiteId);
        qw.eqIfPresent(PlantMonitorRecordDO::getType, reqVO != null ? reqVO.getType() : null);
        qw.orderByAsc(PlantMonitorRecordDO::getId);
        if (limit > 0) {
            qw.last("LIMIT " + limit);
        }

        List<PlantMonitorRecordDO> list = monitorRecordMapper.selectList(qw);
        int scanned = list == null ? 0 : list.size();
        int fixed = 0;
        int skipped = 0;

        com.fasterxml.jackson.databind.ObjectMapper om = new com.fasterxml.jackson.databind.ObjectMapper();

        if (CollUtil.isNotEmpty(list)) {
            for (PlantMonitorRecordDO r : list) {
                if (r == null) {
                    continue;
                }
                Integer type = r.getType();
                String placeCode = StrUtil.trimToNull(r.getPlaceCode());
                if (placeCode == null) {
                    placeCode = readTextFromMonitorData(om, r.getMonitorData(), "placeCode", "sampleCode");
                    placeCode = StrUtil.trimToNull(placeCode);
                }
                if (type == null || placeCode == null) {
                    skipped++;
                    continue;
                }

                String placeName = StrUtil.trimToNull(r.getPlaceName());
                if (placeName == null) {
                    placeName = readTextFromMonitorData(om, r.getMonitorData(), "placeName", "location", "siteName");
                    placeName = StrUtil.trimToNull(placeName);
                }

                PlantMonitorRecordMonitorDataVO md = new PlantMonitorRecordMonitorDataVO();
                md.setPlaceCode(placeCode);
                md.setPlaceName(placeName);
                md.setLongitude(StrUtil.trimToNull(r.getLongitude()) != null ? r.getLongitude()
                        : readTextFromMonitorData(om, r.getMonitorData(), "longitude"));
                md.setLatitude(StrUtil.trimToNull(r.getLatitude()) != null ? r.getLatitude()
                        : readTextFromMonitorData(om, r.getMonitorData(), "latitude"));
                md.setAltitude(StrUtil.trimToNull(r.getAltitude()) != null ? r.getAltitude()
                        : readTextFromMonitorData(om, r.getMonitorData(), "altitude"));

                Long siteId;
                if (dryRun) {
                    PlantMonitorSiteDO exist = siteService.getSiteByCodeAndType(placeCode, type);
                    if (exist == null) {
                        skipped++;
                        continue;
                    }
                    siteId = exist.getId();
                } else {
                    siteId = ensureSiteExists(md, type);
                }

                if (!dryRun) {
                    LambdaUpdateWrapper<PlantMonitorRecordDO> uw = new LambdaUpdateWrapper<PlantMonitorRecordDO>()
                            .set(PlantMonitorRecordDO::getSiteId, siteId)
                            .set(PlantMonitorRecordDO::getType, type)
                            .eq(PlantMonitorRecordDO::getId, r.getId());
                    monitorRecordMapper.update(null, uw);
                }
                fixed++;
            }
        }

        PlantMonitorRecordFixUnboundSiteRespVO resp = new PlantMonitorRecordFixUnboundSiteRespVO();
        resp.setScannedCount(scanned);
        resp.setFixedCount(fixed);
        resp.setSkippedCount(skipped);
        resp.setDryRun(dryRun);
        return resp;
    }

    private String readTextFromMonitorData(com.fasterxml.jackson.databind.ObjectMapper om, String json, String... fields) {
        if (om == null || StrUtil.isBlank(json) || fields == null || fields.length == 0) {
            return null;
        }
        try {
            com.fasterxml.jackson.databind.JsonNode node = om.readTree(json);
            for (String f : fields) {
                if (StrUtil.isBlank(f)) {
                    continue;
                }
                com.fasterxml.jackson.databind.JsonNode v = node.get(f);
                if (v != null && !v.isNull()) {
                    String s = v.asText();
                    if (StrUtil.isNotBlank(s)) {
                        return s;
                    }
                }
            }
        } catch (Exception ignore) {
        }
        return null;
    }

    @Override
    public PageResult<PlantMonitorRecordDO> getMonitorRecordPage(PlantMonitorRecordPageReqVO pageReqVO) {
        // 调试：打印当前租户与关键筛选参数
        log.info("[page] 当前租户 tenantId={}, type={}, placeNameLike='{}', placeCode='{}'",
                TenantContextHolder.getTenantId(), pageReqVO.getType(),
                pageReqVO.getPlaceNameLike(), pageReqVO.getPlaceCode());
        // 解析模糊查询条件 -> 尝试转换为 ID 集合以命中索引
        // 注意：不再因为未匹配到 ID 而提前返回空页，保留 Mapper 基于主表字段的模糊/精确匹配能力
        if (StrUtil.isNotBlank(pageReqVO.getPlaceNameLike())) {
            String kw = pageReqVO.getPlaceNameLike();
            // 为避免过滤掉 siteId 为空但主表/JSON 匹配的记录，这里不再通过 siteIds 进行限制
            log.info("[page] placeNameLike='{}' 将直接交由 Mapper 执行主表/JSON 模糊匹配，不追加 siteIds 过滤", kw);
        }

        // 样方名称前缀
        if (StrUtil.isNotBlank(pageReqVO.getQuadratNameLike())) {
            String kw = pageReqVO.getQuadratNameLike();
            log.info("[page] quadratNameLike='{}' 尝试解析样方ID以优化查询", kw);
            List<Long> qIds = quadratMapper.selectIdsByNamePrefix(kw);
            log.info("[page] quadratNameLike 解析到 quadratIds 大小={} quadratIds={}", qIds == null ? 0 : qIds.size(), qIds);
            if (CollUtil.isNotEmpty(qIds)) {
                pageReqVO.setQuadratIds(qIds);
            } else {
                log.info("[page] quadratNameLike 未解析到 quadratIds，保留其它查询条件");
            }
        }

        // 样方编码前缀
        if (StrUtil.isNotBlank(pageReqVO.getQuadratCodeLike())) {
            String kw = pageReqVO.getQuadratCodeLike();
            log.info("[page] quadratCodeLike='{}' 尝试解析样方ID以优化查询", kw);
            List<Long> qIds2 = quadratMapper.selectIdsByCodePrefix(kw);
            log.info("[page] quadratCodeLike 解析到 quadratIds 大小={} quadratIds={}", qIds2 == null ? 0 : qIds2.size(),
                    qIds2);
            if (CollUtil.isNotEmpty(qIds2)) {
                if (CollUtil.isNotEmpty(pageReqVO.getQuadratIds())) {
                    java.util.HashSet<Long> set = new java.util.HashSet<>(pageReqVO.getQuadratIds());
                    set.retainAll(qIds2);
                    if (set.isEmpty()) {
                        log.info("[page] quadratCodeLike 与已解析 quadratIds 交集为空，保留其它查询条件不做拦截");
                    } else {
                        pageReqVO.setQuadratIds(new java.util.ArrayList<>(set));
                    }
                } else {
                    pageReqVO.setQuadratIds(qIds2);
                }
            } else {
                log.info("[page] quadratCodeLike 未解析到 quadratIds，保留其它查询条件");
            }
        }

        log.info("[page] 过滤条件汇总: type={}, siteId={}, quadratId={}, siteIds={}, quadratIds={}, monitorUser={}",
                pageReqVO.getType(), pageReqVO.getSiteId(), pageReqVO.getQuadratId(),
                pageReqVO.getSiteIds(), pageReqVO.getQuadratIds(), pageReqVO.getMonitorUser());
        return monitorRecordMapper.selectPage(pageReqVO);
    }

    @Override
    public PageResult<PlantMonitorRecordRespVO> getMonitorRecordPageWithStats(PlantMonitorRecordPageReqVO pageReqVO) {
        // 先复用现有分页查询逻辑，获得主表数据
        PageResult<PlantMonitorRecordDO> pageResult = getMonitorRecordPage(pageReqVO);

        PageResult<PlantMonitorRecordRespVO> result = new PageResult<>();
        result.setTotal(pageResult.getTotal());
        if (CollUtil.isEmpty(pageResult.getList())) {
            result.setList(java.util.Collections.emptyList());
            return result;
        }

        java.util.List<PlantMonitorRecordRespVO> list = new java.util.ArrayList<>(pageResult.getList().size());

        // 1) 基于主表转换为 VO（不在 MapStruct 中解析 monitorData，避免字符串 "null" 覆盖）
        for (PlantMonitorRecordDO record : pageResult.getList()) {
            list.add(PlantMonitorRecordConvert.INSTANCE.convertWithMonitorData(record, true));
        }

        // 2) 批量查询站点与样方，补齐名称与基础信息
        java.util.Set<Long> siteIds = pageResult.getList().stream()
                .map(PlantMonitorRecordDO::getSiteId)
                .filter(id -> id != null && id > 0)
                .collect(java.util.stream.Collectors.toSet());
        java.util.Set<Long> quadratIds = pageResult.getList().stream()
                .map(PlantMonitorRecordDO::getQuadratId)
                .filter(id -> id != null && id > 0)
                .collect(java.util.stream.Collectors.toSet());

        java.util.Map<Long, PlantMonitorSiteDO> siteMap = siteIds.isEmpty() ? java.util.Collections.emptyMap()
                : siteService.getSiteList(siteIds).stream()
                        .collect(java.util.stream.Collectors.toMap(PlantMonitorSiteDO::getId, s -> s, (a, b) -> a));
        java.util.Map<Long, PlantQuadratDO> quadratMap = quadratIds.isEmpty() ? java.util.Collections.emptyMap()
                : quadratService.getQuadratList(quadratIds).stream()
                        .collect(java.util.stream.Collectors.toMap(PlantQuadratDO::getId, q -> q, (a, b) -> a));

        // 3) 统计物种数量/摘要：优先从物种从表批量统计，monitorData 解析作为兜底
        Set<Long> recordIds = pageResult.getList().stream()
                .map(PlantMonitorRecordDO::getId)
                .filter(id -> id != null && id > 0)
                .collect(Collectors.toSet());

        Map<Long, Integer> speciesCountMap = new HashMap<>();
        Map<Long, List<String>> speciesNameMap = new HashMap<>();

        if (CollUtil.isNotEmpty(recordIds)) {
            // 按类型分组，批量查询从表
            Map<Integer, List<Long>> recordIdsByType = pageResult.getList().stream()
                    .filter(r -> r.getId() != null && r.getId() > 0 && r.getType() != null)
                    .collect(Collectors.groupingBy(PlantMonitorRecordDO::getType,
                            Collectors.mapping(PlantMonitorRecordDO::getId, Collectors.toList())));

            // type=1 乔木层
            List<Long> treeIds = recordIdsByType.get(1);
            if (CollUtil.isNotEmpty(treeIds)) {
                List<PlantMonitorSpeciesTreeDO> speciesList = speciesTreeMapper.selectListByRecordIds(treeIds);
                for (PlantMonitorSpeciesTreeDO s : speciesList) {
                    if (s == null || s.getRecordId() == null) {
                        continue;
                    }
                    Long rid = s.getRecordId();
                    speciesCountMap.merge(rid, 1, Integer::sum);
                    if (StrUtil.isNotBlank(s.getPlantNameCn())) {
                        List<String> names = speciesNameMap.computeIfAbsent(rid, k -> new ArrayList<>());
                        if (names.size() < 3) {
                            names.add(s.getPlantNameCn());
                        }
                    }
                }
            }

            // type=2 灌木层
            List<Long> shrubIds = recordIdsByType.get(2);
            if (CollUtil.isNotEmpty(shrubIds)) {
                List<PlantMonitorSpeciesShrubDO> speciesList = speciesShrubMapper.selectListByRecordIds(shrubIds);
                for (PlantMonitorSpeciesShrubDO s : speciesList) {
                    if (s == null || s.getRecordId() == null) {
                        continue;
                    }
                    Long rid = s.getRecordId();
                    speciesCountMap.merge(rid, 1, Integer::sum);
                    if (StrUtil.isNotBlank(s.getPlantNameCn())) {
                        List<String> names = speciesNameMap.computeIfAbsent(rid, k -> new ArrayList<>());
                        if (names.size() < 3) {
                            names.add(s.getPlantNameCn());
                        }
                    }
                }
            }

            // type=3 草本层
            List<Long> herbIds = recordIdsByType.get(3);
            if (CollUtil.isNotEmpty(herbIds)) {
                List<PlantMonitorSpeciesHerbDO> speciesList = speciesHerbMapper.selectListByRecordIds(herbIds);
                for (PlantMonitorSpeciesHerbDO s : speciesList) {
                    if (s == null || s.getRecordId() == null) {
                        continue;
                    }
                    Long rid = s.getRecordId();
                    speciesCountMap.merge(rid, 1, Integer::sum);
                    if (StrUtil.isNotBlank(s.getPlantNameCn())) {
                        List<String> names = speciesNameMap.computeIfAbsent(rid, k -> new ArrayList<>());
                        if (names.size() < 3) {
                            names.add(s.getPlantNameCn());
                        }
                    }
                }
            }
        }

        com.fasterxml.jackson.databind.ObjectMapper om = new com.fasterxml.jackson.databind.ObjectMapper();
        for (int i = 0; i < list.size(); i++) {
            PlantMonitorRecordRespVO vo = list.get(i);
            PlantMonitorRecordDO src = pageResult.getList().get(i);


            // 3.1 站点信息补齐
            if ((vo.getSiteName() == null || vo.getSiteName().isEmpty()) && src.getSiteId() != null) {
                PlantMonitorSiteDO site = siteMap.get(src.getSiteId());
                if (site != null) {
                    vo.setSiteName(site.getName());
                    if (vo.getSampleCode() == null || vo.getSampleCode().isEmpty()) {
                        vo.setSampleCode(site.getPlaceCode() != null && !site.getPlaceCode().isEmpty()
                                ? site.getPlaceCode()
                                : site.getCode());
                    }
                }
            }

            // 3.2 样方信息补齐
            if ((vo.getQuadratName() == null || vo.getQuadratName().isEmpty()) && src.getQuadratId() != null) {
                PlantQuadratDO quadrat = quadratMap.get(src.getQuadratId());
                if (quadrat != null) {
                    vo.setQuadratName(quadrat.getCode() != null ? quadrat.getCode() : quadrat.getName());
                    if (vo.getQuadratCode() == null || vo.getQuadratCode().isEmpty()) {
                        vo.setQuadratCode(quadrat.getCode());
                    }
                    if ((vo.getQuadratSize() == null || vo.getQuadratSize().isEmpty())
                            && quadrat.getLength() != null && quadrat.getWidth() != null) {
                        String len = quadrat.getLength().toPlainString();
                        String wid = quadrat.getWidth().toPlainString();
                        vo.setQuadratSize(len + "×" + wid);
                    }
                }
            }

            // 3.3 物种数量/摘要：优先从从表统计
            Long recordId = src.getId();
            Integer cnt = recordId == null ? null : speciesCountMap.get(recordId);
            if (cnt != null) {
                vo.setSpeciesCount(cnt);
                List<String> names = speciesNameMap.get(recordId);
                if (CollUtil.isNotEmpty(names)) {
                    String prefix = String.join(", ", names);
                    String summary = prefix;
                    if (cnt > names.size()) {
                        summary = prefix + " +" + (cnt - names.size());
                    }
                    vo.setSpeciesSummary(summary);
                    vo.setPlantName(String.join("、", names));
                } else if (cnt > 0) {
                    vo.setSpeciesSummary("共" + cnt + "种");
                }
            }

            // 3.4 兜底：从 monitorData.speciesData 解析（兼容历史数据）
            int speciesCount = 0;
            java.util.List<String> plantNames = new java.util.ArrayList<>();
            if (vo.getSpeciesCount() == null && src.getMonitorData() != null && !src.getMonitorData().isEmpty()) {
                try {
                    com.fasterxml.jackson.databind.JsonNode mdNode = om.readTree(src.getMonitorData());
                    if (mdNode.has("speciesData") && mdNode.get("speciesData").isArray()) {
                        com.fasterxml.jackson.databind.node.ArrayNode speciesArr = (com.fasterxml.jackson.databind.node.ArrayNode) mdNode
                                .get("speciesData");
                        speciesCount = speciesArr.size();
                        for (int k = 0; k < speciesArr.size(); k++) {
                            com.fasterxml.jackson.databind.JsonNode item = speciesArr.get(k);
                            if (item.has("plantNameCn")) {
                                String name = item.get("plantNameCn").asText();
                                if (name != null && !name.isEmpty()) {
                                    plantNames.add(name);
                                }
                            }
                        }
                    }
                } catch (Exception e) {
                    log.debug("Failed to parse speciesData from monitorData for record {}: {}", src.getId(),
                            e.getMessage());
                }
            }

            // 3.3.b 兜底：若 monitorData 中无物种信息，则从三类物种从表统计数量与名称
            if (speciesCount <= 0 && plantNames.isEmpty() && src.getType() != null) {
                try {
                    if (src.getType() == 1) {
                        java.util.List<cn.iocoder.yudao.module.plant.dal.dataobject.species.PlantMonitorSpeciesTreeDO> listTree =
                                speciesTreeMapper.selectListByRecordId(src.getId());
                        speciesCount = listTree.size();
                        for (cn.iocoder.yudao.module.plant.dal.dataobject.species.PlantMonitorSpeciesTreeDO d : listTree) {
                            String name = d.getPlantNameCn();
                            if (name != null && !name.isEmpty()) {
                                plantNames.add(name);
                            }
                        }
                    } else if (src.getType() == 2) {
                        java.util.List<cn.iocoder.yudao.module.plant.dal.dataobject.species.PlantMonitorSpeciesShrubDO> listShrub =
                                speciesShrubMapper.selectListByRecordId(src.getId());
                        speciesCount = listShrub.size();
                        for (cn.iocoder.yudao.module.plant.dal.dataobject.species.PlantMonitorSpeciesShrubDO d : listShrub) {
                            String name = d.getPlantNameCn();
                            if (name != null && !name.isEmpty()) {
                                plantNames.add(name);
                            }
                        }
                    } else if (src.getType() == 3) {
                        java.util.List<cn.iocoder.yudao.module.plant.dal.dataobject.species.PlantMonitorSpeciesHerbDO> listHerb =
                                speciesHerbMapper.selectListByRecordId(src.getId());
                        speciesCount = listHerb.size();
                        for (cn.iocoder.yudao.module.plant.dal.dataobject.species.PlantMonitorSpeciesHerbDO d : listHerb) {
                            String name = d.getPlantNameCn();
                            if (name != null && !name.isEmpty()) {
                                plantNames.add(name);
                            }
                        }
                    }
                } catch (Exception e) {
                    log.debug("Failed to load species data from sub tables for record {}: {}", src.getId(), e.getMessage());
                }
            }

            // 根据统计结果填充 VO 的展示字段
            vo.setSpeciesCount(speciesCount);
            if (!plantNames.isEmpty()) {
                int n = Math.min(3, plantNames.size());
                String prefix = String.join(", ", plantNames.subList(0, n));
                String summary = prefix;
                if (speciesCount > n) {
                    summary = prefix + " +" + (speciesCount - n);
                }
                vo.setSpeciesSummary(summary);
                String joined = String.join("、", plantNames.size() > 3 ? plantNames.subList(0, 3) : plantNames);
                vo.setPlantName(joined);
            } else if (speciesCount > 0) {
                vo.setSpeciesSummary("共" + speciesCount + "种");
            }

            if (vo.getSpeciesCount() == null) {
                vo.setSpeciesCount(0);
            }
        }

        result.setList(list);
        return result;
    }

    /**
     * 根据植物信息构建物种幂等 key：优先 plantId，其次拉丁名，最后中文名
     */
    private String buildSpeciesKey(Integer plantId, String latinRaw, String cnRaw) {
        Long pid = plantId == null ? null : plantId.longValue();
        boolean hasPlantId = pid != null && pid > 0;
        String latin = latinRaw == null ? null : latinRaw.trim();
        String cn = cnRaw == null ? null : cnRaw.trim();
        if (!hasPlantId && StrUtil.isBlank(latin) && StrUtil.isBlank(cn)) {
            return null;
        }
        if (hasPlantId) {
            return "ID:" + pid;
        }
        if (StrUtil.isNotBlank(latin)) {
            return "LAT:" + (latin == null ? "" : latin).toLowerCase();
        }
        return "CN:" + (cn == null ? "" : cn.toLowerCase());
    }

    private String buildSpeciesKey(PlantMonitorSpeciesItemVO it) {
        if (it == null) {
            return null;
        }
        return buildSpeciesKey(it.getPlantId(), it.getPlantNameLat(), it.getPlantNameCn());
    }

    private String normalizeText(String s) {
        return s == null ? "" : s.trim();
    }

    private String normalizeDecimal(BigDecimal v) {
        if (v == null) {
            return "";
        }
        BigDecimal normalized = v.stripTrailingZeros();
        if (normalized.scale() < 0) {
            normalized = normalized.setScale(0);
        }
        return normalized.toPlainString();
    }

    private String buildSpeciesRowDedupKey(Integer type, String speciesKey, PlantMonitorSpeciesItemVO it) {
        if (type == null || it == null) {
            return speciesKey;
        }
        if (type == 2) {
            return speciesKey
                    + "|clusterCount=" + (it.getClusterCount() == null ? "" : it.getClusterCount())
                    + "|maxBaseDiameter=" + normalizeDecimal(it.getMaxBaseDiameter())
                    + "|avgBaseDiameter=" + normalizeDecimal(it.getAvgBaseDiameter())
                    + "|coverage=" + normalizeDecimal(it.getCoverage())
                    + "|maxHeight=" + normalizeDecimal(it.getMaxHeight())
                    + "|avgHeight=" + normalizeDecimal(it.getAvgHeight())
                    + "|phenology=" + normalizeText(it.getPhenology())
                    + "|photoName=" + normalizeText(it.getPhotoName())
                    + "|remark=" + normalizeText(it.getRemark());
        }
        if (type == 3) {
            return speciesKey
                    + "|density=" + normalizeDecimal(it.getDensity())
                    + "|coverage=" + normalizeDecimal(it.getCoverage())
                    + "|abundance=" + normalizeDecimal(it.getAbundance())
                    + "|maxHeight=" + normalizeDecimal(it.getMaxHeight())
                    + "|avgHeight=" + normalizeDecimal(it.getAvgHeight())
                    + "|phenology=" + normalizeText(it.getPhenology())
                    + "|photoName=" + normalizeText(it.getPhotoName())
                    + "|remark=" + normalizeText(it.getRemark());
        }
        return speciesKey;
    }

    private String buildSpeciesRowDedupKey(Integer type, String speciesKey, PlantMonitorSpeciesShrubDO d) {
        if (type == null || d == null) {
            return speciesKey;
        }
        if (type == 2) {
            return speciesKey
                    + "|clusterCount=" + (d.getClusterCount() == null ? "" : d.getClusterCount())
                    + "|maxBaseDiameter=" + normalizeDecimal(d.getMaxBaseDiameter())
                    + "|avgBaseDiameter=" + normalizeDecimal(d.getAvgBaseDiameter())
                    + "|coverage=" + normalizeDecimal(d.getCoverage())
                    + "|maxHeight=" + normalizeDecimal(d.getMaxHeight())
                    + "|avgHeight=" + normalizeDecimal(d.getAvgHeight())
                    + "|phenology=" + normalizeText(d.getPhenology())
                    + "|photoName=" + normalizeText(d.getPhotoName())
                    + "|remark=" + normalizeText(d.getRemark());
        }
        return speciesKey;
    }

    private String buildSpeciesRowDedupKey(Integer type, String speciesKey, PlantMonitorSpeciesHerbDO d) {
        if (type == null || d == null) {
            return speciesKey;
        }
        if (type == 3) {
            return speciesKey
                    + "|density=" + normalizeDecimal(d.getDensity())
                    + "|coverage=" + normalizeDecimal(d.getCoverage())
                    + "|abundance=" + normalizeDecimal(d.getAbundance())
                    + "|maxHeight=" + normalizeDecimal(d.getMaxHeight())
                    + "|avgHeight=" + normalizeDecimal(d.getAvgHeight())
                    + "|phenology=" + normalizeText(d.getPhenology())
                    + "|photoName=" + normalizeText(d.getPhotoName())
                    + "|remark=" + normalizeText(d.getRemark());
        }
        return speciesKey;
    }

    /**
     * 在已存在的监测记录下，按物种 key 去重后仅追加新的物种
     *
     * @return int[2]，下标0为实际新增物种条数，下标1为因重复或无效被跳过的物种条数
     */
    private int[] appendSpeciesToExistingRecord(PlantMonitorRecordDO record, Integer type,
            List<PlantMonitorSpeciesItemVO> importedItems) {
        int[] result = new int[] { 0, 0 };
        if (record == null || type == null || CollUtil.isEmpty(importedItems)) {
            return result;
        }
        Long recordId = record.getId();
        log.info("[import][merge] appendSpeciesToExistingRecord: recordId={}, type={}, incomingCount={}",
                recordId, type, importedItems.size());

        if (type == 1) {
            java.util.List<PlantMonitorSpeciesItemVO> toInsert = new java.util.ArrayList<>();
            for (PlantMonitorSpeciesItemVO it : importedItems) {
                String key = buildSpeciesKey(it);
                if (key == null) {
                    log.warn("[import][merge] 跳过无效物种行: recordId={}, cn='{}', lat='{}'", recordId,
                            it != null ? it.getPlantNameCn() : null,
                            it != null ? it.getPlantNameLat() : null);
                    continue;
                }
                toInsert.add(it);
            }

            int inserted = toInsert.size();
            int skipped = importedItems.size() - inserted;
            result[0] = inserted;
            result[1] = skipped;

            if (CollUtil.isEmpty(toInsert)) {
                log.info("[import][merge] recordId={} 本批导入没有新增物种需要写入", recordId);
                return result;
            }
            log.info("[import][merge] recordId={} 将追加物种条数={}，跳过无效物种条数={}", recordId, inserted, skipped);
            processAndInsertSpecies(recordId, type, toInsert);
            return result;
        }

        // 1) 构建数据库中已存在物种行的 key 集合（按名称与按 plantId 各一份）
        java.util.Set<String> existingRowKeysByName = new java.util.HashSet<>();
        java.util.Set<String> existingRowKeysById = new java.util.HashSet<>();
        switch (type) {
            case 1: {
                java.util.List<PlantMonitorSpeciesTreeDO> list = speciesTreeMapper.selectListByRecordId(recordId);
                for (PlantMonitorSpeciesTreeDO d : list) {
                    // 为了与导入数据（通常未带 plantId）保持一致，这里按“拉丁名/中文名”构建 key
                    String key = buildSpeciesKey(null, d.getPlantNameLat(), d.getPlantNameCn());
                    if (key != null) {
                        existingRowKeysByName.add(key);
                    }
                }
                break;
            }
            case 2: {
                java.util.List<PlantMonitorSpeciesShrubDO> list = speciesShrubMapper.selectListByRecordId(recordId);
                for (PlantMonitorSpeciesShrubDO d : list) {
                    String nameKey = buildSpeciesKey(null, d.getPlantNameLat(), d.getPlantNameCn());
                    if (nameKey != null) {
                        existingRowKeysByName.add(buildSpeciesRowDedupKey(type, nameKey, d));
                    }
                    String idKey = buildSpeciesKey(d.getPlantId(), d.getPlantNameLat(), d.getPlantNameCn());
                    if (idKey != null) {
                        existingRowKeysById.add(buildSpeciesRowDedupKey(type, idKey, d));
                    }
                }
                break;
            }
            case 3: {
                java.util.List<PlantMonitorSpeciesHerbDO> list = speciesHerbMapper.selectListByRecordId(recordId);
                for (PlantMonitorSpeciesHerbDO d : list) {
                    String nameKey = buildSpeciesKey(null, d.getPlantNameLat(), d.getPlantNameCn());
                    if (nameKey != null) {
                        existingRowKeysByName.add(buildSpeciesRowDedupKey(type, nameKey, d));
                    }
                    String idKey = buildSpeciesKey(d.getPlantId(), d.getPlantNameLat(), d.getPlantNameCn());
                    if (idKey != null) {
                        existingRowKeysById.add(buildSpeciesRowDedupKey(type, idKey, d));
                    }
                }
                break;
            }
            default:
                throw new IllegalArgumentException("不支持的监测类型: " + type);
        }

        // 2) 本次导入内部 + 与历史记录双重去重，只保留真正新增的物种
        java.util.Set<String> seenInBatch = new java.util.HashSet<>();
        java.util.List<PlantMonitorSpeciesItemVO> toInsert = new java.util.ArrayList<>();
        for (PlantMonitorSpeciesItemVO it : importedItems) {
            String key = buildSpeciesKey(it);
            if (key == null) {
                log.warn("[import][merge] 跳过无效物种行: recordId={}, cn='{}', lat='{}'", recordId,
                        it != null ? it.getPlantNameCn() : null,
                        it != null ? it.getPlantNameLat() : null);
                continue;
            }
            String nameKey = buildSpeciesKey(null, it.getPlantNameLat(), it.getPlantNameCn());
            String rowKey = (type == 2 || type == 3) ? buildSpeciesRowDedupKey(type, key, it) : key;
            String rowKeyByName = (type == 2 || type == 3) && nameKey != null ? buildSpeciesRowDedupKey(type, nameKey, it)
                    : null;

            boolean existed = existingRowKeysById.contains(rowKey) || existingRowKeysByName.contains(rowKey);
            if (!existed && rowKeyByName != null) {
                existed = existingRowKeysByName.contains(rowKeyByName);
            }
            if (existed) {
                log.info("[import][merge] 跳过已存在物种行: recordId={}, key={}", recordId, rowKey);
                continue;
            }
            if (seenInBatch.contains(rowKey) || (rowKeyByName != null && seenInBatch.contains(rowKeyByName))) {
                log.info("[import][merge] 跳过本次导入重复物种行: recordId={}, key={}", recordId, rowKey);
                continue;
            }
            seenInBatch.add(rowKey);
            if (rowKeyByName != null) {
                seenInBatch.add(rowKeyByName);
            }
            toInsert.add(it);
        }

        int inserted = toInsert.size();
        int skipped = importedItems.size() - inserted;
        result[0] = inserted;
        result[1] = skipped;

        if (CollUtil.isEmpty(toInsert)) {
            log.info("[import][merge] recordId={} 本批导入没有新增物种需要写入", recordId);
            return result;
        }
        log.info("[import][merge] recordId={} 将追加物种条数={}，跳过重复或无效物种条数={}", recordId, inserted, skipped);
        processAndInsertSpecies(recordId, type, toInsert);
        return result;
    }

     /**
      * 解析、校验并写入物种数据
      */
     private void processAndInsertSpecies(Long recordId, Integer type, List<PlantMonitorSpeciesItemVO> items) {
        if (recordId == null || type == null) {
            log.error("Invalid parameters - recordId or type is null");
            throw exception(BAD_REQUEST);
        }

        if (CollUtil.isEmpty(items)) {
            log.debug("Species items list is empty for recordId={}", recordId);
            return;
        }
        log.debug("Processing {} species items for recordId={}, type={}", items.size(), recordId, type);

        // 去重：有 plantId 按 plantId；无 plantId 时优先按 latinName(小写trim)，若无 latin 则按
        // chineseName(小写trim)
        boolean deduplicate = type != 1;
        Set<String> seen = new HashSet<>();
        List<PlantMonitorSpeciesItemVO> validItems = new ArrayList<>();
        int skippedItems = 0;
        for (PlantMonitorSpeciesItemVO it : items) {
            log.info("Processing species item: plantId={}, plantNameCn={}, plantNameLat={}",
                    it.getPlantId(), it.getPlantNameCn(), it.getPlantNameLat());

            String key = buildSpeciesKey(it);
            if (key == null) {
                // 无法构建物种唯一键（既无 plantId 又无有效的中/拉丁名），跳过该物种，但不中断整个导入
                log.warn("[processAndInsertSpecies] skip invalid species item: no plantId and no latinName/chineseName, recordId={}, cn={}, lat={}",
                        recordId, it.getPlantNameCn(), it.getPlantNameLat());
                skippedItems++;
                continue;
            }

            String nameKey = (type == 2 || type == 3) ? buildSpeciesKey(null, it.getPlantNameLat(), it.getPlantNameCn()) : null;
            String rowKey = (type == 2 || type == 3) ? buildSpeciesRowDedupKey(type, key, it) : key;
            String rowKeyByName = (type == 2 || type == 3) && nameKey != null ? buildSpeciesRowDedupKey(type, nameKey, it)
                    : null;

            if (deduplicate && (seen.contains(rowKey) || (rowKeyByName != null && seen.contains(rowKeyByName)))) {
                // 同一条监测记录下出现重复物种，按业务规则直接跳过，不视为系统异常
                log.warn("[processAndInsertSpecies] skip duplicate species item with key={}, recordId={}", rowKey, recordId);
                skippedItems++;
                continue;
            }
            if (deduplicate) {
                seen.add(rowKey);
                if (rowKeyByName != null) {
                    seen.add(rowKeyByName);
                }
            }
            validItems.add(it);
        }

        log.info("Validated {} species items for insertion, skippedItems={}", validItems.size(), skippedItems);

        switch (type) {
            case 1:
                log.info("Inserting {} tree species records", validItems.size());
                for (PlantMonitorSpeciesItemVO it : validItems) {
                    try {
                        // 若无 plantId，则基于名称查找或创建
                        Integer resolvedPlantId = it.getPlantId();
                        if (resolvedPlantId == null || resolvedPlantId <= 0) {
                            String cnName = it.getPlantNameCn();
                            String latName = it.getPlantNameLat();
                            try {
                                cn.iocoder.yudao.module.plant.controller.admin.species.vo.PlantSpeciesRespVO sp = plantSpeciesService
                                        .findOrCreatePlantSpecies(cnName, latName);
                                if (sp != null && sp.getId() != null) {
                                    resolvedPlantId = sp.getId().intValue();
                                    it.setPlantId(resolvedPlantId);
                                    // 同步冗余名，若缺失则回填
                                    if (StrUtil.isBlank(it.getPlantNameCn()))
                                        it.setPlantNameCn(sp.getChineseName());
                                    if (StrUtil.isBlank(it.getPlantNameLat()))
                                        it.setPlantNameLat(sp.getLatinName());
                                }
                            } catch (Exception ex) {
                                log.error("findOrCreatePlantSpecies failed for cn='{}', lat='{}'", cnName, latName, ex);
                                throw ex;
                            }
                        }
                        PlantMonitorSpeciesTreeDO d = new PlantMonitorSpeciesTreeDO();
                        d.setRecordId(recordId);
                        d.setPlantId(resolvedPlantId);
                        d.setPlantNameCn(it.getPlantNameCn());
                        d.setPlantNameLat(it.getPlantNameLat());
                        // 防止 DB 非空约束：count 为空时置 0
                        d.setCount(it.getCount() == null ? 0 : it.getCount());
                        d.setDbh(it.getDbh());
                        d.setHeight(it.getHeight());
                        d.setBranchHeight(it.getBranchHeight());
                        d.setCrownLength(it.getCrownLength());
                        d.setCrownWidth(it.getCrownWidth());
                        d.setPhenology(it.getPhenology());
                        d.setPhotoName(it.getPhotoName());
                        d.setRemark(it.getRemark());

                        log.info("Inserting tree species: recordId={}, plantId={}, plantNameCn={}",
                                recordId, d.getPlantId(), it.getPlantNameCn());
                        int insertResult = speciesTreeMapper.insert(d);
                        log.info("Insert result: {}, generated ID: {}", insertResult, d.getId());
                    } catch (Exception e) {
                        log.error("Failed to insert tree species for recordId={}, plantId={}: {}",
                                recordId, it.getPlantId(), e.getMessage(), e);
                        throw e;
                    }
                }
                break;
            case 2:
                for (PlantMonitorSpeciesItemVO it : validItems) {
                    // 解析/创建 plantId
                    Integer resolvedPlantId = it.getPlantId();
                    if (resolvedPlantId == null || resolvedPlantId <= 0) {
                        String cnName = it.getPlantNameCn();
                        String latName = it.getPlantNameLat();
                        try {
                            cn.iocoder.yudao.module.plant.controller.admin.species.vo.PlantSpeciesRespVO sp = plantSpeciesService
                                    .findOrCreatePlantSpecies(cnName, latName);
                            if (sp != null && sp.getId() != null) {
                                resolvedPlantId = sp.getId().intValue();
                                it.setPlantId(resolvedPlantId);
                                if (StrUtil.isBlank(it.getPlantNameCn()))
                                    it.setPlantNameCn(sp.getChineseName());
                                if (StrUtil.isBlank(it.getPlantNameLat()))
                                    it.setPlantNameLat(sp.getLatinName());
                            }
                        } catch (Exception ex) {
                            log.error("findOrCreatePlantSpecies failed for cn='{}', lat='{}'", cnName, latName, ex);
                            throw ex;
                        }
                    }
                    PlantMonitorSpeciesShrubDO d = new PlantMonitorSpeciesShrubDO();
                    d.setRecordId(recordId);
                    d.setPlantId(resolvedPlantId);
                    d.setPlantNameCn(it.getPlantNameCn());
                    d.setPlantNameLat(it.getPlantNameLat());
                    d.setClusterCount(it.getClusterCount());
                    d.setMaxBaseDiameter(it.getMaxBaseDiameter());
                    d.setAvgBaseDiameter(it.getAvgBaseDiameter());
                    d.setCoverage(it.getCoverage());
                    d.setMaxHeight(it.getMaxHeight());
                    d.setAvgHeight(it.getAvgHeight());
                    d.setPhenology(it.getPhenology());
                    d.setPhotoName(it.getPhotoName());
                    d.setRemark(it.getRemark());
                    speciesShrubMapper.insert(d);
                }
                break;
            case 3:
                log.debug("[processAndInsertSpecies] Processing HERB species, count={}, tenantId={}",
                        validItems.size(), TenantContextHolder.getTenantId());

                for (PlantMonitorSpeciesItemVO it : validItems) {
                    log.debug("[processAndInsertSpecies] Processing herb item: cn={}, lat={}",
                            it.getPlantNameCn(), it.getPlantNameLat());
                    // 解析/创建 plantId
                    Integer resolvedPlantId = it.getPlantId();
                    if (resolvedPlantId == null || resolvedPlantId <= 0) {
                        String cnName = it.getPlantNameCn();
                        String latName = it.getPlantNameLat();
                        try {
                            cn.iocoder.yudao.module.plant.controller.admin.species.vo.PlantSpeciesRespVO sp = plantSpeciesService
                                    .findOrCreatePlantSpecies(cnName, latName);
                            if (sp != null && sp.getId() != null) {
                                resolvedPlantId = sp.getId().intValue();
                                it.setPlantId(resolvedPlantId);
                                if (StrUtil.isBlank(it.getPlantNameCn()))
                                    it.setPlantNameCn(sp.getChineseName());
                                if (StrUtil.isBlank(it.getPlantNameLat()))
                                    it.setPlantNameLat(sp.getLatinName());
                                log.debug("[processAndInsertSpecies] Resolved plantId={} for cn={}, lat={}",
                                        resolvedPlantId, cnName, latName);
                            }
                        } catch (Exception ex) {
                            log.error("findOrCreatePlantSpecies failed for cn='{}', lat='{}'", cnName, latName, ex);
                            throw ex;
                        }
                    }
                    PlantMonitorSpeciesHerbDO d = new PlantMonitorSpeciesHerbDO();
                    d.setRecordId(recordId);
                    d.setPlantId(resolvedPlantId);
                    d.setPlantNameCn(it.getPlantNameCn());
                    d.setPlantNameLat(it.getPlantNameLat());
                    d.setDensity(it.getDensity());
                    d.setCoverage(it.getCoverage());
                    d.setAbundance(it.getAbundance());
                    d.setMaxHeight(it.getMaxHeight());
                    d.setAvgHeight(it.getAvgHeight());
                    d.setPhenology(it.getPhenology());
                    d.setPhotoName(it.getPhotoName());
                    d.setRemark(it.getRemark());

                    log.debug(
                            "[processAndInsertSpecies] About to insert herb record: recordId={}, plantId={}, plantNameCn={}",
                            recordId, resolvedPlantId, it.getPlantNameCn());
                    int insertResult = speciesHerbMapper.insert(d);
                    log.debug("[processAndInsertSpecies] Insert result={}, generated ID={}", insertResult, d.getId());
                }
                break;
            default:
                throw exception(BAD_REQUEST);
        }
     }

     private PlantMonitorRecordDO validateMonitorRecordExists(Long id) {
        PlantMonitorRecordDO record = monitorRecordMapper.selectById(id);
        if (record == null) {
            throw exception(PLANT_MONITOR_RECORD_NOT_EXISTS);
        }
        return record;
    }

    // 补全缺失的方法实现 & 移除重复方法
    @Override
    public PlantMonitorRecordDO getMonitorRecord(Long id) {
        return monitorRecordMapper.selectById(id);
    }

    @Override
    public List<PlantMonitorRecordDO> getMonitorRecordList(PlantMonitorRecordExportReqVO exportReqVO) {
        return monitorRecordMapper.selectList(exportReqVO);
    }

    @Override
    public List<PlantMonitorRecordDO> getMonitorRecordList(Collection<Long> ids) {
        return monitorRecordMapper.selectList(new LambdaQueryWrapperX<PlantMonitorRecordDO>()
                .in(PlantMonitorRecordDO::getId, ids));
    }

    @Override
    public List<PlantMonitorRecordDO> getMonitorRecordListBySiteId(Long siteId) {
        return monitorRecordMapper.selectList(new LambdaQueryWrapperX<PlantMonitorRecordDO>()
                .eq(PlantMonitorRecordDO::getSiteId, siteId));
    }

    @Override
    public List<PlantMonitorRecordDO> getMonitorRecordListByQuadratId(Long quadratId) {
        return monitorRecordMapper.selectList(new LambdaQueryWrapperX<PlantMonitorRecordDO>()
                .eq(PlantMonitorRecordDO::getQuadratId, quadratId));
    }

    @Override
    public List<PlantMonitorRecordDO> getMonitorRecordListByType(Integer type) {
        return monitorRecordMapper.selectList(new LambdaQueryWrapperX<PlantMonitorRecordDO>()
                .eq(PlantMonitorRecordDO::getType, type));
    }

    // 任务相关查询已移除（方案B）

    @Override
    public List<PlantMonitorRecordTreeVO> getMonitorRecordTree(Integer type) {
        // 返回树形结构数据，暂时返回空列表
        return new ArrayList<>();
    }

    @Override
    public Class<?> generateBatchImportTemplate(Integer type) {
        switch (type) {
            case 1:
                return PlantMonitorRecordTreeImportVO.class;
            case 2:
                return PlantMonitorRecordShrubImportVO.class;
            case 3:
                return PlantMonitorRecordHerbImportVO.class;
            default:
                return PlantMonitorRecordImportVO.class;
        }
    }

    @Override
    public PlantMonitorRecordImportStatsVO batchImportMonitorRecords(List<PlantMonitorRecordImportVO> importList) {
        if (importList == null || importList.isEmpty()) {
            return new PlantMonitorRecordImportStatsVO();
        }
        // 0) 调试：打印每一行解析后的关键字段，便于排查导入问题
        log.info("[import][batch] totalRows={}", importList.size());
        for (int i = 0; i < importList.size(); i++) {
            PlantMonitorRecordImportVO row = importList.get(i);
            if (row instanceof PlantMonitorRecordHerbImportVO) {
                PlantMonitorRecordHerbImportVO herb = (PlantMonitorRecordHerbImportVO) row;
                log.info(
                        "[import][herb][row={}] location='{}', sampleCode='{}', quadratCode='{}', surveyDate={}, surveyPerson='{}', type={}, cn='{}', lat='{}'",
                        i + 1,
                        row.getLocation(),
                        row.getSampleCode(),
                        row.getQuadratCode(),
                        row.getSurveyDate(),
                        row.getSurveyPerson(),
                        row.getType(),
                        herb.getPlantChineseName(),
                        herb.getPlantLatinName());
            } else {
                log.info(
                        "[import][row={}] location='{}', sampleCode='{}', quadratCode='{}', surveyDate={}, surveyPerson='{}', type={}",
                        i + 1,
                        row.getLocation(),
                        row.getSampleCode(),
                        row.getQuadratCode(),
                        row.getSurveyDate(),
                        row.getSurveyPerson(),
                        row.getType());
            }
        }

        int newRecordCount = 0;
        int reusedRecordCount = 0;
        int newSpeciesCount = 0;
        int duplicateSpeciesCount = 0;

        // 1) 校验
        for (int i = 0; i < importList.size(); i++) {
            validateImportData(importList.get(i), i + 1);
        }
        // 2) 分组聚合：地点名称 + 样地编号 + 样方编号 + 样方长×宽 + 调查日期 + 调查人员 + 类型
        java.util.Map<String, java.util.List<PlantMonitorRecordImportVO>> groupMap = new java.util.LinkedHashMap<>();
        for (PlantMonitorRecordImportVO vo : importList) {
            String key = buildAggregationKey(vo);
            groupMap.computeIfAbsent(key, k -> new java.util.ArrayList<>()).add(vo);
        }
        // 3) 遍历每个组，优先复用已存在主记录（幂等 + 追加物种），否则创建新记录
        for (java.util.Map.Entry<String, java.util.List<PlantMonitorRecordImportVO>> entry : groupMap.entrySet()) {
            java.util.List<PlantMonitorRecordImportVO> rows = entry.getValue();
            if (CollUtil.isEmpty(rows))
                continue;
            PlantMonitorRecordImportVO head = rows.get(0);
            try {
                // 查找/创建样地与样方
                Long siteId = findOrCreateSiteBySampleCode(head.getSampleCode(), head);
                Long quadratId = findOrCreateQuadratByCode(head.getQuadratCode(), siteId, head);

                // 先组装当前批次的物种列表
                java.util.List<PlantMonitorSpeciesItemVO> speciesItems = new java.util.ArrayList<>();
                for (PlantMonitorRecordImportVO row : rows) {
                    if (row instanceof PlantMonitorRecordTreeImportVO) {
                        PlantMonitorRecordTreeImportVO vo = (PlantMonitorRecordTreeImportVO) row;
                        PlantMonitorSpeciesItemVO it = new PlantMonitorSpeciesItemVO();
                        it.setPlantNameCn(vo.getPlantChineseName());
                        it.setPlantNameLat(vo.getPlantLatinName());
                        it.setCount(vo.getCount());
                        it.setDbh(vo.getDbh());
                        it.setHeight(vo.getHeight());
                        it.setBranchHeight(vo.getBranchHeight());
                        it.setCrownLength(vo.getCrownLength());
                        it.setCrownWidth(vo.getCrownWidth());
                        it.setPhenology(vo.getPhenology());
                        it.setPhotoName(null);
                        it.setRemark(vo.getSpeciesRemark());
                        speciesItems.add(it);
                    } else if (row instanceof PlantMonitorRecordShrubImportVO) {
                        PlantMonitorRecordShrubImportVO vo = (PlantMonitorRecordShrubImportVO) row;
                        PlantMonitorSpeciesItemVO it = new PlantMonitorSpeciesItemVO();
                        it.setPlantNameCn(vo.getPlantChineseName());
                        it.setPlantNameLat(vo.getPlantLatinName());
                        it.setClusterCount(vo.getClusterCount());
                        it.setMaxBaseDiameter(vo.getMaxBaseDiameter());
                        it.setAvgBaseDiameter(vo.getAvgBaseDiameter());
                        it.setCoverage(vo.getCoverage());
                        it.setMaxHeight(vo.getMaxHeight());
                        it.setAvgHeight(vo.getAvgHeight());
                        it.setPhenology(vo.getPhenology());
                        it.setPhotoName(null);
                        it.setRemark(vo.getSpeciesRemark());
                        speciesItems.add(it);
                    } else if (row instanceof PlantMonitorRecordHerbImportVO) {
                        PlantMonitorRecordHerbImportVO vo = (PlantMonitorRecordHerbImportVO) row;
                        PlantMonitorSpeciesItemVO it = new PlantMonitorSpeciesItemVO();
                        it.setPlantNameCn(vo.getPlantChineseName());
                        it.setPlantNameLat(vo.getPlantLatinName());
                        if (vo.getDensity() != null)
                            it.setDensity(new java.math.BigDecimal(vo.getDensity()));
                        it.setCoverage(vo.getCoverage());
                        if (vo.getAbundance() != null)
                            it.setAbundance(new java.math.BigDecimal(vo.getAbundance()));
                        it.setMaxHeight(vo.getMaxHeight());
                        it.setAvgHeight(vo.getAvgHeight());
                        it.setPhenology(vo.getPhenology());
                        it.setPhotoName(null);
                        it.setRemark(vo.getSpeciesRemark());
                        speciesItems.add(it);
                    }
                }

                // 幂等判断：同一租户下按 (type + siteId + quadratId + monitorTime) 视为同一监测记录
                PlantMonitorRecordDO existed = monitorRecordMapper.selectOne(
                        new LambdaQueryWrapperX<PlantMonitorRecordDO>()
                                .eq(PlantMonitorRecordDO::getType, head.getType())
                                .eq(PlantMonitorRecordDO::getSiteId, siteId)
                                .eq(PlantMonitorRecordDO::getQuadratId, quadratId)
                                .eq(PlantMonitorRecordDO::getMonitorTime, head.getSurveyDate()));
                if (existed != null) {
                    log.info("[import][merge] 发现已存在监测记录, id={}, key={}", existed.getId(), entry.getKey());
                    // 仅向已存在的记录追加新的物种，已存在物种按 plantId/拉丁名/中文名 去重跳过
                    int[] speciesStat = appendSpeciesToExistingRecord(existed, head.getType(), speciesItems);
                    reusedRecordCount++;
                    newSpeciesCount += speciesStat[0];
                    duplicateSpeciesCount += speciesStat[1];
                    continue;
                }

                // 不存在则创建一条新的主记录
                newRecordCount++;
                // 对于新建记录，当前批次的物种全部视为“新增物种”
                newSpeciesCount += speciesItems.size();

                PlantMonitorRecordCreateReqVO createReqVO = new PlantMonitorRecordCreateReqVO();
                createReqVO.setSiteId(siteId);
                createReqVO.setQuadratId(quadratId);
                // 主表基础字段
                createReqVO.setPlaceName(head.getLocation());
                createReqVO.setPlaceCode(head.getSampleCode());
                createReqVO.setQuadratCode(head.getQuadratCode());
                createReqVO.setQuadratSize(head.getQuadratSize());
                createReqVO.setPlotArea(head.getPlotArea());
                createReqVO.setLongitude(head.getLongitude() == null ? null : head.getLongitude().toPlainString());
                createReqVO.setLatitude(head.getLatitude() == null ? null : head.getLatitude().toPlainString());
                createReqVO.setAltitude(head.getAltitude() == null ? null : head.getAltitude().toPlainString());
                createReqVO.setType(head.getType());
                createReqVO.setMonitorTime(head.getSurveyDate());
                createReqVO.setWeather(head.getWeather());
                createReqVO.setMonitorUser(head.getSurveyPerson());
                // 记录备注：取首个非空
                createReqVO.setRemark(firstNonBlank(rows.stream().map(PlantMonitorRecordImportVO::getRemark)));

                createReqVO.setSpeciesData(speciesItems);
                // 创建记录
                createMonitorRecord(createReqVO);
            } catch (Exception e) {
                throw new RuntimeException("导入聚合组失败: " + e.getMessage(), e);
            }
        }
        PlantMonitorRecordImportStatsVO stats = new PlantMonitorRecordImportStatsVO();
        stats.setNewRecordCount(newRecordCount);
        stats.setReusedRecordCount(reusedRecordCount);
        stats.setNewSpeciesCount(newSpeciesCount);
        stats.setDuplicateSpeciesCount(duplicateSpeciesCount);
        return stats;
    }

    // ========== 辅助方法 ==========

    /**
     * 验证导入数据
     */
    private void validateImportData(PlantMonitorRecordImportVO importVO, int rowIndex) {
        if (StrUtil.isBlank(importVO.getLocation())) {
            throw ServiceExceptionUtil.invalidParamException("第" + rowIndex + "行地点名称不能为空");
        }
        if (StrUtil.isBlank(importVO.getSampleCode())) {
            throw ServiceExceptionUtil.invalidParamException("第" + rowIndex + "行样地编号不能为空");
        }
        if (StrUtil.isBlank(importVO.getQuadratCode())) {
            throw ServiceExceptionUtil.invalidParamException("第" + rowIndex + "行样方编号不能为空");
        }
        // 调查日期改为非必填，不再校验
        if (importVO.getType() == null) {
            throw ServiceExceptionUtil.invalidParamException("第" + rowIndex + "行监测类型不能为空");
        }

        // 草本层特有：中文名必填，拉丁名改为非必填
        if (importVO instanceof PlantMonitorRecordHerbImportVO) {
            PlantMonitorRecordHerbImportVO herb = (PlantMonitorRecordHerbImportVO) importVO;
            if (StrUtil.isBlank(herb.getPlantChineseName())) {
                throw ServiceExceptionUtil.invalidParamException("第" + rowIndex + "行中文名不能为空");
            }
            // 拉丁名改为非必填，不再校验
        }
    }

    /**
     * 转换ImportVO为CreateReqVO
     */
    private PlantMonitorRecordCreateReqVO convertImportVOToCreateReqVO(PlantMonitorRecordImportVO importVO) {
        PlantMonitorRecordCreateReqVO createReqVO = new PlantMonitorRecordCreateReqVO();

        // 查找或创建样地
        Long siteId = findOrCreateSiteBySampleCode(importVO.getSampleCode(), importVO);
        createReqVO.setSiteId(siteId);

        // 查找或创建样方
        Long quadratId = findOrCreateQuadratByCode(importVO.getQuadratCode(), siteId, importVO);
        createReqVO.setQuadratId(quadratId);

        // ====== 主表基础信息映射（按“接口约定”使用主表字段） ======
        createReqVO.setPlaceName(importVO.getLocation());
        createReqVO.setPlaceCode(importVO.getSampleCode());
        createReqVO.setQuadratCode(importVO.getQuadratCode());
        createReqVO.setQuadratSize(importVO.getQuadratSize());
        createReqVO.setPlotArea(importVO.getPlotArea());
        createReqVO.setLongitude(importVO.getLongitude() == null ? null : importVO.getLongitude().toPlainString());
        createReqVO.setLatitude(importVO.getLatitude() == null ? null : importVO.getLatitude().toPlainString());
        createReqVO.setAltitude(importVO.getAltitude() == null ? null : importVO.getAltitude().toPlainString());

        // ====== 植物解析（导入一行对应一个物种条目）======
        // 兼容三种类型的导入 VO，优先使用中文/拉丁名解析 plantId（后续可接入 speciesService）
        String plantCn = null;
        String plantLat = null;
        if (importVO instanceof PlantMonitorRecordTreeImportVO) {
            PlantMonitorRecordTreeImportVO vo = (PlantMonitorRecordTreeImportVO) importVO;
            plantCn = vo.getPlantChineseName();
            plantLat = vo.getPlantLatinName();
        } else if (importVO instanceof PlantMonitorRecordShrubImportVO) {
            PlantMonitorRecordShrubImportVO vo = (PlantMonitorRecordShrubImportVO) importVO;
            plantCn = vo.getPlantChineseName();
            plantLat = vo.getPlantLatinName();
        } else if (importVO instanceof PlantMonitorRecordHerbImportVO) {
            PlantMonitorRecordHerbImportVO vo = (PlantMonitorRecordHerbImportVO) importVO;
            plantCn = vo.getPlantChineseName();
            plantLat = vo.getPlantLatinName();
        }
        findOrCreatePlantByName(plantCn, plantLat);

        // ====== 同步 speciesData（用于写入从表）======
        java.util.List<PlantMonitorSpeciesItemVO> speciesItems = new java.util.ArrayList<>();
        if (importVO instanceof PlantMonitorRecordTreeImportVO) {
            PlantMonitorRecordTreeImportVO vo = (PlantMonitorRecordTreeImportVO) importVO;
            PlantMonitorSpeciesItemVO it = new PlantMonitorSpeciesItemVO();
            it.setPlantNameCn(vo.getPlantChineseName());
            it.setPlantNameLat(vo.getPlantLatinName());
            it.setCount(vo.getCount());
            it.setDbh(vo.getDbh());
            it.setHeight(vo.getHeight());
            it.setBranchHeight(vo.getBranchHeight());
            it.setCrownLength(vo.getCrownLength());
            it.setCrownWidth(vo.getCrownWidth());
            it.setPhenology(vo.getPhenology());
            it.setPhotoName(null); // 导入不处理物种照片
            it.setRemark(vo.getSpeciesRemark());
            speciesItems.add(it);
        } else if (importVO instanceof PlantMonitorRecordShrubImportVO) {
            PlantMonitorRecordShrubImportVO vo = (PlantMonitorRecordShrubImportVO) importVO;
            PlantMonitorSpeciesItemVO it = new PlantMonitorSpeciesItemVO();
            it.setPlantNameCn(vo.getPlantChineseName());
            it.setPlantNameLat(vo.getPlantLatinName());
            it.setClusterCount(vo.getClusterCount());
            it.setMaxBaseDiameter(vo.getMaxBaseDiameter());
            it.setAvgBaseDiameter(vo.getAvgBaseDiameter());
            it.setCoverage(vo.getCoverage());
            it.setMaxHeight(vo.getMaxHeight());
            it.setAvgHeight(vo.getAvgHeight());
            it.setPhenology(vo.getPhenology());
            it.setPhotoName(null);
            // 物种备注映射到从表 remark
            it.setRemark(vo.getSpeciesRemark());
            speciesItems.add(it);
        } else if (importVO instanceof PlantMonitorRecordHerbImportVO) {
            PlantMonitorRecordHerbImportVO vo = (PlantMonitorRecordHerbImportVO) importVO;
            PlantMonitorSpeciesItemVO it = new PlantMonitorSpeciesItemVO();
            it.setPlantNameCn(vo.getPlantChineseName());
            it.setPlantNameLat(vo.getPlantLatinName());
            // herb 数值字段按 BigDecimal 存储
            if (vo.getDensity() != null)
                it.setDensity(new java.math.BigDecimal(vo.getDensity()));
            it.setCoverage(vo.getCoverage());
            if (vo.getAbundance() != null)
                it.setAbundance(new java.math.BigDecimal(vo.getAbundance()));
            it.setMaxHeight(vo.getMaxHeight());
            it.setAvgHeight(vo.getAvgHeight());
            it.setPhenology(vo.getPhenology());
            it.setPhotoName(null);
            it.setRemark(vo.getSpeciesRemark());
            speciesItems.add(it);
        }
        createReqVO.setSpeciesData(speciesItems);

        // 设置基本信息
        createReqVO.setType(importVO.getType());
        createReqVO.setMonitorTime(importVO.getSurveyDate());
        createReqVO.setWeather(importVO.getWeather());
        createReqVO.setMonitorUser(importVO.getSurveyPerson());
        createReqVO.setRemark(importVO.getRemark());

        // 构建监测数据JSON（存储在monitorData字段中）
        buildMonitorDataJson(importVO);
        // 注：monitorData字段通过JSON格式存储在数据库中

        return createReqVO;
    }

    /**
     * 构建监测数据JSON (单表模式暂时不需要)
     */
    private String buildMonitorDataJson(PlantMonitorRecordImportVO importVO) {
        // 单表模式下直接返回空字符串，后续可根据需要实现
        return "";
    }

    // ========== 样地、样方、植物查找创建方法 ==========

    /**
     * 根据样地编号查找或创建监测点位 (暂时返回固定值)
     */
    private Long findOrCreateSiteBySampleCode(String sampleCode, PlantMonitorRecordImportVO importVO) {
        PlantMonitorRecordMonitorDataVO md = new PlantMonitorRecordMonitorDataVO();
        md.setPlaceCode(sampleCode);
        md.setPlaceName(importVO.getLocation());
        md.setLongitude(importVO.getLongitude() == null ? null : String.valueOf(importVO.getLongitude()));
        md.setLatitude(importVO.getLatitude() == null ? null : String.valueOf(importVO.getLatitude()));
        md.setAltitude(importVO.getAltitude() == null ? null : String.valueOf(importVO.getAltitude()));
        return ensureSiteExists(md, importVO.getType());
    }

    /**
     * 根据样方编号查找或创建样方 (暂时返回固定值)
     */
    private Long findOrCreateQuadratByCode(String quadratCode, Long siteId, PlantMonitorRecordImportVO importVO) {
        PlantMonitorRecordMonitorDataVO md = new PlantMonitorRecordMonitorDataVO();
        md.setQuadratCode(quadratCode);
        md.setQuadratSize(importVO.getQuadratSize());
        return ensureQuadratExists(md, siteId, importVO.getType());
    }

    /**
     * 根据植物名称查找或创建植物
     */
    private Long findOrCreatePlantByName(String chineseName, String latinName) {
        // 暂时返回固定值，后续实现植物物种服务后替换
        // PlantSpeciesRespVO plantSpecies =
        // plantSpeciesService.findOrCreatePlantSpecies(chineseName, latinName);
        // return plantSpecies.getId();
        return 1L;
    }

    @Override
    public List<?> convertToExportVOByType(List<PlantMonitorRecordDO> records, Integer type) {
        if (CollUtil.isEmpty(records)) {
            return new ArrayList<>();
        }

        switch (type) {
            case 1:
                // 乔木层：按物种行展开
                return records.stream()
                        .map(this::convertToTreeExportVOs)
                        .flatMap(java.util.Collection::stream)
                        .collect(Collectors.toList());
            case 2:
                // 灌木层：按物种行展开
                return records.stream()
                        .map(this::convertToShrubExportVOs)
                        .flatMap(java.util.Collection::stream)
                        .collect(Collectors.toList());
            case 3:
                // 草本层：按“每个物种一行”的方式导出
                return records.stream()
                        .map(this::convertToHerbExportVOs)
                        .flatMap(java.util.Collection::stream)
                        .collect(Collectors.toList());
            default:
                throw new IllegalArgumentException("不支持的监测类型: " + type);
        }
    }

    @Override
    public List<List<String>> buildDynamicExportHead(Integer type, List<String> selectedFields) {
        List<String> fields = normalizeSelectedFields(type, selectedFields);
        List<List<String>> head = new ArrayList<>();
        for (String field : fields) {
            head.add(java.util.Collections.singletonList(resolveExportFieldLabel(type, field)));
        }
        return head;
    }

    @Override
    public List<List<Object>> buildDynamicExportRows(List<PlantMonitorRecordDO> records, Integer type, List<String> selectedFields) {
        List<String> fields = normalizeSelectedFields(type, selectedFields);
        List<List<Object>> rows = new ArrayList<>();
        if (CollUtil.isEmpty(records)) {
            return rows;
        }

        switch (type) {
            case 1:
                for (PlantMonitorRecordDO record : records) {
                    List<PlantMonitorSpeciesTreeDO> species = getTreeSpeciesForExport(record);
                    if (CollUtil.isEmpty(species)) {
                        rows.add(buildDynamicRow(record, null, type, fields));
                        continue;
                    }
                    for (PlantMonitorSpeciesTreeDO item : species) {
                        rows.add(buildDynamicRow(record, item, type, fields));
                    }
                }
                break;
            case 2:
                for (PlantMonitorRecordDO record : records) {
                    List<PlantMonitorSpeciesShrubDO> species = getShrubSpeciesForExport(record);
                    if (CollUtil.isEmpty(species)) {
                        rows.add(buildDynamicRow(record, null, type, fields));
                        continue;
                    }
                    for (PlantMonitorSpeciesShrubDO item : species) {
                        rows.add(buildDynamicRow(record, item, type, fields));
                    }
                }
                break;
            case 3:
                for (PlantMonitorRecordDO record : records) {
                    List<PlantMonitorSpeciesHerbDO> species = getHerbSpeciesForExport(record);
                    if (CollUtil.isEmpty(species)) {
                        rows.add(buildDynamicRow(record, null, type, fields));
                        continue;
                    }
                    for (PlantMonitorSpeciesHerbDO item : species) {
                        rows.add(buildDynamicRow(record, item, type, fields));
                    }
                }
                break;
            default:
                throw new IllegalArgumentException("不支持的监测类型: " + type);
        }
        return rows;
    }

    private List<PlantMonitorSpeciesTreeDO> getTreeSpeciesForExport(PlantMonitorRecordDO record) {
        try {
            return speciesTreeMapper.selectListByRecordId(record.getId());
        } catch (Exception e) {
            log.error("[export-by-sites] 加载乔木层物种明细失败，recordId={}，将退化为仅导出主记录", record == null ? null : record.getId(), e);
            return Collections.emptyList();
        }
    }

    private List<PlantMonitorSpeciesShrubDO> getShrubSpeciesForExport(PlantMonitorRecordDO record) {
        try {
            return speciesShrubMapper.selectListByRecordId(record.getId());
        } catch (Exception e) {
            log.error("[export-by-sites] 加载灌木层物种明细失败，recordId={}，将退化为仅导出主记录", record == null ? null : record.getId(), e);
            return Collections.emptyList();
        }
    }

    private List<PlantMonitorSpeciesHerbDO> getHerbSpeciesForExport(PlantMonitorRecordDO record) {
        try {
            return speciesHerbMapper.selectListByRecordId(record.getId());
        } catch (Exception e) {
            log.error("[export-by-sites] 加载草本层物种明细失败，recordId={}，将退化为仅导出主记录", record == null ? null : record.getId(), e);
            return Collections.emptyList();
        }
    }

    @Override
    public Map<Integer, List<PlantMonitorRecordDO>> groupMonitorRecordsForExport(PlantMonitorRecordExportReqVO exportReqVO) {
        List<PlantMonitorRecordDO> records = getMonitorRecordList(exportReqVO);
        if (CollUtil.isEmpty(records)) {
            return new LinkedHashMap<>();
        }
        return records.stream()
                .filter(record -> record != null && record.getType() != null)
                .collect(Collectors.groupingBy(PlantMonitorRecordDO::getType, LinkedHashMap::new, Collectors.toList()));
    }

    @Override
    public PlantMonitorRecordDetailRespVO getMonitorRecordDetail(Long id) {
        PlantMonitorRecordDO record = getMonitorRecord(id);
        if (record == null) {
            return null;
        }
        // 基础信息转换（已包含 monitorData 的展示解析）
        PlantMonitorRecordDetailRespVO detail = new PlantMonitorRecordDetailRespVO();
        PlantMonitorRecordRespVO base = PlantMonitorRecordConvert.INSTANCE.convertWithMonitorData(record, true);
        // 复制基础字段
        org.springframework.beans.BeanUtils.copyProperties(base, detail);

        // 组装 speciesData（用于前端表单回显）
        List<PlantMonitorSpeciesItemVO> items = new ArrayList<>();
        Integer type = record.getType();
        if (type != null) {
            if (type == 1) {
                List<PlantMonitorSpeciesTreeDO> list = speciesTreeMapper.selectListByRecordId(record.getId());
                for (PlantMonitorSpeciesTreeDO d : list) {
                    PlantMonitorSpeciesItemVO it = new PlantMonitorSpeciesItemVO();
                    it.setId(d.getId());
                    it.setPlantId(d.getPlantId());
                    it.setPlantNameCn(d.getPlantNameCn());
                    it.setPlantNameLat(d.getPlantNameLat());
                    it.setCount(d.getCount());
                    it.setDbh(d.getDbh());
                    it.setHeight(d.getHeight());
                    it.setBranchHeight(d.getBranchHeight());
                    it.setCrownLength(d.getCrownLength());
                    it.setCrownWidth(d.getCrownWidth());
                    it.setPhenology(d.getPhenology());
                    it.setPhotoName(d.getPhotoName());
                    it.setRemark(d.getRemark());
                    items.add(it);
                }
            } else if (type == 2) {
                List<PlantMonitorSpeciesShrubDO> list = speciesShrubMapper.selectListByRecordId(record.getId());
                for (PlantMonitorSpeciesShrubDO d : list) {
                    PlantMonitorSpeciesItemVO it = new PlantMonitorSpeciesItemVO();
                    it.setId(d.getId());
                    it.setPlantId(d.getPlantId());
                    it.setPlantNameCn(d.getPlantNameCn());
                    it.setPlantNameLat(d.getPlantNameLat());
                    it.setClusterCount(d.getClusterCount());
                    it.setMaxBaseDiameter(d.getMaxBaseDiameter());
                    it.setAvgBaseDiameter(d.getAvgBaseDiameter());
                    it.setCoverage(d.getCoverage());
                    it.setMaxHeight(d.getMaxHeight());
                    it.setAvgHeight(d.getAvgHeight());
                    it.setPhenology(d.getPhenology());
                    it.setPhotoName(d.getPhotoName());
                    it.setRemark(d.getRemark());
                    items.add(it);
                }
            } else if (type == 3) {
                List<PlantMonitorSpeciesHerbDO> list = speciesHerbMapper.selectListByRecordId(record.getId());
                for (PlantMonitorSpeciesHerbDO d : list) {
                    PlantMonitorSpeciesItemVO it = new PlantMonitorSpeciesItemVO();
                    it.setId(d.getId());
                    it.setPlantId(d.getPlantId());
                    it.setPlantNameCn(d.getPlantNameCn());
                    it.setPlantNameLat(d.getPlantNameLat());
                    it.setDensity(d.getDensity());
                    it.setCoverage(d.getCoverage());
                    it.setAbundance(d.getAbundance());
                    it.setMaxHeight(d.getMaxHeight());
                    it.setAvgHeight(d.getAvgHeight());
                    it.setPhenology(d.getPhenology());
                    it.setPhotoName(d.getPhotoName());
                    it.setRemark(d.getRemark());
                    items.add(it);
                }
            }
        }
        detail.setSpeciesData(items);
        return detail;
    }

    /**
     * 转换为乔木层导出VO
     */
    private PlantMonitorRecordTreeExportVO convertToTreeExportBaseVO(PlantMonitorRecordDO record) {
        PlantMonitorRecordTreeExportVO vo = new PlantMonitorRecordTreeExportVO();
        // 基础信息 - 优先使用主表字段
        vo.setLocation(record.getPlaceName());
        vo.setSampleCode(record.getPlaceCode());
        vo.setQuadratCode(record.getQuadratCode());
        vo.setQuadratSize(record.getQuadratSize());
        vo.setPlotArea(record.getPlotArea());
        vo.setLongitude(parseBigDecimalSafe(record.getLongitude()));
        vo.setLatitude(parseBigDecimalSafe(record.getLatitude()));
        vo.setAltitude(parseBigDecimalSafe(record.getAltitude()));
        vo.setWeather(record.getWeather());
        vo.setSurveyDate(record.getMonitorTime());
        vo.setSurveyPersonnel(record.getMonitorUser());
        // 记录备注
        vo.setRemark(record.getRemark());
        return vo;
    }

    /**
     * 乔木层导出：按物种行展开
     */
    private java.util.List<PlantMonitorRecordTreeExportVO> convertToTreeExportVOs(PlantMonitorRecordDO record) {
        java.util.List<PlantMonitorRecordTreeExportVO> rows = new java.util.ArrayList<>();
        java.util.List<PlantMonitorSpeciesTreeDO> list = speciesTreeMapper.selectListByRecordId(record.getId());
        if (CollUtil.isEmpty(list)) {
            rows.add(convertToTreeExportBaseVO(record));
            return rows;
        }
        for (PlantMonitorSpeciesTreeDO d : list) {
            PlantMonitorRecordTreeExportVO vo = convertToTreeExportBaseVO(record);
            vo.setPlantChineseName(d.getPlantNameCn());
            vo.setPlantLatinName(d.getPlantNameLat());
            vo.setPlantCount(d.getCount());
            vo.setDbh(d.getDbh());
            vo.setHeight(d.getHeight());
            vo.setBranchHeight(d.getBranchHeight());
            vo.setCrownLength(d.getCrownLength());
            vo.setCrownWidth(d.getCrownWidth());
            vo.setPhenology(d.getPhenology());
            vo.setSpeciesRemark(d.getRemark());
            rows.add(vo);
        }
        return rows;
    }

    /**
     * 转换为灌木层导出VO
     */
    private PlantMonitorRecordShrubExportVO convertToShrubExportBaseVO(PlantMonitorRecordDO record) {
        PlantMonitorRecordShrubExportVO vo = new PlantMonitorRecordShrubExportVO();
        // 基础信息 - 优先使用主表字段
        vo.setLocation(record.getPlaceName());
        vo.setSampleCode(record.getPlaceCode());
        vo.setQuadratCode(record.getQuadratCode());
        vo.setQuadratSize(record.getQuadratSize());
        vo.setPlotArea(record.getPlotArea());
        vo.setLongitude(parseBigDecimalSafe(record.getLongitude()));
        vo.setLatitude(parseBigDecimalSafe(record.getLatitude()));
        vo.setAltitude(parseBigDecimalSafe(record.getAltitude()));
        vo.setWeather(record.getWeather());
        vo.setSurveyDate(record.getMonitorTime());
        vo.setSurveyPersonnel(record.getMonitorUser());
        vo.setRemark(record.getRemark()); // 记录备注
        return vo;
    }

    /**
     * 灌木层导出：按物种行展开
     */
    private java.util.List<PlantMonitorRecordShrubExportVO> convertToShrubExportVOs(PlantMonitorRecordDO record) {
        java.util.List<PlantMonitorRecordShrubExportVO> rows = new java.util.ArrayList<>();
        java.util.List<PlantMonitorSpeciesShrubDO> list = speciesShrubMapper.selectListByRecordId(record.getId());
        if (CollUtil.isEmpty(list)) {
            rows.add(convertToShrubExportBaseVO(record));
            return rows;
        }
        for (PlantMonitorSpeciesShrubDO d : list) {
            PlantMonitorRecordShrubExportVO vo = convertToShrubExportBaseVO(record);
            vo.setPlantChineseName(d.getPlantNameCn());
            vo.setPlantLatinName(d.getPlantNameLat());
            vo.setClusterCount(d.getClusterCount());
            vo.setMaxBaseDiameter(d.getMaxBaseDiameter());
            vo.setAvgBaseDiameter(d.getAvgBaseDiameter());
            vo.setCoverage(d.getCoverage());
            vo.setMaxHeight(d.getMaxHeight());
            vo.setAvgHeight(d.getAvgHeight());
            vo.setPhenology(d.getPhenology());
            vo.setSpeciesRemark(d.getRemark());
            rows.add(vo);
        }
        return rows;
    }

    private PlantMonitorRecordHerbExportVO convertToHerbExportVO(PlantMonitorRecordDO record) {
        PlantMonitorRecordHerbExportVO vo = new PlantMonitorRecordHerbExportVO();
        // 基础信息 - 优先使用主表字段
        vo.setLocation(record.getPlaceName());
        vo.setSampleCode(record.getPlaceCode());
        vo.setQuadratCode(record.getQuadratCode());
        vo.setQuadratSize(record.getQuadratSize());
        vo.setPlotArea(record.getPlotArea());
        vo.setLongitude(parseBigDecimalSafe(record.getLongitude()));
        vo.setLatitude(parseBigDecimalSafe(record.getLatitude()));
        vo.setAltitude(parseBigDecimalSafe(record.getAltitude()));
        vo.setWeather(record.getWeather());
        vo.setSurveyDate(record.getMonitorTime());
        vo.setSurveyPersonnel(record.getMonitorUser());
        // 植物与草本特有指标在展开方法中填充
        vo.setRemark(record.getRemark());
        return vo;
    }

    /**
     * 草本层导出：按物种行展开
     */
    private java.util.List<PlantMonitorRecordHerbExportVO> convertToHerbExportVOs(PlantMonitorRecordDO record) {
        java.util.List<PlantMonitorRecordHerbExportVO> rows = new java.util.ArrayList<>();
        java.util.List<PlantMonitorSpeciesHerbDO> list = speciesHerbMapper.selectListByRecordId(record.getId());
        if (CollUtil.isEmpty(list)) {
            rows.add(convertToHerbExportVO(record));
            return rows;
        }
        for (PlantMonitorSpeciesHerbDO d : list) {
            PlantMonitorRecordHerbExportVO vo = convertToHerbExportVO(record);
            vo.setPlantChineseName(d.getPlantNameCn());
            vo.setPlantLatinName(d.getPlantNameLat());
            vo.setDensity(d.getDensity() == null ? null : d.getDensity().intValue());
            vo.setCoverage(d.getCoverage());
            vo.setAbundance(d.getAbundance() == null ? null : d.getAbundance().intValue());
            vo.setMaxHeight(d.getMaxHeight());
            vo.setAvgHeight(d.getAvgHeight());
            vo.setPhenology(d.getPhenology());
            vo.setSpeciesRemark(d.getRemark());
            rows.add(vo);
        }
        return rows;
    }

    private java.math.BigDecimal parseBigDecimalSafe(String s) {
        if (cn.hutool.core.util.StrUtil.isBlank(s))
            return null;
        try {
            return new java.math.BigDecimal(s.trim());
        } catch (Exception ignore) {
            return null;
        }
    }

    private List<String> normalizeSelectedFields(Integer type, List<String> selectedFields) {
        if (CollUtil.isNotEmpty(selectedFields)) {
            return selectedFields.stream()
                    .filter(StrUtil::isNotBlank)
                    .map(String::trim)
                    .map(this::normalizeExportFieldKey)
                    .distinct()
                    .collect(Collectors.toList());
        }
        List<String> defaults = new ArrayList<>();
        defaults.add("monitorType");
        defaults.add("location");
        defaults.add("sampleCode");
        defaults.add("quadratCode");
        defaults.add("quadratSize");
        defaults.add("plotArea");
        defaults.add("longitude");
        defaults.add("latitude");
        defaults.add("altitude");
        defaults.add("weather");
        defaults.add("surveyDate");
        defaults.add("surveyPersonnel");
        defaults.add("remark");
        defaults.add("plantChineseName");
        defaults.add("plantLatinName");
        if (type != null) {
            if (type == 1) {
                defaults.add("plantCount");
                defaults.add("dbh");
                defaults.add("height");
                defaults.add("branchHeight");
                defaults.add("crownLength");
                defaults.add("crownWidth");
            } else if (type == 2) {
                defaults.add("clusterCount");
                defaults.add("maxBaseDiameter");
                defaults.add("avgBaseDiameter");
                defaults.add("coverage");
                defaults.add("maxHeight");
                defaults.add("avgHeight");
            } else if (type == 3) {
                defaults.add("density");
                defaults.add("coverage");
                defaults.add("abundance");
                defaults.add("maxHeight");
                defaults.add("avgHeight");
            }
        }
        defaults.add("phenology");
        defaults.add("speciesRemark");
        return defaults;
    }

    private String normalizeExportFieldKey(String field) {
        if (StrUtil.isBlank(field)) {
            return field;
        }
        switch (field.trim()) {
            case "placeName":
                return "location";
            case "placeCode":
                return "sampleCode";
            case "sample_code":
                return "sampleCode";
            case "quadrat_code":
                return "quadratCode";
            case "quadrat_size":
                return "quadratSize";
            case "plot_area":
                return "plotArea";
            default:
                return field.trim();
        }
    }

    private String resolveExportFieldLabel(Integer type, String field) {
        String normalizedField = normalizeExportFieldKey(field);
        switch (normalizedField) {
            case "monitorType": return "监测类型";
            case "location": return "地点名称";
            case "sampleCode": return "样地编号";
            case "quadratCode": return "样方编号";
            case "quadratSize": return "样方长×宽";
            case "plotArea": return "样地面积";
            case "longitude": return "经度";
            case "latitude": return "纬度";
            case "altitude": return "海拔";
            case "weather": return "天气";
            case "surveyDate": return "调查日期";
            case "surveyPersonnel": return "调查人员";
            case "remark": return "记录备注";
            case "plantChineseName": return "中文名";
            case "plantLatinName": return "拉丁名";
            case "plantCount": return "株数";
            case "dbh": return "胸径(cm)";
            case "height": return "高度(m)";
            case "branchHeight": return "枝下高(m)";
            case "crownLength": return "冠幅长(cm)";
            case "crownWidth": return "冠幅宽(cm)";
            case "clusterCount": return "株丛数";
            case "maxBaseDiameter": return "最大基径(cm)";
            case "avgBaseDiameter": return "平均基径(cm)";
            case "coverage": return "盖度";
            case "maxHeight": return "最大高度(m)";
            case "avgHeight": return "平均高度(m)";
            case "density": return "密度";
            case "abundance": return "多度";
            case "phenology": return "物候期";
            case "speciesRemark": return "物种备注";
            default:
                if (normalizedField != null && normalizedField.toLowerCase().contains("plotarea")) {
                    return "样地面积";
                }
                return normalizedField;
        }
    }

    private List<Object> buildDynamicRow(PlantMonitorRecordDO record, Object species, Integer type, List<String> fields) {
        List<Object> row = new ArrayList<>();
        for (String field : fields) {
            row.add(resolveExportFieldValue(record, species, type, field));
        }
        return row;
    }

    private Object resolveExportFieldValue(PlantMonitorRecordDO record, Object species, Integer type, String field) {
        switch (field) {
            case "monitorType":
                if (record == null || record.getType() == null) {
                    return null;
                }
                switch (record.getType()) {
                    case 1:
                        return "乔木层";
                    case 2:
                        return "灌木层";
                    case 3:
                        return "草本层";
                    default:
                        return "类型" + record.getType();
                }
            case "location": return record.getPlaceName();
            case "sampleCode": return record.getPlaceCode();
            case "quadratCode": return record.getQuadratCode();
            case "quadratSize": return record.getQuadratSize();
            case "plotArea": return record.getPlotArea();
            case "longitude": return parseBigDecimalSafe(record.getLongitude());
            case "latitude": return parseBigDecimalSafe(record.getLatitude());
            case "altitude": return parseBigDecimalSafe(record.getAltitude());
            case "weather": return record.getWeather();
            case "surveyDate": return record.getMonitorTime();
            case "surveyPersonnel": return record.getMonitorUser();
            case "remark": return record.getRemark();
            case "plantChineseName":
                if (type == 1 && species instanceof PlantMonitorSpeciesTreeDO) return ((PlantMonitorSpeciesTreeDO) species).getPlantNameCn();
                if (type == 2 && species instanceof PlantMonitorSpeciesShrubDO) return ((PlantMonitorSpeciesShrubDO) species).getPlantNameCn();
                if (type == 3 && species instanceof PlantMonitorSpeciesHerbDO) return ((PlantMonitorSpeciesHerbDO) species).getPlantNameCn();
                return null;
            case "plantLatinName":
                if (type == 1 && species instanceof PlantMonitorSpeciesTreeDO) return ((PlantMonitorSpeciesTreeDO) species).getPlantNameLat();
                if (type == 2 && species instanceof PlantMonitorSpeciesShrubDO) return ((PlantMonitorSpeciesShrubDO) species).getPlantNameLat();
                if (type == 3 && species instanceof PlantMonitorSpeciesHerbDO) return ((PlantMonitorSpeciesHerbDO) species).getPlantNameLat();
                return null;
            case "plantCount": return species instanceof PlantMonitorSpeciesTreeDO ? ((PlantMonitorSpeciesTreeDO) species).getCount() : null;
            case "dbh": return species instanceof PlantMonitorSpeciesTreeDO ? ((PlantMonitorSpeciesTreeDO) species).getDbh() : null;
            case "height": return species instanceof PlantMonitorSpeciesTreeDO ? ((PlantMonitorSpeciesTreeDO) species).getHeight() : null;
            case "branchHeight": return species instanceof PlantMonitorSpeciesTreeDO ? ((PlantMonitorSpeciesTreeDO) species).getBranchHeight() : null;
            case "crownLength": return species instanceof PlantMonitorSpeciesTreeDO ? ((PlantMonitorSpeciesTreeDO) species).getCrownLength() : null;
            case "crownWidth": return species instanceof PlantMonitorSpeciesTreeDO ? ((PlantMonitorSpeciesTreeDO) species).getCrownWidth() : null;
            case "clusterCount": return species instanceof PlantMonitorSpeciesShrubDO ? ((PlantMonitorSpeciesShrubDO) species).getClusterCount() : null;
            case "maxBaseDiameter": return species instanceof PlantMonitorSpeciesShrubDO ? ((PlantMonitorSpeciesShrubDO) species).getMaxBaseDiameter() : null;
            case "avgBaseDiameter": return species instanceof PlantMonitorSpeciesShrubDO ? ((PlantMonitorSpeciesShrubDO) species).getAvgBaseDiameter() : null;
            case "coverage":
                if (species instanceof PlantMonitorSpeciesShrubDO) return ((PlantMonitorSpeciesShrubDO) species).getCoverage();
                if (species instanceof PlantMonitorSpeciesHerbDO) return ((PlantMonitorSpeciesHerbDO) species).getCoverage();
                return null;
            case "maxHeight":
                if (species instanceof PlantMonitorSpeciesShrubDO) return ((PlantMonitorSpeciesShrubDO) species).getMaxHeight();
                if (species instanceof PlantMonitorSpeciesHerbDO) return ((PlantMonitorSpeciesHerbDO) species).getMaxHeight();
                return null;
            case "avgHeight":
                if (species instanceof PlantMonitorSpeciesShrubDO) return ((PlantMonitorSpeciesShrubDO) species).getAvgHeight();
                if (species instanceof PlantMonitorSpeciesHerbDO) return ((PlantMonitorSpeciesHerbDO) species).getAvgHeight();
                return null;
            case "density": return species instanceof PlantMonitorSpeciesHerbDO ? ((PlantMonitorSpeciesHerbDO) species).getDensity() : null;
            case "abundance": return species instanceof PlantMonitorSpeciesHerbDO ? ((PlantMonitorSpeciesHerbDO) species).getAbundance() : null;
            case "phenology":
                if (species instanceof PlantMonitorSpeciesTreeDO) return ((PlantMonitorSpeciesTreeDO) species).getPhenology();
                if (species instanceof PlantMonitorSpeciesShrubDO) return ((PlantMonitorSpeciesShrubDO) species).getPhenology();
                if (species instanceof PlantMonitorSpeciesHerbDO) return ((PlantMonitorSpeciesHerbDO) species).getPhenology();
                return null;
            case "speciesRemark":
                if (species instanceof PlantMonitorSpeciesTreeDO) return ((PlantMonitorSpeciesTreeDO) species).getRemark();
                if (species instanceof PlantMonitorSpeciesShrubDO) return ((PlantMonitorSpeciesShrubDO) species).getRemark();
                if (species instanceof PlantMonitorSpeciesHerbDO) return ((PlantMonitorSpeciesHerbDO) species).getRemark();
                return null;
            default:
                return null;
        }
    }

    // ========== 方案B 辅助：样地/样方仅创建不覆盖 ==========

    /**
     * 确保样地存在：按 sampleCode 查找，不存在则创建；永不覆盖已有数据
     */
    private Long ensureSiteExists(PlantMonitorRecordMonitorDataVO md, Integer type) {
        if (md == null || StrUtil.isBlank(md.getPlaceCode())) {
            throw ServiceExceptionUtil.invalidParamException("样地编号(placeCode)不能为空");
        }
        if (type == null) {
            throw ServiceExceptionUtil.invalidParamException("监测类型(type)不能为空");
        }
        PlantMonitorSiteDO exist = siteService.getSiteByCodeAndType(md.getPlaceCode(), type);
        if (exist != null) {
            return exist.getId();
        }
        PlantMonitorSiteDO existByCode = siteService.getSiteByCode(md.getPlaceCode());
        if (existByCode != null) {
            return existByCode.getId();
        }
        // 构造创建请求，仅创建
        PlantMonitorSiteCreateReqVO req = new PlantMonitorSiteCreateReqVO();
        req.setCode(md.getPlaceCode());
        req.setName(StrUtil.isBlank(md.getPlaceName()) ? md.getPlaceCode() : md.getPlaceName());
        req.setType(type);
        req.setPlaceName(md.getPlaceName()); // 设置地点名称
        req.setPlaceCode(md.getPlaceCode()); // 设置样地编码
        // BaseVO 要求经纬度非空；若缺失则用 0.0 占位，避免创建失败
        Double lon = parseDoubleOrNull(md.getLongitude());
        Double lat = parseDoubleOrNull(md.getLatitude());
        if (lon == null)
            lon = 0.0;
        if (lat == null)
            lat = 0.0;
        req.setLongitude(lon);
        req.setLatitude(lat);
        req.setAltitude(parseDoubleOrNull(md.getAltitude()));
        req.setDescription(null);
        return siteService.createSite(req);
    }

    /**
     * 确保样方存在：按 quadratCode+siteId 查找，不存在则创建；永不覆盖已有数据
     * 
     * @param md     monitorData 包含 quadratCode/quadratSize/坐标
     * @param siteId 已存在的样地ID
     * @param type   监测类型(1树、2灌、3草) - 用于样方类型
     */
    private Long ensureQuadratExists(PlantMonitorRecordMonitorDataVO md, Long siteId, Integer type) {
        if (log.isDebugEnabled()) {
            log.debug("ensureQuadratExists[simple]: siteId={}, quadratCode={}, type={}", siteId,
                    md != null ? md.getQuadratCode() : null, type);
        }

        if (siteId == null || siteId <= 0) {
            log.warn("ensureQuadratExists: siteId invalid, siteId={}", siteId);
            throw ServiceExceptionUtil.invalidParamException("siteId 无效");
        }
        if (md == null || StrUtil.isBlank(md.getQuadratCode())) {
            log.error("ensureQuadratExists: 样方编号不能为空, md={}", md);
            throw ServiceExceptionUtil.invalidParamException("样方编号(quadratCode)不能为空");
        }

        // 先按编码全局唯一性尝试复用已存在样方，避免违反数据库唯一约束(code, tenant, deleted)
        PlantQuadratDO existedByCode = quadratService.getQuadratByCode(md.getQuadratCode());
        if (existedByCode != null) {
            log.info("ensureQuadratExists: 预先复用已存在样方(按编码全局唯一), quadratId={}", existedByCode.getId());
            return existedByCode.getId();
        }

        // 构造创建请求。尺寸允许缺失，使用默认 10×10。
        double[] size = parseQuadratSize(md.getQuadratSize());
        if (size == null) {
            log.warn("ensureQuadratExists: quadratSize 缺失或格式不标准，使用默认 10×10。原值={}", md.getQuadratSize());
            size = new double[] { 10d, 10d, 100d };
        }

        PlantQuadratCreateReqVO req = new PlantQuadratCreateReqVO();
        req.setCode(md.getQuadratCode());
        req.setName(md.getQuadratCode());
        req.setType(type == null ? 1 : type);
        req.setSiteId(siteId);
        req.setLength(size[0]);
        req.setWidth(size[1]);
        req.setArea(size[2]);
        req.setDescription(null);

        log.info("ensureQuadratExists: 尝试创建样方, req={}", req);
        try {
            Long quadratId = quadratService.createQuadrat(req);
            log.info("ensureQuadratExists: 样方创建成功, quadratId={}", quadratId);
            return quadratId;
        } catch (Exception e) {
            // 若因唯一性约束失败，回退为查询并复用
            log.warn("ensureQuadratExists: 创建失败，尝试按编码查询复用. err={}", e.getMessage());
            PlantQuadratDO exist = quadratService.getQuadratByCode(md.getQuadratCode(), siteId);
            if (exist != null) {
                log.info("ensureQuadratExists: 复用已存在样方, quadratId={}", exist.getId());
                return exist.getId();
            }
            log.error("ensureQuadratExists: 创建与复用均失败");
            throw e;
        }
    }

    /**
     * 解析样方尺寸字符串
     * 支持示例："10m×10m", "10×10", "10x10", "10 X 20 米"
     */
    private double[] parseQuadratSize(String raw) {
        if (StrUtil.isBlank(raw)) {
            return null;
        }
        String s = raw.trim();
        // 统一分隔符为 ×，去掉单位与空白
        s = s.replaceAll("[mM米]", "");
        s = s.replace('x', '×').replace('X', '×');
        s = s.replace("*", "×");
        s = s.replaceAll("\\s+", "");
        String[] parts = s.split("×");
        if (parts.length != 2) {
            return null;
        }
        Double l = parseDoubleStrict(parts[0]);
        Double w = parseDoubleStrict(parts[1]);
        if (l == null || w == null || l <= 0 || w <= 0) {
            return null;
        }
        double area = l * w;
        return new double[] { l, w, area };
    }

    private Double parseDoubleOrNull(String s) {
        if (StrUtil.isBlank(s))
            return null;
        try {
            return Double.valueOf(s.trim());
        } catch (Exception e) {
            return null;
        }
    }

    private Double parseDoubleStrict(String s) {
        if (StrUtil.isBlank(s))
            return null;
        try {
            return Double.valueOf(s.trim());
        } catch (Exception e) {
            return null;
        }
    }

    // ========== 导入聚合辅助 ==========
    private String buildAggregationKey(PlantMonitorRecordImportVO vo) {
        String datePart = vo.getSurveyDate() == null ? "" : vo.getSurveyDate().toLocalDate().toString();
        return (vo.getType() == null ? 0 : vo.getType()) + "|" + nz(vo.getLocation()) + "|" + nz(vo.getSampleCode())
                + "|"
                + nz(vo.getQuadratCode()) + "|" + nz(vo.getQuadratSize()) + "|" + datePart + "|"
                + nz(vo.getSurveyPerson());
    }

    private String nz(String s) {
        return s == null ? "" : s.trim();
    }

    private String firstNonBlank(java.util.stream.Stream<String> stream) {
        if (stream == null)
            return null;
        java.util.Optional<String> opt = stream.filter(s -> s != null && !s.trim().isEmpty()).findFirst();
        return opt.orElse(null);
    }

}
