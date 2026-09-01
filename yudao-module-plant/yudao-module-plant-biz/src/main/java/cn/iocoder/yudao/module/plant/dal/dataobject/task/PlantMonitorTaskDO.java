package cn.iocoder.yudao.module.plant.dal.dataobject.task;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import cn.iocoder.yudao.module.plant.enums.PlantMonitorTypeEnum;
import com.baomidou.mybatisplus.annotation.KeySequence;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.*;

import java.time.LocalDateTime;

/**
 * 植物监测任务 DO
 */
@TableName("plant_monitor_task")
@KeySequence("plant_monitor_task_seq") // 用于 Oracle、PostgreSQL、Kingbase、DB2、H2 数据库的主键自增
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PlantMonitorTaskDO extends TenantBaseDO {

    /**
     * 编号
     */
    @TableId
    private Long id;
    
    /**
     * 任务名称
     */
    private String name;
    
    /**
     * 监测类型
     *
     * 枚举 {@link PlantMonitorTypeEnum}
     */
    private Integer type;
    
    /**
     * 监测点位ID
     *
     * 关联 {@link cn.iocoder.yudao.module.plant.dal.dataobject.site.PlantMonitorSiteDO#getId()}
     */
    private Long siteId;
    
    /**
     * 样方ID
     *
     * 关联 {@link cn.iocoder.yudao.module.plant.dal.dataobject.quadrat.PlantQuadratDO#getId()}
     */
    private Long quadratId;
    
    /**
     * 频率类型
     * 1-每天, 2-每周, 3-每月, 4-自定义
     */
    private Integer frequencyType;
    
    /**
     * 频率值
     */
    private Integer frequency;
    
    /**
     * 开始时间
     */
    private LocalDateTime startTime;
    
    /**
     * 结束时间
     */
    private LocalDateTime endTime;
    
    /**
     * 状态
     * 0-未开始, 1-进行中, 2-已完成, 3-已取消
     */
    private Integer status;
    
    /**
     * 负责人ID
     */
    private Long responsibleUserId;
    
    /**
     * 所有者ID
     */
    private Long ownerId;
    
    /**
     * 优先级
     * 1-高, 2-中, 3-低
     */
    private Integer priority;
    
    /**
     * 描述
     */
    private String description;
    
    // Explicit getters to ensure method references in Mapper compile correctly
    public Long getId() {
        return this.id;
    }

    public String getName() {
        return this.name;
    }

    public Integer getType() {
        return this.type;
    }

    public Long getSiteId() {
        return this.siteId;
    }

    public Long getQuadratId() {
        return this.quadratId;
    }

    public Integer getFrequencyType() {
        return this.frequencyType;
    }

    public Integer getFrequency() {
        return this.frequency;
    }

    public LocalDateTime getStartTime() {
        return this.startTime;
    }

    public LocalDateTime getEndTime() {
        return this.endTime;
    }

    public Integer getStatus() {
        return this.status;
    }

    public Long getResponsibleUserId() {
        return this.responsibleUserId;
    }

    public Long getOwnerId() {
        return this.ownerId;
    }

    public Integer getPriority() {
        return this.priority;
    }

    public String getDescription() {
        return this.description;
    }
}
