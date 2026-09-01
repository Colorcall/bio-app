package cn.iocoder.yudao.module.plant.service.task;

import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.util.*;
import javax.annotation.Resource;
import javax.validation.Valid;

import cn.iocoder.yudao.module.plant.controller.admin.task.vo.record.*;
import cn.iocoder.yudao.module.plant.dal.dataobject.task.PlantMonitorTaskRecordDO;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.plant.dal.mysql.task.PlantMonitorTaskRecordMapper;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.plant.enums.ErrorCodeConstants.*;

/**
 * 植物监测任务执行记录 Service 实现类
 */
@Service
@Validated
public class PlantMonitorTaskRecordServiceImpl implements PlantMonitorTaskRecordService {

    @Resource
    private PlantMonitorTaskRecordMapper taskRecordMapper;
    
    @Resource
    private PlantMonitorTaskService taskService;

    @Override
    public Long createTaskRecord(@Valid PlantMonitorTaskRecordCreateReqVO createReqVO) {
        // 校验任务存在
        taskService.validateTaskExists(createReqVO.getTaskId());
        
        // 插入
        PlantMonitorTaskRecordDO taskRecord = new PlantMonitorTaskRecordDO();
        taskRecord.setTaskId(createReqVO.getTaskId());
        taskRecord.setStatus(createReqVO.getStatus());
        taskRecord.setExecutorId(createReqVO.getExecutorId());
        taskRecord.setExecuteTime(createReqVO.getExecuteTime());
        taskRecord.setResultData(createReqVO.getResultData());
        taskRecord.setRemark(createReqVO.getRemark());
        taskRecordMapper.insert(taskRecord);
        return taskRecord.getId();
    }

    @Override
    public void updateTaskRecord(@Valid PlantMonitorTaskRecordUpdateReqVO updateReqVO) {
        // 校验存在
        PlantMonitorTaskRecordDO record = validateTaskRecordExists(updateReqVO.getId());
        
        // 校验任务记录状态
        if (record.getStatus() == 2) { // 假设2表示已完成
            throw exception(PLANT_MONITOR_TASK_RECORD_CANNOT_UPDATE);
        }

        // 更新
        PlantMonitorTaskRecordDO updateObj = new PlantMonitorTaskRecordDO();
        updateObj.setId(updateReqVO.getId());
        updateObj.setStatus(updateReqVO.getStatus());
        updateObj.setExecutorId(updateReqVO.getExecutorId());
        updateObj.setExecuteTime(updateReqVO.getExecuteTime());
        updateObj.setResultData(updateReqVO.getResultData());
        updateObj.setRemark(updateReqVO.getRemark());
        taskRecordMapper.updateById(updateObj);
    }

    @Override
    public void deleteTaskRecord(Long id) {
        // 校验存在
        PlantMonitorTaskRecordDO record = validateTaskRecordExists(id);
        
        // 校验任务记录状态
        if (record.getStatus() == 2) { // 假设2表示已完成
            throw exception(PLANT_MONITOR_TASK_RECORD_CANNOT_DELETE);
        }
        
        // 删除
        taskRecordMapper.deleteById(id);
    }

    @Override
    public PlantMonitorTaskRecordDO validateTaskRecordExists(Long id) {
        PlantMonitorTaskRecordDO record = taskRecordMapper.selectById(id);
        if (record == null) {
            throw exception(PLANT_MONITOR_TASK_RECORD_NOT_EXISTS);
        }
        return record;
    }

    @Override
    public PlantMonitorTaskRecordDO getTaskRecord(Long id) {
        return taskRecordMapper.selectById(id);
    }

    @Override
    public List<PlantMonitorTaskRecordDO> getTaskRecordList(Collection<Long> ids) {
        return taskRecordMapper.selectBatchIds(ids);
    }

    @Override
    public PageResult<PlantMonitorTaskRecordDO> getTaskRecordPage(PlantMonitorTaskRecordPageReqVO pageReqVO) {
        return taskRecordMapper.selectPage(pageReqVO);
    }

    @Override
    public List<PlantMonitorTaskRecordDO> getTaskRecordList(PlantMonitorTaskRecordExportReqVO exportReqVO) {
        return taskRecordMapper.selectList(exportReqVO);
    }
    
    @Override
    public List<PlantMonitorTaskRecordDO> getTaskRecordListByTaskId(Long taskId) {
        return taskRecordMapper.selectListByTaskId(taskId);
    }
    
    @Override
    public void completeTaskRecord(Long id, String resultData) {
        // 校验存在
        validateTaskRecordExists(id);
        
        // 更新状态为已完成
        PlantMonitorTaskRecordDO updateObj = new PlantMonitorTaskRecordDO();
        updateObj.setId(id);
        updateObj.setStatus(2); // 假设2表示已完成
        updateObj.setResultData(resultData);
        taskRecordMapper.updateById(updateObj);
    }
}
