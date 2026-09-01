package cn.iocoder.yudao.module.env.service.statistics;

import cn.iocoder.yudao.module.env.controller.admin.statistics.vo.EnvMonthlyTrendRespVO;
import cn.iocoder.yudao.module.env.controller.admin.statistics.vo.EnvRecentActivityRespVO;
import cn.iocoder.yudao.module.env.controller.admin.statistics.vo.EnvStatisticsOverviewRespVO;

import java.util.List;

/**
 * 环境监测统计 Service 接口
 */
public interface EnvStatisticsService {

    /**
     * 获取环境监测统计概览
     *
     * @return 统计概览数据
     */
    EnvStatisticsOverviewRespVO getOverview();

    /**
     * 获取环境月度监测趋势
     *
     * @param months 月份数，默认 12 个月
     * @return 月度趋势数据
     */
    EnvMonthlyTrendRespVO getMonthlyTrend(Integer months);

    /**
     * 获取最近环境监测活动
     *
     * @param limit 返回数量限制，默认 10 条
     * @return 最近监测活动列表
     */
    List<EnvRecentActivityRespVO> getRecentActivities(Integer limit);

}
