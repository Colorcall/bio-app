package cn.iocoder.yudao.module.plant.controller.admin.monitor.vo;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;
import java.util.List;

import static cn.iocoder.yudao.framework.common.util.date.DateUtils.FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND;

@Schema(description = "管理后台 - 植物监测记录分页 Request VO - 完整重构版本")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class PlantMonitorRecordPageReqVO extends PageParam {

    @Schema(description = "监测类型：1-乔木层，2-灌木层，3-草本层", example = "1")
    private Integer type;

    @Schema(description = "监测点位ID", example = "1024")
    private Long siteId;

    @Schema(description = "样方ID", example = "2048")
    private Long quadratId;

    @Schema(description = "监测任务ID", example = "5120")
    private Long taskId;

    @Schema(description = "监测人员（模糊查询）", example = "张三")
    private String monitorUser;

    @Schema(description = "监测时间范围")
    @DateTimeFormat(pattern = FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND)
    private List<LocalDateTime> monitorTime;

    // ========== 新增：模糊查询字段（地点/样方） ==========
    @Schema(description = "地点名称前缀匹配（匹配 plant_monitor_site.place_name 或 name）", example = "东北林业")
    private String placeNameLike;

    // ========== 新增：样地编号（精确匹配） ==========
    @Schema(description = "样地编号精确匹配（对应主表 place_code）", example = "YD001")
    private String placeCode;

    @Schema(description = "样方名称前缀匹配（匹配 plant_quadrat.name）", example = "YD001-")
    private String quadratNameLike;

    @Schema(description = "样方编码前缀匹配（匹配 plant_quadrat.code）", example = "QD-")
    private String quadratCodeLike;

    // 由 Service 解析模糊条件后注入的 ID 集合
    @Schema(description = "匹配到的样地ID集合（Service内部使用）")
    private List<Long> siteIds;

    @Schema(description = "匹配到的样方ID集合（Service内部使用）")
    private List<Long> quadratIds;
    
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
