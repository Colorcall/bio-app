package cn.iocoder.yudao.module.animal.controller.admin.mammalmonitor.vo;

import com.alibaba.excel.annotation.ExcelIgnoreUnannotated;
import com.alibaba.excel.annotation.ExcelProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Schema(description = "管理后台 - 兽类监测导出 VO（主表 + 物种明细）")
@Data
@ExcelIgnoreUnannotated
public class MammalMonitorExportExcelVO {

    // ========== 主表字段：monitor_record_main ==========

    @ExcelProperty("记录编号")
    private String recordCode;

    @ExcelProperty("调查日期时间")
    private LocalDateTime surveyDate;

    @ExcelProperty("记录人")
    private String noteTaker;

    @ExcelProperty("调查地点名称")
    private String surveyLocation;

    @ExcelProperty("样线编号")
    private String sampleLinenumber;

    @ExcelProperty("样线起点经纬度")
    private String longitudeLatitudeStartingPointSpline;

    @ExcelProperty("样线终点经纬度")
    private String longitudeLatitudeSampleLineStop;

    @ExcelProperty("监测区域/栅格")
    private String monitoringArea;

    @ExcelProperty("栖息生境")
    private String habitat;

    @ExcelProperty("天气")
    private String weather;

    @ExcelProperty("备注")
    private String notes;

    @ExcelProperty("创建时间")
    private LocalDateTime createTime;

    // ========== 子表字段：mammal_monitor_record_species ==========

    @ExcelProperty("物种名")
    private String speciesName;

    @ExcelProperty("animal_id")
    private Integer animalId;

    @ExcelProperty("数量")
    private Integer individualCount;

    @ExcelProperty("样线起点海拔")
    private String coordinateElevationStartPointSpline;

    @ExcelProperty("样线终点海拔")
    private String coordinateElevationEndPointSpline;

    @ExcelProperty("沿样线长度/m")
    private String lengthAlongSample;

    @ExcelProperty("痕迹类型")
    private String traceType;

    @ExcelProperty("痕迹数量")
    private Integer traceCount;

    @ExcelProperty("坡度")
    private String slope;

    @ExcelProperty("坡向")
    private String slopeOrientation;

    @ExcelProperty("坡位")
    private String slopePosition;

    @ExcelProperty("优势树种")
    private String dominantTreeSpecies;

    @ExcelProperty("森林年龄")
    private String forestAge;

    @ExcelProperty("透视度")
    private String perspective;

    @ExcelProperty("备注(物种明细)")
    private String remarks;

    @ExcelProperty("多媒体附件(物种明细)")
    private String remarkMedia;
}
