package cn.iocoder.yudao.module.env.convert.station;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.env.controller.admin.station.vo.EnvironmentalMonitoringStationRespVO;
import cn.iocoder.yudao.module.env.controller.admin.station.vo.EnvironmentalMonitoringStationSaveReqVO;
import cn.iocoder.yudao.module.env.dal.dataobject.station.EnvironmentalMonitoringStationDO;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * 环境监测站点 Convert
 *
 * @author 芋道源码
 */
@Mapper
public interface EnvironmentalMonitoringStationConvert {

    EnvironmentalMonitoringStationConvert INSTANCE = Mappers.getMapper(EnvironmentalMonitoringStationConvert.class);

    EnvironmentalMonitoringStationDO convert(EnvironmentalMonitoringStationSaveReqVO bean);

    EnvironmentalMonitoringStationRespVO convert(EnvironmentalMonitoringStationDO bean);

    List<EnvironmentalMonitoringStationRespVO> convertList(List<EnvironmentalMonitoringStationDO> list);

    PageResult<EnvironmentalMonitoringStationRespVO> convertPage(PageResult<EnvironmentalMonitoringStationDO> page);

}
