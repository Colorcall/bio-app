package cn.iocoder.yudao.module.webgis.biz.convert.map;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.webgis.biz.controller.admin.map.vo.MapSettingCreateReqVO;
import cn.iocoder.yudao.module.webgis.biz.controller.admin.map.vo.MapSettingRespVO;
import cn.iocoder.yudao.module.webgis.biz.controller.admin.map.vo.MapSettingUpdateReqVO;
import cn.iocoder.yudao.module.webgis.biz.dal.dataobject.map.MapSettingDO;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

/**
 * 地图设置 Convert
 *
 * @author Cascade
 */
@Mapper
public interface MapSettingConvert {

    MapSettingConvert INSTANCE = Mappers.getMapper(MapSettingConvert.class);

    MapSettingDO convert(MapSettingCreateReqVO bean);

    MapSettingDO convert(MapSettingUpdateReqVO bean);

    MapSettingRespVO convert(MapSettingDO bean);

    PageResult<MapSettingRespVO> convertPage(PageResult<MapSettingDO> page);

}
