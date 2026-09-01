package cn.iocoder.yudao.module.plant.controller.admin.site.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import org.springframework.format.annotation.DateTimeFormat;

import static cn.iocoder.yudao.framework.common.util.date.DateUtils.FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND;

import java.time.LocalDateTime;

@Schema(description = "管理后台 - 植物监测点位 Response VO")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class PlantMonitorSiteRespVO extends PlantMonitorSiteBaseVO {

    @Schema(description = "编号", required = true, example = "1024")
    private Long id;

    @Schema(description = "涉及样方数", required = true, example = "3")
    private Integer quadratCount;

    @Schema(description = "样地面积", example = "400m²")
    private String plotArea;

    @Schema(description = "样方编号", example = "122-12344-1")
    private String quadratCode;

    @Schema(description = "样方长宽", example = "20×20")
    private String quadratSize;

    @Schema(description = "经度文本", example = "E129°52'44.49'")
    private String longitudeText;

    @Schema(description = "纬度文本", example = "N44°20'21.18'")
    private String latitudeText;

    @Schema(description = "海拔文本", example = "800")
    private String altitudeText;

    @Schema(description = "最近调查日期")
    @DateTimeFormat(pattern = FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", shape = JsonFormat.Shape.STRING)
    private LocalDateTime monitorTime;

    @Schema(description = "最近调查人员", example = "张三")
    private String monitorUser;

    @Schema(description = "天气", example = "晴")
    private String weather;

    @Schema(description = "备注", example = "样地维护记录")
    private String remark;

    @Schema(description = "样方照片", example = "/infra/file/get/1")
    private String samplePhoto;

    @Schema(description = "创建时间", required = true)
    @DateTimeFormat(pattern = FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", shape = JsonFormat.Shape.STRING)
    private LocalDateTime createTime;

}
