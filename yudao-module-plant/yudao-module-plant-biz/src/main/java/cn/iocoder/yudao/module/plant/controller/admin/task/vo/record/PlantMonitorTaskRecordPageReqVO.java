package cn.iocoder.yudao.module.plant.controller.admin.task.vo.record;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;
import java.util.List;

import static cn.iocoder.yudao.framework.common.util.date.DateUtils.FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND;

@Schema(description = "管理后台 - 植物监测任务执行记录分页 Request VO")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class PlantMonitorTaskRecordPageReqVO extends PageParam {

    @Schema(description = "任务ID", example = "1024")
    private Long taskId;

    @Schema(description = "执行状态", example = "1")
    private Integer status;

    @Schema(description = "执行人ID", example = "1024")
    private Long executorId;

    @Schema(description = "执行时间")
    @DateTimeFormat(pattern = FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND)
    private List<LocalDateTime> executeTime;
    
    /**
     * 将List类型的日期转换为Object[]格式，以兼容betweenIfPresent方法
     * @return 日期数组
     */
    public Object[] getExecuteTimeArray() {
        if (executeTime == null || executeTime.isEmpty()) {
            return null;
        }
        return new Object[] {executeTime.get(0), executeTime.size() > 1 ? executeTime.get(1) : null};
    }

}
