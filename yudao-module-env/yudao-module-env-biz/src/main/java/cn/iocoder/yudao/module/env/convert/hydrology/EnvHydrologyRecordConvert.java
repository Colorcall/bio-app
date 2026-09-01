package cn.iocoder.yudao.module.env.convert.hydrology;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.env.controller.admin.hydrology.vo.*;
import cn.iocoder.yudao.module.env.dal.dataobject.hydrology.EnvHydrologyRecordDO;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

@Mapper
public interface EnvHydrologyRecordConvert {

    EnvHydrologyRecordConvert INSTANCE = Mappers.getMapper(EnvHydrologyRecordConvert.class);

    EnvHydrologyRecordDO convert(EnvHydrologyRecordCreateReqVO bean);

    EnvHydrologyRecordDO convert(EnvHydrologyRecordUpdateReqVO bean);

    EnvHydrologyRecordRespVO convert(EnvHydrologyRecordDO bean);

    List<EnvHydrologyRecordRespVO> convertList(List<EnvHydrologyRecordDO> list);

    default PageResult<EnvHydrologyRecordRespVO> convertPage(PageResult<EnvHydrologyRecordDO> page) {
        return new PageResult<>(convertList(page.getList()), page.getTotal());
    }

    List<EnvHydrologyRecordExcelVO> convertList02(List<EnvHydrologyRecordDO> list);

    EnvHydrologyRecordDO convert(EnvHydrologyRecordImportExcelVO bean);

    List<EnvHydrologyRecordDO> convertList03(List<EnvHydrologyRecordImportExcelVO> list);
}
