package cn.iocoder.yudao.module.bio.service.statistics;

import cn.iocoder.yudao.module.bio.controller.admin.statistics.vo.BioProtectionLevelRespVO;
import cn.iocoder.yudao.module.bio.controller.admin.statistics.vo.BioRecentSpeciesRespVO;
import cn.iocoder.yudao.module.bio.controller.admin.statistics.vo.BioMediaStatisticsOverviewRespVO;
import cn.iocoder.yudao.module.bio.controller.admin.statistics.vo.BioStatisticsOverviewRespVO;

import java.util.List;

/**
 * 生物多样性统计 Service 接口
 */
public interface BioStatisticsService {

    /**
     * 获取物种统计概览
     *
     * @return 统计概览数据
     */
    BioStatisticsOverviewRespVO getOverview();

    /**
     * 获取保护级别分布统计
     *
     * @param speciesType 物种类型（可选，plant/animal/fungi，为空则统计全部）
     * @return 保护级别分布
     */
    BioProtectionLevelRespVO getProtectionLevels(String speciesType);

    /**
     * 获取媒体统计概览
     *
     * @return 媒体统计概览
     */
    BioMediaStatisticsOverviewRespVO getMediaOverview();

    /**
     * 获取最近添加的物种列表
     *
     * @param limit 返回数量限制
     * @return 最近物种列表
     */
    List<BioRecentSpeciesRespVO> getRecentSpecies(Integer limit);

    /**
     * 获取统一仪表盘数据（聚合植物、动物、环境、WebGIS 所有模块）
     *
     * @return 统一仪表盘数据
     */
    BioStatisticsOverviewRespVO getDashboardOverview();

}
