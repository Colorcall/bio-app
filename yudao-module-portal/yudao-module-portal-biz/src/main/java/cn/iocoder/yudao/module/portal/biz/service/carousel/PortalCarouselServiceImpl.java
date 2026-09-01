package cn.iocoder.yudao.module.portal.biz.service.carousel;

import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.module.portal.biz.controller.admin.carousel.vo.PortalCarouselSaveReqVO;
import cn.iocoder.yudao.module.portal.biz.dal.dataobject.carousel.PortalCarouselDO;
import cn.iocoder.yudao.module.portal.biz.dal.mysql.carousel.PortalCarouselMapper;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.system.enums.ErrorCodeConstants.USER_NOT_EXISTS;

/**
 * 轮播图 Service 实现类
 *
 * @author 曾祥军
 */
@Service
public class PortalCarouselServiceImpl implements PortalCarouselService {

    @Resource
    private PortalCarouselMapper carouselMapper;

    @Override
    public Long createCarousel(PortalCarouselSaveReqVO createReqVO) {
        // 插入
        PortalCarouselDO carousel = BeanUtils.toBean(createReqVO, PortalCarouselDO.class);
        carouselMapper.insert(carousel);
        return carousel.getId();
    }

    @Override
    public void updateCarousel(PortalCarouselSaveReqVO updateReqVO) {
        // 校验存在
        validateCarouselExists(updateReqVO.getId());
        // 更新
        PortalCarouselDO updateObj = BeanUtils.toBean(updateReqVO, PortalCarouselDO.class);
        carouselMapper.updateById(updateObj);
    }

    @Override
    public void deleteCarousel(Long id) {
        // 校验存在
        validateCarouselExists(id);
        // 删除
        carouselMapper.deleteById(id);
    }

    private void validateCarouselExists(Long id) {
        if (carouselMapper.selectById(id) == null) {
            throw exception(USER_NOT_EXISTS);
        }
    }

    @Override
    public PortalCarouselDO getCarousel(Long id) {
        return carouselMapper.selectById(id);
    }

    @Override
    public List<PortalCarouselDO> getCarouselList() {
        return carouselMapper.selectList();
    }

    @Override
    public List<PortalCarouselDO> getCarouselListByType(String type) {
        return carouselMapper.selectListByTypeAndStatus(type, 1);
    }

}
