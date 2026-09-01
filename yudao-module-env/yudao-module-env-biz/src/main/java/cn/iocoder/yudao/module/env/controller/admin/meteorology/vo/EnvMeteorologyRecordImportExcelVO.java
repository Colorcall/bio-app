package cn.iocoder.yudao.module.env.controller.admin.meteorology.vo;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class EnvMeteorologyRecordImportExcelVO {

    @Schema(description = "站点标识（设备ID）")
    @ExcelIgnore
    private String stationId;

    @Schema(description = "站点名称")
    @ExcelProperty("站点名称")
    private String stationName;

    @Schema(description = "日期")
    @ExcelProperty("日期")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime recordDate;

    @Schema(description = "电池电压（V）")
    @ExcelProperty("电池电压(V)")
    private BigDecimal batteryVoltageV;

    @Schema(description = "风向（°）")
    @ExcelProperty("风向(°)")
    private BigDecimal windDirectionDeg;

    @Schema(description = "大气压力（hpa）")
    @ExcelProperty("大气压力(hpa)")
    private BigDecimal atmosphericPressureHpa;

    @Schema(description = "空气温度（℃）")
    @ExcelProperty("空气温度(℃)")
    private BigDecimal airTemperatureC;

    @Schema(description = "空气湿度（%）")
    @ExcelProperty("空气湿度(%)")
    private BigDecimal airHumidityPct;

    @Schema(description = "风速（m/s）")
    @ExcelProperty("风速(m/s)")
    private BigDecimal windSpeedMs;

    @Schema(description = "雨量（mm）")
    @ExcelProperty("雨量(mm)")
    private BigDecimal rainfallMm;
}
