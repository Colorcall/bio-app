package cn.iocoder.yudao.module.bio.convert.taxonomy;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.bio.controller.admin.taxonomy.vo.genus.BioGenusCreateReqVO;
import cn.iocoder.yudao.module.bio.controller.admin.taxonomy.vo.genus.BioGenusExcelVO;
import cn.iocoder.yudao.module.bio.controller.admin.taxonomy.vo.genus.BioGenusRespVO;
import cn.iocoder.yudao.module.bio.controller.admin.taxonomy.vo.genus.BioGenusUpdateReqVO;
import cn.iocoder.yudao.module.bio.dal.dataobject.taxonomy.BioGenusDO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * 生物属 Convert
 */
@Mapper
public interface BioGenusConvert {

    BioGenusConvert INSTANCE = Mappers.getMapper(BioGenusConvert.class);

    @Mapping(source = "genusName", target = "genusNameChinese")
    @Mapping(source = "latinName", target = "genusNameLatin")
    BioGenusDO convert(BioGenusCreateReqVO bean);

    @Mapping(source = "genusName", target = "genusNameChinese")
    @Mapping(source = "latinName", target = "genusNameLatin")
    BioGenusDO convert(BioGenusUpdateReqVO bean);

    @Mapping(source = "genusNameChinese", target = "genusName")
    @Mapping(source = "genusNameLatin", target = "latinName")
    BioGenusRespVO convert(BioGenusDO bean);

    List<BioGenusRespVO> convertList(List<BioGenusDO> list);

    PageResult<BioGenusRespVO> convertPage(PageResult<BioGenusDO> page);

    @Mapping(source = "genusNameChinese", target = "genusName")
    @Mapping(source = "genusNameLatin", target = "latinName")
    List<BioGenusExcelVO> convertList02(List<BioGenusDO> list);

}
