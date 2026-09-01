package cn.iocoder.yudao.module.env.service.statistics;

import cn.iocoder.yudao.module.env.controller.admin.statistics.vo.EnvMonthlyTrendRespVO;
import cn.iocoder.yudao.module.env.controller.admin.statistics.vo.EnvRecentActivityRespVO;
import cn.iocoder.yudao.module.env.controller.admin.statistics.vo.EnvStatisticsOverviewRespVO;
import cn.iocoder.yudao.module.env.dal.dataobject.hydrology.EnvHydrologyRecordDO;
import cn.iocoder.yudao.module.env.dal.dataobject.meteorology.EnvMeteorologyRecordDO;
import cn.iocoder.yudao.module.env.dal.dataobject.waterquality.EnvWaterQualityRecordDO;
import cn.iocoder.yudao.module.env.dal.mysql.hydrology.EnvHydrologyRecordMapper;
import cn.iocoder.yudao.module.env.dal.mysql.meteorology.EnvMeteorologyRecordMapper;
import cn.iocoder.yudao.module.env.dal.mysql.station.EnvironmentalMonitoringStationMapper;
import cn.iocoder.yudao.module.env.dal.mysql.waterquality.EnvWaterQualityRecordMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 环境监测统计 Service 实现类
 */
@Service
@Validated
@Slf4j
public class EnvStatisticsServiceImpl implements EnvStatisticsService {

    @Resource
    private EnvWaterQualityRecordMapper waterQualityMapper;

    @Resource
    private EnvHydrologyRecordMapper hydrologyMapper;

    @Resource
    private EnvMeteorologyRecordMapper meteorologyMapper;

    @Resource
    private EnvironmentalMonitoringStationMapper stationMapper;

    @Override
    public EnvStatisticsOverviewRespVO getOverview() {
        // 获取当前月和上月的起止时间
        YearMonth currentMonth = YearMonth.now();
        YearMonth lastMonth = currentMonth.minusMonths(1);

        LocalDateTime currentMonthStart = currentMonth.atDay(1).atStartOfDay();
        LocalDateTime currentMonthEnd = currentMonth.plusMonths(1).atDay(1).atStartOfDay();
        LocalDateTime lastMonthStart = lastMonth.atDay(1).atStartOfDay();
        LocalDateTime lastMonthEnd = currentMonthStart;

        // 统计水质监测记录数
        Long waterQualityCount = waterQualityMapper.selectCount();
        Long currentMonthWaterQuality = waterQualityMapper.selectCount(
                new LambdaQueryWrapper<EnvWaterQualityRecordDO>()
                        .ge(EnvWaterQualityRecordDO::getRecordDate, currentMonthStart)
                        .lt(EnvWaterQualityRecordDO::getRecordDate, currentMonthEnd));
        Long lastMonthWaterQuality = waterQualityMapper.selectCount(
                new LambdaQueryWrapper<EnvWaterQualityRecordDO>()
                        .ge(EnvWaterQualityRecordDO::getRecordDate, lastMonthStart)
                        .lt(EnvWaterQualityRecordDO::getRecordDate, lastMonthEnd));

        // 统计水文监测记录数
        Long hydrologyCount = hydrologyMapper.selectCount();
        Long currentMonthHydrology = hydrologyMapper.selectCount(
                new LambdaQueryWrapper<EnvHydrologyRecordDO>()
                        .ge(EnvHydrologyRecordDO::getRecordDate, currentMonthStart)
                        .lt(EnvHydrologyRecordDO::getRecordDate, currentMonthEnd));
        Long lastMonthHydrology = hydrologyMapper.selectCount(
                new LambdaQueryWrapper<EnvHydrologyRecordDO>()
                        .ge(EnvHydrologyRecordDO::getRecordDate, lastMonthStart)
                        .lt(EnvHydrologyRecordDO::getRecordDate, lastMonthEnd));

        // 统计气象监测记录数
        Long meteorologyCount = meteorologyMapper.selectCount();
        Long currentMonthMeteorology = meteorologyMapper.selectCount(
                new LambdaQueryWrapper<EnvMeteorologyRecordDO>()
                        .ge(EnvMeteorologyRecordDO::getRecordDate, currentMonthStart)
                        .lt(EnvMeteorologyRecordDO::getRecordDate, currentMonthEnd));
        Long lastMonthMeteorology = meteorologyMapper.selectCount(
                new LambdaQueryWrapper<EnvMeteorologyRecordDO>()
                        .ge(EnvMeteorologyRecordDO::getRecordDate, lastMonthStart)
                        .lt(EnvMeteorologyRecordDO::getRecordDate, lastMonthEnd));

        // 统计监测站点总数
        Long stationCount = stationMapper.selectCount();

        return EnvStatisticsOverviewRespVO.builder()
                .waterQualityRecordCount(waterQualityCount != null ? waterQualityCount : 0L)
                .hydrologyRecordCount(hydrologyCount != null ? hydrologyCount : 0L)
                .meteorologyRecordCount(meteorologyCount != null ? meteorologyCount : 0L)
                .totalRecords((waterQualityCount != null ? waterQualityCount : 0L) +
                        (hydrologyCount != null ? hydrologyCount : 0L) +
                        (meteorologyCount != null ? meteorologyCount : 0L))
                .stationCount(stationCount != null ? stationCount : 0L)
                .waterQualityTrend(calculateTrend(currentMonthWaterQuality, lastMonthWaterQuality))
                .hydrologyTrend(calculateTrend(currentMonthHydrology, lastMonthHydrology))
                .meteorologyTrend(calculateTrend(currentMonthMeteorology, lastMonthMeteorology))
                .totalTrend(calculateTrend(
                        (currentMonthWaterQuality != null ? currentMonthWaterQuality : 0L) +
                                (currentMonthHydrology != null ? currentMonthHydrology : 0L) +
                                (currentMonthMeteorology != null ? currentMonthMeteorology : 0L),
                        (lastMonthWaterQuality != null ? lastMonthWaterQuality : 0L) +
                                (lastMonthHydrology != null ? lastMonthHydrology : 0L) +
                                (lastMonthMeteorology != null ? lastMonthMeteorology : 0L)))
                .build();
    }

    /**
     * 计算趋势百分比
     * @param current 当前值
     * @param previous 上期值
     * @return 趋势百分比（保留 1 位小数），如果上期为 0 则返回 0.0
     */
    private Double calculateTrend(Long current, Long previous) {
        if (previous == null || previous == 0) {
            return 0.0;
        }
        double trend = ((double)(current - previous) / previous) * 100;
        return Math.round(trend * 10) / 10.0; // 保留 1 位小数
    }

    @Override
    public EnvMonthlyTrendRespVO getMonthlyTrend(Integer months) {
        if (months == null || months <= 0) {
            months = 12;
        }

        // 生成过去 N 个月的月份列表
        List<String> monthList = new ArrayList<>();
        YearMonth current = YearMonth.now();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM");

        for (int i = months - 1; i >= 0; i--) {
            monthList.add(current.minusMonths(i).format(formatter));
        }

        // 查询过去 N 个月的监测记录
        LocalDateTime startTime = current.minusMonths(months - 1).atDay(1).atStartOfDay();

        List<EnvWaterQualityRecordDO> waterQualityRecords = waterQualityMapper.selectList(
                new LambdaQueryWrapper<EnvWaterQualityRecordDO>()
                        .ge(EnvWaterQualityRecordDO::getRecordDate, startTime)
                        .orderByAsc(EnvWaterQualityRecordDO::getRecordDate)
        );

        List<EnvHydrologyRecordDO> hydrologyRecords = hydrologyMapper.selectList(
                new LambdaQueryWrapper<EnvHydrologyRecordDO>()
                        .ge(EnvHydrologyRecordDO::getRecordDate, startTime)
                        .orderByAsc(EnvHydrologyRecordDO::getRecordDate)
        );

        List<EnvMeteorologyRecordDO> meteorologyRecords = meteorologyMapper.selectList(
                new LambdaQueryWrapper<EnvMeteorologyRecordDO>()
                        .ge(EnvMeteorologyRecordDO::getRecordDate, startTime)
                        .orderByAsc(EnvMeteorologyRecordDO::getRecordDate)
        );

        // 按月份分组统计
        Map<String, Long> waterQualityCountByMonth = new HashMap<>();
        Map<String, Long> hydrologyCountByMonth = new HashMap<>();
        Map<String, Long> meteorologyCountByMonth = new HashMap<>();

        for (String month : monthList) {
            waterQualityCountByMonth.put(month, 0L);
            hydrologyCountByMonth.put(month, 0L);
            meteorologyCountByMonth.put(month, 0L);
        }

        // 统计水质记录
        for (EnvWaterQualityRecordDO record : waterQualityRecords) {
            if (record.getRecordDate() != null) {
                String month = record.getRecordDate().format(formatter);
                if (waterQualityCountByMonth.containsKey(month)) {
                    waterQualityCountByMonth.put(month, waterQualityCountByMonth.get(month) + 1);
                }
            }
        }

        // 统计水文记录
        for (EnvHydrologyRecordDO record : hydrologyRecords) {
            if (record.getRecordDate() != null) {
                String month = record.getRecordDate().format(formatter);
                if (hydrologyCountByMonth.containsKey(month)) {
                    hydrologyCountByMonth.put(month, hydrologyCountByMonth.get(month) + 1);
                }
            }
        }

        // 统计气象记录
        for (EnvMeteorologyRecordDO record : meteorologyRecords) {
            if (record.getRecordDate() != null) {
                String month = record.getRecordDate().format(formatter);
                if (meteorologyCountByMonth.containsKey(month)) {
                    meteorologyCountByMonth.put(month, meteorologyCountByMonth.get(month) + 1);
                }
            }
        }

        // 构建返回数据
        List<Long> waterQualityTrends = new ArrayList<>();
        List<Long> hydrologyTrends = new ArrayList<>();
        List<Long> meteorologyTrends = new ArrayList<>();

        for (String month : monthList) {
            waterQualityTrends.add(waterQualityCountByMonth.get(month));
            hydrologyTrends.add(hydrologyCountByMonth.get(month));
            meteorologyTrends.add(meteorologyCountByMonth.get(month));
        }

        return EnvMonthlyTrendRespVO.builder()
                .months(monthList)
                .waterQualityRecords(waterQualityTrends)
                .hydrologyRecords(hydrologyTrends)
                .meteorologyRecords(meteorologyTrends)
                .build();
    }

    @Override
    public List<EnvRecentActivityRespVO> getRecentActivities(Integer limit) {
        if (limit == null || limit <= 0) {
            limit = 10;
        }

        // 查询最近的三类监测记录
        List<EnvWaterQualityRecordDO> waterQualityRecords = waterQualityMapper.selectList(
                new LambdaQueryWrapper<EnvWaterQualityRecordDO>()
                        .orderByDesc(EnvWaterQualityRecordDO::getRecordDate)
                        .last("LIMIT " + limit)
        );

        List<EnvHydrologyRecordDO> hydrologyRecords = hydrologyMapper.selectList(
                new LambdaQueryWrapper<EnvHydrologyRecordDO>()
                        .orderByDesc(EnvHydrologyRecordDO::getRecordDate)
                        .last("LIMIT " + limit)
        );

        List<EnvMeteorologyRecordDO> meteorologyRecords = meteorologyMapper.selectList(
                new LambdaQueryWrapper<EnvMeteorologyRecordDO>()
                        .orderByDesc(EnvMeteorologyRecordDO::getRecordDate)
                        .last("LIMIT " + limit)
        );

        // 合并所有活动
        List<EnvRecentActivityRespVO> activities = new ArrayList<>();

        for (EnvWaterQualityRecordDO record : waterQualityRecords) {
            activities.add(EnvRecentActivityRespVO.builder()
                    .id(record.getId())
                    .siteName(record.getStationName())
                    .type("water_quality")
                    .typeName("水质监测")
                    .monitorTime(record.getRecordDate())
                    .build());
        }

        for (EnvHydrologyRecordDO record : hydrologyRecords) {
            activities.add(EnvRecentActivityRespVO.builder()
                    .id(record.getId())
                    .siteName(record.getStationName())
                    .type("hydrology")
                    .typeName("水文监测")
                    .monitorTime(record.getRecordDate())
                    .build());
        }

        for (EnvMeteorologyRecordDO record : meteorologyRecords) {
            activities.add(EnvRecentActivityRespVO.builder()
                    .id(record.getId())
                    .siteName(record.getStationName())
                    .type("meteorology")
                    .typeName("气象监测")
                    .monitorTime(record.getRecordDate())
                    .build());
        }

        // 按监测时间降序排序并返回前 limit 条
        return activities.stream()
                .sorted(Comparator.comparing(EnvRecentActivityRespVO::getMonitorTime, Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(limit)
                .collect(Collectors.toList());
    }

}
