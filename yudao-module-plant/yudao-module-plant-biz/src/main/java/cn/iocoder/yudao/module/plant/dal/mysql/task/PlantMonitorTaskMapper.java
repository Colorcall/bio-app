package cn.iocoder.yudao.module.plant.dal.mysql.task;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.plant.dal.dataobject.task.PlantMonitorTaskDO;
import cn.iocoder.yudao.module.plant.controller.admin.task.vo.task.PlantMonitorTaskExportReqVO;
import cn.iocoder.yudao.module.plant.controller.admin.task.vo.task.PlantMonitorTaskPageReqVO;
import org.apache.ibatis.annotations.Mapper;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 植物监测任务 Mapper
 */
@Mapper
public interface PlantMonitorTaskMapper extends BaseMapperX<PlantMonitorTaskDO> {

    default PageResult<PlantMonitorTaskDO> selectPage(PlantMonitorTaskPageReqVO reqVO) {
        return selectPage(reqVO, new LambdaQueryWrapperX<PlantMonitorTaskDO>()
                .likeIfPresent(PlantMonitorTaskDO::getName, reqVO.getName())
                .eqIfPresent(PlantMonitorTaskDO::getType, reqVO.getType())
                .eqIfPresent(PlantMonitorTaskDO::getSiteId, reqVO.getSiteId())
                .eqIfPresent(PlantMonitorTaskDO::getQuadratId, reqVO.getQuadratId())
                .eqIfPresent(PlantMonitorTaskDO::getStatus, reqVO.getStatus())
                .eqIfPresent(PlantMonitorTaskDO::getResponsibleUserId, reqVO.getResponsibleUserId())
                .betweenIfPresent(PlantMonitorTaskDO::getCreateTime, reqVO.getBetweenCreateTime())
                .orderByDesc(PlantMonitorTaskDO::getId));
    }

    default List<PlantMonitorTaskDO> selectList(PlantMonitorTaskExportReqVO reqVO) {
        return selectList(new LambdaQueryWrapperX<PlantMonitorTaskDO>()
                .likeIfPresent(PlantMonitorTaskDO::getName, reqVO.getName())
                .eqIfPresent(PlantMonitorTaskDO::getType, reqVO.getType())
                .eqIfPresent(PlantMonitorTaskDO::getSiteId, reqVO.getSiteId())
                .eqIfPresent(PlantMonitorTaskDO::getQuadratId, reqVO.getQuadratId())
                .eqIfPresent(PlantMonitorTaskDO::getStatus, reqVO.getStatus())
                .betweenIfPresent(PlantMonitorTaskDO::getCreateTime, reqVO.getBetweenCreateTime())
                .orderByDesc(PlantMonitorTaskDO::getId));
    }

    default List<PlantMonitorTaskDO> selectActiveTasks(LocalDateTime now) {
        return selectList(new LambdaQueryWrapperX<PlantMonitorTaskDO>()
                .le(PlantMonitorTaskDO::getStartTime, now)
                .ge(PlantMonitorTaskDO::getEndTime, now)
                .eq(PlantMonitorTaskDO::getStatus, 1)); // 1-进行中
    }
    
    /**
     * 查询进行中的任务列表
     * 
     * @param status 任务状态，默认为1（进行中）
     * @return 任务列表
     */
    default List<PlantMonitorTaskDO> selectInProgressTasks(Integer status) {
        return selectList(new LambdaQueryWrapperX<PlantMonitorTaskDO>()
                .eq(PlantMonitorTaskDO::getStatus, status != null ? status : 1));
    }
}
