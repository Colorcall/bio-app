package cn.iocoder.yudao.module.animal.controller.admin.Fishmonitor.vo;

import lombok.*;
import io.swagger.v3.oas.annotations.media.Schema;
import cn.iocoder.yudao.framework.common.pojo.PageParam;
import java.math.BigDecimal;
import org.springframework.format.annotation.DateTimeFormat;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.LocalDateTime;

import static cn.iocoder.yudao.framework.common.util.date.DateUtils.FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND;

@Schema(description = "管理后台 - 鱼类监测-调查活动主表（A/B/C/D公共表头与环境参数）分页 Request VO")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class FishSurveyEventPageReqVO extends PageParam {

    @Schema(description = "调查活动ID", example = "10026")
    private Long id;

    @Schema(description = "调查活动编号")
    private String surveyCode;

    @Schema(description = "调查类型：渔获物/早期资源/声呐/标记重捕", example = "2")
    private String surveyType;

    @Schema(description = "水体名称")
    private String waterBody;

    @Schema(description = "断面/样点名称", example = "芋艿")
    private String sectionName;

    @Schema(description = "日期")
    @DateTimeFormat(pattern = FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND)
    private LocalDate[] surveyDate;

    @Schema(description = "开始时间")
    private LocalTime timeStart;

    @Schema(description = "观测人员")
    private String observers;

    @Schema(description = "纬度")
    private BigDecimal gpsLat;

    @Schema(description = "经度")
    private BigDecimal gpsLon;

    @Schema(description = "海拔(m)")
    private BigDecimal altitudeM;

    @Schema(description = "天气")
    private String weather;

    @Schema(description = "水温(℃)")
    private BigDecimal waterTempC;

    @Schema(description = "pH值")
    private BigDecimal phValue;

    @Schema(description = "溶氧量(mg/L)")
    private BigDecimal doValue;

    @Schema(description = "透明度(cm)")
    private BigDecimal transparencyCm;

    @Schema(description = "电导率(µs/cm)")
    private BigDecimal conductivityUsCm;

    @Schema(description = "底质类型", example = "2")
    private String substrateType;

    @Schema(description = "生境/干扰描述")
    private String habitatDesc;

    @Schema(description = "创建时间")
    @DateTimeFormat(pattern = FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND)
    private LocalDateTime[] createTime;

}