package cn.iocoder.yudao.module.plant.service.task;

import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.util.*;
import javax.annotation.Resource;
import javax.validation.Valid;

import cn.iocoder.yudao.module.plant.controller.admin.task.vo.task.*;
import cn.iocoder.yudao.module.plant.dal.dataobject.task.PlantMonitorTaskDO;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.plant.dal.mysql.task.PlantMonitorTaskMapper;
import cn.iocoder.yudao.module.plant.dal.mysql.task.PlantMonitorTaskRecordMapper;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.plant.enums.ErrorCodeConstants.*;

/**
 * 植物监测任务 Service 实现类
 */
@Service
@Validated
public class PlantMonitorTaskServiceImpl implements PlantMonitorTaskService {

    @Resource
    private PlantMonitorTaskMapper taskMapper;
    
    @Resource
    private PlantMonitorTaskRecordMapper taskRecordMapper;

    @Override
    public Long createTask(PlantMonitorTaskCreateReqVO createReqVO) {
        // 插入
        PlantMonitorTaskDO task = new PlantMonitorTaskDO();
        task.setName(createReqVO.getName());
        task.setType(createReqVO.getType());
        task.setSiteId(createReqVO.getSiteId());
        task.setQuadratId(createReqVO.getQuadratId());
        task.setStartTime(createReqVO.getStartTime());
        task.setEndTime(createReqVO.getEndTime());
        task.setFrequency(createReqVO.getFrequency());
        task.setStatus(createReqVO.getStatus());
        task.setOwnerId(createReqVO.getOwnerId());
        task.setPriority(createReqVO.getPriority());
        task.setDescription(createReqVO.getDescription());
        taskMapper.insert(task);
        return task.getId();
    }

    @Override
    public void updateTask(PlantMonitorTaskUpdateReqVO updateReqVO) {
        // 校验存在
        validateTaskExists(updateReqVO.getId());

        // 更新
        PlantMonitorTaskDO updateObj = new PlantMonitorTaskDO();
        updateObj.setId(updateReqVO.getId());
        updateObj.setName(updateReqVO.getName());
        updateObj.setType(updateReqVO.getType());
        updateObj.setSiteId(updateReqVO.getSiteId());
        updateObj.setQuadratId(updateReqVO.getQuadratId());
        updateObj.setStartTime(updateReqVO.getStartTime());
        updateObj.setEndTime(updateReqVO.getEndTime());
        updateObj.setFrequency(updateReqVO.getFrequency());
        updateObj.setStatus(updateReqVO.getStatus());
        updateObj.setOwnerId(updateReqVO.getOwnerId());
        updateObj.setPriority(updateReqVO.getPriority());
        updateObj.setDescription(updateReqVO.getDescription());
        taskMapper.updateById(updateObj);
    }

    @Override
    public void deleteTask(Long id) {
        // 校验存在
        validateTaskExists(id);
        
        // 校验是否有执行记录
        if (taskRecordMapper.selectCountByTaskId(id) > 0) {
            throw exception(PLANT_MONITOR_TASK_HAS_RECORDS);
        }
        
        // 删除
        taskMapper.deleteById(id);
    }

    @Override
    public PlantMonitorTaskDO validateTaskExists(Long id) {
        PlantMonitorTaskDO task = taskMapper.selectById(id);
        if (task == null) {
            throw exception(PLANT_MONITOR_TASK_NOT_EXISTS);
        }
        return task;
    }

    @Override
    public PlantMonitorTaskDO getTask(Long id) {
        return taskMapper.selectById(id);
    }

    @Override
    public List<PlantMonitorTaskDO> getTaskList(Collection<Long> ids) {
        return taskMapper.selectBatchIds(ids);
    }

    @Override
    public PageResult<PlantMonitorTaskDO> getTaskPage(PlantMonitorTaskPageReqVO pageReqVO) {
        return taskMapper.selectPage(pageReqVO);
    }

    @Override
    public List<PlantMonitorTaskDO> getTaskList(PlantMonitorTaskExportReqVO exportReqVO) {
        return taskMapper.selectList(exportReqVO);
    }
    
    @Override
    public List<PlantMonitorTaskDO> getInProgressTaskList(Integer type) {
        return taskMapper.selectInProgressTasks(type);
    }
    
    @Override
    public void updateTaskStatus(Long id, Integer status) {
        // 校验任务存在
        PlantMonitorTaskDO task = validateTaskExists(id);
        
        // 更新状态
        PlantMonitorTaskDO updateObj = new PlantMonitorTaskDO();
        updateObj.setId(id);
        updateObj.setStatus(status);
        taskMapper.updateById(updateObj);
    }
}
