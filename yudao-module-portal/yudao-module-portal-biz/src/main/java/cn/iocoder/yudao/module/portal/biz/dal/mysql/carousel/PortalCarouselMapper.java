package cn.iocoder.yudao.module.portal.biz.dal.mysql.carousel;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.portal.biz.dal.dataobject.carousel.PortalCarouselDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * 轮播图 Mapper
 *
 * @author 曾祥军
 */
@Mapper
public interface PortalCarouselMapper extends BaseMapperX<PortalCarouselDO> {

    /**
     * 根据类型查询启用的轮播图列表（自动租户过滤）
     */
    default List<PortalCarouselDO> selectListByTypeAndStatus(String type, Integer status) {
        return selectList(new LambdaQueryWrapperX<PortalCarouselDO>()
                .eq(PortalCarouselDO::getType, type)
                .eq(PortalCarouselDO::getStatus, status)
                .orderByDesc(PortalCarouselDO::getSort)
                .orderByDesc(PortalCarouselDO::getId));
    }

}
