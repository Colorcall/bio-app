package cn.iocoder.yudao.module.animal.controller.admin.mammalmonitor.vo;

import lombok.*;
import java.util.*;
import io.swagger.v3.oas.annotations.media.Schema;
import cn.iocoder.yudao.framework.common.pojo.PageParam;
import org.springframework.format.annotation.DateTimeFormat;
import java.time.LocalDateTime;

import static cn.iocoder.yudao.framework.common.util.date.DateUtils.FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND;

@Schema(description = "管理后台 - 兽类监测分页 Request VO")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class MammalMonitorPageReqVO extends PageParam {

    @Schema(description = "监测记录ID", example = "23876")
    private Long id;

    @Schema(description = "记录编号")
    private String recordCode;

    @Schema(description = "调查日期时间")
    @DateTimeFormat(pattern = FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND)
    private LocalDateTime[] surveyDate;

    @Schema(description = "记录人")
    private String noteTaker;

    @Schema(description = "调查地点名称")
    private String surveyLocation;

    @Schema(description = "样线编号")
    private String sampleLinenumber;

    @Schema(description = "样线起点经纬度")
    private String longitudeLatitudeStartingPointSpline;

    @Schema(description = "样线终点经纬度")
    private String longitudeLatitudeSampleLineStop;

    @Schema(description = "监测区域/栅格")
    private String monitoringArea;

    @Schema(description = "栖息生境")
    private String habitat;

    @Schema(description = "天气")
    private String weather;

    @Schema(description = "备注")
    private String notes;

    @Schema(description = "创建时间")
    @DateTimeFormat(pattern = FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND)
    private LocalDateTime[] createTime;

    // 显式提供 getter，避免编译阶段 Lombok 处理异常导致方法引用找不到

    public Long getId() {
        return id;
    }

    public String getRecordCode() {
        return recordCode;
    }

    public LocalDateTime[] getSurveyDate() {
        return surveyDate;
    }

    public String getNoteTaker() {
        return noteTaker;
    }

    public String getSurveyLocation() {
        return surveyLocation;
    }

    public String getSampleLinenumber() {
        return sampleLinenumber;
    }

    public String getLongitudeLatitudeStartingPointSpline() {
        return longitudeLatitudeStartingPointSpline;
    }

    public String getLongitudeLatitudeSampleLineStop() {
        return longitudeLatitudeSampleLineStop;
    }

    public String getMonitoringArea() {
        return monitoringArea;
    }

    public String getHabitat() {
        return habitat;
    }

    public String getWeather() {
        return weather;
    }

    public String getNotes() {
        return notes;
    }

    public LocalDateTime[] getCreateTime() {
        return createTime;
    }

}