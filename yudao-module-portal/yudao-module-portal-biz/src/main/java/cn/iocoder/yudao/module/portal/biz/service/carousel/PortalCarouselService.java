package cn.iocoder.yudao.module.portal.biz.service.carousel;

import cn.iocoder.yudao.module.portal.biz.controller.admin.carousel.vo.PortalCarouselSaveReqVO;
import cn.iocoder.yudao.module.portal.biz.dal.dataobject.carousel.PortalCarouselDO;

import java.util.List;

/**
 * 轮播图 Service 接口
 *
 * @author 曾祥军
 */
public interface PortalCarouselService {

    /**
     * 创建轮播图
     */
    Long createCarousel(PortalCarouselSaveReqVO createReqVO);

    /**
     * 更新轮播图
     */
    void updateCarousel(PortalCarouselSaveReqVO updateReqVO);

    /**
     * 删除轮播图
     */
    void deleteCarousel(Long id);

    /**
     * 获取轮播图
     */
    PortalCarouselDO getCarousel(Long id);

    /**
     * 获取轮播图列表（当前租户）
     */
    List<PortalCarouselDO> getCarouselList();

    /**
     * 获取指定类型的启用轮播图列表（门户端使用）
     */
    List<PortalCarouselDO> getCarouselListByType(String type);

}
