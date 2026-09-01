package cn.iocoder.yudao.module.animal.controller.admin.Fishmonitor.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import com.alibaba.excel.annotation.*;

@Schema(description = "管理后台 - 鱼类监测-调查活动主表（A/B/C/D公共表头与环境参数） Response VO")
@Data
@ExcelIgnoreUnannotated
public class FishSurveyEventRespVO {

    @Schema(description = "调查活动ID", requiredMode = Schema.RequiredMode.REQUIRED, example = "10026")
    @ExcelProperty("调查活动ID")
    private Long id;

    @Schema(description = "调查活动编号")
    @ExcelProperty("调查活动编号")
    private String surveyCode;

    @Schema(description = "调查类型：渔获物/早期资源/声呐/标记重捕", example = "2")
    @ExcelProperty("调查类型：渔获物/早期资源/声呐/标记重捕")
    private String surveyType;

    @Schema(description = "水体名称")
    @ExcelProperty("水体名称")
    private String waterBody;

    @Schema(description = "断面/样点名称", example = "芋艿")
    @ExcelProperty("断面/样点名称")
    private String sectionName;

    @Schema(description = "日期")
    @ExcelProperty("日期")
    private LocalDate surveyDate;

    @Schema(description = "开始时间")
    @ExcelProperty("开始时间")
    private LocalTime timeStart;

    @Schema(description = "观测人员")
    @ExcelProperty("观测人员")
    private String observers;

    @Schema(description = "纬度")
    @ExcelProperty("纬度")
    private BigDecimal gpsLat;

    @Schema(description = "经度")
    @ExcelProperty("经度")
    private BigDecimal gpsLon;

    @Schema(description = "海拔(m)")
    @ExcelProperty("海拔(m)")
    private BigDecimal altitudeM;

    @Schema(description = "天气")
    @ExcelProperty("天气")
    private String weather;

    @Schema(description = "水温(℃)")
    @ExcelProperty("水温(℃)")
    private BigDecimal waterTempC;

    @Schema(description = "pH值")
    @ExcelProperty("pH值")
    private BigDecimal phValue;

    @Schema(description = "溶氧量(mg/L)")
    @ExcelProperty("溶氧量(mg/L)")
    private BigDecimal doValue;

    @Schema(description = "透明度(cm)")
    @ExcelProperty("透明度(cm)")
    private BigDecimal transparencyCm;

    @Schema(description = "电导率(µs/cm)")
    @ExcelProperty("电导率(µs/cm)")
    private BigDecimal conductivityUsCm;

    @Schema(description = "底质类型", example = "2")
    @ExcelProperty("底质类型")
    private String substrateType;

    @Schema(description = "生境/干扰描述")
    @ExcelProperty("生境/干扰描述")
    private String habitatDesc;

    @Schema(description = "备注")
    @ExcelProperty("备注")
    private String remark;

    @Schema(description = "附件URLs(逗号分隔)")
    private String attachmentUrls;

    @Schema(description = "创建时间", requiredMode = Schema.RequiredMode.REQUIRED)
    @ExcelProperty("创建时间")
    private LocalDateTime createTime;

}