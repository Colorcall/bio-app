package cn.iocoder.yudao.module.plant.controller.admin.task.vo;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;
import java.util.List;

import static cn.iocoder.yudao.framework.common.util.date.DateUtils.FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND;

@Schema(description = "管理后台 - 植物监测任务分页 Request VO")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class PlantMonitorTaskPageReqVO extends PageParam {

    @Schema(description = "任务名称", example = "2023年夏季乔木监测")
    private String name;

    @Schema(description = "监测类型", example = "1")
    private Integer type;

    @Schema(description = "监测点位ID", example = "1024")
    private Long siteId;

    @Schema(description = "样方ID", example = "2048")
    private Long quadratId;

    @Schema(description = "负责人ID", example = "1024")
    private Long responsibleUserId;

    @Schema(description = "状态", example = "1")
    private Integer status;

    @Schema(description = "开始时间")
    @DateTimeFormat(pattern = FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND)
    private List<LocalDateTime> startTime;
    
    /**
     * 将List类型的开始时间转换为Object[]格式，以兼容betweenIfPresent方法
     * @return 日期数组
     */
    public Object[] getStartTimeArray() {
        if (startTime == null || startTime.isEmpty()) {
            return null;
        }
        return new Object[] {startTime.get(0), startTime.size() > 1 ? startTime.get(1) : null};
    }
    
    /**
     * 为了兼容Mapper中的betweenIfPresent调用，提供与ExportReqVO类相同的命名
     * @return 日期数组
     */
    public Object[] getBetweenCreateTime() {
        return getStartTimeArray();
    }
    
    // Explicit getters to ensure method references in Mapper compile correctly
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

    public Long getResponsibleUserId() {
        return this.responsibleUserId;
    }

    public Integer getStatus() {
        return this.status;
    }

    public List<LocalDateTime> getStartTime() {
        return this.startTime;
    }
}
