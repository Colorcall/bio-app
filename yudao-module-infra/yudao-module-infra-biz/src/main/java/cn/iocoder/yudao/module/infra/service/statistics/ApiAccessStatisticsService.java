package cn.iocoder.yudao.module.infra.service.statistics;

import cn.iocoder.yudao.module.infra.controller.admin.statistics.vo.ApiAccessSummaryRespVO;

/**
 * API访问统计 Service 接口
 */
public interface ApiAccessStatisticsService {

    /**
     * 获取API访问统计摘要
     *
     * @param days 统计最近天数（默认7天）
     * @return 访问统计摘要
     */
    ApiAccessSummaryRespVO getAccessSummary(Integer days);

}
