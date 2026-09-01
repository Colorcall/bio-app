package cn.iocoder.yudao.module.plant.controller.admin.task.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;
import java.util.List;

import static cn.iocoder.yudao.framework.common.util.date.DateUtils.FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND;

@Schema(description = "管理后台 - 植物监测任务导出 Request VO")
@Data
public class PlantMonitorTaskExportReqVO {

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
