package cn.iocoder.yudao.module.plant.convert.task;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.plant.controller.admin.task.vo.record.*;
import cn.iocoder.yudao.module.plant.dal.dataobject.task.PlantMonitorTaskRecordDO;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * 植物监测任务执行记录 Convert
 */
@Mapper
public interface PlantMonitorTaskRecordConvert {

    PlantMonitorTaskRecordConvert INSTANCE = Mappers.getMapper(PlantMonitorTaskRecordConvert.class);

    PlantMonitorTaskRecordDO convert(PlantMonitorTaskRecordCreateReqVO bean);

    PlantMonitorTaskRecordDO convert(PlantMonitorTaskRecordUpdateReqVO bean);

    PlantMonitorTaskRecordRespVO convert(PlantMonitorTaskRecordDO bean);

    List<PlantMonitorTaskRecordRespVO> convertList(List<PlantMonitorTaskRecordDO> list);

    PageResult<PlantMonitorTaskRecordRespVO> convertPage(PageResult<PlantMonitorTaskRecordDO> page);

    List<PlantMonitorTaskRecordExcelVO> convertList02(List<PlantMonitorTaskRecordDO> list);

}
