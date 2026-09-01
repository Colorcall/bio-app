package cn.iocoder.yudao.module.env.convert.meteorology;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.env.controller.admin.meteorology.vo.*;
import cn.iocoder.yudao.module.env.dal.dataobject.meteorology.EnvMeteorologyRecordDO;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

@Mapper
public interface EnvMeteorologyRecordConvert {

    EnvMeteorologyRecordConvert INSTANCE = Mappers.getMapper(EnvMeteorologyRecordConvert.class);

    EnvMeteorologyRecordDO convert(EnvMeteorologyRecordCreateReqVO bean);

    EnvMeteorologyRecordDO convert(EnvMeteorologyRecordUpdateReqVO bean);

    EnvMeteorologyRecordRespVO convert(EnvMeteorologyRecordDO bean);

    List<EnvMeteorologyRecordRespVO> convertList(List<EnvMeteorologyRecordDO> list);

    default PageResult<EnvMeteorologyRecordRespVO> convertPage(PageResult<EnvMeteorologyRecordDO> page) {
        return new PageResult<>(convertList(page.getList()), page.getTotal());
    }

    List<EnvMeteorologyRecordExcelVO> convertList02(List<EnvMeteorologyRecordDO> list);

    EnvMeteorologyRecordDO convert(EnvMeteorologyRecordImportExcelVO bean);

    List<EnvMeteorologyRecordDO> convertList03(List<EnvMeteorologyRecordImportExcelVO> list);
}
