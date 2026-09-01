package cn.iocoder.yudao.module.env.convert.waterquality;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.env.controller.admin.waterquality.vo.*;
import cn.iocoder.yudao.module.env.dal.dataobject.waterquality.EnvWaterQualityRecordDO;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

@Mapper
public interface EnvWaterQualityRecordConvert {

    EnvWaterQualityRecordConvert INSTANCE = Mappers.getMapper(EnvWaterQualityRecordConvert.class);

    EnvWaterQualityRecordDO convert(EnvWaterQualityRecordCreateReqVO bean);

    EnvWaterQualityRecordDO convert(EnvWaterQualityRecordUpdateReqVO bean);

    EnvWaterQualityRecordRespVO convert(EnvWaterQualityRecordDO bean);

    List<EnvWaterQualityRecordRespVO> convertList(List<EnvWaterQualityRecordDO> list);

    default PageResult<EnvWaterQualityRecordRespVO> convertPage(PageResult<EnvWaterQualityRecordDO> page) {
        return new PageResult<>(convertList(page.getList()), page.getTotal());
    }

    List<EnvWaterQualityRecordExcelVO> convertList02(List<EnvWaterQualityRecordDO> list);

    EnvWaterQualityRecordDO convert(EnvWaterQualityRecordImportExcelVO bean);

    List<EnvWaterQualityRecordDO> convertList03(List<EnvWaterQualityRecordImportExcelVO> list);
}
