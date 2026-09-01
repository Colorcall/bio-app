package cn.iocoder.yudao.module.animal.service.statistics;

import cn.iocoder.yudao.module.animal.controller.admin.statistics.vo.AnimalMonthlyTrendRespVO;
import cn.iocoder.yudao.module.animal.controller.admin.statistics.vo.AnimalRecentActivityRespVO;
import cn.iocoder.yudao.module.animal.controller.admin.statistics.vo.AnimalStatisticsOverviewRespVO;
import cn.iocoder.yudao.module.animal.dal.dataobject.birdmonitor.monitorDO;
import cn.iocoder.yudao.module.animal.dal.dataobject.mammalmonitor.MammalMonitorDO;
import cn.iocoder.yudao.module.animal.dal.mysql.birdmonitor.monitorMapper;
import cn.iocoder.yudao.module.animal.dal.mysql.mammalmonitor.MammalMonitorMapper;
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
 * 动物监测统计 Service 实现类
 */
@Service
@Validated
@Slf4j
public class AnimalStatisticsServiceImpl implements AnimalStatisticsService {

    @Resource
    private MammalMonitorMapper mammalMonitorMapper;

    @Resource
    private monitorMapper birdMonitorMapper;

    @Override
    public AnimalStatisticsOverviewRespVO getOverview() {
        AnimalStatisticsOverviewRespVO resp = new AnimalStatisticsOverviewRespVO();

        // 获取当前月和上月的起止时间
        YearMonth currentMonth = YearMonth.now();
        YearMonth lastMonth = currentMonth.minusMonths(1);

        LocalDateTime currentMonthStart = currentMonth.atDay(1).atStartOfDay();
        LocalDateTime currentMonthEnd = currentMonth.plusMonths(1).atDay(1).atStartOfDay();
        LocalDateTime lastMonthStart = lastMonth.atDay(1).atStartOfDay();
        LocalDateTime lastMonthEnd = currentMonthStart;

        // 获取兽类监测记录数（总计）
        Long mammalCount = mammalMonitorMapper.selectCount();
        resp.setMammalRecordCount(mammalCount != null ? mammalCount : 0L);

        // 获取鸟类监测记录数（总计）
        Long birdCount = birdMonitorMapper.selectCount();
        resp.setBirdRecordCount(birdCount != null ? birdCount : 0L);

        // 计算总记录数
        resp.setTotalRecords(resp.getMammalRecordCount() + resp.getBirdRecordCount());

        // 计算兽类趋势（当前月 vs 上月）
        Long currentMonthMammal = mammalMonitorMapper.selectCount(
                new LambdaQueryWrapper<MammalMonitorDO>()
                        .ge(MammalMonitorDO::getSurveyDate, currentMonthStart)
                        .lt(MammalMonitorDO::getSurveyDate, currentMonthEnd)
        );
        Long lastMonthMammal = mammalMonitorMapper.selectCount(
                new LambdaQueryWrapper<MammalMonitorDO>()
                        .ge(MammalMonitorDO::getSurveyDate, lastMonthStart)
                        .lt(MammalMonitorDO::getSurveyDate, lastMonthEnd)
        );
        resp.setMammalTrend(calculateTrend(currentMonthMammal, lastMonthMammal));

        // 计算鸟类趋势（当前月 vs 上月）
        Long currentMonthBird = birdMonitorMapper.selectCount(
                new LambdaQueryWrapper<monitorDO>()
                        .ge(monitorDO::getEventDate, currentMonthStart.toLocalDate())
                        .lt(monitorDO::getEventDate, currentMonthEnd.toLocalDate())
        );
        Long lastMonthBird = birdMonitorMapper.selectCount(
                new LambdaQueryWrapper<monitorDO>()
                        .ge(monitorDO::getEventDate, lastMonthStart.toLocalDate())
                        .lt(monitorDO::getEventDate, lastMonthEnd.toLocalDate())
        );
        resp.setBirdTrend(calculateTrend(currentMonthBird, lastMonthBird));

        // 计算总记录趋势
        resp.setTotalTrend(calculateTrend(resp.getMammalRecordCount() + resp.getBirdRecordCount(),
                (lastMonthMammal != null ? lastMonthMammal : 0L) + (lastMonthBird != null ? lastMonthBird : 0L)));

        return resp;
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
    public AnimalMonthlyTrendRespVO getMonthlyTrend(Integer months) {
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

        // 查询兽类监测记录（过去 N 个月）
        LocalDateTime startTime = current.minusMonths(months - 1).atDay(1).atStartOfDay();
        List<MammalMonitorDO> mammalRecords = mammalMonitorMapper.selectList(
                new LambdaQueryWrapper<MammalMonitorDO>()
                        .ge(MammalMonitorDO::getSurveyDate, startTime)
                        .orderByAsc(MammalMonitorDO::getSurveyDate)
        );

        // 查询鸟类监测记录（过去 N 个月）
        List<monitorDO> birdRecords = birdMonitorMapper.selectList(
                new LambdaQueryWrapper<monitorDO>()
                        .ge(monitorDO::getEventDate, startTime.toLocalDate())
                        .orderByAsc(monitorDO::getEventDate)
        );

        // 按月份分组统计
        Map<String, Long> mammalCountByMonth = new HashMap<>();
        Map<String, Long> birdCountByMonth = new HashMap<>();
        for (String month : monthList) {
            mammalCountByMonth.put(month, 0L);
            birdCountByMonth.put(month, 0L);
        }

        // 统计兽类记录
        for (MammalMonitorDO record : mammalRecords) {
            if (record.getSurveyDate() != null) {
                String month = record.getSurveyDate().format(formatter);
                if (mammalCountByMonth.containsKey(month)) {
                    mammalCountByMonth.put(month, mammalCountByMonth.get(month) + 1);
                }
            }
        }

        // 统计鸟类记录
        for (monitorDO record : birdRecords) {
            if (record.getEventDate() != null) {
                String month = record.getEventDate().format(formatter);
                if (birdCountByMonth.containsKey(month)) {
                    birdCountByMonth.put(month, birdCountByMonth.get(month) + 1);
                }
            }
        }

        // 构建返回数据
        List<Long> mammalTrends = new ArrayList<>();
        List<Long> birdTrends = new ArrayList<>();
        for (String month : monthList) {
            mammalTrends.add(mammalCountByMonth.get(month));
            birdTrends.add(birdCountByMonth.get(month));
        }

        return AnimalMonthlyTrendRespVO.builder()
                .months(monthList)
                .mammalRecords(mammalTrends)
                .birdRecords(birdTrends)
                .build();
    }

    @Override
    public List<AnimalRecentActivityRespVO> getRecentActivities(Integer limit) {
        if (limit == null || limit <= 0) {
            limit = 10;
        }

        // 查询最近的兽类监测记录
        List<MammalMonitorDO> mammalRecords = mammalMonitorMapper.selectList(
                new LambdaQueryWrapper<MammalMonitorDO>()
                        .orderByDesc(MammalMonitorDO::getSurveyDate)
                        .last("LIMIT " + limit)
        );

        // 查询最近的鸟类监测记录
        List<monitorDO> birdRecords = birdMonitorMapper.selectList(
                new LambdaQueryWrapper<monitorDO>()
                        .orderByDesc(monitorDO::getEventDate)
                        .last("LIMIT " + limit)
        );

        // 合并并排序
        List<AnimalRecentActivityRespVO> activities = new ArrayList<>();

        for (MammalMonitorDO record : mammalRecords) {
            activities.add(AnimalRecentActivityRespVO.builder()
                    .id(record.getId())
                    .siteName(record.getSurveyLocation())
                    .type("mammal")
                    .typeName("兽类")
                    .monitorTime(record.getSurveyDate())
                    .monitorUser(record.getNoteTaker())
                    .build());
        }

        for (monitorDO record : birdRecords) {
            activities.add(AnimalRecentActivityRespVO.builder()
                    .id(record.getId())
                    .siteName(record.getLocationName())
                    .type("bird")
                    .typeName("鸟类")
                    .monitorTime(record.getEventDate() != null ? record.getEventDate().atStartOfDay() : null)
                    .monitorUser(record.getObserver())
                    .build());
        }

        // 按监测时间降序排序
        activities.sort(Comparator.comparing(AnimalRecentActivityRespVO::getMonitorTime, Comparator.nullsLast(Comparator.reverseOrder())));

        // 返回前 limit 条
        return activities.stream().limit(limit).collect(Collectors.toList());
    }

}
