package cn.iocoder.yudao.module.bio.convert.species;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.bio.controller.admin.species.vo.BioAnimalsCreateReqVO;
import cn.iocoder.yudao.module.bio.controller.admin.species.vo.BioAnimalsRespVO;
import cn.iocoder.yudao.module.bio.controller.admin.species.vo.BioAnimalsUpdateReqVO;
import cn.iocoder.yudao.module.bio.controller.admin.species.vo.BioAnimalsExportVO;
import cn.iocoder.yudao.module.bio.dal.dataobject.species.BioAnimalsDO;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * 动物信息 Convert
 */
@Mapper
public interface BioAnimalsConvert {

    BioAnimalsConvert INSTANCE = Mappers.getMapper(BioAnimalsConvert.class);

    BioAnimalsDO convert(BioAnimalsCreateReqVO bean);

    BioAnimalsDO convert(BioAnimalsUpdateReqVO bean);

    BioAnimalsRespVO convert(BioAnimalsDO bean);

    List<BioAnimalsRespVO> convertList(List<BioAnimalsDO> list);

    PageResult<BioAnimalsRespVO> convertPage(PageResult<BioAnimalsDO> page);

    // 导出专用转换方法 - 只转换15个需要的字段
    List<BioAnimalsExportVO> convertExportList(List<BioAnimalsDO> list);

}
