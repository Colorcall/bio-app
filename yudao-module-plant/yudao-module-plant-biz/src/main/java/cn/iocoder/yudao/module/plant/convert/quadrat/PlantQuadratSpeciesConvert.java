package cn.iocoder.yudao.module.plant.convert.quadrat;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.plant.controller.admin.quadrat.vo.*;
import cn.iocoder.yudao.module.plant.dal.dataobject.quadrat.PlantQuadratSpeciesDO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

import java.util.List;

@Mapper(componentModel = "default")
public interface PlantQuadratSpeciesConvert {

    PlantQuadratSpeciesConvert INSTANCE = Mappers.getMapper(PlantQuadratSpeciesConvert.class);

    @Mapping(target = "id", ignore = true)
    PlantQuadratSpeciesDO convert(PlantQuadratSpeciesCreateReqVO bean);

    PlantQuadratSpeciesDO convert(PlantQuadratSpeciesUpdateReqVO bean);

    PlantQuadratSpeciesRespVO convert(PlantQuadratSpeciesDO bean);

    List<PlantQuadratSpeciesRespVO> convertList(List<PlantQuadratSpeciesDO> list);

    PageResult<PlantQuadratSpeciesRespVO> convertPage(PageResult<PlantQuadratSpeciesDO> page);

    List<PlantQuadratSpeciesExcelVO> convertList02(List<PlantQuadratSpeciesDO> list);
}
