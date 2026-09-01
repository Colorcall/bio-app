package cn.iocoder.yudao.module.bio.convert.species;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.bio.controller.admin.species.vo.*;
import cn.iocoder.yudao.module.bio.dal.dataobject.species.BioFungiDO;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * 真菌信息 Convert
 */
@Mapper
public interface BioFungiConvert {

    BioFungiConvert INSTANCE = Mappers.getMapper(BioFungiConvert.class);

    BioFungiDO convert(BioFungiCreateReqVO bean);

    BioFungiDO convert(BioFungiUpdateReqVO bean);

    BioFungiRespVO convert(BioFungiDO bean);

    List<BioFungiRespVO> convertList(List<BioFungiDO> list);

    PageResult<BioFungiRespVO> convertPage(PageResult<BioFungiDO> page);

    // 导出专用转换方法
    List<BioFungiExportVO> convertExportList(List<BioFungiDO> list);
}
