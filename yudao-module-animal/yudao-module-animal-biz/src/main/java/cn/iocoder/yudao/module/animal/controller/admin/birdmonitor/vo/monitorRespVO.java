package cn.iocoder.yudao.module.animal.controller.admin.birdmonitor.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import java.util.*;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import java.time.LocalDateTime;
import com.alibaba.excel.annotation.*;

@Schema(description = "管理后台 - 鸟类监测 Response VO")
@Data
@ExcelIgnoreUnannotated
public class monitorRespVO {

    @Schema(description = "观测事件ID", requiredMode = Schema.RequiredMode.REQUIRED, example = "7259")
    @ExcelIgnore
    private Long id;

    @Schema(description = "调查活动编号", example = "RPT-OBS-001")
    @ExcelProperty("调查活动编号")
    private String reportId;

    @Schema(description = "日期", requiredMode = Schema.RequiredMode.REQUIRED)
    @ExcelProperty("日期")
    private LocalDate eventDate;

    @Schema(description = "观测/记录者")
    @ExcelProperty("观测/记录者")
    private String observer;

    @Schema(description = "地点名称", example = "芋艿")
    @ExcelProperty("地点名称")
    private String locationName;

    @Schema(description = "经度")
    @ExcelProperty("经度")
    private Double longitude;

    @Schema(description = "纬度")
    @ExcelProperty("纬度")
    private Double latitude;

    @Schema(description = "海拔")
    @ExcelProperty("海拔")
    private Double altitude;

    @Schema(description = "天气")
    @ExcelProperty("天气")
    private String weather;

    @Schema(description = "温度")
    @ExcelProperty("温度")
    private Double temperature;

    @Schema(description = "观测目标")
    @ExcelProperty("观测目标")
    private String observationGoal;

    @Schema(description = "观测方法")
    @ExcelProperty("观测方法")
    private String observationMethod;

    @Schema(description = "备注")
    @ExcelProperty("备注")
    private String notes;

    @Schema(description = "附件URLs(逗号分隔)")
    private String attachmentUrls;

    @Schema(description = "创建时间", requiredMode = Schema.RequiredMode.REQUIRED)
    @ExcelProperty("创建时间")
    private LocalDateTime createTime;

}