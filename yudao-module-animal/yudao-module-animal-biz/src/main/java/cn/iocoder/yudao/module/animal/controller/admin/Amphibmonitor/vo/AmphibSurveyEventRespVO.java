package cn.iocoder.yudao.module.animal.controller.admin.Amphibmonitor.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.LocalDateTime;
import com.alibaba.excel.annotation.*;

@Schema(description = "管理后台 - 两栖动物监测-调查活动主表（A/B/C公共信息） Response VO")
@Data
@ExcelIgnoreUnannotated
public class AmphibSurveyEventRespVO {

    @Schema(description = "调查活动ID", requiredMode = Schema.RequiredMode.REQUIRED, example = "22460")
    @ExcelProperty("调查活动ID")
    private Long id;

    @Schema(description = "调查活动编号")
    @ExcelProperty("调查活动编号")
    private String surveyCode;

    @Schema(description = "调查类型：样线法/样方法/栅栏陷阱/标记重捕/红外相机", example = "2")
    @ExcelProperty("调查类型：样线法/样方法/栅栏陷阱/标记重捕/红外相机")
    private String surveyType;

    @Schema(description = "观测样地名称", example = "芋艿")
    @ExcelProperty("观测样地名称")
    private String siteName;

    @Schema(description = "样线/样方/陷阱编号")
    @ExcelProperty("样线/样方/陷阱编号")
    private String sampleCode;

    @Schema(description = "日期")
    @ExcelProperty("日期")
    private LocalDate surveyDate;

    @Schema(description = "开始时间")
    @ExcelProperty("开始时间")
    private LocalTime startTime;

    @Schema(description = "结束时间")
    @ExcelProperty("结束时间")
    private LocalTime endTime;

    @Schema(description = "观测人员")
    @ExcelProperty("观测人员")
    private String observers;

    @Schema(description = "记录人员")
    @ExcelProperty("记录人员")
    private String recorder;

    @Schema(description = "起点/中心点 纬度")
    @ExcelProperty("起点/中心点 纬度")
    private BigDecimal gpsStartLat;

    @Schema(description = "起点/中心点 经度")
    @ExcelProperty("起点/中心点 经度")
    private BigDecimal gpsStartLon;

    @Schema(description = "终点 纬度(样线法)")
    @ExcelProperty("终点 纬度(样线法)")
    private BigDecimal gpsEndLat;

    @Schema(description = "终点 经度(样线法)")
    @ExcelProperty("终点 经度(样线法)")
    private BigDecimal gpsEndLon;

    @Schema(description = "海拔(m)")
    @ExcelProperty("海拔(m)")
    private BigDecimal altitudeM;

    @Schema(description = "天气状况")
    @ExcelProperty("天气状况")
    private String weather;

    @Schema(description = "气温(℃)")
    @ExcelProperty("气温(℃)")
    private BigDecimal airTempC;

    @Schema(description = "湿度(%)")
    @ExcelProperty("湿度(%)")
    private BigDecimal humidityPercent;

    @Schema(description = "水温(℃)")
    @ExcelProperty("水温(℃)")
    private BigDecimal waterTempC;

    @Schema(description = "pH值")
    @ExcelProperty("pH值")
    private BigDecimal waterPh;

    @Schema(description = "水深(cm)")
    @ExcelProperty("水深(cm)")
    private BigDecimal waterDepthCm;

    @Schema(description = "生境类型", example = "1")
    @ExcelProperty("生境类型")
    private String habitatType;

    @Schema(description = "岸边植被类型", example = "2")
    @ExcelProperty("岸边植被类型")
    private String shoreVegType;

    @Schema(description = "人为干扰类型和程度")
    @ExcelProperty("人为干扰类型和程度")
    private String disturbance;

    @Schema(description = "备注")
    @ExcelProperty("备注")
    private String remark;

    @Schema(description = "附件URLs(逗号分隔)")
    private String attachmentUrls;

    @Schema(description = "创建时间", requiredMode = Schema.RequiredMode.REQUIRED)
    @ExcelProperty("创建时间")
    private LocalDateTime createTime;

}