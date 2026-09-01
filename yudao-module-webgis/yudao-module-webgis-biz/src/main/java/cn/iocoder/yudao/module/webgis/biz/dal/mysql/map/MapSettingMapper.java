package cn.iocoder.yudao.module.webgis.biz.dal.mysql.map;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.webgis.biz.controller.admin.map.vo.MapSettingPageReqVO;
import cn.iocoder.yudao.module.webgis.biz.dal.dataobject.map.MapSettingDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 地图设置 Mapper
 *
 * @author Cascade
 */
@Mapper
public interface MapSettingMapper extends BaseMapperX<MapSettingDO> {

    default PageResult<MapSettingDO> selectPage(MapSettingPageReqVO reqVO) {
        return selectPage(reqVO, new LambdaQueryWrapperX<MapSettingDO>()
                .likeIfPresent(MapSettingDO::getName, reqVO.getName())
                .eqIfPresent(MapSettingDO::getBasemapType, reqVO.getBasemapType())
                .eqIfPresent(MapSettingDO::getEnabled, reqVO.getEnabled())
                .betweenIfPresent(MapSettingDO::getCreateTime, reqVO.getCreateTime())
                .orderByDesc(MapSettingDO::getId));
    }

}
