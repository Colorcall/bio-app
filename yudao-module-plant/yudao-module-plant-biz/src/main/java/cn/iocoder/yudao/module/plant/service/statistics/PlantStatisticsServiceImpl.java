package cn.iocoder.yudao.module.plant.service.statistics;

import cn.iocoder.yudao.module.plant.controller.admin.statistics.vo.PlantMonthlyTrendRespVO;
import cn.iocoder.yudao.module.plant.controller.admin.statistics.vo.PlantRecentActivityRespVO;
import cn.iocoder.yudao.module.plant.controller.admin.statistics.vo.PlantStatisticsOverviewRespVO;
import cn.iocoder.yudao.module.plant.dal.dataobject.monitor.PlantMonitorRecordDO;
import cn.iocoder.yudao.module.plant.dal.dataobject.quadrat.PlantQuadratDO;
import cn.iocoder.yudao.module.plant.dal.dataobject.site.PlantMonitorSiteDO;
import cn.iocoder.yudao.module.plant.dal.mysql.monitor.PlantMonitorRecordMapper;
import cn.iocoder.yudao.module.plant.dal.mysql.quadrat.PlantQuadratMapper;
import cn.iocoder.yudao.module.plant.dal.mysql.site.PlantMonitorSiteMapper;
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
 * 植物监测统计 Service 实现类
 */
@Service
@Validated
@Slf4j
public class PlantStatisticsServiceImpl implements PlantStatisticsService {

    // 监测类型常量
    private static final int TYPE_TREE = 1;
    private static final int TYPE_SHRUB = 2;
    private static final int TYPE_HERB = 3;

    @Resource
    private PlantMonitorSiteMapper plantMonitorSiteMapper;

    @Resource
    private PlantQuadratMapper plantQuadratMapper;

    @Resource
    private PlantMonitorRecordMapper plantMonitorRecordMapper;

    @Override
    public PlantStatisticsOverviewRespVO getOverview() {
        // 获取当前月和上月的起止时间
        YearMonth currentMonth = YearMonth.now();
        YearMonth lastMonth = currentMonth.minusMonths(1);

        LocalDateTime currentMonthStart = currentMonth.atDay(1).atStartOfDay();
        LocalDateTime currentMonthEnd = currentMonth.plusMonths(1).atDay(1).atStartOfDay();
        LocalDateTime lastMonthStart = lastMonth.atDay(1).atStartOfDay();
        LocalDateTime lastMonthEnd = currentMonthStart;

        // 统计监测点位数量
        Long siteCount = plantMonitorSiteMapper.selectCount(new LambdaQueryWrapper<>());

        // 统计样方数量
        Long quadratCount = plantQuadratMapper.selectCount(new LambdaQueryWrapper<>());

        // 统计各类型监测记录数量（总计）
        Long treeRecordCount = plantMonitorRecordMapper.selectCount(
                new LambdaQueryWrapper<PlantMonitorRecordDO>()
                        .eq(PlantMonitorRecordDO::getType, TYPE_TREE));
        Long shrubRecordCount = plantMonitorRecordMapper.selectCount(
                new LambdaQueryWrapper<PlantMonitorRecordDO>()
                        .eq(PlantMonitorRecordDO::getType, TYPE_SHRUB));
        Long herbRecordCount = plantMonitorRecordMapper.selectCount(
                new LambdaQueryWrapper<PlantMonitorRecordDO>()
                        .eq(PlantMonitorRecordDO::getType, TYPE_HERB));

        // 计算当前月各类型记录数
        Long currentMonthTree = plantMonitorRecordMapper.selectCount(
                new LambdaQueryWrapper<PlantMonitorRecordDO>()
                        .eq(PlantMonitorRecordDO::getType, TYPE_TREE)
                        .ge(PlantMonitorRecordDO::getMonitorTime, currentMonthStart)
                        .lt(PlantMonitorRecordDO::getMonitorTime, currentMonthEnd));
        Long currentMonthShrub = plantMonitorRecordMapper.selectCount(
                new LambdaQueryWrapper<PlantMonitorRecordDO>()
                        .eq(PlantMonitorRecordDO::getType, TYPE_SHRUB)
                        .ge(PlantMonitorRecordDO::getMonitorTime, currentMonthStart)
                        .lt(PlantMonitorRecordDO::getMonitorTime, currentMonthEnd));
        Long currentMonthHerb = plantMonitorRecordMapper.selectCount(
                new LambdaQueryWrapper<PlantMonitorRecordDO>()
                        .eq(PlantMonitorRecordDO::getType, TYPE_HERB)
                        .ge(PlantMonitorRecordDO::getMonitorTime, currentMonthStart)
                        .lt(PlantMonitorRecordDO::getMonitorTime, currentMonthEnd));

        // 计算上月各类型记录数
        Long lastMonthTree = plantMonitorRecordMapper.selectCount(
                new LambdaQueryWrapper<PlantMonitorRecordDO>()
                        .eq(PlantMonitorRecordDO::getType, TYPE_TREE)
                        .ge(PlantMonitorRecordDO::getMonitorTime, lastMonthStart)
                        .lt(PlantMonitorRecordDO::getMonitorTime, lastMonthEnd));
        Long lastMonthShrub = plantMonitorRecordMapper.selectCount(
                new LambdaQueryWrapper<PlantMonitorRecordDO>()
                        .eq(PlantMonitorRecordDO::getType, TYPE_SHRUB)
                        .ge(PlantMonitorRecordDO::getMonitorTime, lastMonthStart)
                        .lt(PlantMonitorRecordDO::getMonitorTime, lastMonthEnd));
        Long lastMonthHerb = plantMonitorRecordMapper.selectCount(
                new LambdaQueryWrapper<PlantMonitorRecordDO>()
                        .eq(PlantMonitorRecordDO::getType, TYPE_HERB)
                        .ge(PlantMonitorRecordDO::getMonitorTime, lastMonthStart)
                        .lt(PlantMonitorRecordDO::getMonitorTime, lastMonthEnd));

        return PlantStatisticsOverviewRespVO.builder()
                .siteCount(siteCount)
                .quadratCount(quadratCount)
                .treeRecordCount(treeRecordCount)
                .shrubRecordCount(shrubRecordCount)
                .herbRecordCount(herbRecordCount)
                .totalRecords(treeRecordCount + shrubRecordCount + herbRecordCount)
                .treeTrend(calculateTrend(currentMonthTree, lastMonthTree))
                .shrubTrend(calculateTrend(currentMonthShrub, lastMonthShrub))
                .herbTrend(calculateTrend(currentMonthHerb, lastMonthHerb))
                .totalTrend(calculateTrend(currentMonthTree + currentMonthShrub + currentMonthHerb,
                        lastMonthTree + lastMonthShrub + lastMonthHerb))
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
    public PlantMonthlyTrendRespVO getMonthlyTrend(Integer months) {
        if (months == null || months <= 0) {
            months = 12;
        }

        // 生成过去N个月的月份列表
        List<String> monthList = new ArrayList<>();
        YearMonth current = YearMonth.now();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM");

        for (int i = months - 1; i >= 0; i--) {
            monthList.add(current.minusMonths(i).format(formatter));
        }

        // 查询所有监测记录（过去N个月）
        LocalDateTime startTime = current.minusMonths(months - 1).atDay(1).atStartOfDay();
        List<PlantMonitorRecordDO> records = plantMonitorRecordMapper.selectList(
                new LambdaQueryWrapper<PlantMonitorRecordDO>()
                        .ge(PlantMonitorRecordDO::getMonitorTime, startTime)
                        .orderByAsc(PlantMonitorRecordDO::getMonitorTime)
        );

        // 按月份和类型分组统计
        Map<String, Map<Integer, Long>> monthTypeCount = new HashMap<>();
        for (String month : monthList) {
            monthTypeCount.put(month, new HashMap<>());
        }

        for (PlantMonitorRecordDO record : records) {
            if (record.getMonitorTime() != null) {
                String month = record.getMonitorTime().format(formatter);
                if (monthTypeCount.containsKey(month)) {
                    Map<Integer, Long> typeCount = monthTypeCount.get(month);
                    Integer type = record.getType();
                    typeCount.merge(type, 1L, Long::sum);
                }
            }
        }

        // 构建返回数据
        List<Long> treeRecords = new ArrayList<>();
        List<Long> shrubRecords = new ArrayList<>();
        List<Long> herbRecords = new ArrayList<>();

        for (String month : monthList) {
            Map<Integer, Long> typeCount = monthTypeCount.get(month);
            treeRecords.add(typeCount.getOrDefault(TYPE_TREE, 0L));
            shrubRecords.add(typeCount.getOrDefault(TYPE_SHRUB, 0L));
            herbRecords.add(typeCount.getOrDefault(TYPE_HERB, 0L));
        }

        return PlantMonthlyTrendRespVO.builder()
                .months(monthList)
                .treeRecords(treeRecords)
                .shrubRecords(shrubRecords)
                .herbRecords(herbRecords)
                .build();
    }

    @Override
    public List<PlantRecentActivityRespVO> getRecentActivities(Integer limit) {
        if (limit == null || limit <= 0) {
            limit = 10;
        }

        // 查询最近的监测记录
        List<PlantMonitorRecordDO> records = plantMonitorRecordMapper.selectList(
                new LambdaQueryWrapper<PlantMonitorRecordDO>()
                        .orderByDesc(PlantMonitorRecordDO::getMonitorTime)
                        .last("LIMIT " + limit)
        );

        // 获取所有相关的站点ID和样方ID
        Set<Long> siteIds = records.stream()
                .map(PlantMonitorRecordDO::getSiteId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Set<Long> quadratIds = records.stream()
                .map(PlantMonitorRecordDO::getQuadratId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        // 批量查询站点和样方信息
        Map<Long, String> siteNameMap = new HashMap<>();
        Map<Long, String> quadratNameMap = new HashMap<>();

        if (!siteIds.isEmpty()) {
            List<PlantMonitorSiteDO> sites = plantMonitorSiteMapper.selectBatchIds(siteIds);
            for (PlantMonitorSiteDO site : sites) {
                siteNameMap.put(site.getId(), site.getName());
            }
        }

        if (!quadratIds.isEmpty()) {
            List<PlantQuadratDO> quadrats = plantQuadratMapper.selectBatchIds(quadratIds);
            for (PlantQuadratDO quadrat : quadrats) {
                quadratNameMap.put(quadrat.getId(), quadrat.getName());
            }
        }

        // 构建返回数据
        return records.stream().map(record -> {
            String typeName;
            String type;
            switch (record.getType()) {
                case TYPE_TREE:
                    type = "tree";
                    typeName = "乔木层";
                    break;
                case TYPE_SHRUB:
                    type = "shrub";
                    typeName = "灌木层";
                    break;
                case TYPE_HERB:
                    type = "herb";
                    typeName = "草本层";
                    break;
                default:
                    type = "unknown";
                    typeName = "未知";
            }

            return PlantRecentActivityRespVO.builder()
                    .id(record.getId())
                    .siteName(record.getPlaceName() != null ? record.getPlaceName() 
                            : siteNameMap.getOrDefault(record.getSiteId(), "未知站点"))
                    .quadratName(quadratNameMap.getOrDefault(record.getQuadratId(), record.getQuadratCode()))
                    .type(type)
                    .typeName(typeName)
                    .monitorTime(record.getMonitorTime())
                    .monitorUser(record.getMonitorUser())
                    .build();
        }).collect(Collectors.toList());
    }

}
