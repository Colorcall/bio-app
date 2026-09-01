package cn.iocoder.yudao.module.bio.convert.taxonomy;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.bio.controller.admin.taxonomy.vo.BioKingdomCreateReqVO;
import cn.iocoder.yudao.module.bio.controller.admin.taxonomy.vo.BioKingdomRespVO;
import cn.iocoder.yudao.module.bio.controller.admin.taxonomy.vo.BioKingdomUpdateReqVO;
import cn.iocoder.yudao.module.bio.dal.dataobject.taxonomy.BioKingdomDO;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * 生物界 Convert
 */
@Mapper
public interface BioKingdomConvert {

    BioKingdomConvert INSTANCE = Mappers.getMapper(BioKingdomConvert.class);

    BioKingdomDO convert(BioKingdomCreateReqVO bean);

    BioKingdomDO convert(BioKingdomUpdateReqVO bean);

    BioKingdomRespVO convert(BioKingdomDO bean);

    List<BioKingdomRespVO> convertList(List<BioKingdomDO> list);

    PageResult<BioKingdomRespVO> convertPage(PageResult<BioKingdomDO> page);

}
