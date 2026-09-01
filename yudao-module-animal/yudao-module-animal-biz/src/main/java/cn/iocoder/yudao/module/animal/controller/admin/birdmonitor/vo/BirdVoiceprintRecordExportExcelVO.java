package cn.iocoder.yudao.module.animal.controller.admin.birdmonitor.vo;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.ExcelIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Schema(description = "管理后台 - 鸟类监测导出 VO（主表 + 声纹记录）")
@Data
public class BirdVoiceprintRecordExportExcelVO {

    @ExcelIgnore
    private Long eventId;

    @ExcelProperty("观测报告ID")
    private String reportId;

    @ExcelProperty("日期")
    private LocalDate eventDate;

    @ExcelProperty("观测/记录者")
    private String observer;

    @ExcelProperty("地点名称")
    private String locationName;

    @ExcelProperty("经度")
    private Double longitude;

    @ExcelProperty("纬度")
    private Double latitude;

    @ExcelProperty("海拔")
    private Double altitude;

    @ExcelProperty("天气")
    private String weather;

    @ExcelProperty("温度")
    private Double temperature;

    @ExcelProperty("观测目标")
    private String observationGoal;

    @ExcelProperty("观测方法")
    private String observationMethod;

    @ExcelProperty("备注")
    private String notes;

    @ExcelProperty("创建时间")
    private LocalDateTime createTime;

    // ========== 声纹记录字段 ==========

    @ExcelProperty("录音编号")
    private String recordingCode;

    @ExcelProperty("录音文件URL")
    private String recordingUrl;

    @ExcelProperty("录音时长(秒)")
    private Double recordingDurationSec;

    @ExcelProperty("录音日期")
    private LocalDate recordDate;

    @ExcelProperty("录音时间")
    private String recordTime;

    @ExcelProperty("拉丁名")
    private String latinName;

    @ExcelProperty("种名")
    private String scientificName;

    @ExcelProperty("animal_id")
    private Integer animalId;

    @ExcelProperty("科")
    private String familyName;

    @ExcelProperty("目")
    private String orderName;

    @ExcelProperty("行为类型")
    private String behaviorType;

    @ExcelProperty("数量")
    private Integer count;

    @ExcelProperty("录音设备型号")
    private String deviceModel;

    @ExcelProperty("子表备注")
    private String subNotes;
}
