package cn.iocoder.yudao.module.plant.convert.quadrat;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.plant.controller.admin.quadrat.vo.*;
import cn.iocoder.yudao.module.plant.controller.admin.quadrat.vo.PlantQuadratExcelVO;
import cn.iocoder.yudao.module.plant.dal.dataobject.quadrat.PlantQuadratDO;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * 植物样方 Convert
 */
@Mapper(componentModel = "default")
public interface PlantQuadratConvert {

    PlantQuadratConvert INSTANCE = Mappers.getMapper(PlantQuadratConvert.class);

    PlantQuadratDO convert(PlantQuadratCreateReqVO bean);

    PlantQuadratDO convert(PlantQuadratUpdateReqVO bean);

    PlantQuadratRespVO convert(PlantQuadratDO bean);

    List<PlantQuadratRespVO> convertList(List<PlantQuadratDO> list);

    PageResult<PlantQuadratRespVO> convertPage(PageResult<PlantQuadratDO> page);

    List<PlantQuadratExcelVO> convertList02(List<PlantQuadratDO> list);

}
