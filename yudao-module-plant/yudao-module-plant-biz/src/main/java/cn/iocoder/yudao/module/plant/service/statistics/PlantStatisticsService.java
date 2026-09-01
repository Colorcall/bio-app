package cn.iocoder.yudao.module.plant.service.statistics;

import cn.iocoder.yudao.module.plant.controller.admin.statistics.vo.PlantMonthlyTrendRespVO;
import cn.iocoder.yudao.module.plant.controller.admin.statistics.vo.PlantRecentActivityRespVO;
import cn.iocoder.yudao.module.plant.controller.admin.statistics.vo.PlantStatisticsOverviewRespVO;

import java.util.List;

/**
 * 植物监测统计 Service 接口
 */
public interface PlantStatisticsService {

    /**
     * 获取监测统计概览
     *
     * @return 统计概览数据
     */
    PlantStatisticsOverviewRespVO getOverview();

    /**
     * 获取月度监测趋势
     *
     * @param months 月份数量（默认12个月）
     * @return 月度趋势数据
     */
    PlantMonthlyTrendRespVO getMonthlyTrend(Integer months);

    /**
     * 获取最近监测活动列表
     *
     * @param limit 返回数量限制
     * @return 最近活动列表
     */
    List<PlantRecentActivityRespVO> getRecentActivities(Integer limit);

}
