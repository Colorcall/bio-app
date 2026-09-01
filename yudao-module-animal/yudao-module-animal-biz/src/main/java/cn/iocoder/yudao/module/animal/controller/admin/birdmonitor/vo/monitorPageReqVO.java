package cn.iocoder.yudao.module.animal.controller.admin.birdmonitor.vo;

import lombok.*;
import java.util.*;
import io.swagger.v3.oas.annotations.media.Schema;
import cn.iocoder.yudao.framework.common.pojo.PageParam;
import org.springframework.format.annotation.DateTimeFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static cn.iocoder.yudao.framework.common.util.date.DateUtils.FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND;

@Schema(description = "管理后台 - 鸟类监测分页 Request VO")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class monitorPageReqVO extends PageParam {

    @Schema(description = "观测事件ID", example = "7259")
    private Long id;

    @Schema(description = "日期")
    @DateTimeFormat(pattern = FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND)
    private LocalDate[] eventDate;

    @Schema(description = "观测/记录者")
    private String observer;

    @Schema(description = "地点名称", example = "芋艿")
    private String locationName;

    @Schema(description = "经度")
    private Double longitude;

    @Schema(description = "纬度")
    private Double latitude;

    @Schema(description = "海拔")
    private Double altitude;

    @Schema(description = "天气")
    private String weather;

    @Schema(description = "温度")
    private Double temperature;

    @Schema(description = "观测目标")
    private String observationGoal;

    @Schema(description = "观测方法")
    private String observationMethod;

    @Schema(description = "观测报告ID", example = "RPT-OBS-001")
    private String reportId;

    @Schema(description = "备注")
    private String notes;

    @Schema(description = "创建时间")
    @DateTimeFormat(pattern = FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND)
    private LocalDateTime[] createTime;

    // 显式提供 getter，避免编译阶段 Lombok 处理异常导致方法引用找不到

    public Long getId() {
        return id;
    }

    public LocalDate[] getEventDate() {
        return eventDate;
    }

    public String getObserver() {
        return observer;
    }

    public String getLocationName() {
        return locationName;
    }

    public Double getLongitude() {
        return longitude;
    }

    public Double getLatitude() {
        return latitude;
    }

    public Double getAltitude() {
        return altitude;
    }

    public String getWeather() {
        return weather;
    }

    public Double getTemperature() {
        return temperature;
    }

    public String getObservationGoal() {
        return observationGoal;
    }

    public String getObservationMethod() {
        return observationMethod;
    }

    public String getReportId() {
        return reportId;
    }

    public String getNotes() {
        return notes;
    }

    public LocalDateTime[] getCreateTime() {
        return createTime;
    }

}