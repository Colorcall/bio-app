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

    /**
     * 根据 workspace + layerName 组合键精确查找图层（多 workspace 同名图层安全查找）
     */
    default LayerDO selectByWorkspaceAndLayerName(String workspace, String layerName) {
        return selectOne(new LambdaQueryWrapperX<LayerDO>()
                .eq(LayerDO::getWorkspace, workspace)
                .eq(LayerDO::getLayerName, layerName));
    }

    /**
     * 仅通过 layerName 字段查找（workspace 为空时的降级查找）
     */
    default LayerDO selectByLayerName(String layerName) {
        return selectOne(LayerDO::getLayerName, layerName);
    }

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
