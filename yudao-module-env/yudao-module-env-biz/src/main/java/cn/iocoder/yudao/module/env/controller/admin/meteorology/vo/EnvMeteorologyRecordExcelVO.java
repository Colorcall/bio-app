package cn.iocoder.yudao.module.env.controller.admin.meteorology.vo;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.format.DateTimeFormat;
import com.alibaba.excel.annotation.write.style.ColumnWidth;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class EnvMeteorologyRecordExcelVO {

    @ExcelProperty(value = "ID", index = 0)
    private Long id;

    @ExcelProperty(value = "日期", index = 1)
    @DateTimeFormat("yyyy-MM-dd")
    @ColumnWidth(20)
    private LocalDateTime recordDate;

    @ExcelProperty(value = "电池电压(V)", index = 2)
    private BigDecimal batteryVoltageV;

    @ExcelProperty(value = "风向(°)", index = 3)
    private BigDecimal windDirectionDeg;

    @ExcelProperty(value = "大气压力(hpa)", index = 4)
    private BigDecimal atmosphericPressureHpa;

    @ExcelProperty(value = "空气温度(℃)", index = 5)
    private BigDecimal airTemperatureC;

    @ExcelProperty(value = "空气湿度(%)", index = 6)
    private BigDecimal airHumidityPct;

    @ExcelProperty(value = "风速(m/s)", index = 7)
    private BigDecimal windSpeedMs;

    @ExcelProperty(value = "雨量(mm)", index = 8)
    private BigDecimal rainfallMm;
}
