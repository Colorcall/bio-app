package cn.iocoder.yudao.module.shuizhi.convert.waterquality;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.shuizhi.controller.admin.waterquality.vo.*;
import cn.iocoder.yudao.module.shuizhi.dal.dataobject.waterquality.WaterQualityRecordDO;
import cn.iocoder.yudao.module.shuizhi.controller.admin.waterquality.vo.WaterQualityRecordExcelVO;
import cn.iocoder.yudao.module.shuizhi.controller.admin.waterquality.vo.WaterQualityRecordImportExcelVO;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

@Mapper
public interface WaterQualityRecordConvert {

    WaterQualityRecordConvert INSTANCE = Mappers.getMapper(WaterQualityRecordConvert.class);

    WaterQualityRecordDO convert(WaterQualityRecordCreateReqVO bean);

    WaterQualityRecordDO convert(WaterQualityRecordUpdateReqVO bean);

    WaterQualityRecordRespVO convert(WaterQualityRecordDO bean);

    List<WaterQualityRecordRespVO> convertList(List<WaterQualityRecordDO> list);

    default PageResult<WaterQualityRecordRespVO> convertPage(PageResult<WaterQualityRecordDO> page) {
        return new PageResult<>(convertList(page.getList()), page.getTotal());
    }

    List<WaterQualityRecordExcelVO> convertList02(List<WaterQualityRecordDO> list);

    WaterQualityRecordDO convert(WaterQualityRecordImportExcelVO bean);

    List<WaterQualityRecordDO> convertList03(List<WaterQualityRecordImportExcelVO> list);
}
