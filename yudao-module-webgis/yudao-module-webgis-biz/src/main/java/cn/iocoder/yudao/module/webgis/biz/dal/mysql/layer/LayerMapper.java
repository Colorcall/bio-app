package cn.iocoder.yudao.module.webgis.biz.dal.mysql.layer;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.webgis.biz.controller.admin.layer.vo.LayerPageReqVO;
import cn.iocoder.yudao.module.webgis.biz.dal.dataobject.layer.LayerDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 图层 Mapper
 *
 * @author Cascade
 */
@Mapper
public interface LayerMapper extends BaseMapperX<LayerDO> {

    default PageResult<LayerDO> selectPage(LayerPageReqVO reqVO) {
        return selectPage(reqVO, new LambdaQueryWrapperX<LayerDO>()
                .likeIfPresent(LayerDO::getName, reqVO.getName())
                .eqIfPresent(LayerDO::getType, reqVO.getType())
                .eqIfPresent(LayerDO::getVisible, reqVO.getVisible())
                .eqIfPresent(LayerDO::getDatasourceId, reqVO.getDatasourceId())
                .betweenIfPresent(LayerDO::getCreateTime, reqVO.getCreateTime())
                .orderByAsc(LayerDO::getOrder)
                .orderByDesc(LayerDO::getId));
    }

}
