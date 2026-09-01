package cn.iocoder.yudao.module.animal.controller.admin.Fishmonitor.vo;

import com.alibaba.excel.annotation.ExcelProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Schema(description = "管理后台 - 鱼类监测导入 Excel VO（主表 + 标记重捕 表D）")
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class FishMarkRecapDImportExcelVO {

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

    @ExcelProperty("标记号/牌号")
    private String tagCode;

    @ExcelProperty("类型：放流/回捕")
    private String actionType;

    @ExcelProperty("animal_id")
    private String animalId;

    @ExcelProperty("中文名")
    private String chineseName;

    @ExcelProperty("学名")
    private String scientificName;

    @ExcelProperty("标记放流尾数")
    private String releaseCount;

    @ExcelProperty("放流时间")
    private String releaseTime;

    @ExcelProperty("捕捞总尾数")
    private String captureTotalCount;

    @ExcelProperty("捕捞时间")
    private String captureTime;

    @ExcelProperty("捕捞中含标记鱼尾数")
    private String recaptureMarkedCount;

    @ExcelProperty("备注(表D)")
    private String notes;

    @ExcelProperty("备注附件")
    private String remarkMedia;

}
