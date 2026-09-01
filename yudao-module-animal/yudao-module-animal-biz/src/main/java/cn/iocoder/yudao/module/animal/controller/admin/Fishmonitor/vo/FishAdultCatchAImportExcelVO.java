package cn.iocoder.yudao.module.animal.controller.admin.Fishmonitor.vo;

import com.alibaba.excel.annotation.ExcelProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Schema(description = "管理后台 - 鱼类监测导入 Excel VO（主表 + 渔获物与生物学测量 表A）")
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class FishAdultCatchAImportExcelVO {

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

    @ExcelProperty("animal_id")
    private String animalId;

    @ExcelProperty("中文名")
    private String chineseName;

    @ExcelProperty("学名")
    private String scientificName;

    @ExcelProperty("渔具渔法")
    private String gearMethod;

    @ExcelProperty("数量(尾)")
    private String count;

    @ExcelProperty("总重量(g)")
    private String weightTotalG;

    @ExcelProperty("标本号")
    private String specimenNo;

    @ExcelProperty("全长(mm)")
    private String lengthTotalMm;

    @ExcelProperty("体长(mm)")
    private String lengthBodyMm;

    @ExcelProperty("个体体重(g)")
    private String weightBodyG;

    @ExcelProperty("性别")
    private String sex;

    @ExcelProperty("性腺成熟度(I-VI期)")
    private String maturityStage;

    @ExcelProperty("肠管充塞度(0-5级)")
    private String intestineFullness;

    @ExcelProperty("标本照片文件名")
    private String photoFile;

    @ExcelProperty("分子材料编号")
    private String dnaSampleCode;

    @ExcelProperty("备注(表A)")
    private String remark;

    @ExcelProperty("备注附件")
    private String remarkMedia;
}
