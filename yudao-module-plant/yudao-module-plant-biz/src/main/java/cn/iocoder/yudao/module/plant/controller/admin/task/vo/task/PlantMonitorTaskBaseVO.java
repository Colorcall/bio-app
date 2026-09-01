package cn.iocoder.yudao.module.plant.controller.admin.task.vo.task;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import javax.validation.constraints.NotNull;
import java.time.LocalDateTime;
import java.util.List;

import static cn.iocoder.yudao.framework.common.util.date.DateUtils.FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND;

/**
 * 植物监测任务 Base VO，提供给添加、修改、详细的子 VO 使用
 * 如果子 VO 存在差异的字段，请不要添加到这里，影响 Swagger 文档生成
 */
@Data
public class PlantMonitorTaskBaseVO {

    @Schema(description = "名称", requiredMode = Schema.RequiredMode.REQUIRED, example = "林地乔木层监测")
    @NotNull(message = "名称不能为空")
    private String name;

    @Schema(description = "监测类型", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    @NotNull(message = "监测类型不能为空")
    private Integer type;

    @Schema(description = "监测点位ID", requiredMode = Schema.RequiredMode.REQUIRED, example = "1024")
    @NotNull(message = "监测点位不能为空")
    private Long siteId;

    @Schema(description = "样方ID", requiredMode = Schema.RequiredMode.REQUIRED, example = "2048")
    @NotNull(message = "样方不能为空")
    private Long quadratId;

    @Schema(description = "监测频率(天)", requiredMode = Schema.RequiredMode.REQUIRED, example = "30")
    @NotNull(message = "监测频率不能为空")
    private Integer frequency;

    @Schema(description = "计划开始时间", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "计划开始时间不能为空")
    @DateTimeFormat(pattern = FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND)
    private LocalDateTime startTime;

    @Schema(description = "计划结束时间", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "计划结束时间不能为空")
    @DateTimeFormat(pattern = FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND)
    private LocalDateTime endTime;

    @Schema(description = "状态", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    @NotNull(message = "状态不能为空")
    private Integer status;

    @Schema(description = "负责人ID", requiredMode = Schema.RequiredMode.REQUIRED, example = "1024")
    @NotNull(message = "负责人不能为空")
    private Long managerId;

    @Schema(description = "执行人ID列表", requiredMode = Schema.RequiredMode.REQUIRED, example = "[1024, 2048]")
    @NotNull(message = "执行人不能为空")
    private List<Long> executorIds;
    
    @Schema(description = "拥有者ID", example = "2048")
    private Long ownerId;
    
    @Schema(description = "优先级", example = "1")  
    private Integer priority;
    
    @Schema(description = "描述", example = "监测乔木层生长状况")
    private String description;

    @Schema(description = "备注", example = "这是一个季度性监测任务")
    private String remark;

}
