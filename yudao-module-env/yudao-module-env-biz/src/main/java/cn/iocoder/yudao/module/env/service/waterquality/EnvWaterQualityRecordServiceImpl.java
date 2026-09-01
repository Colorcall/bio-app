package cn.iocoder.yudao.module.env.service.waterquality;

import cn.iocoder.yudao.framework.common.exception.ErrorCode;
import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.env.controller.admin.waterquality.vo.*;
import cn.iocoder.yudao.module.env.convert.waterquality.EnvWaterQualityRecordConvert;
import cn.iocoder.yudao.module.env.dal.dataobject.waterquality.EnvWaterQualityRecordDO;
import cn.iocoder.yudao.module.env.dal.mysql.waterquality.EnvWaterQualityRecordMapper;
import cn.iocoder.yudao.module.env.dal.dataobject.station.EnvironmentalMonitoringStationDO;
import cn.iocoder.yudao.module.env.dal.mysql.station.EnvironmentalMonitoringStationMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class EnvWaterQualityRecordServiceImpl implements EnvWaterQualityRecordService {

    private static final String STATION_TYPE = "水质监测";

    @Resource
    private EnvWaterQualityRecordMapper mapper;

    @Resource
    private EnvironmentalMonitoringStationMapper stationMapper;

    private static final ErrorCode ERR_STATION_NOT_FOUND =
            new ErrorCode(1_004_000_001, "站点不存在或无权限访问该站点");

    /**
     * 绑定站点：优先使用 stationPkId，找不到则按名称查询。
     * 若提供了 stationPkId 但站点不存在（包含跨租户场景），直接抛出业务异常。
     */
    private void bindStation(EnvWaterQualityRecordDO bean) {
        if (bean.getStationPkId() != null) {
            EnvironmentalMonitoringStationDO st = stationMapper.selectById(bean.getStationPkId());
            if (st == null) {
                throw new ServiceException(ERR_STATION_NOT_FOUND);
            }
            bean.setStationName(normalizeStationName(st.getName()));
        } else if (StringUtils.hasText(bean.getStationName())) {
            String normalized = normalizeStationName(bean.getStationName());
            EnvironmentalMonitoringStationDO st = stationMapper.selectOne(
                    new LambdaQueryWrapper<EnvironmentalMonitoringStationDO>()
                            .eq(EnvironmentalMonitoringStationDO::getName, normalized)
                            .eq(EnvironmentalMonitoringStationDO::getStationType, STATION_TYPE)
                            .last("LIMIT 1")
            );
            if (st != null) {
                bean.setStationPkId(st.getId());
                bean.setStationName(normalizeStationName(st.getName()));
            } else {
                // 站点不存在，自动创建
                EnvironmentalMonitoringStationDO newStation = autoCreateStation(normalized);
                bean.setStationPkId(newStation.getId());
                bean.setStationName(normalized);
            }
        }
    }

    @Override
    public Long create(EnvWaterQualityRecordCreateReqVO createReqVO) {
        EnvWaterQualityRecordDO bean = EnvWaterQualityRecordConvert.INSTANCE.convert(createReqVO);
        bindStation(bean);
        mapper.insert(bean);
        return bean.getId();
    }

    @Override
    public void update(EnvWaterQualityRecordUpdateReqVO updateReqVO) {
        EnvWaterQualityRecordDO bean = EnvWaterQualityRecordConvert.INSTANCE.convert(updateReqVO);
        bindStation(bean);
        mapper.updateById(bean);
    }

    @Override
    public void delete(Long id) {
        mapper.deleteById(id);
    }

    @Override
    public void deleteBatch(List<Long> ids) {
        if (ids == null || ids.isEmpty()) return;
        mapper.deleteBatchIds(ids);
    }

    @Override
    public EnvWaterQualityRecordDO get(Long id) {
        return mapper.selectById(id);
    }

    @Override
    public PageResult<EnvWaterQualityRecordDO> getPage(EnvWaterQualityRecordPageReqVO pageReqVO) {
        return mapper.selectPage(pageReqVO);
    }

    @Override
    public List<EnvWaterQualityRecordDO> getListForExport(EnvWaterQualityRecordPageReqVO exportReqVO) {
        return mapper.selectList(exportReqVO);
    }

    @Override
    public EnvWaterQualityRecordImportRespVO importList(List<EnvWaterQualityRecordImportExcelVO> importList, boolean isUpdateSupport) {
        if (importList == null || importList.isEmpty()) {
            return EnvWaterQualityRecordImportRespVO.builder()
                    .createCount(0)
                    .updateCount(0)
                    .failureRows(new HashMap<>())
                    .createIds(new ArrayList<>())
                    .updateIds(new ArrayList<>())
                    .build();
        }

        int createCount = 0;
        int updateCount = 0;
        Map<Integer, String> failures = new HashMap<>();
        List<Long> createIds = new ArrayList<>();
        List<Long> updateIds = new ArrayList<>();
        List<String> autoCreatedStations = new ArrayList<>();

        for (int i = 0; i < importList.size(); i++) {
            EnvWaterQualityRecordImportExcelVO vo = importList.get(i);
            int rowIndex = i + 2; // Excel 第二行起为数据
            try {
                vo.setStationName(normalizeStationName(vo.getStationName()));
                if (vo.getRecordDate() == null) {
                    failures.put(rowIndex, "日期不能为空");
                    continue;
                }

                EnvWaterQualityRecordDO existing = mapper.selectOne(
                        new LambdaQueryWrapper<EnvWaterQualityRecordDO>()
                                .eq(EnvWaterQualityRecordDO::getStationName, vo.getStationName())
                                .eq(EnvWaterQualityRecordDO::getRecordDate, vo.getRecordDate())
                );

                if (existing == null) {
                    EnvWaterQualityRecordDO bean = EnvWaterQualityRecordConvert.INSTANCE.convert(vo);
                    EnvironmentalMonitoringStationDO st = ensureStationAndTrack(vo.getStationName(), autoCreatedStations);
                    if (st != null) {
                        bean.setStationPkId(st.getId());
                        bean.setStationName(normalizeStationName(st.getName()));
                    }
                    mapper.insert(bean);
                    createIds.add(bean.getId());
                    createCount++;
                } else {
                    if (isUpdateSupport) {
                        EnvWaterQualityRecordDO bean = EnvWaterQualityRecordConvert.INSTANCE.convert(vo);
                        bean.setId(existing.getId());
                        EnvironmentalMonitoringStationDO st = ensureStationAndTrack(vo.getStationName(), autoCreatedStations);
                        if (st != null) {
                            bean.setStationPkId(st.getId());
                            bean.setStationName(normalizeStationName(st.getName()));
                        }
                        mapper.updateById(bean);
                        updateIds.add(existing.getId());
                        updateCount++;
                    } else {
                        failures.put(rowIndex, "记录已存在，且不支持更新");
                    }
                }
            } catch (Exception e) {
                failures.put(rowIndex, "导入失败：" + e.getMessage());
            }
        }

        return EnvWaterQualityRecordImportRespVO.builder()
                .createCount(createCount)
                .updateCount(updateCount)
                .failureRows(failures)
                .createIds(createIds)
                .updateIds(updateIds)
                .autoCreatedStations(autoCreatedStations)
                .build();
    }

    @Override
    public List<String> getDistinctStationNames(String keyword) {
        String k = normalizeStationName(keyword);
        return mapper.selectDistinctStationNames(k);
    }

    /**
     * 自动创建监测站点（当站点不存在时）
     */
    private EnvironmentalMonitoringStationDO autoCreateStation(String stationName) {
        EnvironmentalMonitoringStationDO station = EnvironmentalMonitoringStationDO.builder()
                .name(stationName)
                .stationType(STATION_TYPE)
                .status(0)
                .build();
        stationMapper.insert(station);
        log.info("[autoCreateStation] 自动创建{}站点: name={}, id={}", STATION_TYPE, stationName, station.getId());
        return station;
    }

    /**
     * 确保站点存在，不存在则自动创建（用于导入场景）
     */
    private EnvironmentalMonitoringStationDO ensureStation(String stationName) {
        if (!StringUtils.hasText(stationName)) return null;
        String normalized = normalizeStationName(stationName);
        EnvironmentalMonitoringStationDO st = stationMapper.selectOne(
                new LambdaQueryWrapper<EnvironmentalMonitoringStationDO>()
                        .eq(EnvironmentalMonitoringStationDO::getName, normalized)
                        .eq(EnvironmentalMonitoringStationDO::getStationType, STATION_TYPE)
                        .last("LIMIT 1")
        );
        if (st == null) {
            st = autoCreateStation(normalized);
        }
        return st;
    }

    private EnvironmentalMonitoringStationDO ensureStationAndTrack(String stationName, List<String> autoCreatedStations) {
        if (!StringUtils.hasText(stationName)) return null;
        String normalized = normalizeStationName(stationName);
        EnvironmentalMonitoringStationDO st = stationMapper.selectOne(
                new LambdaQueryWrapper<EnvironmentalMonitoringStationDO>()
                        .eq(EnvironmentalMonitoringStationDO::getName, normalized)
                        .eq(EnvironmentalMonitoringStationDO::getStationType, STATION_TYPE)
                        .last("LIMIT 1")
        );
        if (st == null) {
            try {
                st = autoCreateStation(normalized);
                if (!autoCreatedStations.contains(normalized)) {
                    autoCreatedStations.add(normalized);
                }
            } catch (Exception ignore) {
                EnvironmentalMonitoringStationDO existed = stationMapper.selectOne(
                        new LambdaQueryWrapper<EnvironmentalMonitoringStationDO>()
                                .eq(EnvironmentalMonitoringStationDO::getName, normalized)
                                .eq(EnvironmentalMonitoringStationDO::getStationType, STATION_TYPE)
                                .last("LIMIT 1")
                );
                if (existed != null) {
                    st = existed;
                } else {
                    throw ignore;
                }
            }
        }
        return st;
    }

    private static String normalizeStationName(String s) {
        if (s == null) return null;
        String v = s.replace('\u00A0', ' ').replace('\u2007', ' ').replace('\u2009', ' ').replace('\u3000', ' ');
        v = v.trim();
        if (v.isEmpty()) return v;
        return v.replace("国家自然保护区", "国家保护区");
    }
}
