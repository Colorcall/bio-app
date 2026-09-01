package cn.iocoder.yudao.module.plant.dal.mysql.task;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.plant.dal.dataobject.task.PlantMonitorTaskRecordDO;
import cn.iocoder.yudao.module.plant.controller.admin.task.vo.record.PlantMonitorTaskRecordExportReqVO;
import cn.iocoder.yudao.module.plant.controller.admin.task.vo.record.PlantMonitorTaskRecordPageReqVO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * 植物监测任务执行记录 Mapper
 */
@Mapper
public interface PlantMonitorTaskRecordMapper extends BaseMapperX<PlantMonitorTaskRecordDO> {

    default PageResult<PlantMonitorTaskRecordDO> selectPage(PlantMonitorTaskRecordPageReqVO reqVO) {
        return selectPage(reqVO, new LambdaQueryWrapperX<PlantMonitorTaskRecordDO>()
                .eqIfPresent(PlantMonitorTaskRecordDO::getTaskId, reqVO.getTaskId())
                .eqIfPresent(PlantMonitorTaskRecordDO::getStatus, reqVO.getStatus())
                .eqIfPresent(PlantMonitorTaskRecordDO::getExecutorId, reqVO.getExecutorId())
                .betweenIfPresent(PlantMonitorTaskRecordDO::getExecuteTime, reqVO.getExecuteTimeArray())
                .orderByDesc(PlantMonitorTaskRecordDO::getId));
    }

    default List<PlantMonitorTaskRecordDO> selectList(PlantMonitorTaskRecordExportReqVO reqVO) {
        return selectList(new LambdaQueryWrapperX<PlantMonitorTaskRecordDO>()
                .eqIfPresent(PlantMonitorTaskRecordDO::getTaskId, reqVO.getTaskId())
                .eqIfPresent(PlantMonitorTaskRecordDO::getStatus, reqVO.getStatus())
                .eqIfPresent(PlantMonitorTaskRecordDO::getExecutorId, reqVO.getExecutorId())
                .betweenIfPresent(PlantMonitorTaskRecordDO::getExecuteTime, reqVO.getExecuteTimeArray())
                .orderByDesc(PlantMonitorTaskRecordDO::getId));
    }

    default List<PlantMonitorTaskRecordDO> selectListByTaskId(Long taskId) {
        return selectList(new LambdaQueryWrapperX<PlantMonitorTaskRecordDO>()
                .eq(PlantMonitorTaskRecordDO::getTaskId, taskId));
    }
    
    /**
     * 根据任务ID统计记录数
     * 
     * @param taskId 任务ID
     * @return 记录数量
     */
    default Long selectCountByTaskId(Long taskId) {
        return selectCount(new LambdaQueryWrapperX<PlantMonitorTaskRecordDO>()
                .eq(PlantMonitorTaskRecordDO::getTaskId, taskId));
    }
}
