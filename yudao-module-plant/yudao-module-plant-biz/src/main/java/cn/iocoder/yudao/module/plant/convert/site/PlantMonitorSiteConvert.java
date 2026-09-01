package cn.iocoder.yudao.module.plant.convert.site;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.plant.controller.admin.site.vo.*;
import cn.iocoder.yudao.module.plant.dal.dataobject.site.PlantMonitorSiteDO;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * 植物监测点位 Convert
 */
@Mapper
public interface PlantMonitorSiteConvert {

    PlantMonitorSiteConvert INSTANCE = Mappers.getMapper(PlantMonitorSiteConvert.class);

    PlantMonitorSiteDO convert(PlantMonitorSiteCreateReqVO bean);

    PlantMonitorSiteDO convert(PlantMonitorSiteUpdateReqVO bean);

    PlantMonitorSiteRespVO convert(PlantMonitorSiteDO bean);

    List<PlantMonitorSiteRespVO> convertList(List<PlantMonitorSiteDO> list);

    PageResult<PlantMonitorSiteRespVO> convertPage(PageResult<PlantMonitorSiteDO> page);

    List<PlantMonitorSiteExcelVO> convertList02(List<PlantMonitorSiteDO> list);

}
