package cn.iocoder.yudao.module.bio.convert.classification;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.bio.controller.admin.classification.vo.*;
import cn.iocoder.yudao.module.bio.dal.dataobject.classification.BioClassificationDO;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * 生物分类信息 Convert
 */
@Mapper
public interface BioClassificationConvert {

    BioClassificationConvert INSTANCE = Mappers.getMapper(BioClassificationConvert.class);

    BioClassificationDO convert(BioClassificationCreateReqVO bean);

    BioClassificationDO convert(BioClassificationUpdateReqVO bean);

    BioClassificationRespVO convert(BioClassificationDO bean);

    List<BioClassificationRespVO> convertList(List<BioClassificationDO> list);

    PageResult<BioClassificationRespVO> convertPage(PageResult<BioClassificationDO> page);
    
    /**
     * 导入VO转换为DO
     *
     * @param bean 导入VO
     * @return DO
     */
    BioClassificationDO convert(BioClassificationImportVO bean);

    /**
     * 批量导入VO转换为DO列表
     *
     * @param list 导入VO列表
     * @return DO列表
     */
    List<BioClassificationDO> convertImportList(List<BioClassificationImportVO> list);
}
