package cn.iocoder.yudao.module.animal.service.statistics;

import cn.iocoder.yudao.module.animal.controller.admin.statistics.vo.AnimalMonthlyTrendRespVO;
import cn.iocoder.yudao.module.animal.controller.admin.statistics.vo.AnimalRecentActivityRespVO;
import cn.iocoder.yudao.module.animal.controller.admin.statistics.vo.AnimalStatisticsOverviewRespVO;

import java.util.List;

/**
 * 动物监测统计 Service 接口
 */
public interface AnimalStatisticsService {

    /**
     * 获取动物监测统计概览
     *
     * @return 统计概览数据
     */
    AnimalStatisticsOverviewRespVO getOverview();

    /**
     * 获取动物月度监测趋势
     *
     * @param months 月份数，默认 12 个月
     * @return 月度趋势数据
     */
    AnimalMonthlyTrendRespVO getMonthlyTrend(Integer months);

    /**
     * 获取最近动物监测活动
     *
     * @param limit 返回数量限制，默认 10 条
     * @return 最近监测活动列表
     */
    List<AnimalRecentActivityRespVO> getRecentActivities(Integer limit);

}
