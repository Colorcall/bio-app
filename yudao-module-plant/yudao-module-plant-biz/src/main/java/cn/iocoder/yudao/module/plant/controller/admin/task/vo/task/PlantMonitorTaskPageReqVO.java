package cn.iocoder.yudao.module.plant.controller.admin.task.vo.task;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

import static cn.iocoder.yudao.framework.common.util.date.DateUtils.FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND;

@Schema(description = "管理后台 - 植物监测任务分页 Request VO")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class PlantMonitorTaskPageReqVO extends PageParam {

    @Schema(description = "名称", example = "林地乔木层监测")
    private String name;

    @Schema(description = "监测类型", example = "1")
    private Integer type;

    @Schema(description = "监测点位ID", example = "1024")
    private Long siteId;

    @Schema(description = "样方ID", example = "2048")
    private Long quadratId;

    @Schema(description = "状态", example = "1")
    private Integer status;

    @Schema(description = "负责人ID", example = "1024")
    private Long managerId;
    
    @Schema(description = "负责人ID")
    public Long getResponsibleUserId() {
        return this.managerId; // 兼容DO中的字段命名
    }

    @Schema(description = "创建时间")
    @DateTimeFormat(pattern = FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND)
    private LocalDateTime[] createTime;
    
    // 兼容Mapper中的调用
    public LocalDateTime getStartTime() {
        return createTime != null && createTime.length > 0 ? createTime[0] : null;
    }
    
    // 兼容Mapper中的调用
    public LocalDateTime getEndTime() {
        return createTime != null && createTime.length > 1 ? createTime[1] : null;
    }
    
    // 兼容betweenIfPresent方法的调用，将LocalDateTime[]转为Object[]
    public Object[] getBetweenCreateTime() {
        return createTime;
    }

}
