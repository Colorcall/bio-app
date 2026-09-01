package cn.iocoder.yudao.module.env.service.meteorology;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.env.controller.admin.meteorology.vo.*;
import cn.iocoder.yudao.module.env.convert.meteorology.EnvMeteorologyRecordConvert;
import cn.iocoder.yudao.module.env.dal.dataobject.meteorology.EnvMeteorologyRecordDO;
import cn.iocoder.yudao.module.env.dal.mysql.meteorology.EnvMeteorologyRecordMapper;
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
public class EnvMeteorologyRecordServiceImpl implements EnvMeteorologyRecordService {

    private static final String STATION_TYPE = "气象监测";

    @Resource
    private EnvMeteorologyRecordMapper mapper;

    @Resource
    private EnvironmentalMonitoringStationMapper stationMapper;

    @Override
    public Long create(EnvMeteorologyRecordCreateReqVO createReqVO) {
        EnvMeteorologyRecordDO bean = EnvMeteorologyRecordConvert.INSTANCE.convert(createReqVO);
        bindStation(bean);
        mapper.insert(bean);
        return bean.getId();
    }

    @Override
    public void update(EnvMeteorologyRecordUpdateReqVO updateReqVO) {
        EnvMeteorologyRecordDO bean = EnvMeteorologyRecordConvert.INSTANCE.convert(updateReqVO);
        bindStation(bean);
        mapper.updateById(bean);
    }

    private void bindStation(EnvMeteorologyRecordDO bean) {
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
    public EnvMeteorologyRecordDO get(Long id) {
        return mapper.selectById(id);
    }

    @Override
    public PageResult<EnvMeteorologyRecordDO> getPage(EnvMeteorologyRecordPageReqVO pageReqVO) {
        return mapper.selectPage(pageReqVO);
    }

    @Override
    public List<EnvMeteorologyRecordDO> getListForExport(EnvMeteorologyRecordPageReqVO exportReqVO) {
        return mapper.selectList(exportReqVO);
    }

    @Override
    public EnvMeteorologyRecordImportRespVO importList(List<EnvMeteorologyRecordImportExcelVO> importList, boolean isUpdateSupport) {
        if (importList == null || importList.isEmpty()) {
            return EnvMeteorologyRecordImportRespVO.builder()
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
            EnvMeteorologyRecordImportExcelVO vo = importList.get(i);
            int rowIndex = i + 2; // 从第二行开始为数据
            try {
                vo.setStationName(normalizeStationName(vo.getStationName()));
                if (vo.getRecordDate() == null) {
                    failures.put(rowIndex, "日期不能为空");
                    continue;
                }

                EnvMeteorologyRecordDO existing = mapper.selectOne(
                        new LambdaQueryWrapper<EnvMeteorologyRecordDO>()
                                .eq(EnvMeteorologyRecordDO::getStationName, vo.getStationName())
                                .eq(EnvMeteorologyRecordDO::getRecordDate, vo.getRecordDate())
                );

                if (existing == null) {
                    EnvMeteorologyRecordDO bean = EnvMeteorologyRecordConvert.INSTANCE.convert(vo);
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
                        EnvMeteorologyRecordDO bean = EnvMeteorologyRecordConvert.INSTANCE.convert(vo);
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

        return EnvMeteorologyRecordImportRespVO.builder()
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
