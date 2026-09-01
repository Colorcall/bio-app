package cn.iocoder.yudao.module.plant.controller.admin.monitor.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;
import java.util.List;

import static cn.iocoder.yudao.framework.common.util.date.DateUtils.FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND;

@Schema(description = "管理后台 - 植物监测记录导出 Request VO - 完整重构版本")
@Data
public class PlantMonitorRecordExportReqVO {

    @Schema(description = "监测类型：1-乔木层，2-灌木层，3-草本层", example = "1")
    private Integer type;

    @Schema(description = "监测点位ID", example = "1024")
    private Long siteId;

    @Schema(description = "监测点位ID列表")
    private List<Long> siteIds;

    @Schema(description = "样方ID", example = "2048")
    private Long quadratId;

    @Schema(description = "监测任务ID", example = "5120")
    private Long taskId;

    @Schema(description = "监测人员（模糊查询）", example = "张三")
    private String monitorUser;

    @Schema(description = "指定记录ID列表（用于导出选中记录，为空则按其他筛选条件导出）")
    private List<Long> ids;

    @Schema(description = "导出字段编码列表")
    private List<String> selectedFields;

    @Schema(description = "监测时间范围")
    @DateTimeFormat(pattern = FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND)
    private List<LocalDateTime> monitorTime;
    
    /**
     * 将List类型的监测时间转换为Object[]格式，以兼容betweenIfPresent方法
     * @return 日期数组
     */
    public Object[] getMonitorTimeArray() {
        if (monitorTime == null || monitorTime.isEmpty()) {
            return null;
        }
        return new Object[] {monitorTime.get(0), monitorTime.size() > 1 ? monitorTime.get(1) : null};
    }

}
