package cn.iocoder.yudao.module.animal.controller.admin.Amphibmonitor.vo;

import com.alibaba.excel.annotation.ExcelProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Schema(description = "管理后台 - 两栖动物监测导入 Excel VO（主表 + 常规观测记录 表A）")
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AmphibObsGeneralAImportExcelVO {

    @ExcelProperty("调查类型：样线法/样方法/栅栏陷阱/标记重捕/红外相机")
    private String surveyType;

    @ExcelProperty("调查活动编号")
    private String surveyCode;

    @ExcelProperty("观测样地名称")
    private String siteName;

    @ExcelProperty("样线/样方/陷阱编号")
    private String sampleCode;

    @ExcelProperty("日期")
    private String surveyDate;

    @ExcelProperty("开始时间")
    private String startTime;

    @ExcelProperty("结束时间")
    private String endTime;

    @ExcelProperty("观测人员")
    private String observers;

    @ExcelProperty("记录人员")
    private String recorder;

    @ExcelProperty("起点/中心点 纬度")
    private String gpsStartLat;

    @ExcelProperty("起点/中心点 经度")
    private String gpsStartLon;

    @ExcelProperty("终点 纬度(样线法)")
    private String gpsEndLat;

    @ExcelProperty("终点 经度(样线法)")
    private String gpsEndLon;

    @ExcelProperty("海拔(m)")
    private String altitudeM;

    @ExcelProperty("天气状况")
    private String weather;

    @ExcelProperty("气温(℃)")
    private String airTempC;

    @ExcelProperty("湿度(%)")
    private String humidityPercent;

    @ExcelProperty("水温(℃)")
    private String waterTempC;

    @ExcelProperty("pH值")
    private String waterPh;

    @ExcelProperty("水深(cm)")
    private String waterDepthCm;

    @ExcelProperty("生境类型")
    private String habitatType;

    @ExcelProperty("岸边植被类型")
    private String shoreVegType;

    @ExcelProperty("人为干扰类型和程度")
    private String disturbance;

    @ExcelProperty("animal_id")
    private String animalId;

    @ExcelProperty("中文名")
    private String speciesCn;

    @ExcelProperty("学名")
    private String speciesSci;

    @ExcelProperty("成体数量")
    private String countAdult;

    @ExcelProperty("亚成体数量")
    private String countSubadult;

    @ExcelProperty("幼体数量")
    private String countLarva;

    @ExcelProperty("蝌蚪数量")
    private String countTadpole;

    @ExcelProperty("卵数量")
    private String countEgg;

    @ExcelProperty("性别")
    private String sex;

    @ExcelProperty("体长(cm)")
    private String bodyLengthCm;

    @ExcelProperty("体重(g)")
    private String bodyWeightG;

    @ExcelProperty("具体生境")
    private String microHabitat;

    @ExcelProperty("行为类型")
    private String behaviorType;

    @ExcelProperty("备注(表A)")
    private String notes;
}
