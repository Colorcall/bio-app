package cn.iocoder.yudao.module.env.service.hydrology;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.env.controller.admin.hydrology.vo.*;
import cn.iocoder.yudao.module.env.convert.hydrology.EnvHydrologyRecordConvert;
import cn.iocoder.yudao.module.env.dal.dataobject.hydrology.EnvHydrologyRecordDO;
import cn.iocoder.yudao.module.env.dal.mysql.hydrology.EnvHydrologyRecordMapper;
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
public class EnvHydrologyRecordServiceImpl implements EnvHydrologyRecordService {

    private static final String STATION_TYPE = "水文监测";

    @Resource
    private EnvHydrologyRecordMapper mapper;

    @Resource
    private EnvironmentalMonitoringStationMapper stationMapper;

    @Override
    public Long create(EnvHydrologyRecordCreateReqVO createReqVO) {
        EnvHydrologyRecordDO bean = EnvHydrologyRecordConvert.INSTANCE.convert(createReqVO);
        bindStation(bean);
        mapper.insert(bean);
        return bean.getId();
    }

    @Override
    public void update(EnvHydrologyRecordUpdateReqVO updateReqVO) {
        EnvHydrologyRecordDO bean = EnvHydrologyRecordConvert.INSTANCE.convert(updateReqVO);
        bindStation(bean);
        mapper.updateById(bean);
    }

    private void bindStation(EnvHydrologyRecordDO bean) {
        if (bean.getStationPkId() != null) {
            EnvironmentalMonitoringStationDO st = stationMapper.selectById(bean.getStationPkId());
            if (st != null) {
                bean.setStationName(normalizeStationName(st.getName()));
            } else {
                bean.setStationName(normalizeStationName(bean.getStationName()));
            }
        } else if (StringUtils.hasText(bean.getStationName())) {
            EnvironmentalMonitoringStationDO st = ensureStation(bean.getStationName());
            if (st != null) {
                bean.setStationPkId(st.getId());
                bean.setStationName(normalizeStationName(st.getName()));
            }
        }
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
    public EnvHydrologyRecordDO get(Long id) {
        return mapper.selectById(id);
    }

    @Override
    public PageResult<EnvHydrologyRecordDO> getPage(EnvHydrologyRecordPageReqVO pageReqVO) {
        return mapper.selectPage(pageReqVO);
    }

    @Override
    public List<EnvHydrologyRecordDO> getListForExport(EnvHydrologyRecordPageReqVO exportReqVO) {
        return mapper.selectList(exportReqVO);
    }

    @Override
    public EnvHydrologyRecordImportRespVO importList(List<EnvHydrologyRecordImportExcelVO> importList, boolean isUpdateSupport) {
        if (importList == null || importList.isEmpty()) {
            return EnvHydrologyRecordImportRespVO.builder()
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
            EnvHydrologyRecordImportExcelVO vo = importList.get(i);
            int rowIndex = i + 2; // 从第二行开始为数据
            try {
                vo.setStationName(normalizeStationName(vo.getStationName()));
                if (vo.getRecordDate() == null) {
                    failures.put(rowIndex, "日期不能为空");
                    continue;
                }

                EnvHydrologyRecordDO existing = mapper.selectOne(
                        new LambdaQueryWrapper<EnvHydrologyRecordDO>()
                                .eq(EnvHydrologyRecordDO::getStationName, vo.getStationName())
                                .eq(EnvHydrologyRecordDO::getRecordDate, vo.getRecordDate())
                );

                if (existing == null) {
                    EnvHydrologyRecordDO bean = EnvHydrologyRecordConvert.INSTANCE.convert(vo);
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
                        EnvHydrologyRecordDO bean = EnvHydrologyRecordConvert.INSTANCE.convert(vo);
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

        return EnvHydrologyRecordImportRespVO.builder()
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

    private EnvironmentalMonitoringStationDO ensureStation(String stationName) {
        if (!StringUtils.hasText(stationName)) return null;
        String normalized = normalizeStationName(stationName);
        EnvironmentalMonitoringStationDO st = stationMapper.selectOne(
                new LambdaQueryWrapper<EnvironmentalMonitoringStationDO>()
                        .eq(EnvironmentalMonitoringStationDO::getName, normalized)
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
