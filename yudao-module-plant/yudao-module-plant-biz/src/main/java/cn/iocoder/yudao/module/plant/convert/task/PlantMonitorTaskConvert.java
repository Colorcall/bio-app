package cn.iocoder.yudao.module.plant.convert.task;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.plant.controller.admin.task.vo.task.*;
import cn.iocoder.yudao.module.plant.dal.dataobject.task.PlantMonitorTaskDO;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * 植物监测任务 Convert
 */
@Mapper
public interface PlantMonitorTaskConvert {

    PlantMonitorTaskConvert INSTANCE = Mappers.getMapper(PlantMonitorTaskConvert.class);

    PlantMonitorTaskDO convert(PlantMonitorTaskCreateReqVO bean);

    PlantMonitorTaskDO convert(PlantMonitorTaskUpdateReqVO bean);

    PlantMonitorTaskRespVO convert(PlantMonitorTaskDO bean);

    List<PlantMonitorTaskRespVO> convertList(List<PlantMonitorTaskDO> list);

    PageResult<PlantMonitorTaskRespVO> convertPage(PageResult<PlantMonitorTaskDO> page);

    List<PlantMonitorTaskExcelVO> convertList02(List<PlantMonitorTaskDO> list);

}
