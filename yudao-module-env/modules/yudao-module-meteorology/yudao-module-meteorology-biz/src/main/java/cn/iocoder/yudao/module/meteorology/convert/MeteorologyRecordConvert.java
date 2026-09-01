package cn.iocoder.yudao.module.meteorology.convert;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.meteorology.controller.admin.vo.*;
import cn.iocoder.yudao.module.meteorology.dal.dataobject.MeteorologyRecordDO;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

@Mapper
public interface MeteorologyRecordConvert {

    MeteorologyRecordConvert INSTANCE = Mappers.getMapper(MeteorologyRecordConvert.class);

    MeteorologyRecordDO convert(MeteorologyRecordCreateReqVO bean);

    MeteorologyRecordDO convert(MeteorologyRecordUpdateReqVO bean);

    MeteorologyRecordRespVO convert(MeteorologyRecordDO bean);

    List<MeteorologyRecordRespVO> convertList(List<MeteorologyRecordDO> list);

    default PageResult<MeteorologyRecordRespVO> convertPage(PageResult<MeteorologyRecordDO> page) {
        return new PageResult<>(convertList(page.getList()), page.getTotal());
    }

    MeteorologyRecordDO convert(MeteorologyRecordImportExcelVO bean);

    List<MeteorologyRecordDO> convertListFromImport(List<MeteorologyRecordImportExcelVO> list);
}
