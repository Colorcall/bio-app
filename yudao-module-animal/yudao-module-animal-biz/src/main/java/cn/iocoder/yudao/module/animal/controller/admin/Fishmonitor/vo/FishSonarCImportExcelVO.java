package cn.iocoder.yudao.module.animal.controller.admin.Fishmonitor.vo;

import com.alibaba.excel.annotation.ExcelProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Schema(description = "管理后台 - 鱼类监测导入 Excel VO（主表 + 声呐探测 表C）")
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class FishSonarCImportExcelVO {

    @ExcelProperty("调查类型：渔获物/早期资源/声呐/标记重捕")
    private String surveyType;

    @ExcelProperty("调查活动编号")
    private String surveyCode;

    @ExcelProperty("水体名称")
    private String waterBody;

    @ExcelProperty("断面/样点名称")
    private String sectionName;

    @ExcelProperty("日期")
    private String surveyDate;

    @ExcelProperty("开始时间")
    private String timeStart;

    @ExcelProperty("观测人员")
    private String observers;

    @ExcelProperty("纬度")
    private String gpsLat;

    @ExcelProperty("经度")
    private String gpsLon;

    @ExcelProperty("海拔(m)")
    private String altitudeM;

    @ExcelProperty("天气")
    private String weather;

    @ExcelProperty("水温(℃)")
    private String waterTempC;

    @ExcelProperty("pH值")
    private String phValue;

    @ExcelProperty("溶氧量(mg/L)")
    private String doValue;

    @ExcelProperty("透明度(cm)")
    private String transparencyCm;

    @ExcelProperty("电导率(µs/cm)")
    private String conductivityUsCm;

    @ExcelProperty("底质类型")
    private String substrateType;

    @ExcelProperty("生境/干扰描述")
    private String habitatDesc;

    @ExcelProperty("探测时间点")
    private String timePoint;

    @ExcelProperty("终点纬度")
    private String latEnd;

    @ExcelProperty("终点经度")
    private String lonEnd;

    @ExcelProperty("水深(m)")
    private String waterDepthM;

    @ExcelProperty("探测宽度(m)")
    private String detectWidthM;

    @ExcelProperty("探测到的信号/尾数")
    private String fishCountEcho;

    @ExcelProperty("备注(表C)")
    private String remark;

    @ExcelProperty("备注附件")
    private String remarkMedia;

}
