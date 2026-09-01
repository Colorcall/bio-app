package cn.iocoder.yudao.module.plant.service.task;

import java.util.*;
import javax.validation.*;

import cn.iocoder.yudao.module.plant.controller.admin.task.vo.task.*;
import cn.iocoder.yudao.module.plant.dal.dataobject.task.PlantMonitorTaskDO;
import cn.iocoder.yudao.framework.common.pojo.PageResult;

/**
 * 植物监测任务 Service 接口
 */
public interface PlantMonitorTaskService {

    /**
     * 创建监测任务
     *
     * @param createReqVO 创建信息
     * @return 编号
     */
    Long createTask(@Valid PlantMonitorTaskCreateReqVO createReqVO);

    /**
     * 更新监测任务
     *
     * @param updateReqVO 更新信息
     */
    void updateTask(@Valid PlantMonitorTaskUpdateReqVO updateReqVO);

    /**
     * 删除监测任务
     *
     * @param id 编号
     */
    void deleteTask(Long id);

    /**
     * 获得监测任务
     *
     * @param id 编号
     * @return 监测任务
     */
    PlantMonitorTaskDO getTask(Long id);

    /**
     * 获得监测任务列表
     *
     * @param ids 编号
     * @return 监测任务列表
     */
    List<PlantMonitorTaskDO> getTaskList(Collection<Long> ids);

    /**
     * 获得监测任务分页
     *
     * @param pageReqVO 分页查询
     * @return 监测任务分页
     */
    PageResult<PlantMonitorTaskDO> getTaskPage(PlantMonitorTaskPageReqVO pageReqVO);

    /**
     * 获得监测任务列表, 用于 Excel 导出
     *
     * @param exportReqVO 查询条件
     * @return 监测任务列表
     */
    List<PlantMonitorTaskDO> getTaskList(PlantMonitorTaskExportReqVO exportReqVO);

    /**
     * 获取正在进行中的任务列表
     *
     * @param type 监测类型
     * @return 任务列表
     */
    List<PlantMonitorTaskDO> getInProgressTaskList(Integer type);

    /**
     * 更新任务状态
     *
     * @param id 任务ID
     * @param status 新状态
     */
    void updateTaskStatus(Long id, Integer status);
    
    /**
     * 校验监测任务是否存在
     *
     * @param id 任务ID
     * @return 监测任务
     */
    PlantMonitorTaskDO validateTaskExists(Long id);
}
