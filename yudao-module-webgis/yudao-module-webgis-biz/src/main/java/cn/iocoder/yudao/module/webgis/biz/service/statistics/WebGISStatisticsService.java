package cn.iocoder.yudao.module.webgis.biz.service.statistics;

import cn.iocoder.yudao.module.webgis.biz.controller.admin.statistics.vo.WebGISStatisticsOverviewRespVO;

/**
 * WebGIS统计 Service 接口
 */
public interface WebGISStatisticsService {

    /**
     * 获取WebGIS统计概览
     *
     * @return 统计概览数据
     */
    WebGISStatisticsOverviewRespVO getOverview();

}
