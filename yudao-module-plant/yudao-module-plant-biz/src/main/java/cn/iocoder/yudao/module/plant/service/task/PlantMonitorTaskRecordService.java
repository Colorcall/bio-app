package cn.iocoder.yudao.module.plant.service.task;

import java.util.*;
import javax.validation.*;

import cn.iocoder.yudao.module.plant.controller.admin.task.vo.record.*;
import cn.iocoder.yudao.module.plant.dal.dataobject.task.PlantMonitorTaskRecordDO;
import cn.iocoder.yudao.framework.common.pojo.PageResult;

/**
 * 植物监测任务执行记录 Service 接口
 */
public interface PlantMonitorTaskRecordService {

    /**
     * 创建监测任务记录
     *
     * @param createReqVO 创建信息
     * @return 编号
     */
    Long createTaskRecord(@Valid PlantMonitorTaskRecordCreateReqVO createReqVO);

    /**
     * 更新监测任务记录
     *
     * @param updateReqVO 更新信息
     */
    void updateTaskRecord(@Valid PlantMonitorTaskRecordUpdateReqVO updateReqVO);

    /**
     * 删除监测任务记录
     *
     * @param id 编号
     */
    void deleteTaskRecord(Long id);

    /**
     * 获得监测任务记录
     *
     * @param id 编号
     * @return 监测任务记录
     */
    PlantMonitorTaskRecordDO getTaskRecord(Long id);

    /**
     * 获得监测任务记录列表
     *
     * @param ids 编号
     * @return 监测任务记录列表
     */
    List<PlantMonitorTaskRecordDO> getTaskRecordList(Collection<Long> ids);

    /**
     * 获得监测任务记录分页
     *
     * @param pageReqVO 分页查询
     * @return 监测任务记录分页
     */
    PageResult<PlantMonitorTaskRecordDO> getTaskRecordPage(PlantMonitorTaskRecordPageReqVO pageReqVO);

    /**
     * 获得监测任务记录列表, 用于 Excel 导出
     *
     * @param exportReqVO 查询条件
     * @return 监测任务记录列表
     */
    List<PlantMonitorTaskRecordDO> getTaskRecordList(PlantMonitorTaskRecordExportReqVO exportReqVO);
    
    /**
     * 获取任务的执行记录列表
     * 
     * @param taskId 任务ID
     * @return 任务执行记录列表
     */
    List<PlantMonitorTaskRecordDO> getTaskRecordListByTaskId(Long taskId);
    
    /**
     * 完成任务执行记录
     * 
     * @param id 任务记录ID
     * @param resultData 执行结果数据
     */
    void completeTaskRecord(Long id, String resultData);
    
    /**
     * 校验任务执行记录存在
     *
     * @param id 编号
     * @return 任务执行记录
     */
    PlantMonitorTaskRecordDO validateTaskRecordExists(Long id);
}
