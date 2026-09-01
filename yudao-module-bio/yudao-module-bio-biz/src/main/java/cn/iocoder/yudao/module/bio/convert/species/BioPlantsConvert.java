package cn.iocoder.yudao.module.bio.convert.species;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.bio.controller.admin.species.vo.*;
import cn.iocoder.yudao.module.bio.dal.dataobject.species.BioPlantsDO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * 植物信息 Convert
 */
@Mapper
public interface BioPlantsConvert {

    BioPlantsConvert INSTANCE = Mappers.getMapper(BioPlantsConvert.class);

    BioPlantsDO convert(BioPlantsCreateReqVO bean);

    BioPlantsDO convert(BioPlantsUpdateReqVO bean);

    BioPlantsRespVO convert(BioPlantsDO bean);

    @Mapping(source = "id", target = "plantId")
    @Mapping(source = "createTime", target = "createTime")
    @Mapping(source = "updateTime", target = "updateTime")
    List<BioPlantsRespVO> convertList(List<BioPlantsDO> list);

    // 导出专用转换方法 - 只转换15个需要的字段
    List<BioPlantsExportVO> convertExportList(List<BioPlantsDO> list);

    PageResult<BioPlantsRespVO> convertPage(PageResult<BioPlantsDO> page);

}
