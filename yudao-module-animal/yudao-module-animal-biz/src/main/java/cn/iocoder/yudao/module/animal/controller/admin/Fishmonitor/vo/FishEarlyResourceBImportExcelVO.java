package cn.iocoder.yudao.module.animal.controller.admin.Fishmonitor.vo;

import com.alibaba.excel.annotation.ExcelProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Schema(description = "管理后台 - 鱼类监测导入 Excel VO（主表 + 早期资源 表B）")
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class FishEarlyResourceBImportExcelVO {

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

    @ExcelProperty("采样位点")
    private String sectionPosition;

    @ExcelProperty("水层")
    private String waterLayer;

    @ExcelProperty("水深(m)")
    private String waterDepthM;

    @ExcelProperty("网口流速(m/s)")
    private String flowVelocityMS;

    @ExcelProperty("网口倾角(°)")
    private String netAngleDeg;

    @ExcelProperty("采样持续时间(min)")
    private String durationMin;

    @ExcelProperty("animal_id")
    private String animalId;

    @ExcelProperty("中文名")
    private String chineseName;

    @ExcelProperty("学名")
    private String scientificName;

    @ExcelProperty("鱼卵数")
    private String eggCount;

    @ExcelProperty("仔鱼数")
    private String larvaCount;

    @ExcelProperty("稚鱼数")
    private String juvenileCount;

    @ExcelProperty("发育期描述")
    private String devStage;

    @ExcelProperty("备注(表B)")
    private String remark;

    @ExcelProperty("备注附件")
    private String remarkMedia;
}
