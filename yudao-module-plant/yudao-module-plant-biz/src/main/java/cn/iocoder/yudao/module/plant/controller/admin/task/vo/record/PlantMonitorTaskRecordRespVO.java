package cn.iocoder.yudao.module.plant.controller.admin.task.vo.record;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.time.LocalDateTime;

@Schema(description = "管理后台 - 植物监测任务执行记录 Response VO")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class PlantMonitorTaskRecordRespVO extends PlantMonitorTaskRecordBaseVO {

    @Schema(description = "编号", required = true, example = "1024")
    private Long id;

    @Schema(description = "创建时间", required = true)
    private LocalDateTime createTime;

    @Schema(description = "任务名称", example = "2023年夏季乔木监测")
    private String taskName;

    @Schema(description = "执行人名称", example = "李四")
    private String executorName;
}
