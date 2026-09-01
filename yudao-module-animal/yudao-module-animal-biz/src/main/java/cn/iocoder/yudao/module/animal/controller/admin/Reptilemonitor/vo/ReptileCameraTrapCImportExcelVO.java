package cn.iocoder.yudao.module.animal.controller.admin.Reptilemonitor.vo;

import com.alibaba.excel.annotation.ExcelProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Schema(description = "管理后台 - 爬行动物监测导入 Excel VO（主表 + 红外相机记录 表C）")
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ReptileCameraTrapCImportExcelVO {

    @ExcelProperty("调查类型")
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

    @ExcelProperty("风力")
    private String windLevel;

    @ExcelProperty("人为干扰")
    private String disturbance;

    @ExcelProperty("水温(℃)")
    private String waterTempC;

    @ExcelProperty("pH值")
    private String waterPh;

    @ExcelProperty("水深(m)")
    private String waterDepthM;

    @ExcelProperty("岸边植被")
    private String shoreVeg;

    @ExcelProperty("相机号")
    private String cameraCode;

    @ExcelProperty("文件名")
    private String fileName;

    @ExcelProperty("文件类型")
    private String fileType;

    @ExcelProperty("创建时间/拍摄时间")
    private String shootTime;

    @ExcelProperty("animal_id")
    private String animalId;

    @ExcelProperty("中文名")
    private String chineseName;

    @ExcelProperty("学名")
    private String scientificName;

    @ExcelProperty("数量")
    private String count;

    @ExcelProperty("行为类型")
    private String behaviorType;

    @ExcelProperty("是否有效")
    private String isEffective;

    @ExcelProperty("备注")
    private String notes;

    @ExcelProperty("备注附件")
    private String remarkMedia;
}
