package cn.iocoder.yudao.module.webgis.biz.convert.layer;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.webgis.biz.controller.admin.layer.vo.LayerCreateReqVO;
import cn.iocoder.yudao.module.webgis.biz.controller.admin.layer.vo.LayerRespVO;
import cn.iocoder.yudao.module.webgis.biz.controller.admin.layer.vo.LayerUpdateReqVO;
import cn.iocoder.yudao.module.webgis.biz.dal.dataobject.layer.LayerDO;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * 图层 Convert
 *
 * @author Cascade
 */
@Mapper
public interface LayerConvert {

    LayerConvert INSTANCE = Mappers.getMapper(LayerConvert.class);

    LayerDO convert(LayerCreateReqVO bean);

    LayerDO convert(LayerUpdateReqVO bean);

    LayerRespVO convert(LayerDO bean);

    List<LayerRespVO> convertList(List<LayerDO> list);

    PageResult<LayerRespVO> convertPage(PageResult<LayerDO> page);

}
