package cn.iocoder.yudao.module.plant.dal.dataobject.task;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.KeySequence;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.*;

import java.time.LocalDateTime;

/**
 * 植物监测任务执行记录 DO
 */
@TableName("plant_monitor_task_record")
@KeySequence("plant_monitor_task_record_seq") // 用于 Oracle、PostgreSQL、Kingbase、DB2、H2 数据库的主键自增
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PlantMonitorTaskRecordDO extends TenantBaseDO {

    /**
     * 编号
     */
    @TableId
    private Long id;
    
    /**
     * 任务ID
     *
     * 关联 {@link PlantMonitorTaskDO#getId()}
     */
    private Long taskId;
    
    /**
     * 执行时间
     */
    private LocalDateTime executeTime;
    
    /**
     * 执行状态
     * 0-未执行, 1-已执行, 2-已超时
     */
    private Integer status;
    
    /**
     * 执行人ID
     */
    private Long executorId;
    
    /**
     * 监测记录ID
     *
     * 关联 {@link cn.iocoder.yudao.module.plant.dal.dataobject.monitor.PlantMonitorRecordDO#getId()}
     */
    private Long recordId;
    
    /**
     * 备注
     */
    private String remark;
    
    /**
     * 监测结果数据
     * 存储监测数据的JSON格式字符串
     */
    private String resultData;

    // ===== 显式 getter：用于 MyBatis Lambda 方法引用，避免注解处理器问题 =====
    public Long getId() {
        return id;
    }

    public Long getTaskId() {
        return taskId;
    }

    public LocalDateTime getExecuteTime() {
        return executeTime;
    }

    public Integer getStatus() {
        return status;
    }

    public Long getExecutorId() {
        return executorId;
    }

    public Long getRecordId() {
        return recordId;
    }

    public String getRemark() {
        return remark;
    }

    public String getResultData() {
        return resultData;
    }
}
