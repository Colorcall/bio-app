package cn.iocoder.yudao.module.animal.controller.admin.mammalmonitor.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import java.util.*;
import org.springframework.format.annotation.DateTimeFormat;
import java.time.LocalDateTime;
import com.alibaba.excel.annotation.*;

@Schema(description = "管理后台 - 兽类监测 Response VO")
@Data
@ExcelIgnoreUnannotated
public class MammalMonitorRespVO {

    @Schema(description = "监测记录ID", requiredMode = Schema.RequiredMode.REQUIRED, example = "23876")
    @ExcelIgnore
    private Long id;

    @Schema(description = "记录编号", requiredMode = Schema.RequiredMode.REQUIRED)
    @ExcelProperty("记录编号")
    private String recordCode;

    @Schema(description = "调查类型(样线调查/红外相机)")
    @ExcelProperty("调查类型")
    private String surveyType;

    @Schema(description = "调查日期时间", requiredMode = Schema.RequiredMode.REQUIRED)
    @ExcelProperty("调查日期时间")
    private LocalDateTime surveyDate;

    @Schema(description = "记录人")
    @ExcelProperty("记录人")
    private String noteTaker;

    @Schema(description = "调查地点名称")
    @ExcelProperty("调查地点名称")
    private String surveyLocation;

    @Schema(description = "样线编号")
    @ExcelProperty("样线编号")
    private String sampleLinenumber;

    @Schema(description = "样线起点经纬度")
    @ExcelProperty("样线起点经纬度")
    private String longitudeLatitudeStartingPointSpline;

    @Schema(description = "样线终点经纬度")
    @ExcelProperty("样线终点经纬度")
    private String longitudeLatitudeSampleLineStop;

    @Schema(description = "监测区域/栅格")
    @ExcelProperty("监测区域/栅格")
    private String monitoringArea;

    @Schema(description = "栖息生境")
    @ExcelProperty("栖息生境")
    private String habitat;

    @Schema(description = "天气")
    @ExcelProperty("天气")
    private String weather;

    @Schema(description = "备注")
    @ExcelProperty("备注")
    private String notes;

    @Schema(description = "附件URLs(逗号分隔)")
    private String attachmentUrls;

    @Schema(description = "创建时间", requiredMode = Schema.RequiredMode.REQUIRED)
    @ExcelProperty("创建时间")
    private LocalDateTime createTime;

}