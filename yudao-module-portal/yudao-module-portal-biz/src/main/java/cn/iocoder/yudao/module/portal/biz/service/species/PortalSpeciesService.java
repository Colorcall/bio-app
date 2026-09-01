package cn.iocoder.yudao.module.portal.biz.service.species;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.portal.biz.controller.admin.species.vo.PortalSpeciesPageReqVO;
import cn.iocoder.yudao.module.portal.biz.controller.admin.species.vo.PortalSpeciesRespVO;

/**
 * Portal 物种服务接口
 * 
 * 负责从Bio模块获取物种数据并转换为React网站需要的格式
 */
public interface PortalSpeciesService {

    /**
     * 获取物种分页列表
     */
    PageResult<PortalSpeciesRespVO> getSpeciesPage(PortalSpeciesPageReqVO pageVO);

    /**
     * 获取物种详情
     */
    PortalSpeciesRespVO getSpecies(Long id, String type);

    /**
     * 根据分类获取物种列表
     */
    PageResult<PortalSpeciesRespVO> getSpeciesByCategory(String category, PortalSpeciesPageReqVO pageVO);

    /**
     * 获取推荐物种（首页展示）
     */
    PageResult<PortalSpeciesRespVO> getFeaturedSpecies(Integer limit);
}
