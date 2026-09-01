package cn.iocoder.yudao.module.plant.controller.admin.task.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.time.LocalDateTime;

import static cn.iocoder.yudao.framework.common.util.date.DateUtils.FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND;

/**
 * 植物监测任务 Base VO，提供给添加、修改、详细的子 VO 使用
 * 如果子 VO 存在差异的字段，请不要添加到这里，影响 Swagger 文档生成
 */
@Data
public class PlantMonitorTaskBaseVO {

    @Schema(description = "任务名称", required = true, example = "2023年夏季乔木监测")
    @NotEmpty(message = "任务名称不能为空")
    private String name;

    @Schema(description = "监测类型", required = true, example = "1")
    @NotNull(message = "监测类型不能为空")
    private Integer type;

    @Schema(description = "监测点位ID", required = true, example = "1024")
    @NotNull(message = "监测点位不能为空")
    private Long siteId;

    @Schema(description = "样方ID", required = true, example = "2048")
    @NotNull(message = "样方不能为空")
    private Long quadratId;

    @Schema(description = "频率类型", required = true, example = "1")
    @NotNull(message = "频率类型不能为空")
    private Integer frequencyType;

    @Schema(description = "开始时间", required = true)
    @NotNull(message = "开始时间不能为空")
    @DateTimeFormat(pattern = FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND)
    private LocalDateTime startTime;

    @Schema(description = "结束时间", required = true)
    @NotNull(message = "结束时间不能为空")
    @DateTimeFormat(pattern = FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND)
    private LocalDateTime endTime;

    @Schema(description = "负责人ID", required = true, example = "1024")
    @NotNull(message = "负责人不能为空")
    private Long responsibleUserId;

    @Schema(description = "所有者ID", example = "1025")
    private Long ownerId;

    @Schema(description = "优先级", example = "1")
    private Integer priority;

    @Schema(description = "描述", example = "对阳明山监测点的乔木层进行监测")
    private String description;

}
