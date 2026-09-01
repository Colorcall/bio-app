package cn.iocoder.yudao.module.sw.convert.hydrology;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.sw.controller.admin.hydrology.vo.*;
import cn.iocoder.yudao.module.sw.dal.dataobject.hydrology.HydrologyRecordDO;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * 水文监测记录 Convert
 */
@Mapper
public interface HydrologyRecordConvert {

    HydrologyRecordConvert INSTANCE = Mappers.getMapper(HydrologyRecordConvert.class);

    HydrologyRecordDO convert(HydrologyRecordCreateReqVO bean);

    HydrologyRecordDO convert(HydrologyRecordUpdateReqVO bean);

    HydrologyRecordRespVO convert(HydrologyRecordDO bean);

    List<HydrologyRecordRespVO> convertList(List<HydrologyRecordDO> list);

    default PageResult<HydrologyRecordRespVO> convertPage(PageResult<HydrologyRecordDO> page) {
        return new PageResult<>(convertList(page.getList()), page.getTotal());
    }

    HydrologyRecordDO convert(HydrologyRecordImportExcelVO bean);

    List<HydrologyRecordDO> convertListFromImport(List<HydrologyRecordImportExcelVO> list);
}
