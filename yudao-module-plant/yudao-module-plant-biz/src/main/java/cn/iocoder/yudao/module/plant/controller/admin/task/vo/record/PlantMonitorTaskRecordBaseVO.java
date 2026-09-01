package cn.iocoder.yudao.module.plant.controller.admin.task.vo.record;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import javax.validation.constraints.NotNull;
import java.time.LocalDateTime;

import static cn.iocoder.yudao.framework.common.util.date.DateUtils.FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND;

/**
 * 植物监测任务执行记录 Base VO，提供给添加、修改、详细的子 VO 使用
 * 如果子 VO 存在差异的字段，请不要添加到这里，影响 Swagger 文档生成
 */
@Data
public class PlantMonitorTaskRecordBaseVO {

    @Schema(description = "任务ID", required = true, example = "1024")
    @NotNull(message = "任务ID不能为空")
    private Long taskId;

    @Schema(description = "执行时间", required = true)
    @DateTimeFormat(pattern = FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND)
    @NotNull(message = "执行时间不能为空")
    private LocalDateTime executeTime;

    @Schema(description = "执行状态", required = true, example = "1")
    @NotNull(message = "执行状态不能为空")
    private Integer status;

    @Schema(description = "执行人ID", required = true, example = "1024")
    @NotNull(message = "执行人不能为空")
    private Long executorId;

    @Schema(description = "监测记录ID", example = "2048")
    private Long recordId;

    @Schema(description = "备注", example = "正常执行完成")
    private String remark;
    
    @Schema(description = "监测结果数据", example = "{\"temperature\": 25.5, \"humidity\": 65.3}")
    private String resultData;

}
